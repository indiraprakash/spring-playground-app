import { TestBed } from '@angular/core/testing';
import { App } from './app';
import { CustomerService } from './customer.service';
import { of } from 'rxjs';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        {
          provide: CustomerService,
          useValue: {
            getCustomers: () =>
              of([{ id: 1, name: 'Alice Example', email: 'alice@example.com' }]),
          },
        },
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('should render the customer directory', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain('Customers');
    expect(compiled.textContent).toContain('Alice Example');
    expect(compiled.querySelector('a[href="mailto:alice@example.com"]')?.textContent)
      .toContain('alice@example.com');
  });
});
