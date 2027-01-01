import {
  Component,
  computed,
  ElementRef,
  input,
  model,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { FormValueControl, ValidationError } from '@angular/forms/signals';
import { MatAutocomplete, MatAutocompleteTrigger } from '@angular/material/autocomplete';
import { MatChipGrid, MatChipInput, MatChipRemove, MatChipRow } from '@angular/material/chips';
import { MatFormField } from '@angular/material/form-field';
import { MatOption } from '@angular/material/select';

const lower = (text: string): string => text.toLocaleLowerCase('cs');

/** Optional labels. Known ones are offered, any other can be typed and ended with Enter or a comma. */
@Component({
  selector: 'doma-label-input',
  imports: [
    MatAutocomplete,
    MatAutocompleteTrigger,
    MatChipGrid,
    MatChipInput,
    MatChipRemove,
    MatChipRow,
    MatFormField,
    MatOption,
  ],
  template: `
    <mat-form-field
      class="w-full"
      appearance="outline"
      subscriptSizing="dynamic"
      (keydown.enter)="finish($event)"
    >
      <mat-chip-grid #grid aria-label="Vybrané štítky">
        @for (label of value(); track label) {
          <mat-chip-row (removed)="remove(label)">
            {{ label }}
            <button matChipRemove type="button" [attr.aria-label]="'Odebrat štítek ' + label">
              <span class="material-symbols-outlined" aria-hidden="true">close</span>
            </button>
          </mat-chip-row>
        }
        <input
          #field
          autocomplete="off"
          enterkeyhint="done"
          [id]="inputId()"
          [attr.maxlength]="maxLabelLength()"
          [attr.aria-describedby]="inputId() + 'Hint'"
          [matChipInputFor]="grid"
          [matChipInputSeparatorKeyCodes]="[]"
          [matAutocomplete]="suggestions"
          (input)="type(field.value)"
          (blur)="leave()"
        />
      </mat-chip-grid>
      <mat-autocomplete
        #suggestions="matAutocomplete"
        (optionSelected)="add($event.option.value)"
        (closed)="leave()"
      >
        @for (label of offered(); track label) {
          <mat-option [value]="label">{{ label }}</mat-option>
        }
      </mat-autocomplete>
    </mat-form-field>
    <p class="hint" [id]="inputId() + 'Hint'">Nový štítek potvrďte Enterem nebo čárkou.</p>
    @if (errors()[0]?.message; as message) {
      <p class="error" role="alert">{{ message }}</p>
    }
  `,
  styles: `
    .hint,
    .error {
      margin-top: 4px;
      font-size: 0.8125rem;
      color: var(--mat-sys-on-surface-variant);
    }
    .error {
      color: var(--mat-sys-error);
    }
    .material-symbols-outlined {
      font-size: 1.125rem;
    }
  `,
})
export class LabelInput implements FormValueControl<readonly string[]> {
  readonly value = model<readonly string[]>([]);
  readonly errors = input<readonly ValidationError.WithOptionalFieldTree[]>([]);
  readonly touch = output();
  readonly inputId = input.required<string>();
  /** Labels already stored in the household. */
  readonly known = input<readonly string[]>([]);
  readonly maxLabelLength = input.required<number>();

  private readonly field = viewChild.required<ElementRef<HTMLInputElement>>('field');
  private readonly suggestions = viewChild.required(MatAutocomplete);
  private readonly typed = signal('');

  protected readonly offered = computed(() => {
    const typed = lower(this.typed().trim());
    const used = new Set(this.value().map(lower));
    return this.known().filter((label) => !used.has(lower(label)) && lower(label).includes(typed));
  });

  focus(options?: FocusOptions): void {
    this.field().nativeElement.focus(options);
  }

  /** A comma ends a label, also in a pasted text and on a phone keyboard. */
  protected type(text: string): void {
    if (text.includes(',')) {
      this.add(...text.split(','));
    } else {
      this.typed.set(text);
    }
  }

  /** Enter never submits the form from here. The autocomplete may have handled it already. */
  protected finish(event: Event): void {
    if (event.target === this.field().nativeElement && !event.defaultPrevented) {
      event.preventDefault();
      this.add(this.typed());
    }
  }

  /** Keeps an unfinished label when the user moves on without confirming it. */
  protected leave(): void {
    const isFocused = document.activeElement === this.field().nativeElement;
    if (!isFocused && !this.suggestions().isOpen) {
      this.add(this.typed());
      this.touch.emit();
    }
  }

  protected add(...labels: string[]): void {
    const result = [...this.value()];
    for (const text of labels) {
      const label = text.trim().slice(0, this.maxLabelLength());
      if (label && !result.some((used) => lower(used) === lower(label))) {
        result.push(this.known().find((known) => lower(known) === lower(label)) ?? label);
      }
    }
    if (result.length > this.value().length) {
      this.value.set(result);
    }
    this.typed.set('');
    this.field().nativeElement.value = '';
  }

  protected remove(label: string): void {
    this.value.update((labels) => labels.filter((used) => used !== label));
  }
}
