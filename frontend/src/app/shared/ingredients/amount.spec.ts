import { formatAmount, isAmount, parseAmount } from './amount';

describe('amount', () => {
  it.each([
    ['1', 1],
    ['1,5', 1.5],
    ['0.25', 0.25],
    [' 1 200 ', 1200],
  ])('reads "%s"', (text, amount) => {
    expect(isAmount(text)).toBe(true);
    expect(parseAmount(text)).toBe(amount);
  });

  it.each(['', '0', '0,00', '-1', '1,234', '1/2', '1e3', 'hrst', '1,2,3', '1234567'])(
    'refuses "%s"',
    (text) => {
      expect(isAmount(text)).toBe(false);
    },
  );

  it('writes a decimal comma without grouping, so that it can be read again', () => {
    expect(formatAmount(1.5)).toBe('1,5');
    expect(formatAmount(12000)).toBe('12000');
  });
});
