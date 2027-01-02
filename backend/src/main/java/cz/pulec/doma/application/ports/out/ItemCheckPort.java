package cz.pulec.doma.application.ports.out;

import java.util.UUID;

/** Checks items off apart from saving the list, so that the two do not overwrite each other. */
public interface ItemCheckPort {

	/** Returns whether the household has such an item in the list. */
	boolean setChecked(UUID householdId, UUID shoppingListId, UUID itemId, boolean checked);

}
