import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, throwError, map, catchError } from 'rxjs';
// ⚠️ Corrige le chemin selon ta structure de projet Angular
// Généralement : src/app/services/... -> '../../environments/environment'
import { environment } from '../../environment/environment';

export interface UserDTO {
  username?: string;
  email: string;
  password: string;
  role?: string;   // "USER" | "ADMIN" (sans "ROLE_")
  poste?: string;  // nouveau champ
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private readonly API_URL = `${environment.apiBaseUrl}/api/auth`;

  constructor(private http: HttpClient) {}

  /** Inscription */
  signup(user: UserDTO): Observable<string> {
    return this.http.post<{ message?: string; error?: string }>(
      `${this.API_URL}/signup`,
      user,
      { headers: this.getJsonHeaders() }
    ).pipe(
      map(res => res.message || 'User registered successfully'),
      catchError(this.handleError)
    );
  }

  /** Connexion */
  signin(user: UserDTO): Observable<string> {
    return this.http.post<{ token?: string; email?: string; username?: string; role?: string; poste?: string; error?: string }>(
      `${this.API_URL}/signin`,
      user,
      { headers: this.getJsonHeaders() }
    ).pipe(
      map(res => {
        const raw = (res.token || '').trim();

        // Le backend renvoie le token BRUT ; on enlève toute occurrence accidentelle de "Bearer "
        const token = raw.toLowerCase().startsWith('bearer ')
          ? raw.substring(7).trim()
          : raw;

        if (token) {
          this.storeToken(token);
          // Optionnel : stocker quelques infos utiles
          if (res.username) localStorage.setItem('username', res.username);
          if (res.email)    localStorage.setItem('email', res.email);
          if (res.role)     localStorage.setItem('role', res.role);
          if (res.poste)    localStorage.setItem('poste', res.poste);
        }
        return token;
      }),
      catchError(this.handleError)
    );
  }

  /** Stocker le token JWT (brut, sans 'Bearer ') */
  storeToken(token: string): void {
    localStorage.setItem('token', (token || '').trim());
  }

  /** Récupérer le token JWT (brut) */
  getToken(): string | null {
    const t = localStorage.getItem('token');
    return t ? t.trim() : null;
  }

  /** Entête Authorization prêt à l’emploi */
  getAuthHeader(): HttpHeaders {
    const token = this.getToken();
    return new HttpHeaders({
      Authorization: token ? `Bearer ${token}` : ''
    });
  }

  /** Indique si un token est stocké */
  isLoggedIn(): boolean {
    return !!this.getToken();
  }

  /** Déconnexion */
  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    localStorage.removeItem('email');
    localStorage.removeItem('role');
    localStorage.removeItem('poste');
  }

  private getJsonHeaders(): HttpHeaders {
    return new HttpHeaders({ 'Content-Type': 'application/json' });
  }

  private handleError(error: any): Observable<never> {
    // Essaye d'extraire le message renvoyé par le backend
    let serverMsg =
      (typeof error?.error === 'string' && error.error) ||
      error?.error?.error ||
      error?.error?.message ||
      error?.message ||
      'An unknown error occurred!';

    const status = error?.status ?? '0';
    return throwError(() => new Error(`Server Error [${status}]: ${serverMsg}`));
  }
}
