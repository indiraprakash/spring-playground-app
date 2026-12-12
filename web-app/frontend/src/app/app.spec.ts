import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { App } from './app';
import { AuthService } from './auth.service';
import { CustomerService } from './customer.service';

describe('App', () => {
  let authService: jasmine.SpyObj<AuthService>;
  let customerService: jasmine.SpyObj<CustomerService>;

  beforeEach(async () => {
    authService = jasmine.createSpyObj<AuthService>(
      'AuthService',
      ['initializeCsrfCookie', 'getSession', 'logout'],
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

  it('should show sign-in without exposing token details when unauthenticated', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector('h1')?.textContent).toContain('Customers');
    expect(compiled.querySelector('a[href="/oauth2/authorization/oidc"]')?.textContent)
      .toContain('Sign in');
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
