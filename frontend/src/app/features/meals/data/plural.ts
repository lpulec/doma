const RULES = new Intl.PluralRules('cs');

type Forms = Readonly<{ one: string; few: string; other: string }>;

const counted =
  (forms: Forms) =>
  (count: number): string => {
    const rule = RULES.select(count);
    return `${count} ${rule === 'one' || rule === 'few' ? forms[rule] : forms.other}`;
  };

export const portionCount = counted({ one: 'porce', few: 'porce', other: 'porcí' });
export const starCount = counted({ one: 'hvězdička', few: 'hvězdičky', other: 'hvězdiček' });
