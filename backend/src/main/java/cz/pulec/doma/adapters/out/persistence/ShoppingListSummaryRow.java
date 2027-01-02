package cz.pulec.doma.adapters.out.persistence;

import java.time.Instant;
import java.util.UUID;

/** The columns of a list which is listed. The name of who changed it is empty until somebody does. */
public record ShoppingListSummaryRow(UUID id, String name, String authorName, Instant createdAt,
		String updatedByName) {
}
