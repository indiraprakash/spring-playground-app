import { Component, OnInit, inject } from '@angular/core';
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

  protected authenticated = false;
  protected checkingSession = true;
  protected customers: Customer[] = [];
  protected loading = false;
  protected hasLoaded = false;
  protected errorMessage = '';

  ngOnInit(): void {
    this.authService.initializeCsrfCookie().pipe(
      switchMap(() => this.authService.getSession()),
    ).subscribe({
      next: (session) => {
        this.authenticated = session.authenticated;
        this.checkingSession = false;
        if (this.authenticated) {
          this.loadCustomers();
        } else {
          this.authService.redirectToLogin();
        }
      },
      error: () => {
        this.checkingSession = false;
        this.errorMessage = 'Unable to check sign-in status. Please reload and try again.';
      },
    });
  }

  protected signOut(): void {
    this.authService.logout().subscribe({
      next: () => {
        this.authenticated = false;
        this.customers = [];
        this.hasLoaded = false;
      },
      error: () => {
        this.errorMessage = 'Unable to sign out. Please try again.';
      },
    });
  }

  private loadCustomers(): void {
    this.loading = true;
    this.errorMessage = '';
    this.customerService.getCustomers().subscribe({
      next: (customers) => {
        this.customers = customers;
        this.loading = false;
        this.hasLoaded = true;
      },
      error: (error: { status?: number }) => {
        this.customers = [];
        this.loading = false;
        if (error.status === 401) {
          this.authenticated = false;
          this.errorMessage = 'Your session has expired. Please sign in again.';
        } else if (error.status === 403) {
          this.errorMessage = 'Your account is not authorized to view customer records.';
        } else {
          this.errorMessage = 'Customer records could not be loaded. Check the connection and try again.';
        }
      },
    });
  }
}
