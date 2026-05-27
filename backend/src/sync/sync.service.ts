import { Injectable } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { SyncActionDto } from '../common/dto/sync-action.dto';
import { PushSyncDto } from './dto/push-sync.dto';
import { PullSyncQueryDto } from './dto/pull-sync-query.dto';
import { ConflictResolverService } from './conflict-resolver.service';
import { SyncLog, SyncLogDocument } from './schemas/sync-log.schema';
import {
  VersionTracker,
  VersionTrackerDocument,
} from './schemas/version-tracker.schema';

@Injectable()
export class SyncService {
  constructor(
    @InjectModel(SyncLog.name)
    private readonly syncLogModel: Model<SyncLogDocument>,
    @InjectModel(VersionTracker.name)
    private readonly versionTrackerModel: Model<VersionTrackerDocument>,
    private readonly conflictResolver: ConflictResolverService,
  ) {}

  async push(payload: PushSyncDto): Promise<{
    success: string[];
    conflicts: Array<{
      entity: string;
      entityId: string;
      localVersion: number;
      serverVersion: number;
      resolvedPayload: Record<string, unknown>;
    }>;
  }> {
    const success: string[] = [];
    const conflicts: Array<{
      entity: string;
      entityId: string;
      localVersion: number;
      serverVersion: number;
      resolvedPayload: Record<string, unknown>;
    }> = [];

    for (const action of payload.actions.slice(0, 50)) {
      const tracker = await this.versionTrackerModel.findOne({
        entityId: action.entityId,
      });
      const serverVersion = tracker?.latestVersion ?? 0;

      if (action.version < serverVersion) {
        const latestLog = await this.syncLogModel
          .findOne({ entityId: action.entityId })
          .sort({ createdAt: -1 })
          .lean();

        conflicts.push({
          entity: action.entity,
          entityId: action.entityId,
          localVersion: action.version,
          serverVersion,
          resolvedPayload: this.conflictResolver.resolve(
            action.entity,
            action.payload,
            latestLog?.payload ?? {},
          ),
        });
        continue;
      }

      await this.applyAction(action);
      success.push(action.entityId);
    }

    return { success, conflicts };
  }

  async pull(query: PullSyncQueryDto): Promise<{ changes: SyncLog[] }> {
    const changes = await this.syncLogModel
      .find({ createdAt: { $gt: query.since } })
      .sort({ createdAt: 1 })
      .lean();

    return { changes };
  }

  private async applyAction(action: SyncActionDto): Promise<void> {
    const nextVersion = action.version + 1;
    await this.versionTrackerModel.findOneAndUpdate(
      { entityId: action.entityId },
      { entityId: action.entityId, latestVersion: nextVersion },
      { upsert: true, new: true },
    );

    await this.syncLogModel.create({
      entity: action.entity,
      entityId: action.entityId,
      action: action.action,
      payload: action.payload,
      version: nextVersion,
      createdAt: Date.now(),
      updatedAt: action.updatedAt,
    });
  }
}
