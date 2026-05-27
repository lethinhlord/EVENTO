import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { HydratedDocument } from 'mongoose';

export type FeedbackRequestDocument = HydratedDocument<FeedbackRequest>;

@Schema({ timestamps: false, collection: 'feedback_requests' })
export class FeedbackRequest {
  @Prop({ required: true, unique: true, index: true })
  token!: string;

  @Prop({ required: true, index: true })
  eventId!: string;

  @Prop({ required: true, index: true })
  guestId!: string;

  @Prop({ required: true })
  eventTitle!: string;

  @Prop({ required: true })
  eventType!: string;

  @Prop({ required: true })
  guestName!: string;

  @Prop({ type: [{ id: String, prompt: String }], default: [] })
  questions!: Array<{
    id: string;
    prompt: string;
  }>;

  @Prop({ type: [{ questionId: String, score: Number }], default: [] })
  answers!: Array<{
    questionId: string;
    score: number;
  }>;

  @Prop({ default: false })
  submitted!: boolean;

  @Prop()
  submittedAt?: number;

  @Prop({ required: true })
  createdAt!: number;

  @Prop({ required: true })
  updatedAt!: number;
}

export const FeedbackRequestSchema =
  SchemaFactory.createForClass(FeedbackRequest);
