import {
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { randomUUID } from 'crypto';
import { RealtimeGateway } from '../realtime/realtime.gateway';
import { CreateGuestDto } from './dto/create-guest.dto';
import { UpdateGuestDto } from './dto/update-guest.dto';
import { GuestRecord, GuestRecordDocument } from './schemas/guest-record.schema';

@Injectable()
export class GuestsService {
  constructor(
    @InjectModel(GuestRecord.name)
    private readonly guestRecordModel: Model<GuestRecordDocument>,
    private readonly realtimeGateway: RealtimeGateway,
  ) {}

  async listGuests(eventId?: string) {
    const filter = eventId ? { eventId } : {};
    const guests = await this.guestRecordModel
      .find(filter)
      .sort({ updatedAt: -1 })
      .lean()
      .exec();

    return guests.map((guest) => this.toGuestResponse(guest));
  }

  async getGuest(guestId: string) {
    const guest = await this.guestRecordModel.findOne({ guestId }).lean().exec();
    if (!guest) {
      throw new NotFoundException(`Guest ${guestId} not found`);
    }

    return this.toGuestResponse(guest);
  }

  async createGuest(dto: CreateGuestDto) {
    const guestId = dto.guestId ?? randomUUID();
    const existingGuest = await this.guestRecordModel.findOne({ guestId }).lean().exec();
    if (existingGuest) {
      throw new ConflictException(`Guest ${guestId} already exists`);
    }

    const timestamp = Date.now();
    const created = await this.guestRecordModel.create({
      guestId,
      eventId: dto.eventId,
      name: dto.name,
      email: dto.email,
      phone: dto.phone,
      zaloId: dto.zaloId,
      status: dto.status ?? 'Pending',
      inviteChannels: dto.inviteChannels ?? [],
      createdAt: timestamp,
      updatedAt: timestamp,
    });

    const response = this.toGuestResponse(created.toObject());
    this.realtimeGateway.emitEntityChanged('guest', 'created', response);
    return response;
  }

  async updateGuest(guestId: string, dto: UpdateGuestDto) {
    const updated = await this.guestRecordModel
      .findOneAndUpdate(
        { guestId },
        {
          ...dto,
          updatedAt: Date.now(),
        },
        { new: true },
      )
      .lean()
      .exec();

    if (!updated) {
      throw new NotFoundException(`Guest ${guestId} not found`);
    }

    const response = this.toGuestResponse(updated);
    this.realtimeGateway.emitEntityChanged('guest', 'updated', response);
    return response;
  }

  async deleteGuest(guestId: string) {
    const deleted = await this.guestRecordModel.findOneAndDelete({ guestId }).lean().exec();
    if (!deleted) {
      throw new NotFoundException(`Guest ${guestId} not found`);
    }

    const response = this.toGuestResponse(deleted);
    this.realtimeGateway.emitEntityChanged('guest', 'deleted', response);
    return { deleted: true, guestId };
  }

  private toGuestResponse(guest: Partial<GuestRecord>) {
    return {
      id: guest.guestId,
      eventId: guest.eventId,
      name: guest.name,
      email: guest.email,
      phone: guest.phone,
      zaloId: guest.zaloId ?? null,
      status: guest.status,
      inviteChannels: guest.inviteChannels ?? [],
      createdAt: guest.createdAt,
      updatedAt: guest.updatedAt,
    };
  }
}
