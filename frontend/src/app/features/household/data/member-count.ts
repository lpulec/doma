const RULES = new Intl.PluralRules('cs');

const FORMS: Partial<Record<Intl.LDMLPluralRule, string>> = { one: 'člen', few: 'členové' };

export const memberCount = (count: number): string =>
  `${count} ${FORMS[RULES.select(count)] ?? 'členů'} domácnosti`;
