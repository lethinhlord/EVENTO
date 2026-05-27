import { Injectable } from '@nestjs/common';

@Injectable()
export class ConflictResolverService {
  resolve(
    entity: string,
    localPayload: Record<string, unknown>,
    serverPayload: Record<string, unknown>,
  ): Record<string, unknown> {
    if (entity === 'guest') {
      return {
        ...localPayload,
        status: serverPayload.status ?? localPayload.status,
      };
    }

    if (entity === 'invitation') {
      return { ...serverPayload };
    }

    return {
      ...serverPayload,
      ...localPayload,
    };
  }
}
