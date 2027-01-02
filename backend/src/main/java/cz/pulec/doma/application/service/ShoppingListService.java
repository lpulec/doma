package cz.pulec.doma.application.service;

import cz.pulec.doma.application.ports.in.CheckItemUseCase;
import cz.pulec.doma.application.ports.in.CreateShoppingListUseCase;
import cz.pulec.doma.application.ports.in.GetShoppingListUseCase;
import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.ItemCheckPort;
import cz.pulec.doma.application.ports.out.MealPlanPort;
import cz.pulec.doma.application.ports.out.RecipePort;
import cz.pulec.doma.application.ports.out.ShoppingListPort;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.ShoppingList;
import cz.pulec.doma.domain.model.ShoppingListEditor;
import cz.pulec.doma.domain.model.ShoppingListSummary;
import cz.pulec.doma.domain.model.ShoppingListItemEdit;
import cz.pulec.doma.application.ports.in.UpdateShoppingListUseCase;
import cz.pulec.doma.application.ports.in.ListShoppingListsUseCase;
import cz.pulec.doma.application.ports.in.DeleteShoppingListUseCase;
import cz.pulec.doma.domain.model.ShoppingListTooLargeException;
import cz.pulec.doma.domain.model.ShoppingListTooLargeException.Source;
import cz.pulec.doma.domain.model.UnavailableMealPlanException;
import cz.pulec.doma.domain.model.UnavailableRecipeException;
import cz.pulec.doma.domain.service.IngredientMatcher;
import cz.pulec.doma.domain.service.IngredientSum;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ShoppingListService implements CreateShoppingListUseCase, GetShoppingListUseCase,
		UpdateShoppingListUseCase, DeleteShoppingListUseCase, ListShoppingListsUseCase, CheckItemUseCase {

	@NonNull
	private final HouseholdPort householdPort;
	@NonNull
	private final ShoppingListPort shoppingListPort;
	@NonNull
	private final ItemCheckPort itemCheckPort;
	@NonNull
	private final RecipePort recipePort;
	@NonNull
	private final MealPlanPort mealPlanPort;
	@NonNull
	private final RecipeProperties properties;

	private final IngredientSum ingredientSum = new IngredientSum(new IngredientMatcher());

	@Override
	public ShoppingList createShoppingList(UUID userId, UUID householdId, String name, List<Ingredient> items) {
		var member = HouseholdAccess.require(householdPort, userId, householdId).member();
		var shoppingList = ShoppingList.typed(householdId, userId, member.name(), name, items, properties.units(), now());
		return saved(shoppingList);
	}

	@Override
	public ShoppingList createFromRecipes(UUID userId, UUID householdId, String name, List<UUID> recipeIds) {
		var member = HouseholdAccess.require(householdPort, userId, householdId).member();
		var once = recipeIds.stream().distinct().toList();
		var ingredients = recipePort.findIngredients(householdId, once);
		requireAvailable(recipeIds, ingredients::containsKey, UnavailableRecipeException::new);
		var items = addedUp(once, ingredients, Source.RECIPES);
		return saved(ShoppingList.of(householdId, userId, member.name(), name, items, now()));
	}

	@Override
	public ShoppingList createFromMealPlans(UUID userId, UUID householdId, String name, List<UUID> mealPlanIds) {
		var member = HouseholdAccess.require(householdPort, userId, householdId).member();
		var once = mealPlanIds.stream().distinct().toList();
		var recipesByPlan = mealPlanPort.findRecipeIds(householdId, once);
		// A plan which the household does not have and one which has no recipes are refused alike.
		requireAvailable(mealPlanIds, planId -> !recipesByPlan.getOrDefault(planId, List.of()).isEmpty(),
				UnavailableMealPlanException::new);
		// Puts the recipes of the plans one after another, keeping one which is in two of them twice.
		var recipeIds = once.stream().flatMap(planId -> recipesByPlan.get(planId).stream()).toList();
		var ingredients = recipePort.findIngredients(householdId, recipeIds.stream().distinct().toList());
		var items = addedUp(recipeIds, ingredients, Source.MEAL_PLANS);
		return saved(ShoppingList.of(householdId, userId, member.name(), name, items, now()));
	}

	@Override
	public ShoppingList updateShoppingList(UUID userId, UUID householdId, UUID shoppingListId, long version,
			String name, List<ShoppingListItemEdit> items) {
		var member = HouseholdAccess.require(householdPort, userId, householdId).member();
		var list = shoppingListPort.find(householdId, shoppingListId).orElseThrow(NotFoundException::new);
		var editor = new ShoppingListEditor(userId, member.name());
		var edited = list.edited(editor, version, name, items, properties.units());
		// An edit which changes nothing is not saved, so the version and the last change stay.
		if (edited == list) {
			return list;
		}
		shoppingListPort.save(edited);
		// Saving gives the list a new version, which the next edit has to send.
		var stored = shoppingListPort.find(householdId, shoppingListId).orElseThrow(NotFoundException::new);
		return edited.atVersion(stored.version());
	}

	@Override
	public void checkItem(UUID userId, UUID householdId, UUID shoppingListId, UUID itemId, boolean checked) {
		HouseholdAccess.require(householdPort, userId, householdId);
		if (!itemCheckPort.setChecked(householdId, shoppingListId, itemId, checked)) {
			throw new NotFoundException();
		}
	}

	@Override
	public void deleteShoppingList(UUID userId, UUID householdId, UUID shoppingListId) {
		HouseholdAccess.require(householdPort, userId, householdId);
		if (!shoppingListPort.delete(householdId, shoppingListId)) {
			throw new NotFoundException();
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<ShoppingListSummary> listShoppingLists(UUID userId, UUID householdId) {
		HouseholdAccess.require(householdPort, userId, householdId);
		return shoppingListPort.findSummaries(householdId);
	}

	/** Reports the first unavailable ID by its position in the request as it was sent, repeated IDs included. */
	private static void requireAvailable(List<UUID> requested, Predicate<UUID> available,
			IntFunction<RuntimeException> refusal) {
		for (var index = 0; index < requested.size(); index++) {
			if (!available.test(requested.get(index))) {
				throw refusal.apply(index);
			}
		}
	}

	private List<Ingredient> addedUp(List<UUID> recipeIds, Map<UUID, List<Ingredient>> ingredients,
			Source source) {
		// Puts the ingredients one after another in the order of the recipes. A recipe deleted meanwhile has none.
		var chosen = recipeIds.stream()
				.flatMap(recipeId -> ingredients.getOrDefault(recipeId, List.of()).stream())
				.toList();
		var items = ingredientSum.of(chosen);
		if (!ShoppingList.canHold(items)) {
			throw new ShoppingListTooLargeException(source);
		}
		return items;
	}

	private ShoppingList saved(ShoppingList shoppingList) {
		shoppingListPort.save(shoppingList);
		return shoppingList;
	}

	@Override
	@Transactional(readOnly = true)
	public ShoppingList getShoppingList(UUID userId, UUID householdId, UUID shoppingListId) {
		HouseholdAccess.require(householdPort, userId, householdId);
		return shoppingListPort.find(householdId, shoppingListId).orElseThrow(NotFoundException::new);
	}

	// The database keeps microseconds, the returned list must equal the stored one.
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
