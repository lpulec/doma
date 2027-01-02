package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.ShoppingList;
import java.util.UUID;

public interface GetShoppingListUseCase {

	ShoppingList getShoppingList(UUID userId, UUID householdId, UUID shoppingListId);

}
