import { DOCUMENT } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ErrorState } from '../../shared/ui/error-state';

/** Shown in place of the requested page when the signed-in user cannot be loaded. */
@Component({
  selector: 'doma-unavailable',
  imports: [ErrorState],
  template: `
    <main class="px-5 pt-16">
      <doma-error-state title="Aplikaci se nepodařilo načíst" (retry)="reload()" />
    </main>
  `,
})
export class Unavailable {
  private readonly document = inject(DOCUMENT);

  protected reload(): void {
    this.document.location.reload();
  }
}
