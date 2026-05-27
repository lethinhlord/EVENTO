import { IsIn, IsInt, IsNotEmpty, IsObject, IsOptional, IsString } from 'class-validator';

export class SyncActionDto {
  @IsString()
  @IsNotEmpty()
  entity!: string;

  @IsString()
  @IsNotEmpty()
  entityId!: string;

  @IsString()
  @IsIn(['create', 'update', 'delete'])
  action!: 'create' | 'update' | 'delete';

  @IsObject()
  payload!: Record<string, unknown>;

  @IsInt()
  version!: number;

  @IsInt()
  updatedAt!: number;

  @IsOptional()
  @IsString()
  idempotencyKey?: string;
}
