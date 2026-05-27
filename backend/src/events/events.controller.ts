import {
  Body,
  Controller,
  Delete,
  Get,
  Param,
  Post,
  Put,
  Query,
} from '@nestjs/common';
import { CreateEventDto } from './dto/create-event.dto';
import { SaveVenueDto } from './dto/save-venue.dto';
import { UpdateEventDto } from './dto/update-event.dto';
import { EventsService } from './events.service';

@Controller('events')
export class EventsController {
  constructor(private readonly eventsService: EventsService) {}

  @Get()
  listEvents(
    @Query('status') status?: string,
    @Query('type') type?: string,
  ) {
    return this.eventsService.listEvents(status, type);
  }

  @Get(':eventId')
  getEvent(@Param('eventId') eventId: string) {
    return this.eventsService.getEvent(eventId);
  }

  @Post()
  createEvent(@Body() body: CreateEventDto) {
    return this.eventsService.createEvent(body);
  }

  @Put(':eventId')
  updateEvent(@Param('eventId') eventId: string, @Body() body: UpdateEventDto) {
    return this.eventsService.updateEvent(eventId, body);
  }

  @Put(':eventId/venue')
  saveVenue(@Param('eventId') eventId: string, @Body() body: SaveVenueDto) {
    return this.eventsService.saveVenue(eventId, body);
  }

  @Delete(':eventId')
  deleteEvent(@Param('eventId') eventId: string) {
    return this.eventsService.deleteEvent(eventId);
  }
}
