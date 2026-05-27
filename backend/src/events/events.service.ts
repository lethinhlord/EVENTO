import {
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { randomUUID } from 'crypto';
import { GuestRecord, GuestRecordDocument } from '../guests/schemas/guest-record.schema';
import { RealtimeGateway } from '../realtime/realtime.gateway';
import { CreateEventDto } from './dto/create-event.dto';
import { SaveVenueDto } from './dto/save-venue.dto';
import { UpdateEventDto } from './dto/update-event.dto';
import { EventRecord, EventRecordDocument } from './schemas/event-record.schema';

@Injectable()
export class EventsService {
  constructor(
    @InjectModel(EventRecord.name)
    private readonly eventRecordModel: Model<EventRecordDocument>,
    @InjectModel(GuestRecord.name)
    private readonly guestRecordModel: Model<GuestRecordDocument>,
    private readonly realtimeGateway: RealtimeGateway,
  ) {}

  async listEvents(status?: string, type?: string) {
    const filter: Record<string, string> = {};
    if (status) filter.status = status;
    if (type) filter.type = type;

    const events = await this.eventRecordModel
      .find(filter)
      .sort({ updatedAt: -1 })
      .lean()
      .exec();

    return events.map((event) => this.toEventResponse(event));
  }

  async getEvent(eventId: string) {
    const event = await this.eventRecordModel.findOne({ eventId }).lean().exec();
    if (!event) {
      throw new NotFoundException(`Event ${eventId} not found`);
    }

    return this.toEventResponse(event);
  }

  async createEvent(dto: CreateEventDto) {
    const eventId = dto.eventId ?? randomUUID();
    const existingEvent = await this.eventRecordModel.findOne({ eventId }).lean().exec();
    if (existingEvent) {
      throw new ConflictException(`Event ${eventId} already exists`);
    }

    const timestamp = Date.now();
    const created = await this.eventRecordModel.create({
      eventId,
      title: dto.title,
      type: dto.type,
      status: dto.status ?? 'Draft',
      dateLabel: dto.dateLabel,
      timeLabel: dto.timeLabel,
      description: dto.description ?? '',
      notes: dto.notes ?? '',
      vendorIds: dto.vendorIds ?? [],
      budgetItems: dto.budgetItems ?? [],
      scheduleItems: dto.scheduleItems ?? [],
      feedbackMetrics: dto.feedbackMetrics ?? [],
      templateId: dto.templateId,
      progress: dto.progress ?? 0,
      ...this.mapVenue(dto.location),
      createdAt: timestamp,
      updatedAt: timestamp,
    });

    const response = this.toEventResponse(created.toObject());
    this.realtimeGateway.emitEntityChanged('event', 'created', response);
    return response;
  }

  async updateEvent(eventId: string, dto: UpdateEventDto) {
    const updatePayload: Record<string, unknown> = {
      updatedAt: Date.now(),
    };

    if (dto.title !== undefined) updatePayload.title = dto.title;
    if (dto.type !== undefined) updatePayload.type = dto.type;
    if (dto.status !== undefined) updatePayload.status = dto.status;
    if (dto.dateLabel !== undefined) updatePayload.dateLabel = dto.dateLabel;
    if (dto.timeLabel !== undefined) updatePayload.timeLabel = dto.timeLabel;
    if (dto.description !== undefined) updatePayload.description = dto.description;
    if (dto.notes !== undefined) updatePayload.notes = dto.notes;
    if (dto.vendorIds !== undefined) updatePayload.vendorIds = dto.vendorIds;
    if (dto.budgetItems !== undefined) updatePayload.budgetItems = dto.budgetItems;
    if (dto.scheduleItems !== undefined) updatePayload.scheduleItems = dto.scheduleItems;
    if (dto.feedbackMetrics !== undefined) {
      updatePayload.feedbackMetrics = dto.feedbackMetrics;
    }
    if (dto.templateId !== undefined) updatePayload.templateId = dto.templateId;
    if (dto.progress !== undefined) updatePayload.progress = dto.progress;
    Object.assign(updatePayload, this.mapVenue(dto.location));

    const updated = await this.eventRecordModel
      .findOneAndUpdate({ eventId }, updatePayload, { new: true })
      .lean()
      .exec();

    if (!updated) {
      throw new NotFoundException(`Event ${eventId} not found`);
    }

    const response = this.toEventResponse(updated);
    this.realtimeGateway.emitEntityChanged('event', 'updated', response);
    return response;
  }

  async saveVenue(eventId: string, payload: SaveVenueDto) {
    const updatedAt = Date.now();
    const updated = await this.eventRecordModel
      .findOneAndUpdate(
        { eventId },
        {
          venuePlaceId: payload.placeId,
          venueName: payload.name,
          venueAddress: payload.formattedAddress,
          venueMapsUrl: payload.googleMapsUrl,
          venueLatitude: payload.latitude,
          venueLongitude: payload.longitude,
          updatedAt,
        },
        { new: true },
      )
      .lean()
      .exec();

    if (!updated) {
      throw new NotFoundException(`Event ${eventId} not found`);
    }

    const response = this.toEventResponse(updated);
    this.realtimeGateway.emitEntityChanged('event', 'updated', response);
    return response;
  }

  async deleteEvent(eventId: string) {
    const deleted = await this.eventRecordModel.findOneAndDelete({ eventId }).lean().exec();
    if (!deleted) {
      throw new NotFoundException(`Event ${eventId} not found`);
    }

    await this.guestRecordModel.deleteMany({ eventId }).exec();

    const response = this.toEventResponse(deleted);
    this.realtimeGateway.emitEntityChanged('event', 'deleted', response);
    return { deleted: true, eventId };
  }

  private mapVenue(
    location?: {
      placeId?: string;
      name?: string;
      address?: string;
      latitude?: number;
      longitude?: number;
      googleMapsUrl?: string;
    },
  ) {
    if (!location) {
      return {};
    }

    return {
      venuePlaceId: location.placeId,
      venueName: location.name,
      venueAddress: location.address,
      venueMapsUrl: location.googleMapsUrl,
      venueLatitude: location.latitude,
      venueLongitude: location.longitude,
    };
  }

  private toEventResponse(event: Partial<EventRecord>) {
    const hasLocation =
      event.venuePlaceId &&
      event.venueName &&
      event.venueAddress &&
      event.venueLatitude !== undefined &&
      event.venueLongitude !== undefined;

    return {
      id: event.eventId,
      title: event.title,
      type: event.type,
      status: event.status,
      dateLabel: event.dateLabel,
      timeLabel: event.timeLabel,
      description: event.description ?? '',
      notes: event.notes ?? '',
      location: hasLocation
        ? {
            placeId: event.venuePlaceId,
            name: event.venueName,
            address: event.venueAddress,
            latitude: event.venueLatitude,
            longitude: event.venueLongitude,
            googleMapsUrl:
              event.venueMapsUrl ??
              `https://maps.google.com/?q=${event.venueLatitude},${event.venueLongitude}`,
          }
        : null,
      vendorIds: event.vendorIds ?? [],
      budgetItems: event.budgetItems ?? [],
      scheduleItems: event.scheduleItems ?? [],
      feedbackMetrics: event.feedbackMetrics ?? [],
      templateId: event.templateId ?? null,
      progress: event.progress ?? 0,
      createdAt: event.createdAt,
      updatedAt: event.updatedAt,
    };
  }
}
