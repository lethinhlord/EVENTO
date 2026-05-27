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
import { CreateGuestDto } from './dto/create-guest.dto';
import { UpdateGuestDto } from './dto/update-guest.dto';
import { GuestsService } from './guests.service';

@Controller('guests')
export class GuestsController {
  constructor(private readonly guestsService: GuestsService) {}

  @Get()
  listGuests(@Query('eventId') eventId?: string) {
    return this.guestsService.listGuests(eventId);
  }

  @Get(':guestId')
  getGuest(@Param('guestId') guestId: string) {
    return this.guestsService.getGuest(guestId);
  }

  @Post()
  createGuest(@Body() body: CreateGuestDto) {
    return this.guestsService.createGuest(body);
  }

  @Put(':guestId')
  updateGuest(@Param('guestId') guestId: string, @Body() body: UpdateGuestDto) {
    return this.guestsService.updateGuest(guestId, body);
  }

  @Delete(':guestId')
  deleteGuest(@Param('guestId') guestId: string) {
    return this.guestsService.deleteGuest(guestId);
  }
}
