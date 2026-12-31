import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Logo } from '../../shared/ui/logo';
import { AccountMenu } from './account-menu';

/** Pages of a signed-in user without a household, there is nowhere to navigate yet. */
@Component({
  selector: 'doma-onboarding-layout',
  imports: [AccountMenu, Logo, RouterOutlet],
  template: `
    <div class="mx-auto max-w-md px-5 pt-5 pb-10 md:pt-16">
      <header class="mb-8 flex items-center justify-between">
        <doma-logo />
        <doma-account-menu />
      </header>
      <main>
        <router-outlet />
      </main>
    </div>
  `,
})
export class OnboardingLayout {}
