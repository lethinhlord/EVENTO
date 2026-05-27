import { Body, Controller, Get, Post, Query } from '@nestjs/common';
import { IsArray, IsNotEmpty, IsString } from 'class-validator';
import { InvitationsService } from './invitations.service';

class DispatchInvitationDto {
  @IsString()
  @IsNotEmpty()
  eventId!: string;

  @IsArray()
  guestIds!: string[];

  @IsArray()
  channels!: string[];

  @IsString()
  senderEmail?: string;
}

class GoogleContactsImportDto {
  @IsString()
  @IsNotEmpty()
  serverAuthCode!: string;
}

@Controller('invitations')
export class InvitationsController {
  constructor(private readonly invitationsService: InvitationsService) {}

  // API Gmail OAuth: trả URL để quản trị viên lấy quyền gửi email qua Gmail.
  @Get('gmail/auth-url')
  getGmailAuthUrl() {
    return this.invitationsService.getGmailAuthUrl();
  }

  // API Gmail OAuth: callback đổi authorization code thành token cấu hình backend.
  @Get('gmail/callback')
  exchangeGmailCode(@Query('code') code?: string) {
    return this.invitationsService.exchangeGmailCode(code);
  }

  // API Google Contacts: Android gửi serverAuthCode để backend đọc danh bạ qua Google People API.
  @Post('google-contacts/import')
  importGoogleContacts(@Body() body: GoogleContactsImportDto) {
    return this.invitationsService.importGoogleContacts(body.serverAuthCode);
  }

  // API Lời mời: gom các kênh email/Zalo để dispatch lời mời cho danh sách khách.
  @Post('send')
  async send(@Body() body: DispatchInvitationDto) {
    return this.invitationsService.send(
      body.eventId,
      body.guestIds,
      body.channels,
      body.senderEmail,
    );
  }

  // API Lời mời email: gửi riêng qua Gmail khi UI chọn kênh email.
  @Post('send-email')
  sendEmail(@Body() body: DispatchInvitationDto) {
    return this.invitationsService.sendEmail(body.eventId, body.guestIds);
  }

  // API Lời mời Zalo: tạo dispatch Zalo OA/webhook cho danh sách khách.
  @Post('send-zalo')
  sendZalo(@Body() body: DispatchInvitationDto) {
    return this.invitationsService.sendZalo(body.eventId, body.guestIds);
  }
}
