import { Location } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { CanActivateFn, provideRouter, Router } from '@angular/router';
import { guestGuard, householdGuard, invitationGuard, noHouseholdGuard } from './guards';
import { CurrentUser } from './session-api';

@Component({ selector: 'doma-blank', template: '' })
class Blank {}

const page = (path: string, ...canActivate: CanActivateFn[]) => ({
  path,
  component: Blank,
  canActivate,
});

const member: CurrentUser['memberships'][number] = {
  householdId: 'h1',
  householdName: 'Novákovi',
  member: { id: 'm1', name: 'Petra', type: 'ADULT', role: 'ADMIN', access: 'ACCEPTED' },
};
const invitation = { id: 'i1', householdId: 'h1', householdName: 'Novákovi' };

const MEMBER: CurrentUser = { email: 'a@b.cz', memberships: [member], invitations: [] };
const INVITED: CurrentUser = { email: 'a@b.cz', memberships: [], invitations: [invitation] };
const NEWCOMER: CurrentUser = { email: 'a@b.cz', memberships: [], invitations: [] };

describe('guards', () => {
  async function open(url: string, user: CurrentUser | null | 'broken'): Promise<string> {
    const router = TestBed.inject(Router);
    const navigation = router.navigateByUrl(url);
    // The guard runs asynchronously, wait for its request.
    const request = await vi.waitFor(() =>
      TestBed.inject(HttpTestingController).expectOne('/api/me'),
    );
    if (user === 'broken') {
      request.flush(null, { status: 500, statusText: 'Error' });
    } else if (user === null) {
      const code = 'UNAUTHENTICATED';
      request.flush({ title: code, status: 401, code }, { status: 401, statusText: code });
    } else {
      request.flush(user);
    }
    await navigation;
    return router.routerState.snapshot.url;
  }

  beforeEach(() =>
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([
          page('prihlaseni', guestGuard),
          page('pozvanka', invitationGuard),
          page('zalozeni-domacnosti', noHouseholdGuard),
          page('stravovani/recepty', householdGuard),
          page('domacnost', householdGuard),
          page('nedostupne'),
        ]),
      ],
    }),
  );

  it.each([
    ['/domacnost', null, '/prihlaseni'],
    ['/domacnost', NEWCOMER, '/zalozeni-domacnosti'],
    ['/domacnost', INVITED, '/pozvanka'],
    ['/domacnost', MEMBER, '/domacnost'],
    ['/prihlaseni', null, '/prihlaseni'],
    ['/prihlaseni', MEMBER, '/stravovani/recepty'],
    ['/pozvanka', NEWCOMER, '/zalozeni-domacnosti'],
    ['/pozvanka', MEMBER, '/stravovani/recepty'],
    ['/zalozeni-domacnosti', INVITED, '/zalozeni-domacnosti'],
    ['/zalozeni-domacnosti', MEMBER, '/stravovani/recepty'],
  ] as const)('%s with %o leads to %s', async (url, user, expected) => {
    expect(await open(url, user)).toBe(expected);
  });

  it('shows the error page and keeps the address when the user cannot be loaded', async () => {
    expect(await open('/domacnost', 'broken')).toBe('/nedostupne');
    expect(TestBed.inject(Location).path()).not.toBe('/nedostupne');
  });
});
