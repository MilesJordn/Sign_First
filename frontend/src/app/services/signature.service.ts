import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable/*, throwError*/ } from 'rxjs';
// import { catchError } from 'rxjs/operators';

export interface SignatureDTO {
  id?: number;
  name: string;
  imageUrl: string; // peut être une URL /uploads/... ou un dataURL base64
}

@Injectable({ providedIn: 'root' })
export class SignatureService {
  // ⚠️ configure dans environment.*.ts
  private readonly apiUrl = `http://localhost:9091/api/signatures`;

  constructor(private http: HttpClient) {}

  /** Récupère le token courant depuis le storage (non figé). */
  private getToken(): string {
    return localStorage.getItem('token') || '';
  }

  /** Construit des headers dynamiques (si pas d’interceptor). */
  private authHeaders(): HttpHeaders {
    const token = this.getToken();
    let headers = new HttpHeaders({ 'Content-Type': 'application/json' });
    if (token) {
      headers = headers.set('Authorization', `Bearer ${token}`);
    }
    return headers;
  }

  /** True si imageUrl est un dataURL base64 (ex: canvas). */
  public static isDataUrl(value: string | undefined | null): boolean {
    return !!value && /^data:image\/[a-zA-Z0-9.+-]+;base64,/.test(value);
  }

  getAllSignatures(): Observable<SignatureDTO[]> {
    return this.http.get<SignatureDTO[]>(this.apiUrl, {
      headers: this.authHeaders(),
      // withCredentials: true, // si cookies/sessions
    });
    // .pipe(catchError(err => throwError(() => err)));
  }

  getSignatureById(id: number): Observable<SignatureDTO> {
    return this.http.get<SignatureDTO>(`${this.apiUrl}/${id}`, {
      headers: this.authHeaders(),
    });
  }

  getSignatureByName(name: string): Observable<SignatureDTO> {
    return this.http.get<SignatureDTO>(`${this.apiUrl}/name/${encodeURIComponent(name)}`, {
      headers: this.authHeaders(),
    });
  }

  /** Création : imageUrl peut être une URL déjà uploadée ou un dataURL base64 (canvas). */
  createSignature(signature: SignatureDTO): Observable<SignatureDTO> {
    const payload: SignatureDTO = {
      name: signature.name?.trim(),
      imageUrl: signature.imageUrl, // dataURL accepté côté backend
    };
    return this.http.post<SignatureDTO>(this.apiUrl, payload, {
      headers: this.authHeaders(),
    });
  }

  /** Update partiel : envoie uniquement les champs modifiables présents. */
  updateSignature(id: number, signature: Partial<SignatureDTO>): Observable<SignatureDTO> {
    const payload: Partial<SignatureDTO> = {};
    if (typeof signature.name === 'string') payload.name = signature.name.trim();
    if (typeof signature.imageUrl === 'string') payload.imageUrl = signature.imageUrl;

    return this.http.put<SignatureDTO>(`${this.apiUrl}/${id}`, payload, {
      headers: this.authHeaders(),
    });
  }

  deleteSignature(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`, {
      headers: this.authHeaders(),
    });
  }
  verifySignature(userId: number, file: File): Observable<any> {
    const formData = new FormData();
    formData.append('userId', userId.toString());
    formData.append('file', file);

    return this.http.post(`${this.apiUrl}/verify`, formData);
  }
}
