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
import { CreateVendorDto } from './dto/create-vendor.dto';
import { UpdateVendorDto } from './dto/update-vendor.dto';
import { VendorsService } from './vendors.service';

@Controller('vendors')
export class VendorsController {
  constructor(private readonly vendorsService: VendorsService) {}

  @Get()
  listVendors(@Query('category') category?: string) {
    return this.vendorsService.listVendors(category);
  }

  @Get(':vendorId')
  getVendor(@Param('vendorId') vendorId: string) {
    return this.vendorsService.getVendor(vendorId);
  }

  @Post()
  createVendor(@Body() body: CreateVendorDto) {
    return this.vendorsService.createVendor(body);
  }

  @Put(':vendorId')
  updateVendor(@Param('vendorId') vendorId: string, @Body() body: UpdateVendorDto) {
    return this.vendorsService.updateVendor(vendorId, body);
  }

  @Delete(':vendorId')
  deleteVendor(@Param('vendorId') vendorId: string) {
    return this.vendorsService.deleteVendor(vendorId);
  }
}
