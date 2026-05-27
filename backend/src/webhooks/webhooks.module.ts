import { Module } from '@nestjs/common';
import { InvitationsModule } from '../invitations/invitations.module';
import { WebhooksController } from './webhooks.controller';

@Module({
  imports: [InvitationsModule],
  controllers: [WebhooksController],
})
export class WebhooksModule {}
