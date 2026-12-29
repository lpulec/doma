import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../app.routes';

describe('Shell', () => {
  async function start(): Promise<HTMLElement> {
    TestBed.configureTestingModule({ providers: [provideRouter(routes)] });
    const harness = await RouterTestingHarness.create('/');
    return harness.routeNativeElement as HTMLElement;
  }

  it('renders navigation with the Vaření item', async () => {
    const root = await start();
    const links = root.querySelectorAll('nav a');
    expect(links.length).toBe(1);
    expect(links[0].textContent).toContain('Vaření');
  });

  it('marks Vaření as active after start on /', async () => {
    const root = await start();
    const link = root.querySelector('nav a');
    expect(link?.getAttribute('aria-current')).toBe('page');
    expect(root.querySelector('h1')?.textContent).toBe('Vaření');
  });
});
