import { Injectable, NotFoundException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { InjectModel } from '@nestjs/mongoose';
import { google } from 'googleapis';
import { randomUUID } from 'crypto';
import { Model } from 'mongoose';
import { EventRecord, EventRecordDocument } from '../events/schemas/event-record.schema';
import { GuestRecord, GuestRecordDocument } from '../guests/schemas/guest-record.schema';
import { RealtimeGateway } from '../realtime/realtime.gateway';
import {
  FeedbackRequest,
  FeedbackRequestDocument,
} from './schemas/feedback-request.schema';

type FeedbackQuestionTemplate = {
  id: string;
  prompt: string;
};

@Injectable()
export class FeedbackService {
  constructor(
    @InjectModel(FeedbackRequest.name)
    private readonly feedbackRequestModel: Model<FeedbackRequestDocument>,
    @InjectModel(EventRecord.name)
    private readonly eventRecordModel: Model<EventRecordDocument>,
    @InjectModel(GuestRecord.name)
    private readonly guestRecordModel: Model<GuestRecordDocument>,
    private readonly configService: ConfigService,
    private readonly realtimeGateway: RealtimeGateway,
  ) {}

  // Module Phản hồi sau sự kiện: tạo form khảo sát ẩn danh và gửi link cho khách đủ điều kiện.
  async send(eventId: string, acceptedGuestIds: string[]) {
    // Module Phản hồi sau sự kiện: tạo token khảo sát riêng cho từng khách đã Accepted nhưng chỉ tổng hợp ẩn danh.
    const event = await this.eventRecordModel.findOne({ eventId }).lean().exec();
    if (!event) {
      throw new NotFoundException(`Event ${eventId} not found`);
    }

    const eligibleGuests = await this.guestRecordModel
      .find({
        eventId,
        guestId: { $in: acceptedGuestIds },
        status: { $in: ['Accepted', 'Checked-in', 'Feedback Sent', 'Feedback Submitted'] },
      })
      .lean()
      .exec();

    const questions = this.resolveTemplateQuestions(event.type);
    const senderEmail = this.configService.get<string>('GMAIL_SENDER_EMAIL');
    const refreshToken = this.configService.get<string>('GMAIL_REFRESH_TOKEN');
    const oauthClient = this.createOAuthClient();
    const testUsers = this.configService
      .get<string>('GMAIL_TEST_USERS', '')
      .split(',')
      .map((user) => user.trim())
      .filter(Boolean);

    const forms = [];
    for (const guest of eligibleGuests) {
      const token = randomUUID();
      const now = Date.now();
      await this.feedbackRequestModel.create({
        token,
        eventId,
        guestId: guest.guestId,
        eventTitle: event.title,
        eventType: event.type,
        guestName: guest.name,
        questions,
        answers: [],
        submitted: false,
        createdAt: now,
        updatedAt: now,
      });

      const surveyUrl = this.buildSurveyUrl(token);
      forms.push({
        guestId: guest.guestId,
        guestName: guest.name,
        surveyUrl,
      });

      if (oauthClient && refreshToken && senderEmail && guest.email) {
        const targetEmail =
          guest.email.endsWith('@example.com') && testUsers.length > 0
            ? testUsers[0]
            : guest.email;
        const emailResult = await Promise.resolve(
          this.sendFeedbackEmail({
            oauthClient,
            refreshToken,
            senderEmail,
            targetEmail,
            originalEmail: guest.email,
            guestName: guest.name,
            eventTitle: event.title,
            surveyUrl,
          }),
        )
          .then(() => ({ emailQueued: true as const }))
          .catch((error: unknown) => ({
            emailQueued: false as const,
            emailError:
              error instanceof Error ? error.message : 'Unknown Gmail delivery error',
          }));
        Object.assign(forms[forms.length - 1], emailResult);
      }
    }

    await this.guestRecordModel.updateMany(
      { eventId, guestId: { $in: eligibleGuests.map((guest) => guest.guestId) } },
      { status: 'Feedback Sent', updatedAt: Date.now() },
    );

    const payload = {
      eventId,
      acceptedGuestIds: eligibleGuests.map((guest) => guest.guestId),
      queued: true,
      message: `Queued ${eligibleGuests.length} anonymous feedback forms.`,
      forms,
      updatedAt: Date.now(),
    };

    this.recomputeEventMetrics(eventId).catch(() => undefined);
    this.realtimeGateway.emitFeedbackUpdated(payload);
    return payload;
  }

  // API Form khảo sát: trả mẫu câu hỏi theo token nhưng không trả guestId/guestName để giữ ẩn danh ở client.
  async getForm(token: string) {
    const request = await this.feedbackRequestModel.findOne({ token }).lean().exec();
    if (!request) {
      throw new NotFoundException('Feedback form not found.');
    }

    return {
      token: request.token,
      eventId: request.eventId,
      eventTitle: request.eventTitle,
      eventType: request.eventType,
      submitted: request.submitted,
      questions: request.questions,
    };
  }

  // API Submit khảo sát: lưu điểm 1-5 sao, đổi trạng thái khách và phát realtime metrics mới.
  async submitForm(
    token: string,
    answers: Array<{ questionId: string; score: number }>,
  ) {
    const request = await this.feedbackRequestModel.findOne({ token }).exec();
    if (!request) {
      throw new NotFoundException('Feedback form not found.');
    }

    request.answers = answers.map((answer) => ({
      questionId: answer.questionId,
      score: Math.max(1, Math.min(5, Math.round(answer.score))),
    }));
    request.submitted = true;
    request.submittedAt = Date.now();
    request.updatedAt = Date.now();
    await request.save();

    await this.guestRecordModel
      .findOneAndUpdate(
        { guestId: request.guestId, eventId: request.eventId },
        { status: 'Feedback Submitted', updatedAt: Date.now() },
        { new: true },
      )
      .exec();

    const feedbackMetrics = await this.recomputeEventMetrics(request.eventId);
    const payload = {
      eventId: request.eventId,
      guestId: request.guestId,
      submitted: true,
      feedbackMetrics,
      updatedAt: Date.now(),
    };
    this.realtimeGateway.emitFeedbackUpdated(payload);
    return payload;
  }

  // Module Báo cáo phản hồi: gom câu trả lời đã submit và tính trung bình cho từng tiêu chí.
  private async recomputeEventMetrics(eventId: string) {
    // Tính năng Báo cáo phản hồi: tính lại điểm trung bình theo từng tiêu chí sau mỗi lượt submit survey.
    const requests = await this.feedbackRequestModel
      .find({ eventId, submitted: true })
      .lean()
      .exec();

    const buckets = new Map<string, { label: string; scores: number[] }>();
    requests.forEach((request) => {
      request.questions.forEach((question) => {
        if (!buckets.has(question.id)) {
          buckets.set(question.id, { label: question.prompt, scores: [] });
        }
      });
      request.answers.forEach((answer) => {
        const bucket = buckets.get(answer.questionId);
        if (bucket) {
          bucket.scores.push(answer.score);
        }
      });
    });

    const feedbackMetrics = Array.from(buckets.entries()).map(([questionId, bucket]) => ({
      questionId,
      label: bucket.label,
      average:
        bucket.scores.length == 0
          ? 0
          : Number(
              (bucket.scores.reduce((sum, value) => sum + value, 0) / bucket.scores.length).toFixed(
                2,
              ),
            ),
    }));

    await this.eventRecordModel
      .findOneAndUpdate({ eventId }, { feedbackMetrics, updatedAt: Date.now() })
      .exec();

    return feedbackMetrics;
  }

  // Module mẫu khảo sát: chọn bộ tiêu chí theo loại sự kiện để form phù hợp wedding/conference/general.
  private resolveTemplateQuestions(eventType: string): FeedbackQuestionTemplate[] {
    const normalized = eventType.trim().toLowerCase();
    if (normalized.includes('wedding')) {
      return [
        { id: 'overall', prompt: 'Overall event' },
        { id: 'venue', prompt: 'Venue' },
        { id: 'decor', prompt: 'Decoration' },
        { id: 'food', prompt: 'Food quality' },
        { id: 'joy', prompt: 'Shared happiness' },
      ];
    }
    if (normalized.includes('conference')) {
      return [
        { id: 'overall', prompt: 'Overall event' },
        { id: 'venue', prompt: 'Venue' },
        { id: 'service', prompt: 'Service quality' },
        { id: 'audio', prompt: 'Audio & lighting' },
        { id: 'timing', prompt: 'On-time execution' },
      ];
    }
    return [
      { id: 'overall', prompt: 'Overall event' },
      { id: 'venue', prompt: 'Venue' },
      { id: 'service', prompt: 'Service quality' },
      { id: 'entertainment', prompt: 'Entertainment' },
      { id: 'satisfaction', prompt: 'Overall satisfaction' },
    ];
  }

  // API Form khảo sát: dựng URL public theo token, dùng PUBLIC_BASE_URL khi deploy thật.
  private buildSurveyUrl(token: string) {
    return `${
      this.configService.get<string>('PUBLIC_BASE_URL') ?? 'http://localhost:3000'
    }/api/feedback/forms/${token}`;
  }

  // API ngoài Gmail: tạo OAuth client để gửi email khảo sát nếu đã cấu hình credential.
  private createOAuthClient() {
    const clientId = this.configService.get<string>('GMAIL_CLIENT_ID');
    const clientSecret = this.configService.get<string>('GMAIL_CLIENT_SECRET');
    if (!clientId || !clientSecret) {
      return null;
    }

    return new google.auth.OAuth2(
      clientId,
      clientSecret,
      this.configService.get<string>('GMAIL_REDIRECT_URI') ??
        'http://localhost:3000/api/invitations/gmail/callback',
    );
  }

  // API ngoài Gmail: gửi email HTML chứa link khảo sát ẩn danh cho từng khách.
  private async sendFeedbackEmail(params: {
    oauthClient: ReturnType<FeedbackService['createOAuthClient']>;
    refreshToken: string;
    senderEmail: string;
    targetEmail: string;
    originalEmail: string;
    guestName: string;
    eventTitle: string;
    surveyUrl: string;
  }) {
    if (!params.oauthClient) {
      return;
    }

    params.oauthClient.setCredentials({ refresh_token: params.refreshToken });
    const gmail = google.gmail({ version: 'v1', auth: params.oauthClient });
    const rerouteNotice =
      params.targetEmail !== params.originalEmail
        ? `<p style="color:#8a6472">Sample mode note: demo email ${params.originalEmail} was rerouted to ${params.targetEmail}.</p>`
        : '';
    const html = `
      <div style="font-family:Arial,sans-serif;background:#fff7f8;padding:24px;color:#2a2225">
        <div style="max-width:560px;margin:0 auto;background:#ffffff;border-radius:24px;padding:28px">
          <p>Hello ${params.guestName},</p>
          <h2 style="margin:0 0 12px;color:#bf5a78">Thank you for joining ${params.eventTitle}</h2>
          <p>Please help us improve future celebrations by completing this anonymous feedback form.</p>
          <p style="margin:24px 0">
            <a href="${params.surveyUrl}" style="display:inline-block;padding:14px 22px;background:#ef7f8f;color:#ffffff;text-decoration:none;border-radius:999px;font-weight:600">Open anonymous survey</a>
          </p>
          <p style="color:#6b5a61">Your identity will not be shown in the app. Only aggregated results are kept.</p>
          ${rerouteNotice}
          <p style="color:#8a6472">Sent from ${params.senderEmail}.</p>
        </div>
      </div>
    `.trim();

    const raw = Buffer.from(
      [
        `From: ${params.senderEmail}`,
        `To: ${params.targetEmail}`,
        'Content-Type: text/html; charset=UTF-8',
        'MIME-Version: 1.0',
        `Subject: [Evento] Anonymous feedback for ${params.eventTitle}`,
        '',
        html,
      ].join('\n'),
    )
      .toString('base64')
      .replace(/\+/g, '-')
      .replace(/\//g, '_')
      .replace(/=+$/g, '');

    await gmail.users.messages.send({
      userId: 'me',
      requestBody: { raw },
    });
  }
}
