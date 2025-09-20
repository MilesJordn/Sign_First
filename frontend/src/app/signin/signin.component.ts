import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { AuthService, UserDTO } from '../services/auth.service';

@Component({
  selector: 'app-signin',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './signin.component.html',
  styleUrls: ['./signin.component.css']
})
export class SigninComponent implements OnInit {

  signinForm!: FormGroup;
  loading = false;
  errorMessage = '';
  successMessage = '';

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router
  ) {}


  ngOnInit(): void {
    this.signinForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]]
    });
  }

  get f() {
    return this.signinForm.controls;
  }

  onSubmit(): void {
    if (this.signinForm.invalid) {
      this.errorMessage = 'Please fill in all required fields correctly.';
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    const user: UserDTO = {
      email: this.f['email'].value,
      password: this.f['password'].value
    };

    this.authService.signin(user).subscribe({
      next: (token: string) => {
        this.loading = false;
        if (token) {
          // Stockage du token et de l’username
          localStorage.setItem('token', token);
          localStorage.setItem('username', user.email); // ou user.username si dispo
          this.successMessage = 'Login successful!';
          this.router.navigate(['/dashboard']); // redirection vers dashboard
        } else {
          this.errorMessage = 'Login failed. Please try again.';
        }
      },
      error: (err: any) => {
        this.loading = false;
        this.errorMessage = err.message || 'An unexpected error occurred';
      }
    });
  }

  showPassword = false;

  // ... tes autres props/méthodes (signinForm, onSubmit, getter f, etc.)

  // (optionnel) méthode pour le bouton œil
  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

}
