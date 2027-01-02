package cz.pulec.doma.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** The author is identified by the account, so that they stay the author after being removed and added again. */
public record Recipe(UUID id, UUID householdId, UUID authorId, String authorName, RecipeDetails details,
		Instant createdAt) {

	public Recipe {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(householdId, "householdId");
		Objects.requireNonNull(authorId, "authorId");
		Objects.requireNonNull(authorName, "authorName");
		Objects.requireNonNull(details, "details");
		Objects.requireNonNull(createdAt, "createdAt");
	}

	/** Who added the recipe and when stays the same. */
	public Recipe withDetails(RecipeDetails newDetails) {
		return new Recipe(id, householdId, authorId, authorName, newDetails, createdAt);
	}

	public boolean isEditableBy(Membership membership) {
		var member = membership.member();
		return member.role() == MemberRole.ADMIN || member.userId().filter(authorId::equals).isPresent();
	}

}
