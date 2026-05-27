import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { EventRecord, EventRecordSchema } from '../events/schemas/event-record.schema';
import { GuestRecord, GuestRecordSchema } from '../guests/schemas/guest-record.schema';
import { VendorRecord, VendorRecordSchema } from '../vendors/schemas/vendor-record.schema';
import { SampleDataService } from './sample-data.service';

@Module({
  imports: [
    MongooseModule.forFeature([
      { name: EventRecord.name, schema: EventRecordSchema },
      { name: GuestRecord.name, schema: GuestRecordSchema },
      { name: VendorRecord.name, schema: VendorRecordSchema },
    ]),
  ],
  providers: [SampleDataService],
})
export class SampleDataModule {}
