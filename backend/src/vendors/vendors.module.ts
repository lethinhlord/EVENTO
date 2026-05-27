import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { RealtimeModule } from '../realtime/realtime.module';
import { VendorsController } from './vendors.controller';
import { VendorsService } from './vendors.service';
import { VendorRecord, VendorRecordSchema } from './schemas/vendor-record.schema';

@Module({
  imports: [
    RealtimeModule,
    MongooseModule.forFeature([
      { name: VendorRecord.name, schema: VendorRecordSchema },
    ]),
  ],
  controllers: [VendorsController],
  providers: [VendorsService],
  exports: [VendorsService],
})
export class VendorsModule {}
