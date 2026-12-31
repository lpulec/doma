import { Component, computed, input, linkedSignal, output } from '@angular/core';
import { email, form, FormField, FormRoot, maxLength, required } from '@angular/forms/signals';
import { MatButton } from '@angular/material/button';
import { MatButtonToggle, MatButtonToggleGroup } from '@angular/material/button-toggle';
import { MatError, MatFormField, MatHint } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { toSubmissionErrors } from '../../../core/http/submission-errors';
import { Member, MemberRequest } from '../data/household-api';

/** Adds or edits a member. Closes itself once `save` succeeds, otherwise shows the errors. */
@Component({
  selector: 'doma-member-form',
  imports: [
    FormField,
    FormRoot,
    MatButton,
    MatButtonToggle,
    MatButtonToggleGroup,
    MatError,
    MatFormField,
    MatHint,
    MatInput,
  ],
  template: `
    <h2>{{ title() }}</h2>
    <form [formRoot]="form">
      <mat-button-toggle-group aria-label="Typ člena" [formField]="form.type">
        <mat-button-toggle value="ADULT">Dospělý</mat-button-toggle>
        <mat-button-toggle value="CHILD">Dítě</mat-button-toggle>
      </mat-button-toggle-group>

      <label for="memberName">Jméno</label>
      <mat-form-field appearance="outline">
        <input matInput id="memberName" autocomplete="off" [formField]="form.name" />
        <mat-error>{{ form.name().errors()[0]?.message }}</mat-error>
      </mat-form-field>

      <label for="memberEmail">
        E-mail pro přihlášení
        @if (isChild()) {
          <span class="optional">(nepovinný)</span>
        }
      </label>
      <mat-form-field appearance="outline" subscriptSizing="dynamic">
        <input matInput id="memberEmail" type="email" autocomplete="off" [formField]="form.email" />
        <mat-hint>{{ emailHint() }}</mat-hint>
        <mat-error>{{ form.email().errors()[0]?.message }}</mat-error>
      </mat-form-field>

      @if (!isChild()) {
        <span class="label" id="roleLabel">Role</span>
        <mat-button-toggle-group aria-labelledby="roleLabel" [formField]="form.role">
          <mat-button-toggle value="MEMBER">Člen</mat-button-toggle>
          <mat-button-toggle value="ADMIN">Správce</mat-button-toggle>
        </mat-button-toggle-group>
      }

      @if (formError(); as message) {
        <p class="error" role="alert">{{ message }}</p>
      }
      <div class="actions">
        <button matButton type="button" (click)="closed.emit()">Zrušit</button>
        <button matButton="filled" type="submit" [disabled]="form().submitting()">
          {{ member() ? 'Uložit' : 'Přidat člena' }}
        </button>
      </div>
    </form>
  `,
  styles: `
    :host {
      display: block;
      padding: 24px 20px;
    }
    h2 {
      margin-bottom: 16px;
      font-size: 1.375rem;
      font-weight: 700;
      letter-spacing: -0.01em;
    }
    form {
      display: grid;
      gap: 4px;
    }
    label,
    .label {
      margin-top: 12px;
      font-size: 0.875rem;
      font-weight: 600;
    }
    .optional {
      font-weight: 400;
      color: var(--mat-sys-on-surface-variant);
    }
    mat-button-toggle-group {
      padding: 4px;
      border: 0;
      background: var(--mat-sys-surface-container-high);
    }
    mat-button-toggle {
      flex: 1;
      border-radius: 12px;
      font-weight: 600;
    }
    .error {
      margin-top: 12px;
      color: var(--mat-sys-error);
    }
    .actions {
      display: grid;
      grid-template-columns: auto 1fr;
      gap: 8px;
      margin-top: 20px;
    }
  `,
})
export class MemberForm {
  /** The edited member, none when adding a new one. */
  readonly member = input<Member>();
  readonly save = input.required<(request: MemberRequest) => Promise<void>>();
  readonly closed = output();

  private readonly model = linkedSignal(() => {
    const { type, name, email: address, role } = this.member() ?? {};
    return {
      type: type ?? 'ADULT',
      name: name ?? '',
      email: address ?? '',
      role: role ?? 'MEMBER',
    };
  });
  protected readonly form = form(
    this.model,
    (path) => {
      required(path.name, { message: 'Vyplňte jméno.' });
      maxLength(path.name, 100, { message: 'Jméno může mít nejvýše 100 znaků.' });
      required(path.email, {
        message: 'Dospělý se přihlašuje e-mailem, vyplňte ho.',
        when: ({ valueOf }) => valueOf(path.type) === 'ADULT',
      });
      email(path.email, { message: 'Zadejte platný e-mail.' });
      maxLength(path.email, 254, { message: 'E-mail je příliš dlouhý.' });
    },
    {
      submission: {
        action: async (field) => {
          try {
            await this.save()(this.toRequest());
            this.closed.emit();
            return undefined;
          } catch (error) {
            return toSubmissionErrors(error, { name: field.name, email: field.email });
          }
        },
        onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  protected readonly title = computed(() => (this.member() ? 'Upravit člena' : 'Přidat člena'));
  protected readonly isChild = computed(() => this.model().type === 'CHILD');
  protected readonly emailHint = computed(() => {
    const member = this.member();
    const changed = this.model().email.trim().toLowerCase() !== (member?.email ?? '');
    if (member?.access === 'ACCEPTED') {
      return changed ? 'Člen ztratí přístup, dokud nepřijme pozvánku na nový e-mail.' : '';
    }
    return 'Pozvánku uvidí po přihlášení tímto e-mailem.';
  });
  protected readonly formError = computed(
    () =>
      this.form()
        .errors()
        .find(({ message }) => message)?.message,
  );

  private toRequest(): MemberRequest {
    const { type, name, email: address, role } = this.model();
    return {
      type,
      name: name.trim(),
      role: type === 'CHILD' ? 'MEMBER' : role,
      ...(address.trim() ? { email: address.trim() } : {}),
    };
  }
}
