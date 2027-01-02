package cz.pulec.doma.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RecipeDetailsTest {

	private static final Set<String> UNITS = Set.of("g", "ml");
	private static final Ingredient FLOUR = new Ingredient("flour", Optional.of(new BigDecimal("500")),
			Optional.of("g"));

	@Test
	@DisplayName("The one where salt has the unit g and no amount and is refused.")
	void unitWithoutAmountIsRefused() {
		var details = detailsWith(FLOUR, new Ingredient("salt", Optional.empty(), Optional.of("g")));

		assertThatThrownBy(() -> details.requireValidIngredients(UNITS))
				.isInstanceOfSatisfying(InvalidIngredientException.class, refused -> {
					assertThat(refused.index()).isEqualTo(1);
					assertThat(refused.property()).isEqualTo("unit");
				});
	}

	@Test
	@DisplayName("The one where flour has a unit which is not on the list and is refused.")
	void unknownUnitIsRefused() {
		var details = detailsWith(new Ingredient("flour", Optional.of(new BigDecimal("2")), Optional.of("cup")));

		assertThatThrownBy(() -> details.requireValidIngredients(UNITS))
				.isInstanceOfSatisfying(InvalidIngredientException.class, refused -> {
					assertThat(refused.index()).isZero();
					assertThat(refused.property()).isEqualTo("unit");
				});
	}

	@Test
	@DisplayName("The one where flour has the amount 1.005, with three decimal places, and is refused.")
	void amountWithThreeDecimalPlacesIsRefused() {
		var details = detailsWith(new Ingredient("flour", Optional.of(new BigDecimal("1.005")), Optional.of("g")));

		assertThatThrownBy(() -> details.requireValidIngredients(UNITS))
				.isInstanceOfSatisfying(InvalidIngredientException.class, refused -> {
					assertThat(refused.index()).isZero();
					assertThat(refused.property()).isEqualTo("amount");
				});
	}

	@Test
	@DisplayName("The one where a label is typed twice, in another case, and is kept once.")
	void repeatedLabelIsKeptOnce() {
		var details = new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of("Na gril", "Dezert", "na gril"),
				List.of(FLOUR), Optional.empty(), Optional.empty());

		assertThat(details.labels()).containsExactly("Na gril", "Dezert");
	}

	private static RecipeDetails detailsWith(Ingredient... ingredients) {
		return new RecipeDetails("Svíčková", 4, Difficulty.HIGH, List.of(), List.of(ingredients), Optional.empty(),
				Optional.empty());
	}

}
