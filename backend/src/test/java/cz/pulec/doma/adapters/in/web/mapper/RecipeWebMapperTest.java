package cz.pulec.doma.adapters.in.web.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import cz.pulec.doma.domain.model.Difficulty;
import cz.pulec.doma.domain.model.Rating;
import cz.pulec.doma.domain.model.Recipe;
import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.RecipeSummary;
import cz.pulec.doma.domain.model.RecipeView;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RecipeWebMapperTest {

	private final RecipeWebMapper mapper = new RecipeWebMapperImpl();

	@Test
	void responseSaysThatTheRecipeIsEditable() {
		var details = new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of(), List.of(), Optional.empty(),
				Optional.empty());
		var recipe = new Recipe(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Tomáš", details,
				Instant.now());

		var response = mapper.toResponse(new RecipeView(recipe, true, Rating.unrated()));

		assertThat(response.getEditable()).isTrue();
		assertThat(response.getName()).isEqualTo("Svíčková");
		assertThat(response.getAuthorName()).isEqualTo("Tomáš");
	}

	@ParameterizedTest
	@CsvSource({"4.5, 4.5", "3.6666666666, 3.7", "4.25, 4.3", "5, 5.0"})
	void averageIsRoundedToOneDecimalPlaceHalfUp(BigDecimal exact, BigDecimal shown) {
		var rating = new Rating(4, Optional.of(exact), Optional.of(5));

		var response = mapper.toResponse(new RecipeView(recipe(), false, rating));

		assertThat(response.getRating().getAverage()).isEqualTo(shown);
		assertThat(response.getRating().getCount()).isEqualTo(4);
		assertThat(response.getRating().getOwn()).isEqualTo(5);
	}

	@ParameterizedTest
	@CsvSource(value = {"2, 4.25, 4.3", "0, null, null"}, nullValues = "null")
	void cardShowsTheRoundedAverageAndTheNumberOfRatings(int count, BigDecimal exact, BigDecimal shown) {
		var rating = new Rating(count, Optional.ofNullable(exact), Optional.empty());
		var summary = new RecipeSummary(UUID.randomUUID(), "Svíčková", Difficulty.HIGH, 4, List.of(), rating);

		var card = mapper.toResponse(summary);

		assertThat(card.getRating().getCount()).isEqualTo(count);
		assertThat(card.getRating().getAverage()).isEqualTo(shown);
	}

	private static Recipe recipe() {
		var details = new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of(), List.of(), Optional.empty(),
				Optional.empty());
		return new Recipe(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Tomáš", details, Instant.now());
	}

	@Test
	void cardCarriesTheLabels() {
		var summary = new RecipeSummary(UUID.randomUUID(), "Svíčková", Difficulty.HIGH, 4, List.of("Na gril"),
				Rating.unrated());

		var card = mapper.toResponse(summary);

		assertThat(card.getLabels()).containsExactly("Na gril");
	}

	@Test
	void responseCarriesTheLabels() {
		var details = new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of("Na gril"), List.of(),
				Optional.empty(), Optional.empty());
		var recipe = new Recipe(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Tomáš", details,
				Instant.now());

		var response = mapper.toResponse(new RecipeView(recipe, false, Rating.unrated()));

		assertThat(response.getLabels()).containsExactly("Na gril");
	}

}
