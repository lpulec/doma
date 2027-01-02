import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { inputBinding, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Session } from '../../../core/auth/session';
import { ShoppingList } from '../data/shopping-list-api';
import { ShoppingListDetail } from './shopping-list-detail';

const URL = '/api/households/h/shopping-lists/1';
const LIST: ShoppingList = {
  id: '1',
  name: 'Víkend',
  authorName: 'Petra',
  createdAt: '2027-01-02T10:00:00Z',
  version: 3,
  items: [
    { id: 'a', name: 'Brambory', amount: 1.5, unit: 'kg', checked: false },
    { id: 'b', name: 'Mléko', checked: false },
    { id: 'c', name: 'Sůl', checked: false },
  ],
};

describe('ShoppingListDetail', () => {
  let http: HttpTestingController;
  let fixture: ComponentFixture<ShoppingListDetail>;
  let root: HTMLElement;

  async function settle(): Promise<void> {
    await new Promise((resolve) => setTimeout(resolve));
    await fixture.whenStable();
  }

  async function render(list: ShoppingList = LIST): Promise<void> {
    fixture = TestBed.createComponent(ShoppingListDetail, {
      bindings: [inputBinding('shoppingListId', () => list.id)],
    });
    root = fixture.nativeElement;
    TestBed.tick();
    http.expectOne(URL).flush(list);
    http.expectOne('/api/ingredient-units').flush({ units: ['kg', 'l'] });
    await settle();
  }

  const names = (section: string) =>
    [...root.querySelectorAll(`ul[aria-label="${section}"] li`)].map(
      (row) =>
        row.querySelector<HTMLInputElement>('.editor input')?.value ??
        row.querySelector('.name')?.textContent?.trim(),
    );
  const remaining = () => names('Zbývá koupit');
  const inCart = () => names('V košíku');

  function press(label: string): void {
    const element = [...root.querySelectorAll<HTMLElement>('button, input')].find(
      (candidate) => (candidate.ariaLabel ?? candidate.textContent?.trim()) === label,
    );
    if (!element) {
      throw new Error(`Nothing to click: ${label}`);
    }
    element.click();
  }

  async function click(label: string): Promise<void> {
    press(label);
    await settle();
  }

  const toggle = (name: string) => click(`V košíku: ${name}`);
  const edit = (name: string) => click(`Upravit položku ${name}`);

  async function type(index: number, value: string): Promise<void> {
    const input = root.querySelectorAll<HTMLInputElement>('.editor input')[index];
    input.value = value;
    input.dispatchEvent(new Event('input'));
    await settle();
  }

  async function submit(): Promise<void> {
    root.querySelector('form')?.dispatchEvent(new Event('submit', { cancelable: true }));
    await settle();
  }

  const expectSave = () => http.expectOne({ method: 'PUT', url: URL });
  const expectCheck = (item: string) => http.expectOne(`${URL}/items/${item}/checked`);

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: Session, useValue: { householdId: signal('h') } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('moves a checked item to the cart and back to its place', async () => {
    await render();
    await toggle('Mléko');
    expect(remaining()).toEqual(['Brambory', 'Sůl']);
    expect(inCart()).toEqual(['Mléko']);
    expect(root.textContent).toContain('Zbývají 2 z 3');
    expectCheck('b').flush(null);
    await settle();

    await toggle('Mléko');
    expect(remaining()).toEqual(['Brambory', 'Mléko', 'Sůl']);
    expect(root.textContent).not.toContain('V košíku (');
    expectCheck('b').flush(null);
  });

  it('returns the item when checking fails', async () => {
    await render();
    await toggle('Sůl');
    expectCheck('c').flush(null, { status: 500, statusText: 'Error' });
    await settle();
    expect(remaining()).toEqual(['Brambory', 'Mléko', 'Sůl']);
  });

  it('sends quick repeated checks one after another, the last choice wins', async () => {
    await render();
    await toggle('Sůl');
    await toggle('Sůl');
    await toggle('Sůl');
    await toggle('Sůl');
    const first = expectCheck('c');
    expect(first.request.body).toEqual({ checked: true });
    first.flush(null);
    await settle();
    const second = expectCheck('c');
    expect(second.request.body).toEqual({ checked: false });
    second.flush(null);
    await settle();
    expect(inCart()).toEqual([]);
  });

  it('keeps checks when the draft is discarded or saved, and sends a new item without an ID', async () => {
    await render();
    await edit('Brambory');
    await type(0, 'Batáty');
    await toggle('Sůl');
    expectCheck('c').flush(null);
    await settle();
    await click('Zahodit');
    expect(remaining()).toEqual(['Brambory', 'Mléko']);
    expect(inCart()).toEqual(['Sůl']);

    await click('addPřidat položku');
    await type(0, 'Chléb');
    await toggle('Mléko');
    await submit();
    // Saving waits for the check on its way.
    http.expectNone({ method: 'PUT', url: URL });
    expectCheck('b').flush(null);
    await settle();
    const save = expectSave();
    expect(save.request.body).toEqual({
      name: 'Víkend',
      version: 3,
      items: [
        { id: 'a', name: 'Brambory', amount: 1.5, unit: 'kg' },
        { id: 'b', name: 'Mléko' },
        { id: 'c', name: 'Sůl' },
        { name: 'Chléb' },
      ],
    });
    save.flush({
      ...LIST,
      version: 4,
      items: [
        LIST.items[0],
        { ...LIST.items[1], checked: true },
        { ...LIST.items[2], checked: true },
        { id: 'd', name: 'Chléb', checked: false },
      ],
    });
    await settle();
    expect(inCart()).toEqual(['Mléko', 'Sůl']);
    expect(root.querySelector('doma-save-bar')).toBeNull();
  });

  it('drops a row left empty', async () => {
    await render();
    await click('addPřidat položku');
    expect(remaining()).toHaveLength(4);
    await edit('Mléko');
    expect(remaining()).toEqual(['Brambory', 'Mléko', 'Sůl']);
  });

  it('shows a server error at its row, although blank rows are not sent', async () => {
    await render();
    await edit('Brambory');
    await type(0, '');
    await type(1, '');
    // The unit has no amount any more, so the row stays open until it is cleared too.
    await edit('Mléko');
    expect(root.querySelector('.editor')?.getAttribute('aria-label')).toBe('Položka bez názvu');
    await click('Odebrat položku bez názvu');
    await edit('Sůl');
    await type(0, 'Cukr');
    await submit();
    expectSave().flush(
      { code: 'VALIDATION_FAILED', errors: [{ field: 'items[1].name', code: 'TOO_LONG' }] },
      { status: 400, statusText: 'Bad Request' },
    );
    await settle();
    expect(root.querySelector('.editor')?.getAttribute('aria-label')).toBe('Položka Cukr');
    expect(root.querySelector('.editor mat-error')?.textContent).toContain('příliš dlouhý');
  });

  it('keeps the typed changes after someone else has saved the list, until asked to load it', async () => {
    await render();
    await edit('Mléko');
    await type(0, 'Kefír');
    await submit();
    expectSave().flush({ code: 'CONCURRENT_CHANGE' }, { status: 409, statusText: 'Conflict' });
    await settle();
    expect(root.textContent).toContain('Seznam mezitím upravil někdo jiný.');
    expect(remaining()).toEqual(['Brambory', 'Kefír', 'Sůl']);

    press('Načíst aktuální seznam');
    TestBed.tick();
    http.expectOne(URL).flush({ ...LIST, name: 'Sobota', version: 4 });
    await settle();
    expect(root.querySelector('h1')?.textContent?.trim()).toBe('Sobota');
    expect(remaining()).toEqual(['Brambory', 'Mléko', 'Sůl']);
  });
});
