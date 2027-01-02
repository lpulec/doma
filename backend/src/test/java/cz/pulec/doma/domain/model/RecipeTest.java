package cz.pulec.doma.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RecipeTest {

	private static final UUID AUTHOR_ID = UUID.randomUUID();

	@ParameterizedTest(name = "{0}")
	@CsvSource({
			"the member who added it, true, MEMBER, true",
			"another member, false, MEMBER, false",
			"an administrator, false, ADMIN, true"
	})
	void onlyTheAuthorAndAdministratorsMayChangeIt(String who, boolean author, MemberRole role, boolean editable) {
		var details = new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of(),
				List.of(new Ingredient("flour", Optional.empty(), Optional.empty())), Optional.empty(),
				Optional.empty());
		var recipe = new Recipe(UUID.randomUUID(), UUID.randomUUID(), AUTHOR_ID, "Tomáš", details, Instant.now());
		var userId = author ? AUTHOR_ID : UUID.randomUUID();
		var member = new Member(UUID.randomUUID(), Optional.of(userId), "Someone", MemberType.ADULT, role,
				Optional.of("someone@example.com"), MemberAccess.ACCEPTED);

		assertThat(recipe.isEditableBy(new Membership(recipe.householdId(), "Novákovi", member))).isEqualTo(editable);
	}

}
