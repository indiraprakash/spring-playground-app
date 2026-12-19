import { Component, OnInit, inject, signal } from '@angular/core';
import { AuthService } from './auth.service';
import { Customer, CustomerService } from './customer.service';
import { switchMap } from 'rxjs';

@Component({
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly customerService = inject(CustomerService);

  protected readonly authenticated = signal(false);
  protected readonly checkingSession = signal(true);
  protected readonly customers = signal<Customer[]>([]);
  protected readonly loading = signal(false);
  protected readonly hasLoaded = signal(false);
  protected readonly errorMessage = signal('');

  ngOnInit(): void {
    this.authService.initializeCsrfCookie().pipe(
      switchMap(() => this.authService.getSession()),
    ).subscribe({
      next: (session) => {
        this.authenticated.set(session.authenticated);
        this.checkingSession.set(false);
        if (session.authenticated) {
          this.loadCustomers();
        } else {
          this.authService.redirectToLogin();
        }
      },
      error: () => {
        this.checkingSession.set(false);
        this.errorMessage.set('Unable to check sign-in status. Please reload and try again.');
      },
    });
  }

  protected signOut(): void {
    this.authService.logout().subscribe({
      next: () => {
        this.authenticated.set(false);
        this.customers.set([]);
        this.hasLoaded.set(false);
      },
      error: () => {
        this.errorMessage.set('Unable to sign out. Please try again.');
      },
    });
  }

  private loadCustomers(): void {
    this.loading.set(true);
    this.errorMessage.set('');
    this.customerService.getCustomers().subscribe({
      next: (customers) => {
        this.customers.set(customers);
        this.loading.set(false);
        this.hasLoaded.set(true);
      },
      error: (error: { status?: number }) => {
        this.customers.set([]);
        this.loading.set(false);
        if (error.status === 401) {
          this.authenticated.set(false);
          this.errorMessage.set('Your session has expired. Please sign in again.');
        } else if (error.status === 403) {
          this.errorMessage.set('Your account is not authorized to view customer records.');
        } else {
          this.errorMessage.set('Customer records could not be loaded. Check the connection and try again.');
        }
      },
    });
  }
}
