// src/app/services/document.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';

export interface DocumentDTO {
  id?: number;
  title?: string;
  description?: string;
  metadata?: string;
  fileName?: string;
  fileUrl?: string;
  fileBase64?: string;
  contentType?: string;
  signatureHash?: string;
  fileContent?: Uint8Array; // si tu récupères le contenu
  createdAt?: Date;
  updatedAt?: Date;
  status?: string;
  systemCertificate?: string; // Pour récupérer le certificat PKI
}

@Injectable({ providedIn: 'root' })
export class DocumentService {

  private readonly apiUrl = `http://localhost:9091/api/documents`;

  constructor(private http: HttpClient) {}

  /** Construit des headers avec Authorization si token présent */
  private getAuthHeaders(extra?: Record<string, string>): HttpHeaders {
    const token = localStorage.getItem('token');
    let headers = new HttpHeaders();
    if (token) headers = headers.set('Authorization', `Bearer ${token}`);
    if (extra) {
      Object.entries(extra).forEach(([k, v]) => headers = headers.set(k, v));
    }
    return headers;
  }

  /** Gestion centralisée des erreurs HTTP */
  private handleError(error: HttpErrorResponse) {
    let errorMsg = 'Une erreur est survenue';
    if (error.error instanceof ErrorEvent) {
      errorMsg = `Erreur client: ${error.error.message}`;
    } else if (error.error?.error) {
      errorMsg = error.error.error; // backend peut renvoyer un objet {error: "..."}
    } else {
      errorMsg = `Erreur serveur ${error.status}: ${error.message}`;
    }
    console.error(errorMsg, error);
    return throwError(() => new Error(errorMsg));
  }

  // ================== CRUD ==================

  createDocument(formData: FormData): Observable<DocumentDTO> {
    return this.http.post<DocumentDTO>(
      `${this.apiUrl}/upload`,
      formData,
      { headers: this.getAuthHeaders() }
    ).pipe(catchError(this.handleError));
  }

  updateDocument(id: number, formData: FormData): Observable<DocumentDTO> {
    return this.http.put<DocumentDTO>(
      `${this.apiUrl}/${id}`,
      formData,
      { headers: this.getAuthHeaders() }
    ).pipe(catchError(this.handleError));
  }

  deleteDocument(id: number): Observable<void> {
    return this.http.delete<void>(
      `${this.apiUrl}/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(catchError(this.handleError));
  }

  getAllDocuments(): Observable<DocumentDTO[]> {
    return this.http.get<DocumentDTO[]>(
      this.apiUrl,
      { headers: this.getAuthHeaders() }
    ).pipe(catchError(this.handleError));
  }

  getDocumentById(id: number): Observable<DocumentDTO> {
    return this.http.get<DocumentDTO>(
      `${this.apiUrl}/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(catchError(this.handleError));
  }

  downloadDocument(id: number): Observable<Blob> {
    return this.http.get(
      `${this.apiUrl}/download/${id}`,
      { headers: this.getAuthHeaders(), responseType: 'blob' }
    ).pipe(catchError(this.handleError));
  }

  getUserDocuments(): Observable<DocumentDTO[]> {
    return this.http.get<DocumentDTO[]>(
      `${this.apiUrl}/user`,
      { headers: this.getAuthHeaders() }
    ).pipe(catchError(this.handleError));
  }

  // ================== Authentification ==================
  authenticateDocument(file: File, customMessage?: string): Observable<string> {
    const fd = new FormData();
    fd.append('file', file);
    if (customMessage) fd.append('customMessage', customMessage);

    return this.http.post<{ message: string }>(
      `${this.apiUrl}/authenticate`,
      fd,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res?.message ?? 'OK'),
      catchError(this.handleError)
    );
  }

  // ================== Certificat PKI ==================
  generateCertificate(id: number): Observable<{ id: number; status: string; hasCertificate: boolean }> {
    return this.http.post<{ id: number; status: string; hasCertificate: boolean }>(
      `${this.apiUrl}/${id}/cert/generate`,
      {},
      { headers: this.getAuthHeaders({ Accept: 'application/json' }) }
    ).pipe(catchError(this.handleError));
  }

  verifyCertificate(id: number): Observable<{ id: number; valid: boolean }> {
    return this.http.get<{ id: number; valid: boolean }>(
      `${this.apiUrl}/${id}/cert/verify`,
      { headers: this.getAuthHeaders({ Accept: 'application/json' }) }
    ).pipe(catchError(this.handleError));
  }

  downloadCertificate(id: number): Observable<Blob> {
    return this.http.get(
      `${this.apiUrl}/${id}/cert/download`,
      { headers: this.getAuthHeaders(), responseType: 'blob' }
    ).pipe(catchError(this.handleError));
  }
}
