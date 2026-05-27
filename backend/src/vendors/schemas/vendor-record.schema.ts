import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { HydratedDocument } from 'mongoose';

export type VendorRecordDocument = HydratedDocument<VendorRecord>;

@Schema({ timestamps: false, collection: 'vendors' })
export class VendorRecord {
  @Prop({ required: true, unique: true, index: true })
  vendorId!: string;

  @Prop({ required: true })
  name!: string;

  @Prop({ required: true })
  category!: string;

  @Prop({ required: true })
  description!: string;

  @Prop({ required: true })
  priceEstimate!: string;

  @Prop({ required: true })
  rating!: number;

  @Prop({ required: true })
  address!: string;

  @Prop({ required: true })
  contact!: string;

  @Prop({ required: true })
  imageLabel!: string;

  @Prop({ default: '' })
  note!: string;

  @Prop({ default: false })
  selected!: boolean;

  @Prop({ required: true })
  createdAt!: number;

  @Prop({ required: true })
  updatedAt!: number;
}

export const VendorRecordSchema = SchemaFactory.createForClass(VendorRecord);
