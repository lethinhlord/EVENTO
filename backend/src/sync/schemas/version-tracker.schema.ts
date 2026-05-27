import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { HydratedDocument } from 'mongoose';

export type VersionTrackerDocument = HydratedDocument<VersionTracker>;

@Schema({ timestamps: false, collection: 'version_tracker' })
export class VersionTracker {
  @Prop({ required: true, unique: true, index: true })
  entityId!: string;

  @Prop({ required: true })
  latestVersion!: number;
}

export const VersionTrackerSchema = SchemaFactory.createForClass(VersionTracker);
