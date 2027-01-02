import { HttpErrorResponse } from '@angular/common/http';
import { components } from '../api/schema';

export type Problem = components['schemas']['Problem'];
export type ProblemCode = components['schemas']['ProblemCode'];
export type FieldErrorCode = components['schemas']['FieldErrorCode'];

const PROBLEM_TEXTS: Record<ProblemCode, string> = {
  VALIDATION_FAILED: 'Zkontrolujte zadané údaje.',
  UNAUTHENTICATED: 'Přihlášení vypršelo. Přihlaste se znovu.',
  INVALID_CREDENTIALS: 'Nesprávný e-mail nebo heslo.',
  FORBIDDEN: 'Na tuhle akci nemáte oprávnění.',
  NOT_FOUND: 'Záznam už neexistuje.',
  EMAIL_ALREADY_USED: 'Tento e-mail už má jiný člen domácnosti.',
  LAST_ADMIN: 'Domácnost musí mít aspoň jednoho správce. Nejdřív nastavte správcem někoho dalšího.',
  ALREADY_IN_HOUSEHOLD: 'Už patříte do jiné domácnosti.',
  CONCURRENT_CHANGE: 'Někdo jiný právě uložil změnu. Zkuste to znovu.',
  INTERNAL_ERROR: 'Něco se pokazilo. Zkuste to znovu.',
};

const FIELD_TEXTS: Record<FieldErrorCode, string> = {
  REQUIRED: 'Vyplňte toto pole.',
  TOO_LONG: 'Text je příliš dlouhý.',
  INVALID_EMAIL: 'Zadejte platný e-mail.',
  CHILD_CANNOT_BE_ADMIN: 'Dítě nemůže být správcem.',
  INVALID: 'Neplatná hodnota.',
};

const OFFLINE_TEXT = 'Server není dostupný. Zkontrolujte připojení.';

export function toProblem(error: unknown): Problem | undefined {
  const body: unknown = error instanceof HttpErrorResponse ? error.error : undefined;
  return typeof body === 'object' && body !== null && 'code' in body
    ? (body as Problem)
    : undefined;
}

export function problemText(error: unknown): string {
  if (error instanceof HttpErrorResponse && error.status === 0) {
    return OFFLINE_TEXT;
  }
  const code = toProblem(error)?.code;
  return (code && PROBLEM_TEXTS[code]) ?? PROBLEM_TEXTS.INTERNAL_ERROR;
}

export const fieldErrorText = (code: FieldErrorCode): string =>
  FIELD_TEXTS[code] ?? FIELD_TEXTS.INVALID;

/** Errors every write shares. The interceptor announces them, so callers stay silent. */
export function isCommonError(error: unknown): boolean {
  return (
    error instanceof HttpErrorResponse &&
    (error.status === 0 ||
      error.status === 403 ||
      error.status >= 500 ||
      toProblem(error)?.code === 'UNAUTHENTICATED')
  );
}
