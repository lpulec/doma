package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.ShoppingList;
import cz.pulec.doma.domain.model.ShoppingListItemEdit;
import java.util.List;
import java.util.UUID;

public interface UpdateShoppingListUseCase {

	ShoppingList updateShoppingList(UUID userId, UUID householdId, UUID shoppingListId, long version,
			String name,
			List<ShoppingListItemEdit> items);

}
