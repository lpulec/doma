package cz.pulec.doma.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import cz.pulec.doma.domain.model.Ingredient;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IngredientSumTest {

	private final IngredientSum sum = new IngredientSum(new IngredientMatcher());

	@Test
	void amountsInTheSameUnitAreAddedUp() {
		assertThat(sum.of(List.of(of("Mouka", "200", "g"), of("Cukr", "1", "g"), of("Mouka", "300", "g"))))
				.containsExactly(of("Mouka", "500", "g"), of("Cukr", "1", "g"));
	}

	@Test
	void namesDifferingInCaseAndSpacesAreTheSameAndKeepTheFirstSpelling() {
		assertThat(sum.of(List.of(of("Hladká mouka", "200", "g"), of(" hladká Mouka ", "300", "g"))))
				.containsExactly(of("Hladká mouka", "500", "g"));
	}

	@ParameterizedTest
	@CsvSource({
			"500, g, 1, kg, 1.5, kg",
			"500, ml, 1, l, 1.5, l",
			"600, g, 600, g, 1.2, kg",
			"400, g, 600, g, 1, kg",
			"1, kg, 5, g, 1005, g",
			"0.20, kg, 300.00, g, 500, g"
	})
	void weightsAndVolumesAreAddedUpAndWrittenByTheirTotal(String first, String firstUnit, String second,
			String secondUnit, String total, String totalUnit) {
		assertThat(sum.of(List.of(of("Mouka", first, firstUnit), of("Mouka", second, secondUnit))))
				.containsExactly(of("Mouka", total, totalUnit));
	}

	@Test
	void ingredientWithoutAmountIsListedOnceApartFromTheSameOneWithAmount() {
		var salt = of("Sůl", null, null);

		assertThat(sum.of(List.of(salt, of("Sůl", "10", "g"), salt, of("Sůl", "2", null), of("Sůl", "3", null))))
				.containsExactly(salt, of("Sůl", "10", "g"), of("Sůl", "5", null));
	}

	private static Ingredient of(String name, String amount, String unit) {
		return new Ingredient(name, Optional.ofNullable(amount).map(BigDecimal::new), Optional.ofNullable(unit));
	}

}
