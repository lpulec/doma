import { Component, computed, inject, input, signal } from '@angular/core';
import { form, FormField, FormRoot, required } from '@angular/forms/signals';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatError, MatFormField, MatSuffix } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Session } from '../../../core/auth/session';
import { GOOGLE_LOGIN_URL, SessionApi } from '../../../core/auth/session-api';
import { startUrl } from '../../../core/auth/start-url';
import { toSubmissionErrors } from '../../../core/http/submission-errors';
import { ErrorState } from '../../../shared/ui/error-state';
import { Logo } from '../../../shared/ui/logo';
import { Skeleton } from '../../../shared/ui/skeleton';
import { WindowWall } from '../ui/window-wall';

@Component({
  selector: 'doma-login',
  imports: [
    ErrorState,
    FormField,
    FormRoot,
    Logo,
    MatButton,
    MatError,
    MatFormField,
    MatIconButton,
    MatInput,
    MatSuffix,
    Skeleton,
    WindowWall,
  ],
  template: `
    <div class="min-h-dvh lg:grid lg:grid-cols-[minmax(0,500px)_1fr]">
      <doma-window-wall class="lg:my-3 lg:ml-3" />
      <main class="mx-auto w-full max-w-[400px] self-center px-5 py-6">
        <doma-logo />
        <h1 class="mt-3 mb-2">Vítejte doma</h1>
        <p class="muted mb-5">Recepty a správa vaší domácnosti na jednom místě.</p>

        @if (chyba() === 'google') {
          <p class="error mb-4" role="alert">
            Přihlášení přes Google se nepodařilo. Zkuste to znovu.
          </p>
        }

        @if (methods.hasValue()) {
          @if (hasPassword()) {
            <form class="grid gap-1" [formRoot]="form">
              <label for="email">E-mail</label>
              <mat-form-field appearance="outline">
                <input
                  matInput
                  id="email"
                  type="email"
                  autocomplete="username"
                  [formField]="form.email"
                />
                <mat-error>{{ form.email().errors()[0]?.message }}</mat-error>
              </mat-form-field>

              <label for="password">Heslo</label>
              <mat-form-field appearance="outline">
                <input
                  matInput
                  id="password"
                  autocomplete="current-password"
                  [type]="passwordVisible() ? 'text' : 'password'"
                  [formField]="form.password"
                />
                <button
                  matIconButton
                  matSuffix
                  type="button"
                  aria-label="Zobrazit heslo"
                  [attr.aria-pressed]="passwordVisible()"
                  (click)="passwordVisible.set(!passwordVisible())"
                >
                  <span class="material-symbols-outlined" aria-hidden="true">{{
                    passwordVisible() ? 'visibility_off' : 'visibility'
                  }}</span>
                </button>
                <mat-error>{{ form.password().errors()[0]?.message }}</mat-error>
              </mat-form-field>

              @if (formError(); as message) {
                <p class="error mb-2" role="alert">{{ message }}</p>
              }
              <button matButton="filled" type="submit" [disabled]="form().submitting()">
                Přihlásit se
              </button>
            </form>
          }
          @if (hasPassword() && hasGoogle()) {
            <p class="or my-4">nebo</p>
          }
          @if (hasGoogle()) {
            @if (!hasPassword()) {
              <p class="mb-4">
                Vyberte si, jak se chcete přihlásit. Samostatná registrace není potřeba a Doma
                neukládá vaše heslo.
              </p>
            }
            <a matButton="outlined" class="w-full" [href]="googleUrl">
              <svg class="google" viewBox="0 0 48 48" width="20" height="20" aria-hidden="true">
                <path
                  fill="#EA4335"
                  d="M24 9.5c3.5 0 6.7 1.2 9.2 3.6l6.900-6.900C35.900 2.400 30.500 0 24 0 14.600 0 6.500 5.400 2.600 13.200l8 6.200C12.400 13.700 17.700 9.500 24 9.500z"
                />
                <path
                  fill="#4285F4"
                  d="M47 24.500c0-1.600-.2-3.100-.4-4.500H24v9h12.900c-.6 3-2.300 5.500-4.800 7.200l7.700 6C44.400 38 47 31.800 47 24.500z"
                />
                <path
                  fill="#FBBC05"
                  d="M10.500 28.600a14.500 14.500 0 0 1 0-9.200l-8-6.200a24 24 0 0 0 0 21.600z"
                />
                <path
                  fill="#34A853"
                  d="M24 48c6.500 0 11.900-2.100 15.900-5.800l-7.700-6c-2.200 1.500-4.900 2.300-8.200 2.300-6.300 0-11.600-4.200-13.500-9.900l-8 6.200C6.500 42.600 14.600 48 24 48z"
                />
              </svg>
              Pokračovat přes Google
            </a>
            <p class="muted mt-4 text-sm">
              Máte pozvánku do domácnosti? Použijte účet se stejným e-mailem, na který pozvánka
              přišla.
            </p>
          }
        } @else if (methods.error()) {
          <doma-error-state title="Přihlášení se nepodařilo načíst" (retry)="methods.reload()" />
        } @else {
          <doma-skeleton class="mb-4 h-13!" />
          <doma-skeleton class="mb-4 h-13!" />
          <doma-skeleton class="h-12!" />
        }
      </main>
    </div>
  `,
  styles: `
    label {
      font-size: 0.875rem;
      font-weight: 600;
    }
    .error {
      color: var(--mat-sys-error);
    }
    .muted {
      color: var(--mat-sys-on-surface-variant);
    }
    .or {
      display: flex;
      align-items: center;
      gap: 12px;
      font-size: 0.875rem;
      color: var(--mat-sys-on-surface-variant);
    }
    .or::before,
    .or::after {
      content: '';
      flex: 1;
      height: 1px;
      background: var(--mat-sys-outline-variant);
    }
    .google {
      display: inline;
      vertical-align: middle;
      margin-inline-end: 4px;
    }
  `,
})
export class Login {
  private readonly api = inject(SessionApi);
  private readonly session = inject(Session);
  private readonly router = inject(Router);

  /** Query parameter set by the server when the Google sign-in fails. */
  readonly chyba = input<string>();

  protected readonly googleUrl = GOOGLE_LOGIN_URL;
  protected readonly methods = this.api.authMethods();
  protected readonly hasPassword = computed(() => this.supports('PASSWORD'));
  protected readonly hasGoogle = computed(() => this.supports('GOOGLE'));
  protected readonly passwordVisible = signal(false);

  private readonly model = signal({ email: '', password: '' });
  protected readonly form = form(
    this.model,
    (path) => {
      required(path.email, { message: 'Vyplňte e-mail.' });
      required(path.password, { message: 'Vyplňte heslo.' });
    },
    {
      submission: {
        action: async (field) => {
          try {
            await firstValueFrom(this.api.login(this.model()));
            await this.router.navigateByUrl(startUrl(await this.session.reload()));
            return undefined;
          } catch (error) {
            return toSubmissionErrors(error, {
              email: field.email,
              password: field.password,
            });
          }
        },
        onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );
  protected readonly formError = computed(
    () =>
      this.form()
        .errors()
        .find(({ message }) => message)?.message,
  );

  private supports(method: 'PASSWORD' | 'GOOGLE'): boolean {
    return this.methods.hasValue() && this.methods.value().methods.includes(method);
  }
}
