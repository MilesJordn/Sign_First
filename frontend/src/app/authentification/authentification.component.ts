import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { DocumentAuthService, DocumentVerificationResult } from '../services/document-auth.service';

@Component({
  selector: 'app-authentification',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './authentification.component.html',
  styleUrls: ['./authentification.component.css']
})
export class AuthentificationComponent implements OnInit {

  // Auth
  isLoggedIn = false;
  username = '';

  // Saisie utilisateur
  selectedFile?: File | null;
  enteredHash = '';

  // UI
  loading = false;
  statusMessage = '';
  success = false;

  // Résultat backend
  lastCheck?: DocumentVerificationResult;

  constructor(
    private documentAuth: DocumentAuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    const token = (localStorage.getItem('token') || '').trim();
    const user = localStorage.getItem('username') || '';
    this.isLoggedIn = !!token;
    this.username = user;

    if (!this.isLoggedIn) {
      this.router.navigate(['/signin']);
      return;
    }
  }

  // Sélection de fichier
  onFileSelected(evt: Event): void {
    const input = evt.target as HTMLInputElement;
    const file = input?.files?.[0];
    this.selectedFile = file ?? null;
    this.clearMsg();
  }

  // Lancer la vérification
  verify(): void {
    this.clearMsg(true);

    const hasFile = !!this.selectedFile;
    const hash = (this.enteredHash || '').trim();
    const hasHash = hash.length > 0;

    if (!hasFile && !hasHash) {
      this.setError('Veuillez sélectionner un fichier ou saisir un hash SHA-256.');
      return;
    }

    this.loading = true;

    // ✅ Vérification par fichier (PKI obligatoire)
    if (hasFile) {
      this.documentAuth.verifyByFile(this.selectedFile as File).subscribe({
        next: res => this.handleResult(res),
        error: err => this.handleError(err)
      });
      return;
    }

    // ✅ Vérification par hash (PKI obligatoire)
    this.documentAuth.verifyByHash(hash, true).subscribe({
      next: res => this.handleResult(res),
      error: err => this.handleError(err)
    });
  }

  // Déconnexion
  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    this.router.navigate(['/signin']);
  }

  // ----- Helpers -----
  private handleResult(res: DocumentVerificationResult): void {
    this.loading = false;
    this.lastCheck = res;

    // La PKI est obligatoire : si invalide, le document n’est pas authentique
    if (res.pkiValid === false) {
      this.success = false;
      this.statusMessage = 'Le certificat PKI est invalide. Le document n’est pas authentique.';
      return;
    }

    this.success = !!res.success;

    if (res.success) {
      this.statusMessage = 'Le document est authentique et le certificat PKI est valide.';
    } else {
      this.statusMessage = res.reason || 'Le document n’a pas été reconnu.';
    }
  }

  private handleError(err: any): void {
    this.loading = false;
    this.setError('Erreur lors de la vérification : ' + (err?.message || 'inconnue'));
  }

  private clearMsg(clearSuccess = false): void {
    this.statusMessage = '';
    if (clearSuccess) this.success = false;
  }

  private setError(msg: string): void {
    this.success = false;
    this.statusMessage = msg;
  }
}
