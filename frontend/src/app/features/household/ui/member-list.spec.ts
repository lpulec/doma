import { inputBinding } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Member } from '../data/household-api';
import { MemberList } from './member-list';

const MEMBERS: Member[] = [
  { id: '1', name: 'Petra', type: 'ADULT', role: 'ADMIN', access: 'ACCEPTED', email: 'p@x.cz' },
  { id: '2', name: 'Jana', type: 'ADULT', role: 'MEMBER', access: 'INVITED', email: 'j@x.cz' },
  { id: '3', name: 'Tomáš', type: 'ADULT', role: 'MEMBER', access: 'DECLINED', email: 't@x.cz' },
  { id: '4', name: 'Eliška', type: 'CHILD', role: 'MEMBER', access: 'NONE' },
];

describe('MemberList', () => {
  async function render(editable: boolean): Promise<HTMLElement> {
    const fixture = TestBed.createComponent(MemberList, {
      bindings: [
        inputBinding('members', () => MEMBERS),
        inputBinding('ownId', () => '1'),
        inputBinding('editable', () => editable),
      ],
    });
    await fixture.whenStable();
    return fixture.nativeElement;
  }

  it('describes the type and access of each member', async () => {
    const texts = [...(await render(false)).querySelectorAll('.description')];
    expect(texts.map((text) => text.textContent)).toEqual([
      'Dospělý (vy)',
      'Dospělý, pozvánka čeká',
      'Dospělý, pozvánka odmítnuta',
      'Dítě, bez přístupu',
    ]);
  });

  it('offers actions only when editable', async () => {
    expect((await render(false)).querySelectorAll('button').length).toBe(0);
    expect((await render(true)).querySelectorAll('button').length).toBe(MEMBERS.length);
  });
});
