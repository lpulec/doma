import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../app.routes';
import { CurrentUser, SessionApi } from '../auth/session-api';
import { of } from 'rxjs';

const USER: CurrentUser = {
  email: 'petra@example.com',
  memberships: [
    {
      householdId: 'h1',
      householdName: 'Novákovi',
      member: { id: 'm1', name: 'Petra', type: 'ADULT', role: 'ADMIN', access: 'ACCEPTED' },
    },
  ],
  invitations: [],
};

describe('Shell', () => {
  async function start(): Promise<HTMLElement> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes),
        { provide: SessionApi, useValue: { currentUser: () => of(USER) } },
      ],
    });
    const harness = await RouterTestingHarness.create('/');
    await harness.fixture.whenStable();
    return harness.routeNativeElement as HTMLElement;
  }

  const mainLinks = (root: HTMLElement) =>
    [...root.querySelectorAll('nav[aria-label="Hlavní navigace"] a')] as HTMLElement[];

  it('renders the main navigation', async () => {
    const labels = mainLinks(await start()).map((link) => link.lastElementChild?.textContent);
    expect(labels).toEqual(['Stravování', 'Nákupní seznamy', 'Domácnost']);
  });

  it('opens recipes in Stravování on /', async () => {
    const root = await start();
    expect(mainLinks(root)[0].getAttribute('aria-current')).toBe('page');
    expect(root.querySelector('h1')?.textContent).toBe('Stravování');
    expect(root.querySelector('[role=tab][aria-selected=true]')?.textContent).toContain('Recepty');
  });
});
