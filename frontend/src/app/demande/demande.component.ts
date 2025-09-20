import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { DocumentSignService } from '../services/document-sign.service'; // Importer le service DocumentSign
import { NotificationService } from '../services/notification.service'; // Import Notification Service
import { FormsModule } from '@angular/forms';
import { StompService } from '@stomp/ng2-stompjs';
@Component({
  selector: 'app-demande',
  imports: [FormsModule],
  standalone: true,
  templateUrl:'./demande.component.html',
  styleUrls: ['./demande.component.css'],
  providers: [NotificationService]
})
export class DemandeComponent implements OnInit {

  isLoggedIn: boolean = false;
  username: string | null = null;
  documentId: number | null = null;
  selectedSigners: number[] = [];
  documentStatus: string = '';
  file: File | null = null;
  notifications: string[] = []; // Define the notifications array

  constructor(
    private router: Router,
    private documentSignService: DocumentSignService,
    private notificationService: NotificationService // Inject the Notification Service
  ) {}

  ngOnInit(): void {
    this.checkLoginStatus();
    this.subscribeToNotifications(); // Subscribe to notifications on component init
  }

  /** Vérifie si l'utilisateur est connecté */
  private checkLoginStatus(): void {
    const token = localStorage.getItem('token');
    const user = localStorage.getItem('username');
    this.isLoggedIn = !!token;
    if (user) this.username = user;

    if (!this.isLoggedIn) {
      this.router.navigate(['/signin']);
    }
  }

  /** Déconnexion */
  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    this.router.navigate(['/signin']);
  }

  /** Sélectionner un fichier à télécharger */
  onFileChange(event: any): void {
    this.file = event.target.files[0];
  }

  /** Télécharge un document et crée un processus de signature */
  uploadDocument(): void {
    if (this.file) {
      this.documentSignService.uploadDocument(this.file).subscribe(response => {
        this.documentId = response.documentId;  // Récupérer l'ID du document téléchargé
        console.log('Document téléchargé avec succès', response);
        this.addNotification('Document uploaded successfully!');
      }, error => {
        console.error('Erreur lors de l\'upload du document', error);
        this.addNotification('Error uploading document!');
      });
    }
  }

  /** Sélectionner des signataires pour un document */
  selectSigners(): void {
    if (this.documentId) {
      this.documentSignService.selectSigners(this.documentId, this.selectedSigners).subscribe(response => {
        console.log('Signataires ajoutés avec succès', response);
        this.addNotification('Signers selected successfully!');
      }, error => {
        console.error('Erreur lors de la sélection des signataires', error);
        this.addNotification('Error selecting signers!');
      });
    }
  }

  /** Signer un document */
  signDocument(): void {
    if (this.documentId) {
      this.documentSignService.signDocument(this.documentId).subscribe(response => {
        console.log('Document signé avec succès', response);
        this.addNotification('Document signed successfully!');
        this.getDocumentStatus();  // Récupérer l'état du processus après la signature
      }, error => {
        console.error('Erreur lors de la signature du document', error);
        this.addNotification('Error signing document!');
      });
    }
  }

  /** Récupérer l'état du processus de signature du document */
  getDocumentStatus(): void {
    if (this.documentId) {
      this.documentSignService.getDocumentStatus(this.documentId).subscribe(response => {
        this.documentStatus = response.status;  // Mettre à jour l'état du processus
        console.log('État du document:', this.documentStatus);
        this.addNotification(`Document status: ${this.documentStatus}`);
      }, error => {
        console.error('Erreur lors de la récupération de l\'état du document', error);
        this.addNotification('Error fetching document status!');
      });
    }
  }

  /** Télécharger le document signé */
  downloadSignedDocument(): void {
    if (this.documentId) {
      this.documentSignService.downloadSignedDocument(this.documentId).subscribe(response => {
        const blob = new Blob([response], { type: 'application/pdf' }); // Exemple pour un PDF
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `document_${this.documentId}.pdf`; // Nom du fichier à télécharger
        link.click();
        console.log('Téléchargement du document signé');
        this.addNotification('Downloading signed document...');
      }, error => {
        console.error('Erreur lors du téléchargement du document signé', error);
        this.addNotification('Error downloading signed document!');
      });
    }
  }

  /** Add notification to the list */
  private addNotification(message: string): void {
    this.notifications.push(message);
  }

  /** Subscribe to notifications */
  private subscribeToNotifications(): void {
    this.notificationService.listenForDocumentUpload().subscribe((document) => {
      this.addNotification(`New document uploaded: ${document.fileName}`);
    });

    this.notificationService.listenForDocumentSigned().subscribe((document) => {
      this.addNotification(`Document signed: ${document.fileName}`);
    });
  }
}
