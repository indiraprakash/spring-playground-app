import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { AuthService } from './auth.service';
import { Customer, CustomerService } from './customer.service';
import { Subscription, switchMap } from 'rxjs';

@Component({
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrl: './app.css',
  imports: [FormsModule],
})
export class App implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly customerService = inject(CustomerService);
  private readonly destroyRef = inject(DestroyRef);
  private customerEventsSubscription?: Subscription;

  protected readonly authenticated = signal(false);
  protected readonly checkingSession = signal(true);
  protected readonly customers = signal<Customer[]>([]);
  protected readonly loading = signal(false);
  protected readonly hasLoaded = signal(false);
  protected readonly errorMessage = signal('');
  protected readonly savingCustomer = signal(false);
  protected readonly createErrorMessage = signal('');
  protected readonly createSuccessMessage = signal('');

  ngOnInit(): void {
    this.authService.initializeCsrfCookie().pipe(
      switchMap(() => this.authService.getSession()),
    ).subscribe({
      next: (session) => {
        this.authenticated.set(session.authenticated);
        this.checkingSession.set(false);
        if (session.authenticated) {
          this.customerEventsSubscription = this.customerService.watchCustomerChanges().pipe(
            takeUntilDestroyed(this.destroyRef),
          ).subscribe(() => this.loadCustomers());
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
        this.customerEventsSubscription?.unsubscribe();
        this.authenticated.set(false);
        this.customers.set([]);
        this.hasLoaded.set(false);
        this.createSuccessMessage.set('');
      },
      error: () => {
        this.errorMessage.set('Unable to sign out. Please try again.');
      },
    });
  }

  protected createCustomer(name: string, email: string, form: HTMLFormElement): void {
    this.savingCustomer.set(true);
    this.createErrorMessage.set('');
    this.createSuccessMessage.set('');
    this.customerService.createCustomer(
      name.trim(),
      email.trim(),
    ).subscribe({
      next: (customer) => {
        form.reset();
        this.savingCustomer.set(false);
        this.createSuccessMessage.set(`Customer #${customer.id} was added.`);
        this.loadCustomers();
      },
      error: (error: { status?: number }) => {
        this.savingCustomer.set(false);
        if (error.status === 401) {
          this.authenticated.set(false);
          this.errorMessage.set('Your session has expired. Please sign in again.');
        } else if (error.status === 403) {
          this.createErrorMessage.set('Your account is not authorized to add customers.');
        } else {
          this.createErrorMessage.set('Customer could not be saved. Check the details and try again.');
        }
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
          this.customerEventsSubscription?.unsubscribe();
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
