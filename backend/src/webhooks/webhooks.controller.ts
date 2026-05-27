import { Body, Controller, Get, Param, Post } from '@nestjs/common';
import { IsNotEmpty, IsString } from 'class-validator';
import { InvitationsService } from '../invitations/invitations.service';

class ZaloRsvpWebhookDto {
  @IsString()
  @IsNotEmpty()
  invitationId!: string;

  @IsString()
  @IsNotEmpty()
  guestId!: string;

  @IsString()
  @IsNotEmpty()
  eventId!: string;

  @IsString()
  @IsNotEmpty()
  status!: 'Accepted' | 'Denied';
}

@Controller('webhooks')
export class WebhooksController {
  constructor(private readonly invitationsService: InvitationsService) {}

  @Post('zalo/rsvp')
  async zaloRsvp(@Body() body: ZaloRsvpWebhookDto) {
    return this.invitationsService.updateRsvp(
      body.invitationId,
      body.guestId,
      body.eventId,
      body.status,
    );
  }

  @Get('rsvp/:token/:decision')
  async emailRsvp(
    @Param('token') token: string,
    @Param('decision') decision: 'accept' | 'deny',
  ) {
    const payload = this.invitationsService.verifyRsvpToken(token);
    return this.invitationsService.updateRsvp(
      payload.invitationId,
      payload.guestId,
      payload.eventId,
      decision === 'accept' ? 'Accepted' : 'Denied',
    );
  }
}
