import { Component, computed, inject, signal } from '@angular/core';
import { form, FormField, FormRoot, maxLength, required } from '@angular/forms/signals';
import { MatButton } from '@angular/material/button';
import { MatError, MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Session } from '../../../core/auth/session';
import { startUrl } from '../../../core/auth/start-url';
import { toSubmissionErrors } from '../../../core/http/submission-errors';
import { HouseholdApi } from '../data/household-api';

@Component({
  selector: 'doma-create-household',
  imports: [FormField, FormRoot, MatButton, MatError, MatFormField, MatInput],
  template: `
    <h1>Založte si domácnost</h1>
    <p class="intro mt-2 mb-6">Budete jejím správcem a přidáte do ní ostatní členy.</p>
    <form class="grid gap-1" [formRoot]="form">
      <label for="name">Název domácnosti</label>
      <mat-form-field appearance="outline">
        <input matInput id="name" autocomplete="off" [formField]="form.name" />
        <mat-error>{{ form.name().errors()[0]?.message }}</mat-error>
      </mat-form-field>

      <label for="founderName">Vaše jméno</label>
      <mat-form-field appearance="outline">
        <input matInput id="founderName" autocomplete="name" [formField]="form.founderName" />
        <mat-error>{{ form.founderName().errors()[0]?.message }}</mat-error>
      </mat-form-field>

      @if (formError(); as message) {
        <p class="error mb-2" role="alert">{{ message }}</p>
      }
      <button matButton="filled" type="submit" [disabled]="form().submitting()">
        Založit domácnost
      </button>
    </form>
  `,
  styles: `
    .intro {
      color: var(--mat-sys-on-surface-variant);
    }
    label {
      font-size: 0.875rem;
      font-weight: 600;
    }
    .error {
      color: var(--mat-sys-error);
    }
  `,
})
export class CreateHousehold {
  private readonly api = inject(HouseholdApi);
  private readonly session = inject(Session);
  private readonly router = inject(Router);

  private readonly model = signal({ name: '', founderName: '' });
  protected readonly form = form(
    this.model,
    (path) => {
      required(path.name, { message: 'Vyplňte název domácnosti.' });
      maxLength(path.name, 100, { message: 'Název může mít nejvýše 100 znaků.' });
      required(path.founderName, { message: 'Vyplňte své jméno.' });
      maxLength(path.founderName, 100, { message: 'Jméno může mít nejvýše 100 znaků.' });
    },
    {
      submission: {
        action: async (field) => {
          try {
            await firstValueFrom(this.api.create(this.model()));
            await this.router.navigateByUrl(startUrl(await this.session.reload()));
            return undefined;
          } catch (error) {
            return toSubmissionErrors(error, {
              name: field.name,
              founderName: field.founderName,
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
}
