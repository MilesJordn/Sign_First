// src/app/services/web-socket.service.ts
import { Injectable } from '@angular/core';
import { Client, Message } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { RxStompService } from '@stomp/ng2-stompjs';
import { environment } from '../../environment/environment';
import { Observable, Subject } from 'rxjs';
import { map } from 'rxjs/operators';

@Injectable({
  providedIn: 'root'
})
export class WebSocketService {
  private client: Client;
  private messageSubject = new Subject<any>();

  constructor(private rxStompService: RxStompService) {
    this.client = new Client({
      brokerURL: `${environment.apiBaseUrl.replace(/^http/, 'ws')}/ws`, // WS URL
      connectHeaders: {
        Authorization: `Bearer ${localStorage.getItem('token')}`
      },
      debug: (str) => console.log(str),
      reconnectDelay: 5000,
      webSocketFactory: () => new SockJS(`${environment.apiBaseUrl}/ws`)
    });
  }

  connect(): void {
    this.client.onConnect = () => {
      console.log('WebSocket connected');
      this.subscribe('/topic/document-upload');
      this.subscribe('/topic/document-signed');
    };
    this.client.activate();
  }

  disconnect(): void {
    this.client.deactivate();
  }

  private subscribe(destination: string) {
    this.client.subscribe(destination, (message: Message) => {
      this.messageSubject.next(JSON.parse(message.body));
    });
  }

  get messages$(): Observable<any> {
    return this.messageSubject.asObservable();
  }

  send(destination: string, body: any) {
    this.client.publish({ destination, body: JSON.stringify(body) });
  }

    /**
   * Écoute les documents signés
   */
  listenForDocumentSigned(): Observable<any> {
    return this.rxStompService.watch('/topic/document-signed').pipe(
      map(message => JSON.parse(message.body))
    );
  }
}
