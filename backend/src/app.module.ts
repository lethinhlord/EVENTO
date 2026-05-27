import { Module } from '@nestjs/common';
import { ConfigModule, ConfigService } from '@nestjs/config';
import { MongooseModule } from '@nestjs/mongoose';
import { SyncModule } from './sync/sync.module';
import { InvitationsModule } from './invitations/invitations.module';
import { WebhooksModule } from './webhooks/webhooks.module';
import { RealtimeModule } from './realtime/realtime.module';
import { VenuesModule } from './venues/venues.module';
import { EventsModule } from './events/events.module';
import { GuestsModule } from './guests/guests.module';
import { VendorsModule } from './vendors/vendors.module';
import { FeedbackModule } from './feedback/feedback.module';

@Module({
  imports: [
    ConfigModule.forRoot({ isGlobal: true }),
    MongooseModule.forRootAsync({
      inject: [ConfigService],
      useFactory: (configService: ConfigService) => ({
        uri:
          configService.get<string>('MONGODB_URI') ??
          'mongodb://127.0.0.1:27017/event-concierge',
      }),
    }),
    RealtimeModule,
    SyncModule,
    EventsModule,
    GuestsModule,
    VendorsModule,
    VenuesModule,
    InvitationsModule,
    FeedbackModule,
    WebhooksModule,
  ],
})
export class AppModule {}
