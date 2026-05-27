import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { HydratedDocument } from 'mongoose';

export type EventRecordDocument = HydratedDocument<EventRecord>;

@Schema({ timestamps: false, collection: 'events' })
export class EventRecord {
  @Prop({ required: true, unique: true, index: true })
  eventId!: string;

  @Prop({ required: true })
  title!: string;

  @Prop({ required: true })
  type!: string;

  @Prop({ default: 'Draft' })
  status!: string;

  @Prop({ required: true })
  dateLabel!: string;

  @Prop({ required: true })
  timeLabel!: string;

  @Prop({ default: '' })
  description!: string;

  @Prop({ default: '' })
  notes!: string;

  @Prop()
  venuePlaceId?: string;

  @Prop()
  venueName?: string;

  @Prop()
  venueAddress?: string;

  @Prop()
  venueMapsUrl?: string;

  @Prop()
  venueLatitude?: number;

  @Prop()
  venueLongitude?: number;

  @Prop({ type: [String], default: [] })
  vendorIds!: string[];

  @Prop({
    type: [
      {
        id: { type: String, required: true },
        category: { type: String, required: true },
        planned: { type: Number, required: true },
        actual: { type: Number, required: true },
      },
    ],
    default: [],
  })
  budgetItems!: Array<{
    id: string;
    category: string;
    planned: number;
    actual: number;
  }>;

  @Prop({
    type: [
      {
        id: { type: String, required: true },
        time: { type: String, required: true },
        title: { type: String, required: true },
        description: { type: String, required: true },
        owner: { type: String, required: true },
        status: { type: String, required: true },
      },
    ],
    default: [],
  })
  scheduleItems!: Array<{
    id: string;
    time: string;
    title: string;
    description: string;
    owner: string;
    status: string;
  }>;

  @Prop({
    type: [
      {
        questionId: { type: String, required: true },
        label: { type: String, required: true },
        average: { type: Number, required: true },
      },
    ],
    default: [],
  })
  feedbackMetrics!: Array<{
    questionId: string;
    label: string;
    average: number;
  }>;

  @Prop()
  templateId?: string;

  @Prop({ default: 0 })
  progress!: number;

  @Prop({ required: true })
  createdAt!: number;

  @Prop({ required: true })
  updatedAt!: number;
}

export const EventRecordSchema = SchemaFactory.createForClass(EventRecord);
