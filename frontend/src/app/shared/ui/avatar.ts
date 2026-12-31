import { Component, computed, input } from '@angular/core';

export type AvatarTone = 'primary' | 'soft' | 'accent';

@Component({
  selector: 'doma-avatar',
  template: `{{ initial() }}`,
  host: { 'aria-hidden': 'true', '[class]': 'tone()', '[class.small]': 'small()' },
  styles: `
    :host {
      display: grid;
      flex: none;
      place-items: center;
      width: 48px;
      height: 48px;
      border-radius: var(--doma-shape-arch);
      font-size: 1.1875rem;
      font-weight: 700;
      background: var(--mat-sys-primary-container);
      color: var(--mat-sys-on-primary-container);
    }
    :host(.small) {
      width: 40px;
      height: 40px;
      font-size: 1rem;
    }
    :host(.soft) {
      background: var(--mat-sys-tertiary-container);
      color: var(--mat-sys-on-tertiary-container);
    }
    :host(.accent) {
      background: var(--mat-sys-tertiary);
      color: var(--mat-sys-on-tertiary);
    }
  `,
})
export class Avatar {
  readonly name = input.required<string>();
  readonly tone = input<AvatarTone>('primary');
  readonly small = input(false);

  protected readonly initial = computed(() => [...this.name().trim()][0]?.toLocaleUpperCase('cs'));
}
