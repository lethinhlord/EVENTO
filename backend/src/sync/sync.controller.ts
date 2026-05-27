import { Body, Controller, Get, Post, Query } from '@nestjs/common';
import { PushSyncDto } from './dto/push-sync.dto';
import { PullSyncQueryDto } from './dto/pull-sync-query.dto';
import { SyncService } from './sync.service';

@Controller('sync')
export class SyncController {
  constructor(private readonly syncService: SyncService) {}

  @Post('push')
  push(@Body() payload: PushSyncDto) {
    return this.syncService.push(payload);
  }

  @Get('pull')
  pull(@Query() query: PullSyncQueryDto) {
    return this.syncService.pull(query);
  }
}
