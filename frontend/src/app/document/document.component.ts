import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { DocumentService, DocumentDTO } from '../services/document.service';

@Component({
  selector: 'app-document',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './document.component.html',
  styleUrls: ['./document.component.css']
})
export class DocumentComponent implements OnInit {

  documents: DocumentDTO[] = [];
  selectedFile?: File;
  result: any = null;   // <-- to store AI analysis response

  isLoggedIn = false;
  username = '';

  uploading = false;
  loading = false;
  errorMsg = '';
  successMsg = '';

  constructor(
    private documentService: DocumentService,
    private router: Router
  ) {}

  ngOnInit(): void {
    const token = localStorage.getItem('token');
    const user = localStorage.getItem('username');
    this.isLoggedIn = !!token;
    if (user) this.username = user;

    if (!this.isLoggedIn) {
      this.router.navigate(['/signin']);
      return;
    }
    this.loadDocuments();
  }

  // ------------------- Chargement des documents -------------------
  loadDocuments(): void {
    this.loading = true;
    this.errorMsg = '';
    this.successMsg = '';
    this.documentService.getAllDocuments().subscribe({
      next: (docs) => {
        this.documents = docs || [];
      },
      error: (err) => {
        this.errorMsg = err?.message || 'Erreur lors du chargement des documents.';
      },
    }).add(() => this.loading = false);
  }

  trackById(_i: number, d: DocumentDTO) {
    return d.id ?? -1;
  }

  // ------------------- Sélection d'un fichier -------------------
  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input?.files?.[0];
    if (!file) return;
    this.selectedFile = file;
    this.errorMsg = '';
    this.successMsg = '';
  }

  // ------------------- Upload document -------------------
  uploadDocument(): void {
    if (!this.selectedFile) {
      this.errorMsg = 'Veuillez sélectionner un fichier.';
      return;
    }

    this.uploading = true;
    this.errorMsg = '';
    this.successMsg = '';

    const formData = new FormData();
    formData.append('file', this.selectedFile);

    this.documentService.createDocument(formData).subscribe({
      next: (doc) => {
        this.successMsg = 'Document uploadé avec succès !';
        this.selectedFile = undefined;
        this.loadDocuments();
      },
      error: (err) => this.errorMsg = err?.message || 'Erreur lors de l’upload.',
    }).add(() => this.uploading = false);
  }

  // ------------------- Supprimer un document -------------------
  deleteDocument(id: number): void {
    if (!confirm('Êtes-vous sûr de vouloir supprimer ce document ?')) return;

    this.errorMsg = '';
    this.successMsg = '';

    this.documentService.deleteDocument(id).subscribe({
      next: () => {
        this.successMsg = 'Document supprimé avec succès.';
        this.loadDocuments();
      },
      error: (err) => this.errorMsg = err?.message || 'Erreur lors de la suppression.',
    });
  }

  // ------------------- Télécharger / visualiser un document -------------------
  viewDocument(id: number, fileName: string): void {
    this.errorMsg = '';
    this.documentService.downloadDocument(id).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const opened = window.open(url, '_blank');
        if (!opened) {
          const a = document.createElement('a');
          a.href = url;
          a.download = fileName || 'document';
          a.click();
        }
        setTimeout(() => window.URL.revokeObjectURL(url), 1000);
      },
      error: (err) => this.errorMsg = err?.message || 'Erreur lors du téléchargement.',
    });
  }

  // ------------------- Télécharger le certificat PKI -------------------
  downloadCertificate(doc: DocumentDTO): void {
    if (!doc.id) return;
    this.errorMsg = '';
    this.documentService.downloadCertificate(doc.id).subscribe({
      next: (blob) => {
        const baseName = doc.fileName?.replace(/\.[^/.]+$/, '') || 'document';
        const certName = `${baseName}.afdoc-cert.txt`;

        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = certName;
        a.click();
        setTimeout(() => window.URL.revokeObjectURL(url), 1000);
      },
      error: (err) => this.errorMsg = err?.message || 'Erreur lors du téléchargement du certificat.',
    });
  }

  // ------------------- Déconnexion -------------------
  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    this.router.navigate(['/signin']);
  }




}
