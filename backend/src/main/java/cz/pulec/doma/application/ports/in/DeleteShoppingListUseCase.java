package cz.pulec.doma.application.ports.in;

import java.util.UUID;

public interface DeleteShoppingListUseCase {

	void deleteShoppingList(UUID userId, UUID householdId, UUID shoppingListId);

}
