package cz.pulec.doma.domain.model;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/** What a member fills in about a recipe. */
public record RecipeDetails(String name, int portions, Difficulty difficulty, List<String> labels,
		List<Ingredient> ingredients, Optional<String> instructions, Optional<String> notes) {

	private static final int AMOUNT_DECIMAL_PLACES = 2;

	public RecipeDetails {
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(difficulty, "difficulty");
		labels = withoutRepeated(labels);
		ingredients = List.copyOf(ingredients);
		Objects.requireNonNull(instructions, "instructions");
		Objects.requireNonNull(notes, "notes");
	}

	public RecipeDetails withLabels(List<String> newLabels) {
		return new RecipeDetails(name, portions, difficulty, newLabels, ingredients, instructions, notes);
	}

	/** Labels which differ only in case are the same one. */
	public static String labelKey(String label) {
		return label.toLowerCase(Locale.ROOT);
	}

	private static List<String> withoutRepeated(List<String> labels) {
		var byKey = new LinkedHashMap<String, String>();
		labels.forEach(label -> byKey.putIfAbsent(labelKey(label), label));
		return List.copyOf(byKey.values());
	}

	/** An amount has at most two decimal places. A unit needs an amount and has to be one of the allowed ones. */
	public void requireValidIngredients(Collection<String> allowedUnits) {
		for (var index = 0; index < ingredients.size(); index++) {
			var ingredient = ingredients.get(index);
			if (!ingredient.amount().map(RecipeDetails::isPreciseEnough).orElse(true)) {
				throw new InvalidIngredientException(index, "amount");
			}
			var unitAllowed = ingredient.unit()
					.map(unit -> ingredient.amount().isPresent() && allowedUnits.contains(unit))
					.orElse(true);
			if (!unitAllowed) {
				throw new InvalidIngredientException(index, "unit");
			}
		}
	}

	/** The database would silently round the other places away. Trailing zeros do not count. */
	private static boolean isPreciseEnough(BigDecimal amount) {
		return amount.stripTrailingZeros().scale() <= AMOUNT_DECIMAL_PLACES;
	}

}
