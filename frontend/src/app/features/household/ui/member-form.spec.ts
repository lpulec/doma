import { HttpErrorResponse } from '@angular/common/http';
import { inputBinding, outputBinding } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Member, MemberRequest } from '../data/household-api';
import { MemberForm } from './member-form';

const CHILD: Member = { id: '4', name: 'Eliška', type: 'CHILD', role: 'MEMBER', access: 'NONE' };

describe('MemberForm', () => {
  const save = vi.fn<(request: MemberRequest) => Promise<void>>();
  const closed = vi.fn();
  let fixture: ComponentFixture<MemberForm>;
  let root: HTMLElement;

  async function render(member?: Member): Promise<void> {
    fixture = TestBed.createComponent(MemberForm, {
      bindings: [
        inputBinding('member', () => member),
        inputBinding('save', () => save),
        outputBinding('closed', closed),
      ],
    });
    root = fixture.nativeElement;
    await fixture.whenStable();
  }

  function type(id: string, value: string): void {
    const element = root.querySelector<HTMLInputElement>(`#${id}`);
    if (!element) {
      throw new Error(`Missing input ${id}`);
    }
    element.value = value;
    element.dispatchEvent(new Event('input'));
  }

  async function choose(label: string): Promise<void> {
    const buttons = [...root.querySelectorAll<HTMLElement>('mat-button-toggle button')];
    buttons.find((button) => button.textContent?.includes(label))?.click();
    await fixture.whenStable();
  }

  async function submit(): Promise<void> {
    root.querySelector('form')?.dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();
  }

  beforeEach(() => {
    vi.resetAllMocks();
    save.mockResolvedValue();
  });

  it('requires an e-mail for an adult', async () => {
    await render();
    type('memberName', 'Jana');
    await submit();
    expect(save).not.toHaveBeenCalled();
    expect(root.querySelector('mat-error')?.textContent).toContain('Dospělý se přihlašuje');
  });

  it('saves an adult with the chosen role and closes', async () => {
    await render();
    type('memberName', ' Jana ');
    type('memberEmail', 'jana@example.com');
    await choose('Správce');
    await submit();
    expect(save).toHaveBeenCalledWith({
      type: 'ADULT',
      name: 'Jana',
      role: 'ADMIN',
      email: 'jana@example.com',
    });
    expect(closed).toHaveBeenCalledOnce();
  });

  it('hides the role of a child and never sends an administrator', async () => {
    await render();
    await choose('Správce');
    await choose('Dítě');
    expect(root.textContent).not.toContain('Role');
    type('memberName', 'Matěj');
    await submit();
    expect(save).toHaveBeenCalledWith({ type: 'CHILD', name: 'Matěj', role: 'MEMBER' });
  });

  it('prefills the edited member', async () => {
    await render(CHILD);
    expect(root.querySelector<HTMLInputElement>('#memberName')?.value).toBe('Eliška');
    expect(root.querySelector('h2')?.textContent).toBe('Upravit člena');
  });

  it('stays open and shows a server error at the e-mail', async () => {
    const error = { title: '', status: 409, code: 'EMAIL_ALREADY_USED' };
    save.mockRejectedValue(new HttpErrorResponse({ status: 409, error }));
    await render();
    type('memberName', 'Jana');
    type('memberEmail', 'jana@example.com');
    await submit();
    expect(root.querySelector('mat-error')?.textContent).toContain('už má jiný člen');
    expect(closed).not.toHaveBeenCalled();
  });

  it('stays open after a failure announced elsewhere', async () => {
    save.mockRejectedValue(new HttpErrorResponse({ status: 500 }));
    await render(CHILD);
    await submit();
    expect(save).toHaveBeenCalledOnce();
    expect(closed).not.toHaveBeenCalled();
    expect(root.querySelector('.error')).toBeNull();
  });
});
