import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { LabelInput } from './label-input';

@Component({
  imports: [LabelInput],
  template: `<doma-label-input
    inputId="labels"
    [known]="['Oběd', 'Večeře']"
    [maxLabelLength]="30"
    [(value)]="labels"
  />`,
})
class Host {
  readonly labels = signal<readonly string[]>([]);
}

describe('LabelInput', () => {
  let fixture: ComponentFixture<Host>;
  let field: HTMLInputElement;

  const labels = () => fixture.componentInstance.labels();

  function type(text: string): void {
    field.value = text;
    field.dispatchEvent(new Event('input'));
  }

  function pressEnter(): KeyboardEvent {
    const event = new KeyboardEvent('keydown', {
      key: 'Enter',
      keyCode: 13,
      bubbles: true,
      cancelable: true,
    });
    field.dispatchEvent(event);
    return event;
  }

  beforeEach(async () => {
    fixture = TestBed.createComponent(Host);
    await fixture.whenStable();
    const input = (fixture.nativeElement as HTMLElement).querySelector<HTMLInputElement>('#labels');
    if (!input) {
      throw new Error('Missing input');
    }
    field = input;
  });

  it('adds an unknown label with Enter without submitting the form', () => {
    type(' Grilování ');
    expect(pressEnter().defaultPrevented).toBe(true);
    expect(labels()).toEqual(['Grilování']);
    expect(field.value).toBe('');
  });

  it('splits a text by commas', () => {
    type('Oběd, Rychlé,, ');
    expect(labels()).toEqual(['Oběd', 'Rychlé']);
  });

  it('uses the stored spelling and adds no duplicate', () => {
    type('oBĚD,');
    type('OBĚD,');
    expect(labels()).toEqual(['Oběd']);
  });

  it('keeps an unconfirmed label when the field is left', () => {
    type('Rychlé');
    field.dispatchEvent(new Event('blur'));
    expect(labels()).toEqual(['Rychlé']);
  });

  it('removes a label', async () => {
    type('Oběd,Rychlé,');
    await fixture.whenStable();
    (fixture.nativeElement as HTMLElement)
      .querySelector<HTMLElement>('[aria-label="Odebrat štítek Oběd"]')
      ?.click();
    expect(labels()).toEqual(['Rychlé']);
  });
});
