package cz.pulec.doma.application.ports.in;

import cz.pulec.doma.domain.model.ShoppingListSummary;
import java.util.List;
import java.util.UUID;

public interface ListShoppingListsUseCase {

	/** The newest lists come first. */
	List<ShoppingListSummary> listShoppingLists(UUID userId, UUID householdId);

}
