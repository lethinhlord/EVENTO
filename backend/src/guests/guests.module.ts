import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { RealtimeModule } from '../realtime/realtime.module';
import { GuestsController } from './guests.controller';
import { GuestsService } from './guests.service';
import { GuestRecord, GuestRecordSchema } from './schemas/guest-record.schema';

@Module({
  imports: [
    RealtimeModule,
    MongooseModule.forFeature([
      { name: GuestRecord.name, schema: GuestRecordSchema },
    ]),
  ],
  controllers: [GuestsController],
  providers: [GuestsService],
  exports: [GuestsService, MongooseModule],
})
export class GuestsModule {}
