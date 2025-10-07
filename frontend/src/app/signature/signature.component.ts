import {
  Component,
  OnInit,
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  ViewChild,
  ElementRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Router } from '@angular/router';
import { finalize } from 'rxjs/operators';
import { SignatureService, SignatureDTO } from '../services/signature.service';

@Component({
  selector: 'app-signature',
  templateUrl: './signature.component.html',
  styleUrls: ['./signature.component.css'],
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class SignatureComponent implements OnInit {
  signatures: SignatureDTO[] = [];
  selectedSignature: SignatureDTO = { name: '', imageUrl: '' };

  isEditing = false;
  isLoggedIn = false;
  username = '';

  loading = false;
  isSaving = false;

  errorMsg = '';
  successMsg = '';

  @ViewChild('fileInput', { static: false }) fileInputRef?: ElementRef<HTMLInputElement>;

  constructor(
    private signatureService: SignatureService,
    private router: Router,
    private cdr: ChangeDetectorRef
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

    this.loadSignatures();
  }

  // ---------- Data ----------

  loadSignatures(): void {
    this.loading = true;
    this.errorMsg = '';
    this.cdr.markForCheck();

    this.signatureService
      .getAllSignatures()
      .pipe(finalize(() => { this.loading = false; this.cdr.markForCheck(); }))
      .subscribe({
        next: (data) => {
          this.signatures = data || [];
        },
        error: (err) => {
          console.error('Erreur chargement signatures', err);
          this.errorMsg = 'Impossible de charger les signatures.';
        }
      });
  }

  trackById = (_: number, item: SignatureDTO) => item.id ?? -1;

  // ---------- Form ----------

  selectSignature(sig: SignatureDTO): void {
    this.selectedSignature = { ...sig };
    this.isEditing = true;
    this.errorMsg = '';
    this.successMsg = '';
    this.cdr.markForCheck();
  }

  resetForm(): void {
    this.selectedSignature = { name: '', imageUrl: '' };
    this.isEditing = false;
    this.isSaving = false;
    this.errorMsg = '';
    this.successMsg = '';

    if (this.fileInputRef?.nativeElement) {
      this.fileInputRef.nativeElement.value = '';
    }
    this.cdr.markForCheck();
  }

  private isFormValid(): boolean {
    const name = this.selectedSignature.name?.trim();
    const img = this.selectedSignature.imageUrl?.trim();
    return !!name && !!img;
  }

  saveSignature(): void {
    if (this.isSaving) return; // anti double-click
    if (!this.isFormValid()) {
      this.errorMsg = 'Veuillez renseigner le nom et l’image de la signature.';
      this.successMsg = '';
      this.cdr.markForCheck();
      return;
    }

    // Nettoyage
    this.selectedSignature = {
      ...this.selectedSignature,
      name: this.selectedSignature.name!.trim(),
      imageUrl: this.selectedSignature.imageUrl!.trim()
    };

    this.isSaving = true;
    this.errorMsg = '';
    this.successMsg = '';
    this.cdr.markForCheck();

    const req$ = this.isEditing && this.selectedSignature.id
      ? this.signatureService.updateSignature(this.selectedSignature.id, this.selectedSignature)
      : this.signatureService.createSignature(this.selectedSignature);

    req$
      .pipe(finalize(() => { this.isSaving = false; this.cdr.markForCheck(); }))
      .subscribe({
        next: () => {
          this.successMsg = this.isEditing ? 'Signature mise à jour avec succès.' : 'Signature créée avec succès.';
          // recharge liste puis reset
          this.loadSignatures();
          this.resetForm();
        },
        error: (err) => {
          console.error('Erreur sauvegarde signature', err);
          this.errorMsg = this.isEditing ? 'Erreur lors de la mise à jour.' : 'Erreur lors de la création.';
        }
      });
  }

  deleteSignature(id?: number): void {
    if (!id) return;
    if (!confirm('Confirmer la suppression ?')) return;

    this.errorMsg = '';
    this.successMsg = '';
    this.cdr.markForCheck();

    this.signatureService
      .deleteSignature(id)
      .subscribe({
        next: () => {
          this.successMsg = 'Signature supprimée avec succès.';
          this.loadSignatures();
        },
        error: (err) => {
          console.error('Erreur suppression', err);
          this.errorMsg = 'Erreur lors de la suppression.';
          this.cdr.markForCheck();
        }
      });
  }

  // ---------- Upload fichier → DataURL ----------
  // Template : <input #fileInput type="file" accept="image/*" (change)="onFileSelected($event)">
  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input?.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = String(reader.result || '');

      // Regex simple et fiable pour DataURL PNG/JPEG/SVG etc.
      const isDataUrl = /^data:image\/[a-z0-9.+-]+;base64,[a-z0-9+/=\s]+$/i.test(dataUrl);

      if (isDataUrl) {
        this.selectedSignature.imageUrl = dataUrl.replace(/\s+/g, ''); // retire espaces accidentels
        this.errorMsg = '';
      } else {
        this.errorMsg = 'Fichier image invalide.';
      }
      this.cdr.markForCheck();
    };
    reader.readAsDataURL(file);
  }

  // ---------- Déconnexion ----------
  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    this.router.navigate(['/signin']);
  }
   userId: number = 1; // Example, normally get this from auth
   selectedFile?: File;
   result: any;

  verifySignature() {
    if (this.selectedFile) {
      this.signatureService.verifySignature(this.userId, this.selectedFile).subscribe(res => {
        this.result = res;
      });
    }
  }


}
