package cz.pulec.doma.application.ports.out;

import cz.pulec.doma.domain.model.ShoppingList;
import cz.pulec.doma.domain.model.ShoppingListSummary;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShoppingListPort {

	void save(ShoppingList shoppingList);

	Optional<ShoppingList> find(UUID householdId, UUID shoppingListId);

	/** The newest lists come first. */
	List<ShoppingListSummary> findSummaries(UUID householdId);

	boolean delete(UUID householdId, UUID shoppingListId);

	/** Changes the stored name of the member as the author and the last editor of lists, not the lists' version. */
	void renameMember(UUID householdId, UUID userId, String name);

}
