import { httpResource, HttpResourceRef } from '@angular/common/http';
import { Service } from '@angular/core';
import { API_BASE_URL } from '../api-base-url';
import { components } from './schema';

type IngredientUnits = components['schemas']['IngredientUnits'];

/** Units an ingredient or an item of a shopping list may have. */
@Service()
export class IngredientUnitsApi {
  /** Call from an injection context. */
  units(): HttpResourceRef<IngredientUnits | undefined> {
    return httpResource<IngredientUnits>(() => `${API_BASE_URL}/ingredient-units`);
  }
}
