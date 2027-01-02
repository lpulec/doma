const AMOUNT = /^\d{1,6}([.,]\d{1,2})?$/;
const FORMAT = new Intl.NumberFormat('cs', { maximumFractionDigits: 2, useGrouping: false });

const withoutSpaces = (text: string): string => text.replace(/\s/g, '');

/** An amount above 0 with at most 2 decimal places. Both a comma and a point are accepted. */
export const isAmount = (text: string): boolean =>
  AMOUNT.test(withoutSpaces(text)) && parseAmount(text) > 0;

export const parseAmount = (text: string): number => Number(withoutSpaces(text).replace(',', '.'));

export const formatAmount = (amount: number): string => FORMAT.format(amount);
