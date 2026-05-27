import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { RealtimeModule } from '../realtime/realtime.module';
import { EventRecord, EventRecordSchema } from '../events/schemas/event-record.schema';
import { GuestRecord, GuestRecordSchema } from '../guests/schemas/guest-record.schema';
import { InvitationsController } from './invitations.controller';
import { InvitationsService } from './invitations.service';

@Module({
  imports: [
    RealtimeModule,
    MongooseModule.forFeature([
      { name: EventRecord.name, schema: EventRecordSchema },
      { name: GuestRecord.name, schema: GuestRecordSchema },
    ]),
  ],
  controllers: [InvitationsController],
  providers: [InvitationsService],
  exports: [InvitationsService],
})
export class InvitationsModule {}
