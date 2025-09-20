import { DocumentComponent } from './document/document.component';
import { SigninComponent } from './signin/signin.component';
import { SignupComponent } from './signup/signup.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import{ SignatureComponent } from './signature/signature.component';
import { AuthentificationComponent } from './authentification/authentification.component';
import { DemandeComponent } from './demande/demande.component';
import { SignatureAiComponent } from './signature-ai/signature-ai.component';

import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: 'signin', component: SigninComponent },
  { path: 'dashboard', component: DashboardComponent},

  {path: 'signup', component: SignupComponent},
  {path: 'signature', component: SignatureComponent},
  {path: 'document', component: DocumentComponent},
  {path: 'authentification', component: AuthentificationComponent},
  {path: 'demande', component: DemandeComponent},
  {path: 'signature-ai', component: SignatureAiComponent },
];
