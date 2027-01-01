import type { components } from '../src/app/core/api/schema.ts';

type Schemas = components['schemas'];
type Ingredient = Schemas['Ingredient'];
type Details = Schemas['RecipeRequest'];

export interface StoredRecipe {
  readonly id: string;
  details: Details;
  readonly authorEmail: string;
  authorName: string;
  readonly createdAt: string;
  /** Stars by the e-mail of the one who gave them. */
  readonly ratings: Record<string, number>;
}

export interface RecipeBook {
  readonly recipes: StoredRecipe[];
  readonly labels: string[];
}

/** Recipes by the ID of the household. */
export type RecipeBooks = Record<string, RecipeBook>;

const NOVAKOVI = '6f1f0c3e-8f0b-4a53-9d0f-0c8f5d3f1a01';

const PETRA = { email: 'spravce@example.com', name: 'Petra Nováková' };
const TOMAS = { email: 'clen@example.com', name: 'Tomáš Novák' };
/** No longer a member of the household. */
const MARIE = { email: 'marie@example.com', name: 'Marie Nováková' };

type Author = typeof PETRA;
type Stars = readonly [petra?: number, tomas?: number, marie?: number];
type Seed = readonly [
  name: string,
  portions: number,
  difficulty: Details['difficulty'],
  labels: readonly string[],
  author: Author,
  stars: Stars,
  /** `name|amount|unit`, the amount and the unit may be missing. */
  ingredients: readonly string[],
  texts?: Pick<Details, 'instructions' | 'notes'>,
];

