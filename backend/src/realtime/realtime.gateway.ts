import { WebSocketGateway, WebSocketServer } from '@nestjs/websockets';
import { Server } from 'socket.io';

@WebSocketGateway({
  cors: {
    origin: '*',
  },
})
export class RealtimeGateway {
  @WebSocketServer()
  server!: Server;

  emitInvitationUpdated(payload: Record<string, unknown>): void {
    this.server.emit('invitation.updated', payload);
  }

  emitFeedbackUpdated(payload: Record<string, unknown>): void {
    this.server.emit('feedback.updated', payload);
  }

  emitEntityChanged(
    entity: 'event' | 'guest' | 'vendor',
    action: 'created' | 'updated' | 'deleted',
    payload: Record<string, unknown>,
  ): void {
    this.server.emit(`${entity}.${action}`, payload);
  }
}
