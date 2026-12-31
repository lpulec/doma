import { memberCount } from './member-count';

describe('memberCount', () => {
  it.each([
    [1, '1 člen domácnosti'],
    [2, '2 členové domácnosti'],
    [4, '4 členové domácnosti'],
    [5, '5 členů domácnosti'],
    [22, '22 členů domácnosti'],
  ])('%i', (count, expected) => {
    expect(memberCount(count)).toBe(expected);
  });
});
