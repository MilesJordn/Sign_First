import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../environment/environment';

export interface DocumentVerificationResult {
  success: boolean;
  reason: 'MATCH_FOUND' | 'NO_MATCH' | 'INVALID_INPUT' | 'INVALID_HASH_FORMAT' | 'FILE_TOO_LARGE' | 'UNSUPPORTED_TYPE' | 'INVALID_PKI_CERT' | 'ERROR' | 'UNAUTHORIZED' | string;
  matchedDocumentId?: number | null;
  hash?: string | null;
  fileName?: string | null;
  fileSize?: number | null;
  verifiedAt?: string; // ISO
  pkiValid?: boolean | null; // true si certificat PKI valide
  message?: string;          // message lisible côté frontend
}

@Injectable({ providedIn: 'root' })
export class DocumentAuthService {
  private readonly API = `${environment.apiBaseUrl}/api/documents`;

  constructor(private http: HttpClient) {}

  // -------- Helpers --------
  private authHeadersMultipart(): HttpHeaders {
    const token = localStorage.getItem('token') || '';
    return new HttpHeaders(token ? { Authorization: `Bearer ${token}` } : {});
  }

  private static isValidSha256(h: string): boolean {
    return /^[0-9a-f]{64}$/i.test((h || '').trim());
  }

  private handle(err: HttpErrorResponse) {
    const reason = (err?.error && (err.error.reason || err.error.message || err.error.error)) || '';
    const msg = reason || (typeof err.error === 'string' ? err.error : err.message);
    return throwError(() => new Error(`Erreur serveur ${err.status}: ${msg}`));
  }

  // -------- API --------
  /** Vérifie un document via fichier (PKI obligatoire) */
  verifyByFile(file: File, restrictToOwner = true): Observable<DocumentVerificationResult> {
    const form = new FormData();
    form.append('file', file);
    return this.http
      .post<DocumentVerificationResult>(`${this.API}/verify?restrictToOwner=${restrictToOwner}&checkPKICert=true`, form, {
        headers: this.authHeadersMultipart(),
      })
      .pipe(
        catchError(this.handle.bind(this)),
        map(res => {
          // PKI obligatoire : si certificat invalide => document non authentique
          if (res.pkiValid === false) {
            res.success = false;
            res.reason = 'INVALID_PKI_CERT';
            res.message = 'Le certificat PKI est invalide. Le document n’est pas authentique.';
          }
          return res;
        })
      );
  }

  /** Vérifie un document via hash (PKI obligatoire) */
  verifyByHash(hash: string, restrictToOwner = true): Observable<DocumentVerificationResult> {
    const h = (hash || '').trim();
    if (!DocumentAuthService.isValidSha256(h)) {
      return throwError(() => new Error('Hash invalide : SHA-256 hex (64 caractères) requis'));
    }
    const form = new FormData();
    form.append('hash', h);
    return this.http
      .post<DocumentVerificationResult>(`${this.API}/verify?restrictToOwner=${restrictToOwner}&checkPKICert=true`, form, {
        headers: this.authHeadersMultipart(),
      })
      .pipe(
        catchError(this.handle.bind(this)),
        map(res => {
          if (res.pkiValid === false) {
            res.success = false;
            res.reason = 'INVALID_PKI_CERT';
            res.message = 'Le certificat PKI est invalide. Le document n’est pas authentique.';
          }
          return res;
        })
      );
  }

  /** Vérifie par fichier ou hash (PKI obligatoire) */
  verifyByFileOrHash(params: { file?: File; hash?: string; restrictToOwner?: boolean }): Observable<DocumentVerificationResult> {
    const form = new FormData();
    const restrict = params.restrictToOwner ?? true;

    if (params.file) {
      form.append('file', params.file);
    } else if (params.hash) {
      const h = params.hash.trim();
      if (!DocumentAuthService.isValidSha256(h)) {
        return throwError(() => new Error('Hash invalide : SHA-256 hex (64 caractères) requis'));
      }
      form.append('hash', h);
    } else {
      return throwError(() => new Error('Veuillez fournir un fichier ou un hash.'));
    }

    return this.http
      .post<DocumentVerificationResult>(`${this.API}/verify?restrictToOwner=${restrict}&checkPKICert=true`, form, {
        headers: this.authHeadersMultipart(),
      })
      .pipe(
        catchError(this.handle.bind(this)),
        map(res => {
          if (res.pkiValid === false) {
            res.success = false;
            res.reason = 'INVALID_PKI_CERT';
            res.message = 'Le certificat PKI est invalide. Le document n’est pas authentique.';
          }
          return res;
        })
      );
  }
}
