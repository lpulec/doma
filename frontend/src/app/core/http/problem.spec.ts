import { HttpErrorResponse } from '@angular/common/http';
import { isCommonError, problemText } from './problem';

const failure = (status: number, code?: string) =>
  new HttpErrorResponse({ status, error: code ? { title: code, status, code } : null });

describe('problem', () => {
  it('translates a known code', () => {
    expect(problemText(failure(409, 'EMAIL_ALREADY_USED'))).toContain('e-mail');
    expect(problemText(failure(409, 'LAST_ADMIN'))).toContain('správce');
  });

  it('falls back for an unknown code or a missing body', () => {
    const fallback = 'Něco se pokazilo. Zkuste to znovu.';
    expect(problemText(failure(418, 'TEAPOT'))).toBe(fallback);
    expect(problemText(failure(502))).toBe(fallback);
  });

  it('explains an unreachable server', () => {
    expect(problemText(failure(0))).toContain('není dostupný');
  });

  it('leaves business errors to the caller', () => {
    expect(isCommonError(failure(409, 'LAST_ADMIN'))).toBe(false);
    expect(isCommonError(failure(401, 'INVALID_CREDENTIALS'))).toBe(false);
    expect(isCommonError(failure(401, 'UNAUTHENTICATED'))).toBe(true);
    expect(isCommonError(failure(403, 'FORBIDDEN'))).toBe(true);
    expect(isCommonError(failure(500, 'INTERNAL_ERROR'))).toBe(true);
  });
});
