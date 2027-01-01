import { Params } from '@angular/router';
import { components } from '../../../core/api/schema';

export type RecipeSort = components['schemas']['RecipeSort'];
export type SortDirection = components['schemas']['SortDirection'];

export interface RecipeListParams {
  /** From 0, unlike in the address. */
  readonly page: number;
  readonly size: number;
  readonly sort: RecipeSort;
  readonly direction: SortDirection;
}

/** The list as it is written in the address. */
export interface RecipeListQuery {
  readonly strana?: string;
  readonly velikost?: string;
  readonly razeni?: string;
  readonly smer?: string;
}

interface SortOption {
  readonly value: RecipeSort;
  readonly label: string;
  readonly query: string;
  /** The direction a new choice starts in. */
  readonly direction: SortDirection;
  readonly directionLabels: Readonly<Record<SortDirection, string>>;
}

export const PAGE_SIZES = [12, 24, 48] as const;

export const SORT_OPTIONS: readonly SortOption[] = [
  {
    value: 'CREATED',
    label: 'Datum přidání',
    query: 'datum',
    direction: 'DESC',
    directionLabels: { ASC: 'od nejstarších', DESC: 'od nejnovějších' },
  },
  {
    value: 'NAME',
    label: 'Název',
    query: 'nazev',
    direction: 'ASC',
    directionLabels: { ASC: 'od A do Z', DESC: 'od Z do A' },
  },
  {
    value: 'RATING',
    label: 'Hodnocení',
    query: 'hodnoceni',
    direction: 'DESC',
    directionLabels: { ASC: 'od nejhorších', DESC: 'od nejlepších' },
  },
];

const DIRECTION_QUERIES: Readonly<Record<SortDirection, string>> = {
  ASC: 'vzestupne',
  DESC: 'sestupne',
};

export const sortOption = (sort: RecipeSort): SortOption =>
  SORT_OPTIONS.find(({ value }) => value === sort) ?? SORT_OPTIONS[0];

/** Missing and invalid values fall back to the defaults. */
export function fromQuery({ strana, velikost, razeni, smer }: RecipeListQuery): RecipeListParams {
  const sort = SORT_OPTIONS.find(({ query }) => query === razeni) ?? SORT_OPTIONS[0];
  const directions: readonly SortDirection[] = ['ASC', 'DESC'];
  return {
    page: /^[1-9]\d{0,5}$/.test(strana ?? '') ? Number(strana) - 1 : 0,
    size: PAGE_SIZES.find((size) => String(size) === velikost) ?? PAGE_SIZES[0],
    sort: sort.value,
    direction: directions.find((value) => DIRECTION_QUERIES[value] === smer) ?? sort.direction,
  };
}

/** Defaults are left out of the address. */
export function toQuery({ page, size, sort, direction }: RecipeListParams): Params {
  const option = sortOption(sort);
  return {
    strana: page === 0 ? null : page + 1,
    velikost: size === PAGE_SIZES[0] ? null : size,
    razeni: option === SORT_OPTIONS[0] ? null : option.query,
    smer: direction === option.direction ? null : DIRECTION_QUERIES[direction],
  };
}
