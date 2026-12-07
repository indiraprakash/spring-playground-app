import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Customer, CustomerService } from './customer.service';

@Component({
  selector: 'app-root',
  imports: [FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnInit {
  private readonly customerService = inject(CustomerService);

  protected accessToken = 'dev-token';
  protected customers: Customer[] = [];
  protected loading = false;
  protected errorMessage = '';

  ngOnInit(): void {
    this.loadCustomers();
  }

  protected loadCustomers(): void {
    const token = this.accessToken.trim();
    if (!token) {
      this.errorMessage = 'Enter an access token to load customers.';
      this.customers = [];
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.customerService.getCustomers(token).subscribe({
      next: (customers) => {
        this.customers = customers;
        this.loading = false;
      },
      error: (error: { status?: number }) => {
        this.customers = [];
        this.loading = false;
        if (error.status === 401) {
          this.errorMessage = 'Your access token is missing or invalid. Check it and try again.';
        } else if (error.status === 403) {
          this.errorMessage = 'Your access token needs the customers.read scope.';
        } else {
          this.errorMessage = 'Customers could not be loaded. Check the connection and try again.';
        }
      },
    });
  }
}
