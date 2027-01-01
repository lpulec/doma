import { fromQuery, RecipeListParams, toQuery } from './recipe-list-params';

const DEFAULTS: RecipeListParams = { page: 0, size: 12, sort: 'CREATED', direction: 'DESC' };

describe('recipe list parameters', () => {
  it('has defaults that are left out of the address', () => {
    expect(fromQuery({})).toEqual(DEFAULTS);
    expect(toQuery(DEFAULTS)).toEqual({ strana: null, velikost: null, razeni: null, smer: null });
  });

  it('keeps everything that differs from the defaults', () => {
    const params: RecipeListParams = { page: 2, size: 24, sort: 'NAME', direction: 'DESC' };
    const query = { strana: 3, velikost: 24, razeni: 'nazev', smer: 'sestupne' };
    expect(toQuery(params)).toEqual(query);
    expect(fromQuery({ ...query, strana: '3', velikost: '24' })).toEqual(params);
  });

  it.each([
    ['datum', 'DESC'],
    ['nazev', 'ASC'],
    ['hodnoceni', 'DESC'],
  ])('starts sorting by %s in the direction %s', (razeni, direction) => {
    expect(fromQuery({ razeni }).direction).toBe(direction);
  });

  it.each(['0', '-1', '1.5', 'abc', ''])('ignores the invalid page "%s"', (strana) => {
    expect(fromQuery({ strana })).toEqual(DEFAULTS);
  });

  it('ignores other invalid values', () => {
    expect(fromQuery({ velikost: '13', razeni: 'autor', smer: 'nahoru' })).toEqual(DEFAULTS);
  });
});
