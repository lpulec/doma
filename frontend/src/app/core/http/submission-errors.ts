import { FieldTree, ValidationError } from '@angular/forms/signals';
import { fieldErrorText, isCommonError, problemText, toProblem } from './problem';

type SubmissionError = ValidationError.WithOptionalFieldTree;

/**
 * Turns a failed request into form errors. Errors without a matching field belong to the whole form.
 * A result is never empty, so the form knows the submission failed.
 */
export function toSubmissionErrors(
  error: unknown,
  fields: Readonly<Record<string, FieldTree<unknown>>>,
): SubmissionError[] {
  if (isCommonError(error)) {
    return [{ kind: 'server' }];
  }
  const problem = toProblem(error);
  if (problem?.code === 'EMAIL_ALREADY_USED' && fields['email']) {
    return [{ kind: 'server', message: problemText(error), fieldTree: fields['email'] }];
  }
  const fieldErrors = (problem?.errors ?? [])
    .filter(({ field }) => fields[field])
    .map(({ field, code }) => ({
      kind: 'server',
      message: fieldErrorText(code),
      fieldTree: fields[field],
    }));
  return fieldErrors.length > 0 ? fieldErrors : [{ kind: 'server', message: problemText(error) }];
}
