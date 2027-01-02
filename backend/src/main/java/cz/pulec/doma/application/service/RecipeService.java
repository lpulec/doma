package cz.pulec.doma.application.service;

import cz.pulec.doma.application.ports.in.AddRecipeUseCase;
import cz.pulec.doma.application.ports.in.DeleteRecipeUseCase;
import cz.pulec.doma.application.ports.in.GetRecipeUseCase;
import cz.pulec.doma.application.ports.in.ListLabelsUseCase;
import cz.pulec.doma.application.ports.in.ListRecipesUseCase;
import cz.pulec.doma.application.ports.in.ListUnitsUseCase;
import cz.pulec.doma.application.ports.in.RateRecipeUseCase;
import cz.pulec.doma.application.ports.in.UpdateRecipeUseCase;
import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.LabelPort;
import cz.pulec.doma.application.ports.out.RecipePort;
import cz.pulec.doma.application.ports.out.RecipeRatingPort;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.Rating;
import cz.pulec.doma.domain.model.Recipe;
import cz.pulec.doma.domain.model.RecipeChangeForbiddenException;
import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.RecipeOrder;
import cz.pulec.doma.domain.model.RecipePage;
import cz.pulec.doma.domain.model.RecipeView;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
@EnableConfigurationProperties(RecipeProperties.class)
public class RecipeService implements AddRecipeUseCase, GetRecipeUseCase, ListRecipesUseCase, RateRecipeUseCase,
		UpdateRecipeUseCase, DeleteRecipeUseCase, ListLabelsUseCase, ListUnitsUseCase {

	@NonNull
	private final HouseholdPort householdPort;
	@NonNull
	private final RecipePort recipePort;
	@NonNull
	private final LabelPort labelPort;
	@NonNull
	private final RecipeRatingPort ratingPort;
	@NonNull
	private final RecipeProperties properties;

	@Override
	public RecipeView addRecipe(UUID userId, UUID householdId, RecipeDetails details) {
		var membership = requireMembership(userId, householdId);
		var member = membership.member();
		details.requireValidIngredients(properties.units());
		// The database keeps microseconds, the returned recipe must equal the stored one.
		var createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		var recipe = new Recipe(UUID.randomUUID(), householdId, userId, member.name(),
				withStoredLabels(householdId, details), createdAt);
		recipePort.save(recipe);
		return viewBy(membership, recipe, Rating.unrated());
	}

	@Override
	@Transactional(readOnly = true)
	public RecipeView getRecipe(UUID userId, UUID householdId, UUID recipeId) {
		var membership = requireMembership(userId, householdId);
		var recipe = findRecipe(householdId, recipeId);
		return viewBy(membership, recipe, ratingPort.find(recipeId, userId));
	}

	@Override
	public List<String> listUnits() {
		return properties.units();
	}

	@Override
	@Transactional(readOnly = true)
	public RecipePage listRecipes(UUID userId, UUID householdId, int page, int size, RecipeOrder order) {
		requireMembership(userId, householdId);
		return recipePort.findPage(householdId, page, size, order);
	}

	@Override
	@Transactional(readOnly = true)
	public List<String> listLabels(UUID userId, UUID householdId) {
		requireMembership(userId, householdId);
		return labelPort.findNames(householdId);
	}

	@Override
	public Rating rateRecipe(UUID userId, UUID householdId, UUID recipeId, int stars) {
		requireMembership(userId, householdId);
		if (!recipePort.exists(householdId, recipeId)) {
			throw new NotFoundException();
		}
		ratingPort.save(recipeId, userId, stars);
		return ratingPort.find(recipeId, userId);
	}

	@Override
	public RecipeView updateRecipe(UUID userId, UUID householdId, UUID recipeId, RecipeDetails details) {
		var membership = requireMembership(userId, householdId);
		var recipe = findEditableRecipe(membership, recipeId);
		details.requireValidIngredients(properties.units());
		var edited = recipe.withDetails(withStoredLabels(householdId, details));
		recipePort.save(edited);
		return viewBy(membership, edited, ratingPort.find(recipeId, userId));
	}

	@Override
	public void deleteRecipe(UUID userId, UUID householdId, UUID recipeId) {
		findEditableRecipe(requireMembership(userId, householdId), recipeId);
		recipePort.delete(householdId, recipeId);
	}

	/** A label the household already has keeps its first spelling. */
	private RecipeDetails withStoredLabels(UUID householdId, RecipeDetails details) {
		return details.withLabels(labelPort.store(householdId, details.labels()));
	}

	private static RecipeView viewBy(Membership membership, Recipe recipe, Rating rating) {
		return new RecipeView(recipe, recipe.isEditableBy(membership), rating);
	}

	private Recipe findEditableRecipe(Membership membership, UUID recipeId) {
		var recipe = findRecipe(membership.householdId(), recipeId);
		if (!recipe.isEditableBy(membership)) {
			throw new RecipeChangeForbiddenException();
		}
		return recipe;
	}

	private Recipe findRecipe(UUID householdId, UUID recipeId) {
		return recipePort.findById(householdId, recipeId).orElseThrow(NotFoundException::new);
	}

	private Membership requireMembership(UUID userId, UUID householdId) {
		return householdPort.findMembership(userId)
				.filter(membership -> membership.householdId().equals(householdId))
				.orElseThrow(NotFoundException::new);
	}

}
