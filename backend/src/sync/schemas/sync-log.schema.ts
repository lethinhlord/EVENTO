import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { HydratedDocument } from 'mongoose';

export type SyncLogDocument = HydratedDocument<SyncLog>;

@Schema({ timestamps: false, collection: 'sync_logs' })
export class SyncLog {
  @Prop({ required: true })
  entity!: string;

  @Prop({ required: true, index: true })
  entityId!: string;

  @Prop({ required: true })
  action!: string;

  @Prop({ type: Object, required: true })
  payload!: Record<string, unknown>;

  @Prop({ required: true })
  version!: number;

  @Prop({ required: true, index: true })
  createdAt!: number;

  @Prop({ required: true })
  updatedAt!: number;
}

export const SyncLogSchema = SchemaFactory.createForClass(SyncLog);
SyncLogSchema.index({ entityId: 1, createdAt: 1 });
