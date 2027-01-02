const RULES = new Intl.PluralRules('cs');

type Forms = Readonly<{ one: string; few: string; other: string }>;

/** The form of a word which goes with the count. */
export const plural = (count: number, forms: Forms): string => {
  const rule = RULES.select(count);
  return rule === 'one' || rule === 'few' ? forms[rule] : forms.other;
};

export const counted =
  (forms: Forms) =>
  (count: number): string =>
    `${count} ${plural(count, forms)}`;
