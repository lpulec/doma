package cz.pulec.doma.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShoppingListTest {

	@Test
	void typedItemsStaySeparateUncheckedAndInTheirOrder() {
		var grams = new Ingredient("Mouka", Optional.of(new BigDecimal("500")), Optional.of("g"));
		var kilograms = new Ingredient("Mouka", Optional.of(BigDecimal.ONE), Optional.of("kg"));

		var list = typed(grams, kilograms);

		assertThat(list.items())
				.extracting(ShoppingListItem::name, ShoppingListItem::amount, ShoppingListItem::unit,
						ShoppingListItem::checked)
				.containsExactly(
						tuple("Mouka", grams.amount(), grams.unit(), false),
						tuple("Mouka", kilograms.amount(), kilograms.unit(), false));
		assertThat(list.items()).extracting(ShoppingListItem::id).doesNotHaveDuplicates();
	}

	@ParameterizedTest
	@CsvSource({", l, unit", "1, sud, unit", "1.005, l, amount"})
	void itemBreakingTheRulesOfAnIngredientIsRefused(BigDecimal amount, String unit, String property) {
		var valid = new Ingredient("Sůl", Optional.empty(), Optional.empty());
		var invalid = new Ingredient("Mléko", Optional.ofNullable(amount), Optional.of(unit));

		assertThatThrownBy(() -> typed(valid, invalid))
				.isInstanceOfSatisfying(InvalidItemException.class, refused -> {
					assertThat(refused.index()).isEqualTo(1);
					assertThat(refused.property()).isEqualTo(property);
				});
	}

	private static ShoppingList typed(Ingredient... items) {
		return ShoppingList.typed(UUID.randomUUID(), UUID.randomUUID(), "Lucie", "Nákup", List.of(items),
				List.of("g", "kg", "l"), Instant.parse("2027-01-02T10:00:00Z"));
	}

}
