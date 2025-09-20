// src/app/services/document.service.ts

import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environment/environment';

@Injectable({
  providedIn: 'root',
})
export class DocumentSignService {
  private readonly apiUrl = `${environment.apiBaseUrl}/api/document-sign`;

  constructor(private http: HttpClient) {}

  // Upload a document and create a signing process
  uploadDocument(file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file, file.name);

    return this.http.post<any>(`${this.apiUrl}/upload`, formData, {
      headers: this.getAuthHeaders(),
    });
  }

  // Select signers for a document
  selectSigners(documentId: number, signerIds: number[]): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/${documentId}/select-signers`, signerIds, {
      headers: this.getAuthHeaders(),
    });
  }

  // Sign a document
  signDocument(documentId: number): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/${documentId}/sign`, {}, {
      headers: this.getAuthHeaders(),
    });
  }

  // Get the status of a document signing process
  getDocumentStatus(documentId: number): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/${documentId}/status`, {
      headers: this.getAuthHeaders(),
    });
  }

  // Download a signed document
  downloadSignedDocument(documentId: number): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/${documentId}/download`, {
      headers: this.getAuthHeaders(),
      responseType: 'blob',
    });
  }

  // Get all documents for the current user
  getUserDocuments(): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/user`, {
      headers: this.getAuthHeaders(),
    });
  }

  // Helper to get authorization headers with JWT token
  private getAuthHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');
    let headers = new HttpHeaders();
    if (token) {
      headers = headers.set('Authorization', `Bearer ${token}`);
    }
    return headers;
  }
}
