import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { GuestRecord, GuestRecordSchema } from '../guests/schemas/guest-record.schema';
import { RealtimeModule } from '../realtime/realtime.module';
import { EventsController } from './events.controller';
import { EventsService } from './events.service';
import { EventRecord, EventRecordSchema } from './schemas/event-record.schema';

@Module({
  imports: [
    RealtimeModule,
    MongooseModule.forFeature([
      { name: EventRecord.name, schema: EventRecordSchema },
      { name: GuestRecord.name, schema: GuestRecordSchema },
    ]),
  ],
  controllers: [EventsController],
  providers: [EventsService],
  exports: [EventsService],
})
export class EventsModule {}
