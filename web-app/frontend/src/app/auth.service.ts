import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface SessionStatus {
  authenticated: boolean;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  initializeCsrfCookie(): Observable<void> {
    return this.http.get<void>('/api/auth/csrf');
  }

  getSession(): Observable<SessionStatus> {
    return this.http.get<SessionStatus>('/api/auth/session');
  }

  redirectToLogin(): void {
    window.location.assign('/oauth2/authorization/oidc');
  }

  logout(): Observable<void> {
    return this.http.post<void>('/logout', null);
  }
}
