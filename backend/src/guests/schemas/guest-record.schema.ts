import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { HydratedDocument } from 'mongoose';

export type GuestRecordDocument = HydratedDocument<GuestRecord>;

@Schema({ timestamps: false, collection: 'guests' })
export class GuestRecord {
  @Prop({ required: true, unique: true, index: true })
  guestId!: string;

  @Prop({ required: true, index: true })
  eventId!: string;

  @Prop({ required: true })
  name!: string;

  @Prop({ required: true })
  email!: string;

  @Prop({ required: true })
  phone!: string;

  @Prop()
  zaloId?: string;

  @Prop({ default: 'Pending' })
  status!: string;

  @Prop({ type: [String], default: [] })
  inviteChannels!: string[];

  @Prop({ required: true })
  createdAt!: number;

  @Prop({ required: true })
  updatedAt!: number;
}

export const GuestRecordSchema = SchemaFactory.createForClass(GuestRecord);
