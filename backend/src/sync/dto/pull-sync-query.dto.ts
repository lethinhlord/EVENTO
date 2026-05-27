import { Type } from 'class-transformer';
import { IsInt } from 'class-validator';

export class PullSyncQueryDto {
  @Type(() => Number)
  @IsInt()
  since!: number;
}
