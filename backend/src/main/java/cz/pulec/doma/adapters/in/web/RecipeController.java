package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.RecipeApi;
import cz.pulec.doma.adapters.in.web.api.model.IngredientUnits;
import cz.pulec.doma.adapters.in.web.api.model.RatingRequest;
import cz.pulec.doma.adapters.in.web.api.model.Recipe;
import cz.pulec.doma.adapters.in.web.api.model.RecipeLabels;
import cz.pulec.doma.adapters.in.web.api.model.RecipePage;
import cz.pulec.doma.adapters.in.web.api.model.RecipeRating;
import cz.pulec.doma.adapters.in.web.api.model.RecipeRequest;
import cz.pulec.doma.adapters.in.web.api.model.RecipeSort;
import cz.pulec.doma.adapters.in.web.api.model.SortDirection;
import cz.pulec.doma.adapters.in.web.mapper.RecipeWebMapper;
import cz.pulec.doma.adapters.in.web.security.SignedInUser;
import cz.pulec.doma.application.ports.in.AddRecipeUseCase;
import cz.pulec.doma.application.ports.in.DeleteRecipeUseCase;
import cz.pulec.doma.application.ports.in.GetRecipeUseCase;
import cz.pulec.doma.application.ports.in.ListLabelsUseCase;
import cz.pulec.doma.application.ports.in.ListRecipesUseCase;
import cz.pulec.doma.application.ports.in.ListUnitsUseCase;
import cz.pulec.doma.application.ports.in.RateRecipeUseCase;
import cz.pulec.doma.application.ports.in.UpdateRecipeUseCase;
import java.util.UUID;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
class RecipeController implements RecipeApi {

	@NonNull
	private final AddRecipeUseCase addRecipe;
	@NonNull
	private final GetRecipeUseCase getRecipe;
	@NonNull
	private final ListRecipesUseCase listRecipes;
	@NonNull
	private final RateRecipeUseCase rateRecipe;
	@NonNull
	private final UpdateRecipeUseCase updateRecipe;
	@NonNull
	private final DeleteRecipeUseCase deleteRecipe;
	@NonNull
	private final ListLabelsUseCase listLabels;
	@NonNull
	private final ListUnitsUseCase listUnits;
	@NonNull
	private final RecipeWebMapper mapper;

	@Override
	public ResponseEntity<Recipe> addRecipe(UUID householdId, RecipeRequest request) {
		var recipe = addRecipe.addRecipe(SignedInUser.id(), householdId, mapper.toDomain(request));
		return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(recipe));
	}

	@Override
	public ResponseEntity<Recipe> getRecipe(UUID householdId, UUID recipeId) {
		var recipe = getRecipe.getRecipe(SignedInUser.id(), householdId, recipeId);
		return ResponseEntity.ok(mapper.toResponse(recipe));
	}

	@Override
	public ResponseEntity<RecipePage> listRecipes(UUID householdId, Integer page, Integer size, RecipeSort sort,
			SortDirection direction) {
		var recipes = listRecipes.listRecipes(SignedInUser.id(), householdId, page,
				PageSizes.requireOffered(size), mapper.toOrder(sort, direction));
		return ResponseEntity.ok(mapper.toResponse(recipes));
	}

	@Override
	public ResponseEntity<RecipeRating> rateRecipe(UUID householdId, UUID recipeId, RatingRequest request) {
		var rating = rateRecipe.rateRecipe(SignedInUser.id(), householdId, recipeId, request.getStars());
		return ResponseEntity.ok(mapper.toResponse(rating));
	}

	@Override
	public ResponseEntity<Recipe> updateRecipe(UUID householdId, UUID recipeId, RecipeRequest request) {
		var recipe = updateRecipe.updateRecipe(SignedInUser.id(), householdId, recipeId, mapper.toDomain(request));
		return ResponseEntity.ok(mapper.toResponse(recipe));
	}

	@Override
	public ResponseEntity<Void> deleteRecipe(UUID householdId, UUID recipeId) {
		deleteRecipe.deleteRecipe(SignedInUser.id(), householdId, recipeId);
		return ResponseEntity.noContent().build();
	}

	@Override
	public ResponseEntity<RecipeLabels> listRecipeLabels(UUID householdId) {
		var labels = listLabels.listLabels(SignedInUser.id(), householdId);
		return ResponseEntity.ok(new RecipeLabels().labels(labels));
	}

	@Override
	public ResponseEntity<IngredientUnits> listIngredientUnits() {
		return ResponseEntity.ok(new IngredientUnits().units(listUnits.listUnits()));
	}

}
