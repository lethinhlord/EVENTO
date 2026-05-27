import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { ConflictResolverService } from './conflict-resolver.service';
import { SyncController } from './sync.controller';
import { SyncService } from './sync.service';
import { SyncLog, SyncLogSchema } from './schemas/sync-log.schema';
import {
  VersionTracker,
  VersionTrackerSchema,
} from './schemas/version-tracker.schema';

@Module({
  imports: [
    MongooseModule.forFeature([
      { name: SyncLog.name, schema: SyncLogSchema },
      { name: VersionTracker.name, schema: VersionTrackerSchema },
    ]),
  ],
  controllers: [SyncController],
  providers: [SyncService, ConflictResolverService],
  exports: [SyncService],
})
export class SyncModule {}
