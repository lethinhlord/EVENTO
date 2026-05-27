import { BadRequestException, Injectable, NotFoundException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { InjectModel } from '@nestjs/mongoose';
import { google } from 'googleapis';
import { Model } from 'mongoose';
import { createHmac } from 'crypto';
import { EventRecord, EventRecordDocument } from '../events/schemas/event-record.schema';
import { GuestRecord, GuestRecordDocument } from '../guests/schemas/guest-record.schema';
import { RealtimeGateway } from '../realtime/realtime.gateway';

@Injectable()
export class InvitationsService {
  constructor(
    @InjectModel(EventRecord.name)
    private readonly eventRecordModel: Model<EventRecordDocument>,
    @InjectModel(GuestRecord.name)
    private readonly guestRecordModel: Model<GuestRecordDocument>,
    private readonly configService: ConfigService,
    private readonly realtimeGateway: RealtimeGateway,
  ) {}

  // Module Lời mời/RSVP: chuẩn hóa danh sách kênh và điều phối sang Gmail/Zalo từ một API duy nhất.
  async send(eventId: string, guestIds: string[], channels: string[], senderEmail?: string) {
    // Module Lời mời/RSVP: gom kênh gửi để backend dispatch Gmail, Zalo hoặc reminder từ cùng một API.
    const normalizedChannels = channels.map((channel) => channel.trim().toLowerCase());
    const dispatches = [];

    if (normalizedChannels.some((channel) => channel === 'email' || channel === 'gmail')) {
      dispatches.push(await this.sendEmail(eventId, guestIds, senderEmail));
    }
    if (normalizedChannels.some((channel) => channel === 'zalo')) {
      dispatches.push(await this.sendZalo(eventId, guestIds));
    }

    return {
      queued: dispatches.length > 0,
      message:
        dispatches.length > 0
          ? `Queued invitation dispatch for ${guestIds.length} guests across ${dispatches.length} channel(s).`
          : 'No supported invitation channels were requested.',
      dispatches,
    };
  }

  // API ngoài Gmail: gửi email HTML kèm link RSVP và Google Maps URL cho từng khách được chọn.
  async sendEmail(eventId: string, guestIds: string[], senderEmail?: string) {
    const event = await this.eventRecordModel.findOne({ eventId }).lean().exec();
    const guests = await this.guestRecordModel
      .find({ eventId, guestId: { $in: guestIds } })
      .lean()
      .exec();

    const oauthClient = this.createOAuthClient();
    const refreshToken = this.configService.get<string>('GMAIL_REFRESH_TOKEN');
    const defaultSenderEmail = this.configService.get<string>('GMAIL_SENDER_EMAIL');
    const finalSenderEmail = senderEmail || defaultSenderEmail;
    const testUsers = this.configService
      .get<string>('GMAIL_TEST_USERS', '')
      .split(',')
      .map((user) => user.trim())
      .filter(Boolean);

    if (!oauthClient || !refreshToken || !senderEmail) {
      return {
        queued: true,
        channel: 'gmail',
        mode: 'sample',
        eventId,
        guestIds,
        message:
          'Gmail credentials are partially configured. Sample dispatch recorded, but real email sending is waiting for GMAIL_REFRESH_TOKEN and sender setup.',
        auth: this.getGmailAuthUrl(),
      };
    }

    oauthClient.setCredentials({ refresh_token: refreshToken });
    const gmail = google.gmail({ version: 'v1', auth: oauthClient });
    const deliveries = [];

    for (const guest of guests) {
      const targetEmail =
        guest.email.endsWith('@example.com') && testUsers.length > 0
          ? testUsers[0]
          : guest.email;
      const subject = `[Evento] Invitation for ${event?.title ?? 'your event'}`;
      const body = this.buildInvitationBody({
        invitationId: `invite-${eventId}-${guest.guestId}`,
        guestId: guest.guestId,
        eventId,
        eventTitle: event?.title ?? 'Evento sample event',
        guestName: guest.name,
        dateLabel: event?.dateLabel ?? 'TBD',
        timeLabel: event?.timeLabel ?? 'TBD',
        venueName: event?.venueName,
        venueAddress: event?.venueAddress,
        mapsUrl: event?.venueMapsUrl,
        targetEmail,
        originalEmail: guest.email,
        senderEmail,
      });

      const raw = this.toBase64UrlEncodedMessage({
        from: finalSenderEmail || 'Evento Team <noreply@evento.app>',
        to: targetEmail,
        subject,
        body,
      });

      const deliveryResult = await gmail.users.messages
        .send({
          userId: 'me',
          requestBody: { raw },
        })
        .then(() => ({
          delivered: true as const,
        }))
        .catch((error: unknown) => ({
          delivered: false as const,
          error: error instanceof Error ? error.message : 'Unknown Gmail delivery error',
        }));

      deliveries.push({
        guestId: guest.guestId,
        guestName: guest.name,
        requestedEmail: guest.email,
        deliveredTo: targetEmail,
        ...deliveryResult,
      });
    }

    return {
      queued: true,
      channel: 'gmail',
      eventId,
      guestIds,
      message: `Queued ${deliveries.length} Gmail invitations.`,
      deliveries,
    };
  }

  // API ngoài Zalo: ghi nhận dispatch Zalo; real delivery chờ cấu hình OA/access token ở môi trường thật.
  async sendZalo(eventId: string, guestIds: string[]) {
    return {
      queued: true,
      channel: 'zalo',
      mode: 'pending_oa_approval',
      eventId,
      guestIds,
      message:
        'Zalo invitation UI flow is ready, but real delivery is still waiting for OA approval and access tokens.',
    };
  }

  // Module RSVP: xác nhận callback accept/deny, cập nhật GuestRecord và phát realtime về mobile app.
  async updateRsvp(
    invitationId: string,
    guestId: string,
    eventId: string,
    status: 'Accepted' | 'Denied',
  ) {
    // Tính năng RSVP: callback từ link mời cập nhật trạng thái khách và phát realtime event cho mobile app.
    const guest = await this.guestRecordModel
      .findOneAndUpdate(
        { guestId, eventId },
        { status, updatedAt: Date.now() },
        { new: true },
      )
      .lean()
      .exec();
    if (!guest) {
      throw new NotFoundException(`Guest ${guestId} not found for event ${eventId}.`);
    }
    const payload = {
      invitationId,
      guestId,
      eventId,
      status,
      updatedAt: Date.now(),
    };
    this.realtimeGateway.emitInvitationUpdated(payload);
    this.realtimeGateway.emitEntityChanged('guest', 'updated', {
      id: guest.guestId,
      eventId: guest.eventId,
      name: guest.name,
      email: guest.email,
      phone: guest.phone,
      zaloId: guest.zaloId ?? null,
      status: guest.status,
      inviteChannels: guest.inviteChannels ?? [],
      createdAt: guest.createdAt,
      updatedAt: guest.updatedAt,
    });
    return payload;
  }

  // Module bảo mật RSVP: kiểm tra token HMAC để tránh người ngoài tự sửa guestId/eventId trên URL.
  verifyRsvpToken(token: string) {
    const [encodedPayload, signature] = token.split('.');
    if (!encodedPayload || !signature) {
      throw new BadRequestException('Invalid RSVP token.');
    }
    const secret = this.configService.get<string>('JWT_SECRET') ?? 'evento-dev-secret';
    const expectedSignature = createHmac('sha256', secret)
      .update(encodedPayload)
      .digest('base64url');
    if (signature !== expectedSignature) {
      throw new BadRequestException('Invalid RSVP signature.');
    }

    const payload = JSON.parse(Buffer.from(encodedPayload, 'base64url').toString('utf-8')) as {
      invitationId: string;
      guestId: string;
      eventId: string;
    };
    return payload;
  }

  // API ngoài Gmail OAuth: tạo URL xin quyền gmail.send cho tài khoản gửi lời mời.
  getGmailAuthUrl() {
    const oauthClient = this.createOAuthClient();
    if (!oauthClient) {
      return {
        enabled: false,
        message:
          'Missing GMAIL_CLIENT_ID or GMAIL_CLIENT_SECRET. Add them to backend/.env to generate a Gmail auth URL.',
      };
    }

    return {
      enabled: true,
      authUrl: oauthClient.generateAuthUrl({
        access_type: 'offline',
        prompt: 'consent',
        scope: ['https://www.googleapis.com/auth/gmail.send'],
      }),
      redirectUri: this.getRedirectUri(),
    };
  }

  // API ngoài Gmail OAuth: đổi authorization code lấy access/refresh token cho backend.
  async exchangeGmailCode(code?: string) {
    if (!code) {
      throw new BadRequestException('Missing Google OAuth code.');
    }

    const oauthClient = this.createOAuthClient();
    if (!oauthClient) {
      throw new BadRequestException(
        'Missing GMAIL_CLIENT_ID or GMAIL_CLIENT_SECRET.',
      );
    }

    const { tokens } = await oauthClient.getToken(code);

    return {
      message:
        'Store these values in backend/.env, especially GMAIL_REFRESH_TOKEN.',
      redirectUri: this.getRedirectUri(),
      accessToken: tokens.access_token ?? '',
      refreshToken: tokens.refresh_token ?? '',
      expiryDate: tokens.expiry_date ?? null,
      scope: tokens.scope ?? '',
      tokenType: tokens.token_type ?? '',
    };
  }

  // API ngoài Google People: import danh bạ Gmail sau khi Android cấp serverAuthCode.
  async importGoogleContacts(serverAuthCode: string) {
    const oauthClient = this.createServerAuthCodeClient();
    if (!oauthClient) {
      throw new BadRequestException(
        'Missing GMAIL_CLIENT_ID or GMAIL_CLIENT_SECRET.',
      );
    }

    try {
      const { tokens } = await oauthClient.getToken(serverAuthCode);
      oauthClient.setCredentials(tokens);
      const people = google.people({ version: 'v1', auth: oauthClient });
      const response = await people.people.connections.list({
        resourceName: 'people/me',
        pageSize: 200,
        personFields: 'names,emailAddresses,phoneNumbers',
        sortOrder: 'FIRST_NAME_ASCENDING',
      });

      const contacts = (response.data.connections ?? [])
        .map((person) => {
          const name = person.names?.[0]?.displayName?.trim() ?? '';
          const email = person.emailAddresses?.[0]?.value?.trim() ?? '';
          const phone = person.phoneNumbers?.[0]?.value?.trim() ?? '';
          return {
            name: name || email || phone || 'Unnamed contact',
            email,
            phone,
          };
        })
        .filter(
          (contact, index, all) =>
            (contact.email || contact.phone) &&
            index ===
              all.findIndex(
                (candidate) =>
                  candidate.email.toLowerCase() === contact.email.toLowerCase() &&
                  candidate.phone === contact.phone,
              ),
        );

      return {
        imported: contacts.length > 0,
        source: 'google-people-api',
        contactCount: contacts.length,
        contacts,
      };
    } catch (error) {
      const message =
        error instanceof Error
          ? error.message
          : 'Unknown Google contacts import error';
      throw new BadRequestException(
        `Unable to load Google contacts. Check that Google People API is enabled and the account granted contacts.readonly. Details: ${message}`,
      );
    }
  }

  // API ngoài Gmail: tạo OAuth client dạng web callback cho luồng gửi email và auth-url.
  private createOAuthClient() {
    const clientId = this.configService.get<string>('GMAIL_CLIENT_ID');
    const clientSecret =
      this.configService.get<string>('GMAIL_CLIENT_SECRET');

    if (!clientId || !clientSecret) {
      return null;
    }

    return new google.auth.OAuth2(
      clientId,
      clientSecret,
      this.getRedirectUri(),
    );
  }

  // API ngoài Google Sign-In Android: đổi server auth code bằng redirect URI "postmessage".
  private createServerAuthCodeClient() {
    const clientId = this.configService.get<string>('GMAIL_CLIENT_ID');
    const clientSecret =
      this.configService.get<string>('GMAIL_CLIENT_SECRET');

    if (!clientId || !clientSecret) {
      return null;
    }

    // Android Google Sign-In server auth codes are exchanged with the
    // special "postmessage" redirect URI instead of the web callback URI.
    return new google.auth.OAuth2(clientId, clientSecret, 'postmessage');
  }

  private getRedirectUri(): string {
    return (
      this.configService.get<string>('GMAIL_REDIRECT_URI') ??
      'http://localhost:3000/api/invitations/gmail/callback'
    );
  }

  // Module Lời mời: dựng nội dung email có RSVP accept/deny và Google Maps link cho khách mời.
  private buildInvitationBody(params: {
    invitationId: string;
    guestId: string;
    eventId: string;
    eventTitle: string;
    guestName: string;
    dateLabel: string;
    timeLabel: string;
    venueName?: string;
    venueAddress?: string;
    mapsUrl?: string;
    targetEmail: string;
    originalEmail: string;
    senderEmail: string;
  }): string {
    const rsvpToken = this.createRsvpToken({
      invitationId: params.invitationId,
      guestId: params.guestId,
      eventId: params.eventId,
    });
    const acceptUrl = this.buildRsvpUrl(rsvpToken, 'accept');
    const denyUrl = this.buildRsvpUrl(rsvpToken, 'deny');
    const rerouteNotice =
      params.targetEmail != params.originalEmail
        ? `<p style="color:#8a6472">Sample mode note: demo email ${params.originalEmail} was rerouted to ${params.targetEmail}.</p>`
        : '';

    return `
      <div style="font-family:'Segoe UI',Roboto,Helvetica,Arial,sans-serif;background-color:#fdf2f4;padding:40px 20px;color:#2a2225">
        <div style="max-width:600px;margin:0 auto;background-color:#ffffff;border-radius:32px;overflow:hidden;box-shadow:0 10px 30px rgba(191,90,120,0.08)">
          <!-- Hero Header -->
          <div style="background:linear-gradient(135deg,#f38fa0 0%,#bf5a78 100%);padding:40px;color:#ffffff;text-align:center">
            <p style="margin:0 0 12px;font-size:14px;letter-spacing:2px;font-weight:bold;text-transform:uppercase;opacity:0.9">THƯ MỜI SỰ KIỆN</p>
            <h1 style="margin:0 0 12px;font-size:28px;line-height:1.2">${params.eventTitle}</h1>
            <p style="margin:0;font-size:16px;opacity:0.95;font-weight:500">${params.dateLabel}  •  ${params.timeLabel}</p>
          </div>
          
          <!-- Body Content -->
          <div style="padding:40px;line-height:1.6">
            <h2 style="margin:0 0 16px;font-size:20px;color:#bf5a78">Chào ${params.guestName},</h2>
            <p style="margin:0 0 24px;font-size:16px;color:#4a3f44">Chúng tôi trân trọng kính mời bạn đến tham dự sự kiện đặc biệt của chúng tôi. Sự hiện diện của bạn sẽ là niềm vinh hạnh lớn đối với chúng tôi.</p>
            
            <!-- Details Box -->
            <div style="background-color:#f9f5f6;border-radius:20px;padding:24px;margin-bottom:32px">
              <div style="margin-bottom:16px">
                <p style="margin:0;font-size:12px;color:#bf5a78;font-weight:bold;text-transform:uppercase">Địa điểm</p>
                <p style="margin:4px 0 0;font-size:16px;font-weight:600">${params.venueName ?? 'Sẽ cập nhật sau'}</p>
              </div>
              <div style="margin-bottom:16px">
                <p style="margin:0;font-size:12px;color:#bf5a78;font-weight:bold;text-transform:uppercase">Địa chỉ</p>
                <p style="margin:4px 0 0;font-size:15px;color:#6b5a61">${params.venueAddress ?? 'Sẽ cập nhật sau'}</p>
              </div>
              <a href="${params.mapsUrl ?? '#'}" style="display:inline-block;color:#bf5a78;text-decoration:none;font-weight:bold;font-size:14px">📍 Xem trên Google Maps</a>
            </div>
            
            <!-- RSVP Actions -->
            <div style="text-align:center">
              <p style="margin:0 0 20px;font-weight:bold;color:#2a2225">Bạn sẽ tham dự chứ?</p>
              <div style="display:inline-block">
                <a href="${acceptUrl}" style="display:inline-block;padding:16px 32px;background-color:#ef7f8f;color:#ffffff;text-decoration:none;border-radius:100px;font-weight:bold;font-size:16px;margin:8px;box-shadow:0 4px 14px rgba(239,127,143,0.3)">Đồng ý Tham dự</a>
                <a href="${denyUrl}" style="display:inline-block;padding:16px 32px;background-color:#f4e6ea;color:#7f4d60;text-decoration:none;border-radius:100px;font-weight:bold;font-size:16px;margin:8px">Từ chối</a>
              </div>
            </div>
          </div>
          
          <!-- Footer -->
          <div style="background-color:#fafafa;padding:24px 40px;border-top:1px solid #f0f0f0;text-align:center">
            <p style="margin:0;font-size:12px;color:#9b8a91">Thư được gửi tự động từ hệ thống quản lý sự kiện <strong>EVENTO</strong>.</p>
            <p style="margin:8px 0 0;font-size:12px;color:#9b8a91">Người gửi: ${params.senderEmail}</p>
            ${rerouteNotice}
          </div>
        </div>
      </div>
    `.trim();
  }

  // API ngoài Gmail: encode email HTML sang base64url theo yêu cầu Gmail users.messages.send.
  private toBase64UrlEncodedMessage(message: {
    from: string;
    to: string;
    subject: string;
    body: string;
  }): string {
    const mime = [
      `From: ${message.from}`,
      `To: ${message.to}`,
      'Content-Type: text/html; charset=UTF-8',
      'MIME-Version: 1.0',
      `Subject: ${message.subject}`,
      '',
      message.body,
    ].join('\n');

    return Buffer.from(mime)
      .toString('base64')
      .replace(/\+/g, '-')
      .replace(/\//g, '_')
      .replace(/=+$/g, '');
  }

  // Module bảo mật RSVP: ký payload invitationId/guestId/eventId bằng JWT_SECRET.
  private createRsvpToken(payload: {
    invitationId: string;
    guestId: string;
    eventId: string;
  }): string {
    const encodedPayload = Buffer.from(JSON.stringify(payload)).toString('base64url');
    const secret = this.configService.get<string>('JWT_SECRET') ?? 'evento-dev-secret';
    const signature = createHmac('sha256', secret)
      .update(encodedPayload)
      .digest('base64url');
    return `${encodedPayload}.${signature}`;
  }

  // Module RSVP: dựng URL callback public để khách bấm Accepted/Denied từ email.
  private buildRsvpUrl(token: string, decision: 'accept' | 'deny') {
    const baseUrl = this.configService.get<string>('PUBLIC_BASE_URL') ?? 'http://localhost:3000';
    return `${baseUrl}/api/webhooks/rsvp/${token}/${decision}`;
  }
}
