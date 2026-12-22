import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface Customer {
  id: number;
  name: string;
  email: string;
}

export interface CreatedCustomer {
  id: number;
}

@Injectable({ providedIn: 'root' })
export class CustomerService {
  private readonly http = inject(HttpClient);

  getCustomers(): Observable<Customer[]> {
    return this.http.get<Customer[]>('/api/customers');
  }

  createCustomer(name: string, email: string): Observable<CreatedCustomer> {
    return this.http.post<CreatedCustomer>('/api/customers', { name, email });
  }

  watchCustomerChanges(): Observable<void> {
    return new Observable<void>((subscriber) => {
      const eventSource = new EventSource('/api/customers/events');
      const onCustomerChanged = () => subscriber.next();
      eventSource.addEventListener('customer-changed', onCustomerChanged);

      return () => {
        eventSource.removeEventListener('customer-changed', onCustomerChanged);
        eventSource.close();
      };
    });
  }
}
