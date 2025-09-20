import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface SignatureAIResult {
  match: boolean;
  confidence: number;
}

@Injectable({
  providedIn: 'root'
})
export class SignatureAiService {
  private apiUrl = 'http://localhost:8080/api/signatures/ai';

  constructor(private http: HttpClient) {}

  verifySignature(file: File, userId: number): Observable<SignatureAIResult> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('userId', userId.toString());

    return this.http.post<SignatureAIResult>(`${this.apiUrl}/verify/${userId}`, formData);
  }
}
