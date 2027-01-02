package cz.pulec.doma.application.ports.in;

import java.util.UUID;

public interface CheckItemUseCase {

	void checkItem(UUID userId, UUID householdId, UUID shoppingListId, UUID itemId, boolean checked);

}