/** The newest first. */
const SEEDS: readonly Seed[] = [
  [
    'Svíčková na smetaně',
    6,
    'HIGH',
    ['Oběd', 'Sváteční'],
    TOMAS,
    [5, 4],
    [
      'Hovězí zadní|1.2|kg',
      'Mrkev|3|ks',
      'Celer|0.5|ks',
      'Petržel|2|ks',
      'Cibule|1|ks',
      'Smetana ke šlehání|250|ml',
      'Hladká mouka|2|lžíce',
      'Nové koření|4|ks',
      'Bobkový list|2|ks',
      'Sůl',
    ],
    {
      instructions:
        'Maso osolte a prošpikujte slaninou.\nZeleninu nakrájejte na kostky a opečte dozlatova.\n\nPřidejte maso a koření, podlijte vodou a pečte přikryté 2,5 hodiny na 160 °C.\nMaso vyjměte, omáčku rozmixujte, zahustěte smetanou s moukou a provařte.',
      notes: 'Den předem naložit.\nPodávat s houskovým knedlíkem a brusinkami.',
    },
  ],
  [
    'Palačinky',
    4,
    'LOW',
    ['Snídaně', 'Pro děti'],
    PETRA,
    [5, 5, 5],
    ['Hladká mouka|250|g', 'Mléko|0.5|l', 'Vejce|2|ks', 'Sůl|1|špetka', 'Olej na smažení'],
    { instructions: 'Vše rozmixujte a nechte 20 minut odstát.\nSmažte na rozpálené pánvi.' },
  ],
  [
    'Čočka na kyselo s vejcem',
    4,
    'LOW',
    ['Oběd'],
    TOMAS,
    [],
    ['Čočka|400|g', 'Vejce|4|ks', 'Cibule|1|ks', 'Ocet|2|lžíce', 'Sůl'],
  ],
  [
    'Pečené kuře s citronem, tymiánem a novými bramborami na másle',
    5,
    'MEDIUM',
    ['Oběd', 'Večeře', 'Nedělní', 'Pro děti', 'Z trouby'],
    PETRA,
    [5, 4, 5],
    ['Kuře|1|ks', 'Citron|2|ks', 'Nové brambory|1|kg', 'Máslo|80|g', 'Tymián'],
    { instructions: 'Kuře potřete máslem s tymiánem.\nPečte 90 minut na 180 °C.' },
  ],
  [
    'Chlebová polévka',
    2,
    'LOW',
    [],
    MARIE,
    [undefined, undefined, 3],
    ['Starší chléb|200|g', 'Vývar|750|ml', 'Česnek|3|stroužek', 'Kmín'],
    { notes: 'Recept po prababičce.' },
  ],
  [
    'Rajská omáčka',
    6,
    'MEDIUM',
    ['Oběd', 'Pro děti'],
    PETRA,
    [4, 4],
    ['Rajský protlak|400|g', 'Hovězí přední|800|g', 'Cibule|1|ks', 'Cukr|2|lžíce', 'Skořice'],
  ],
  [
    'Domácí rohlíky',
    12,
    'HIGH',
    ['Snídaně'],
    PETRA,
    [],
    ['Hladká mouka|500|g', 'Mléko|250|ml', 'Droždí|0.5|balení', 'Sůl|1|lžička'],
  ],
  [
    'Grilovaná cuketa',
    2,
    'LOW',
    ['Večeře', 'Na gril'],
    TOMAS,
    [3, 4],
    ['Cuketa|2|ks', 'Olivový olej|3|lžíce', 'Česnek|2|stroužek', 'Sůl'],
  ],
  [
    'Hovězí guláš',
    8,
    'MEDIUM',
    ['Oběd', 'Večeře'],
    TOMAS,
    [4, 5, 4],
    ['Hovězí kližka|1|kg', 'Cibule|5|ks', 'Sladká paprika|3|lžíce', 'Kmín|1|lžička'],
  ],
  [
    'Ovesná kaše',
    1,
    'LOW',
    ['Snídaně'],
    PETRA,
    [4],
    ['Ovesné vločky|50|g', 'Mléko|200|ml', 'Jablko|1|ks'],
  ],
  [
    'Bramborák',
    4,
    'LOW',
    ['Večeře'],
    MARIE,
    [5, 4],
    ['Brambory|1|kg', 'Vejce|2|ks', 'Česnek|4|stroužek', 'Majoránka', 'Sádlo'],
  ],
  [
    'Kynuté knedlíky s borůvkami',
    5,
    'HIGH',
    ['Oběd', 'Pro děti'],
    MARIE,
    [5, 5],
    ['Polohrubá mouka|500|g', 'Mléko|250|ml', 'Droždí|1|balení', 'Borůvky|400|g'],
  ],
  ['Bábovka', 10, 'MEDIUM', ['Dezert'], MARIE, [4, 3, 5], ['Mouka|300|g', 'Kakao|2|lžíce']],
  ['Zelňačka', 6, 'MEDIUM', ['Polévka'], TOMAS, [3], ['Kysané zelí|500|g', 'Klobása|200|g']],
  ['Dýňová polévka', 4, 'LOW', ['Polévka'], PETRA, [5], ['Dýně hokaido|1|ks', 'Zázvor']],
  ['Hrachová kaše', 4, 'LOW', ['Oběd'], TOMAS, [2, 4], ['Hrách|500|g', 'Cibule|1|ks']],
  [
    'Chilli con carne',
    6,
    'MEDIUM',
    ['Večeře'],
    TOMAS,
    [4, 5],
    ['Mleté maso|500|g', 'Fazole|2|balení'],
  ],
  ['Cuketové placky', 3, 'LOW', ['Večeře'], PETRA, [], ['Cuketa|1|ks', 'Vejce|2|ks']],
  [
    'Řízky',
    4,
    'MEDIUM',
    ['Oběd', 'Nedělní'],
    PETRA,
    [5, 5],
    ['Vepřová kýta|600|g', 'Strouhanka|150|g'],
  ],
  [
    'Bramborový salát',
    8,
    'MEDIUM',
    ['Sváteční'],
    MARIE,
    [5, 4, 5],
    ['Brambory|1.5|kg', 'Okurky|6|ks'],
  ],
  ['Lívance', 4, 'LOW', ['Snídaně', 'Pro děti'], PETRA, [4, 4], ['Mouka|250|g', 'Kefír|300|ml']],
  [
    'Lasagne',
    6,
    'HIGH',
    ['Večeře', 'Z trouby'],
    TOMAS,
    [5, 3],
    ['Těstoviny|1|balení', 'Mozzarella|250|g'],
  ],
  ['Špenát s vejcem', 3, 'LOW', ['Oběd'], PETRA, [2, 1], ['Špenát|450|g', 'Vejce|6|ks']],
  ['Houbová omáčka', 4, 'MEDIUM', ['Oběd'], MARIE, [], ['Hřiby|300|g', 'Smetana|200|ml']],
  ['Jablečný štrúdl', 8, 'MEDIUM', ['Dezert', 'Z trouby'], MARIE, [5], ['Jablka|1|kg', 'Skořice']],
  ['Kuřecí vývar', 6, 'LOW', ['Polévka'], PETRA, [4, 5], ['Kuře|1|ks', 'Kořenová zelenina|300|g']],
  ['Těstoviny s pestem', 2, 'LOW', ['Večeře'], TOMAS, [3, 4], ['Těstoviny|200|g', 'Bazalka']],
  ['Uzený losos s koprem', 2, 'LOW', [], TOMAS, [4], ['Uzený losos|150|g', 'Kopr']],
  [
    'Vánoční cukroví',
    20,
    'HIGH',
    ['Dezert', 'Sváteční'],
    MARIE,
    [5, 5],
    ['Mouka|600|g', 'Máslo|400|g'],
  ],
  ['Žemlovka', 6, 'LOW', ['Oběd', 'Z trouby'], MARIE, [3, 2], ['Rohlíky|8|ks', 'Jablka|5|ks']],
];

const DAY = 24 * 60 * 60 * 1000;
const NEWEST = Date.parse('2026-12-28T17:30:00Z');

function toIngredient(source: string): Ingredient {
  const [name, amount, unit] = source.split('|');
  return { name, ...(amount ? { amount: Number(amount) } : {}), ...(unit ? { unit } : {}) };
}

function toStoredRecipe(seed: Seed, index: number): StoredRecipe {
  const [name, portions, difficulty, labels, author, stars, ingredients, texts] = seed;
  return {
    id: `c4d2e8f0-3333-4c1e-9a10-${String(index + 1).padStart(12, '0')}`,
    details: {
      name,
      portions,
      difficulty,
      labels: [...labels],
      ingredients: ingredients.map(toIngredient),
      ...texts,
    },
    authorEmail: author.email,
    authorName: author.name,
    createdAt: new Date(NEWEST - index * 3 * DAY).toISOString(),
    ratings: Object.fromEntries(
      [PETRA, TOMAS, MARIE].flatMap(({ email }, rater) => {
        const value = stars[rater];
        return value === undefined ? [] : [[email, value]];
      }),
    ),
  };
}

/** A fresh copy for every sign-in, like the households. */
export function createRecipeBooks(): RecipeBooks {
  const recipes = SEEDS.map(toStoredRecipe);
  const labels = [...new Set(recipes.flatMap(({ details }) => details.labels))];
  return { [NOVAKOVI]: { recipes, labels } };
}
