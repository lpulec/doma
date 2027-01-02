package cz.pulec.doma.domain.service;

import cz.pulec.doma.domain.model.Ingredient;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

/** Adds up the same ingredients. The order and the spelling come from the first occurrence. */
@RequiredArgsConstructor
public class IngredientSum {

	private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);
	private static final int AMOUNT_DECIMAL_PLACES = 2;

	@NonNull
	private final IngredientMatcher matcher;

	public List<Ingredient> of(List<Ingredient> ingredients) {
		var totals = new LinkedHashMap<Group, Ingredient>();
		ingredients.stream()
				.map(IngredientSum::inBaseUnit)
				.forEach(ingredient -> totals.merge(groupOf(ingredient), ingredient, IngredientSum::added));
		// Writes every total in the unit which suits its size.
		return totals.values().stream().map(IngredientSum::written).toList();
	}

	private Group groupOf(Ingredient ingredient) {
		return new Group(matcher.keyOf(ingredient.name()), ingredient.amount().isPresent(), ingredient.unit());
	}

	private static Ingredient added(Ingredient total, Ingredient next) {
		var amount = total.amount().flatMap(sum -> next.amount().map(sum::add));
		return new Ingredient(total.name(), amount, total.unit());
	}

	/** Weights are added up in grams and volumes in millilitres. */
	private static Ingredient inBaseUnit(Ingredient ingredient) {
		return switch (ingredient.unit().orElse("")) {
			case "kg" -> converted(ingredient, "g", THOUSAND);
			case "l" -> converted(ingredient, "ml", THOUSAND);
			default -> ingredient;
		};
	}

	private static Ingredient converted(Ingredient ingredient, String unit, BigDecimal factor) {
		return new Ingredient(ingredient.name(), ingredient.amount().map(factor::multiply), Optional.of(unit));
	}

	private static Ingredient written(Ingredient total) {
		var larger = switch (total.unit().orElse("")) {
			case "g" -> Optional.of("kg");
			case "ml" -> Optional.of("l");
			default -> Optional.<String>empty();
		};
		var inLarger = larger.flatMap(unit -> total.amount()
				.map(amount -> amount.divide(THOUSAND))
				.filter(IngredientSum::fitsLargerUnit)
				.map(amount -> new Ingredient(total.name(), Optional.of(amount), Optional.of(unit))));
		var result = inLarger.orElse(total);
		return new Ingredient(result.name(), result.amount().map(IngredientSum::plain), result.unit());
	}

	private static boolean fitsLargerUnit(BigDecimal amount) {
		return amount.compareTo(BigDecimal.ONE) >= 0 && amount.stripTrailingZeros().scale() <= AMOUNT_DECIMAL_PLACES;
	}

	/** Without trailing zeros, but never in the exponential form such as 5E+2. */
	private static BigDecimal plain(BigDecimal amount) {
		var stripped = amount.stripTrailingZeros();
		return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
	}

	private record Group(String name, boolean hasAmount, Optional<String> unit) {
	}

}
