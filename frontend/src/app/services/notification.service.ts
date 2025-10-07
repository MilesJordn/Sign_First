// src/app/services/notification.service.ts
import { Injectable } from '@angular/core';
import { WebSocketService } from './web-socket.service';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
@Injectable({
  providedIn: 'root'
})
export class NotificationService {


  constructor(private wsService: WebSocketService) {}

   /**
   * Écoute les notifications quand un document a été signé
   * @returns Observable avec les données du document signé
   */
  listenForDocumentSigned(): Observable<any> {
    return this.wsService.messages$.pipe(
      map((message) => {
        try {
          return message; // Already parsed in wsService
        } catch (error) {
          console.error('Erreur parsing document signé:', error);
          return null;
        }
      })
    );
  }

  connect() {
    this.wsService.connect();
  }

  disconnect() {
    this.wsService.disconnect();
  }

  listenForDocumentUpload() {
    return this.wsService.messages$.pipe();
  }

  notifyDocumentUpload(document: any) {
    document.signers.forEach((signer: any) => {
      this.wsService.send(`/topic/signers/${signer.email}`, document);
    });
  }

  notifyDocumentSigned(document: any) {
    document.signers.forEach((signer: any) => {
      this.wsService.send(`/topic/signers/${signer.email}`, document);
    });
  }
}
