package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.adapters.out.persistence.mapper.MealPlanMapper;
import cz.pulec.doma.application.ports.out.MealPlanPort;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.MealPlan;
import cz.pulec.doma.domain.model.RecipeDeletedException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MealPlanPersistenceAdapter implements MealPlanPort {

	@NonNull
	private final MealPlanRepository repository;
	@NonNull
	private final RecipeRepository recipeRepository;
	@NonNull
	private final MealPlanMapper mapper;

	@Override
	public void save(@NonNull MealPlan mealPlan) {
		try {
			// A saved plan is changed in place, so that its version guards against simultaneous changes.
			repository.findById(mealPlan.id()).ifPresentOrElse(saved -> mapper.updateEntity(mealPlan, saved),
					() -> repository.save(mapper.toEntity(mealPlan)));
			// Flushing reveals a conflict here and not only when the transaction ends.
			repository.flush();
		} catch (OptimisticLockingFailureException e) {
			throw new ConcurrentChangeException(e);
		} catch (DataIntegrityViolationException e) {
			if (isRecipeMissing(e)) {
				throw new RecipeDeletedException(e);
			}
			throw e;
		}
	}

	@Override
	public void delete(@NonNull UUID householdId, @NonNull UUID mealPlanId) {
		try {
			repository.findByIdAndHouseholdId(mealPlanId, householdId).ifPresent(repository::delete);
			repository.flush();
		} catch (OptimisticLockingFailureException e) {
			throw new ConcurrentChangeException(e);
		}
	}

	@Override
	public Optional<MealPlan> find(@NonNull UUID householdId, @NonNull UUID mealPlanId) {
		return repository.findByIdAndHouseholdId(mealPlanId, householdId)
				.map(plan -> mapper.toDomain(plan, recipeNames(householdId, List.of(plan))));
	}

	@Override
	public Map<UUID, List<UUID>> findRecipeIds(@NonNull UUID householdId, @NonNull Collection<UUID> mealPlanIds) {
		// Turns the found plans into a lookup of the IDs of their recipes by the ID of the plan.
		return repository.findByHouseholdIdAndIdIn(householdId, mealPlanIds).stream()
				.collect(Collectors.toMap(MealPlanEntity::getId,
						plan -> plan.getRecipes().stream().map(MealPlanRecipeEmbeddable::getRecipeId).toList()));
	}

	@Override
	public List<MealPlan> findAll(@NonNull UUID householdId) {
		var plans = repository.findByHouseholdIdOrderByCreatedAtDescId(householdId);
		var names = recipeNames(householdId, plans);
		// Puts every plan together with the names of its recipes.
		return plans.stream().map(plan -> mapper.toDomain(plan, names)).toList();
	}

	private static boolean isRecipeMissing(DataIntegrityViolationException exception) {
		return exception.getCause() instanceof ConstraintViolationException violation
				&& "meal_plan_recipe_recipe_id_fkey".equals(violation.getConstraintName());
	}

	private Map<UUID, String> recipeNames(UUID householdId, List<MealPlanEntity> plans) {
		// Collects the recipes of all the plans, so that their names are read by one query.
		var recipeIds = plans.stream()
				.flatMap(plan -> plan.getRecipes().stream())
				.map(MealPlanRecipeEmbeddable::getRecipeId)
				.distinct()
				.toList();
		// Turns the found rows into a lookup of the name by the ID of the recipe.
		return recipeRepository.findNames(householdId, recipeIds).stream()
				.collect(Collectors.toMap(RecipeName::id, RecipeName::name));
	}

	@Override
	public void renameAuthor(@NonNull UUID householdId, @NonNull UUID authorId, @NonNull String authorName) {
		repository.renameAuthor(householdId, authorId, authorName);
	}

}
