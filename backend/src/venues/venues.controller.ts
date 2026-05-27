import { Controller, Get, Query } from '@nestjs/common';
import { IsNotEmpty, IsString } from 'class-validator';
import { VenuesService } from './venues.service';

class SearchVenueQueryDto {
  @IsString()
  @IsNotEmpty()
  q!: string;
}

@Controller('venues')
export class VenuesController {
  constructor(private readonly venuesService: VenuesService) {}

  // API Địa điểm/Bản đồ: nhận query từ Android và trả danh sách placeId/lat/lng/Google Maps URL.
  @Get('search')
  search(@Query() query: SearchVenueQueryDto) {
    return this.venuesService.search(query.q);
  }
}
