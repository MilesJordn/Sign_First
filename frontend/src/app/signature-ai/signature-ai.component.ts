import { Component } from '@angular/core';
import { CommonModule, DecimalPipe } from '@angular/common';
import { SignatureAiService, SignatureAIResult } from '../services/signature-ai.service';

@Component({
  selector: 'app-signature-ai',
  standalone: true, // <-- important if standalone
  imports: [CommonModule, DecimalPipe], // ✅ include DecimalPipe
  templateUrl: './signature-ai.component.html',
  styleUrls: ['./signature-ai.component.css']
})
export class SignatureAiComponent {
  selectedFile: File | null = null;
  result: SignatureAIResult | null = null;

  constructor(private signatureAiService: SignatureAiService) {}

  onFileSelected(event: Event) {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.selectedFile = input.files[0];
    }
  }

  verifySignature() {
    if (this.selectedFile) {
      const userId = 1; // test userId

      this.signatureAiService.verifySignature(this.selectedFile, userId)
        .subscribe({
          next: (res) => this.result = res,
          error: (err) => console.error('Verification failed:', err)
        });
    }
  }
}
