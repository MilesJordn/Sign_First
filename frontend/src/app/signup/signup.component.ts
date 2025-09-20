import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule, AbstractControl, ValidatorFn } from '@angular/forms';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { finalize } from 'rxjs/operators';
import { AuthService, UserDTO } from '../services/auth.service';

@Component({
  selector: 'app-signup',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './signup.component.html',
  styleUrls: ['./signup.component.css']
})
export class SignupComponent implements OnInit {

  signupForm!: FormGroup;
  loading = false;
  errorMessage = '';
  successMessage = '';

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.signupForm = this.fb.group(
      {
        username: ['', [Validators.required, Validators.minLength(2)]], // ← 'username' (pas 'name')
        email: ['', [Validators.required, Validators.email]],
        poste: [''],                         // optionnel
        role: ['USER'],                      // valeur par défaut
        password: ['', [Validators.required, Validators.minLength(6)]],
        confirmPassword: ['', [Validators.required]],
      },
      { validators: this.passwordsMatchValidator('password', 'confirmPassword') }
    );
  }

  get f() {
    return this.signupForm.controls;
  }

  /** Valide que password === confirmPassword (sans setErrors manuel) */
  private passwordsMatchValidator(passwordKey: string, confirmKey: string): ValidatorFn {
    return (group: AbstractControl) => {
      const pass = group.get(passwordKey)?.value;
      const confirm = group.get(confirmKey)?.value;
      return pass && confirm && pass !== confirm ? { mismatch: true } : null;
    };
  }

  onSubmit(): void {
    this.errorMessage = '';
    this.successMessage = '';

    if (this.signupForm.invalid) {
      this.signupForm.markAllAsTouched();
      return;
    }

    this.loading = true;

    const payload: UserDTO = {
      username: this.f['username'].value?.trim(),
      email: this.f['email'].value?.trim(),
      password: this.f['password'].value,
      role: (this.f['role'].value || 'USER').toString().trim(),
      // @ts-ignore - on a étendu UserDTO pour inclure poste? (cf. service)
      poste: this.f['poste'].value?.trim()
    } as any;

    this.authService.signup(payload)
      .pipe(finalize(() => { this.loading = false; }))
      .subscribe({
        next: () => {
          this.successMessage = 'Inscription réussie ! Vous pouvez maintenant vous connecter.';
          this.signupForm.reset({ role: 'USER' });
          this.router.navigate(['/signin']);
        },
        error: (err: any) => {
          // l’AuthService renvoie new Error(message)
          this.errorMessage = err?.message || 'Une erreur est survenue. Veuillez réessayer plus tard.';
        }
      });
  }
}
