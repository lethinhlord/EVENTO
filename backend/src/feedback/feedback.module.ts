import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { EventRecord, EventRecordSchema } from '../events/schemas/event-record.schema';
import { GuestRecord, GuestRecordSchema } from '../guests/schemas/guest-record.schema';
import { RealtimeModule } from '../realtime/realtime.module';
import { FeedbackController } from './feedback.controller';
import { FeedbackService } from './feedback.service';
import {
  FeedbackRequest,
  FeedbackRequestSchema,
} from './schemas/feedback-request.schema';

@Module({
  imports: [
    RealtimeModule,
    MongooseModule.forFeature([
      { name: FeedbackRequest.name, schema: FeedbackRequestSchema },
      { name: EventRecord.name, schema: EventRecordSchema },
      { name: GuestRecord.name, schema: GuestRecordSchema },
    ]),
  ],
  controllers: [FeedbackController],
  providers: [FeedbackService],
  exports: [FeedbackService],
})
export class FeedbackModule {}
