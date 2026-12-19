import { TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { App } from './app';
import { AuthService } from './auth.service';
import { CustomerService } from './customer.service';

describe('App', () => {
  let authService: jasmine.SpyObj<AuthService>;
  let customerService: jasmine.SpyObj<CustomerService>;

  beforeEach(async () => {
    authService = jasmine.createSpyObj<AuthService>(
      'AuthService',
      ['initializeCsrfCookie', 'getSession', 'redirectToLogin', 'logout'],
    );
    authService.initializeCsrfCookie.and.returnValue(of(undefined));
    authService.getSession.and.returnValue(of({ authenticated: false }));
    authService.logout.and.returnValue(of(undefined));

    customerService = jasmine.createSpyObj<CustomerService>(
      'CustomerService',
      ['getCustomers'],
    );
    customerService.getCustomers.and.returnValue(
      of([{ id: 1, name: 'Alice Example', email: 'alice@example.com' }]),
    );

    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        { provide: AuthService, useValue: authService },
        { provide: CustomerService, useValue: customerService },
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should start OIDC login when the session is unauthenticated', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;

    expect(authService.redirectToLogin).toHaveBeenCalled();
    expect(compiled.querySelector('h1')?.textContent).toContain('Customers');
    expect(compiled.textContent?.toLowerCase()).not.toContain('token');
    expect(customerService.getCustomers).not.toHaveBeenCalled();
  });

  it('should load customer records for an authenticated session', () => {
    authService.getSession.and.returnValue(of({ authenticated: true }));

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;

    expect(customerService.getCustomers).toHaveBeenCalled();
    expect(compiled.textContent).toContain('Alice Example');
    expect(compiled.querySelector('a[href="mailto:alice@example.com"]')?.textContent)
      .toContain('alice@example.com');
  });

  it('should render customer records when asynchronous requests complete', async () => {
    const session = new Subject<{ authenticated: boolean }>();
    const customers = new Subject<{ id: number; name: string; email: string }[]>();
    authService.getSession.and.returnValue(session);
    customerService.getCustomers.and.returnValue(customers);

    const fixture = TestBed.createComponent(App);
    fixture.autoDetectChanges();
    session.next({ authenticated: true });
    customers.next([{ id: 1, name: 'Alice Example', email: 'alice@example.com' }]);
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Alice Example');
    expect(compiled.textContent).not.toContain('Checking your sign-in status');
  });

  it('should sign out and return to the sign-in screen', () => {
    authService.getSession.and.returnValue(of({ authenticated: true }));

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    compiled.querySelector<HTMLButtonElement>('button')?.click();
    fixture.detectChanges();

    expect(authService.logout).toHaveBeenCalled();
    expect(compiled.querySelector('a[href="/oauth2/authorization/oidc"]')).not.toBeNull();
  });

  it('should return to sign-in when the session expires', () => {
    authService.getSession.and.returnValue(of({ authenticated: true }));
    customerService.getCustomers.and.returnValue(throwError(() => ({ status: 401 })));

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector('a[href="/oauth2/authorization/oidc"]')).not.toBeNull();
    expect(compiled.textContent).toContain('Your session has expired');
  });
});
