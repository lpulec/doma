import type { components } from '../src/app/core/api/schema.ts';

type Problem = components['schemas']['Problem'];
export type FieldError = components['schemas']['FieldError'];
export type Body = Record<string, unknown>;

export interface Reply {
  readonly status: number;
  readonly body?: unknown;
  readonly headers?: Record<string, string>;
}

export class ProblemError extends Error {
  readonly problem: Problem;

  constructor(status: number, code: Problem['code'], errors?: FieldError[]) {
    super(code);
    this.problem = { title: code, status, code, ...(errors ? { errors } : {}) };
  }
}

export const notFound = () => new ProblemError(404, 'NOT_FOUND');
export const conflict = (code: Problem['code']) => new ProblemError(409, code);

export const text = (value: unknown): string => (typeof value === 'string' ? value.trim() : '');

export function textError(field: string, value: string, max = 100): FieldError[] {
  if (value === '') {
    return [{ field, code: 'REQUIRED' }];
  }
  return value.length > max ? [{ field, code: 'TOO_LONG' }] : [];
}

export function failOn(errors: FieldError[]): void {
  if (errors.length > 0) {
    throw new ProblemError(400, 'VALIDATION_FAILED', errors);
  }
}
