import {
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { randomUUID } from 'crypto';
import { RealtimeGateway } from '../realtime/realtime.gateway';
import { CreateVendorDto } from './dto/create-vendor.dto';
import { UpdateVendorDto } from './dto/update-vendor.dto';
import { VendorRecord, VendorRecordDocument } from './schemas/vendor-record.schema';

@Injectable()
export class VendorsService {
  constructor(
    @InjectModel(VendorRecord.name)
    private readonly vendorRecordModel: Model<VendorRecordDocument>,
    private readonly realtimeGateway: RealtimeGateway,
  ) {}

  async listVendors(category?: string) {
    const filter = category ? { category } : {};
    const vendors = await this.vendorRecordModel
      .find(filter)
      .sort({ rating: -1, updatedAt: -1 })
      .lean()
      .exec();

    return vendors.map((vendor) => this.toVendorResponse(vendor));
  }

  async getVendor(vendorId: string) {
    const vendor = await this.vendorRecordModel.findOne({ vendorId }).lean().exec();
    if (!vendor) {
      throw new NotFoundException(`Vendor ${vendorId} not found`);
    }

    return this.toVendorResponse(vendor);
  }

  async createVendor(dto: CreateVendorDto) {
    const vendorId = dto.vendorId ?? randomUUID();
    const existingVendor = await this.vendorRecordModel.findOne({ vendorId }).lean().exec();
    if (existingVendor) {
      throw new ConflictException(`Vendor ${vendorId} already exists`);
    }

    const timestamp = Date.now();
    const created = await this.vendorRecordModel.create({
      vendorId,
      name: dto.name,
      category: dto.category,
      description: dto.description,
      priceEstimate: dto.priceEstimate,
      rating: dto.rating,
      address: dto.address,
      contact: dto.contact,
      imageLabel: dto.imageLabel,
      note: dto.note ?? '',
      selected: dto.selected ?? false,
      createdAt: timestamp,
      updatedAt: timestamp,
    });

    const response = this.toVendorResponse(created.toObject());
    this.realtimeGateway.emitEntityChanged('vendor', 'created', response);
    return response;
  }

  async updateVendor(vendorId: string, dto: UpdateVendorDto) {
    const updated = await this.vendorRecordModel
      .findOneAndUpdate(
        { vendorId },
        {
          ...dto,
          updatedAt: Date.now(),
        },
        { new: true },
      )
      .lean()
      .exec();

    if (!updated) {
      throw new NotFoundException(`Vendor ${vendorId} not found`);
    }

    const response = this.toVendorResponse(updated);
    this.realtimeGateway.emitEntityChanged('vendor', 'updated', response);
    return response;
  }

  async deleteVendor(vendorId: string) {
    const deleted = await this.vendorRecordModel
      .findOneAndDelete({ vendorId })
      .lean()
      .exec();

    if (!deleted) {
      throw new NotFoundException(`Vendor ${vendorId} not found`);
    }

    const response = this.toVendorResponse(deleted);
    this.realtimeGateway.emitEntityChanged('vendor', 'deleted', response);
    return { deleted: true, vendorId };
  }

  private toVendorResponse(vendor: Partial<VendorRecord>) {
    return {
      id: vendor.vendorId,
      name: vendor.name,
      category: vendor.category,
      description: vendor.description,
      priceEstimate: vendor.priceEstimate,
      rating: vendor.rating,
      address: vendor.address,
      contact: vendor.contact,
      imageLabel: vendor.imageLabel,
      note: vendor.note ?? '',
      selected: vendor.selected ?? false,
      createdAt: vendor.createdAt,
      updatedAt: vendor.updatedAt,
    };
  }
}
