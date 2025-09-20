import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';

// Interface utilisateur
export interface User {
  id: number;
  username: string;
  email: string;
  fullName?: string; // optionnel
}

@Injectable({
  providedIn: 'root'
})
export class UserService {

  private readonly apiUrl = 'http://localhost:9091/api/users'; // URL de ton API backend

  constructor(private http: HttpClient) {}

  /** Construit des headers avec Authorization si token présent */
  private getAuthHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');
    if (!token) {
      // Retourne une erreur ou gère autrement si le token est absent
      throw new Error('Token non trouvé');
    }
    return new HttpHeaders({
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    });
  }

  /** Récupérer tous les utilisateurs */
  getAllUsers(): Observable<User[]> {
    return this.http.get<User[]>(this.apiUrl, { headers: this.getAuthHeaders() })
      .pipe(catchError(this.handleError));
  }

  /** Récupérer un utilisateur par ID */
  getUserById(id: number): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/${id}`, { headers: this.getAuthHeaders() })
      .pipe(catchError(this.handleError));
  }

  /** Gestion centralisée des erreurs HTTP */
  private handleError(error: HttpErrorResponse) {
    let errorMsg = '';
    if (error.error instanceof ErrorEvent) {
      // Erreur côté client
      errorMsg = `Erreur client : ${error.error.message}`;
    } else {
      // Erreur côté serveur
      errorMsg = `Erreur serveur : code ${error.status}, message: ${error.message}`;
    }
    console.error(errorMsg);
    return throwError(() => new Error(errorMsg));
  }
}
