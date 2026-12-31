import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { Session } from '../auth/session';
import { problemInterceptor } from './problem-interceptor';

describe('problemInterceptor', () => {
  const open = vi.fn();
  const navigateByUrl = vi.fn().mockResolvedValue(true);

  function fail(method: string, url: string, status: number, code: string): void {
    TestBed.inject(HttpClient)
      .request(method, url)
      .subscribe({ error: () => undefined });
    TestBed.inject(HttpTestingController)
      .expectOne(url)
      .flush({ title: code, status, code }, { status, statusText: code });
  }

  beforeEach(() => {
    vi.clearAllMocks();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([problemInterceptor])),
        provideHttpClientTesting(),
        { provide: MatSnackBar, useValue: { open } },
        { provide: Router, useValue: { navigateByUrl } },
      ],
    });
  });

  it('sends an expired session to the sign-in page', () => {
    fail('GET', '/api/households/1', 401, 'UNAUTHENTICATED');
    expect(navigateByUrl).toHaveBeenCalledWith('/prihlaseni');
    expect(TestBed.inject(Session).user()).toBeNull();
  });

  it('ignores 401 of the user check and of a wrong password', () => {
    fail('GET', '/api/me', 401, 'UNAUTHENTICATED');
    fail('POST', '/api/auth/login', 401, 'INVALID_CREDENTIALS');
    expect(navigateByUrl).not.toHaveBeenCalled();
    expect(open).not.toHaveBeenCalled();
  });

  it('announces a failed write but not a failed read', () => {
    fail('GET', '/api/households/1', 500, 'INTERNAL_ERROR');
    expect(open).not.toHaveBeenCalled();
    fail('POST', '/api/households/1/members', 403, 'FORBIDDEN');
    expect(open).toHaveBeenCalledOnce();
  });
});
