package cz.pulec.doma.application.service;

import cz.pulec.doma.application.ports.in.CreateMealPlanUseCase;
import cz.pulec.doma.application.ports.in.DeleteMealPlanUseCase;
import cz.pulec.doma.application.ports.in.GetMealPlanUseCase;
import cz.pulec.doma.application.ports.in.ListMealPlansUseCase;
import cz.pulec.doma.application.ports.in.UpdateMealPlanUseCase;
import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.application.ports.out.MealPlanPort;
import cz.pulec.doma.application.ports.out.RecipePort;
import cz.pulec.doma.domain.model.MealPlan;
import cz.pulec.doma.domain.model.MealPlanChangeForbiddenException;
import cz.pulec.doma.domain.model.MealPlanRecipe;
import cz.pulec.doma.domain.model.MealPlanView;
import cz.pulec.doma.domain.model.Membership;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.UnavailableRecipeException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class MealPlanService implements CreateMealPlanUseCase, GetMealPlanUseCase, ListMealPlansUseCase,
		UpdateMealPlanUseCase, DeleteMealPlanUseCase {

	@NonNull
	private final HouseholdPort householdPort;
	@NonNull
	private final MealPlanPort mealPlanPort;
	@NonNull
	private final RecipePort recipePort;

	@Override
	public MealPlanView createMealPlan(UUID userId, UUID householdId, String name, List<UUID> recipeIds) {
		var membership = HouseholdAccess.require(householdPort, userId, householdId);
		var mealPlan = new MealPlan(UUID.randomUUID(), householdId, userId, membership.member().name(), name,
				recipesOf(householdId, recipeIds),
				// The database keeps microseconds, so the plan is returned as it will be read again.
				Instant.now().truncatedTo(ChronoUnit.MICROS));
		mealPlanPort.save(mealPlan);
		return viewOf(mealPlan, membership);
	}

	@Override
	@Transactional(readOnly = true)
	public List<MealPlanView> listMealPlans(UUID userId, UUID householdId) {
		var membership = HouseholdAccess.require(householdPort, userId, householdId);
		// Adds to every plan whether this member may edit it.
		return mealPlanPort.findAll(householdId).stream().map(plan -> viewOf(plan, membership)).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public MealPlanView getMealPlan(UUID userId, UUID householdId, UUID mealPlanId) {
		var membership = HouseholdAccess.require(householdPort, userId, householdId);
		var mealPlan = findPlan(householdId, mealPlanId);
		return viewOf(mealPlan, membership);
	}

	@Override
	public MealPlanView updateMealPlan(UUID userId, UUID householdId, UUID mealPlanId, String name,
			List<UUID> recipeIds) {
		var membership = HouseholdAccess.require(householdPort, userId, householdId);
		var mealPlan = findEditablePlan(membership, mealPlanId);
		var edited = mealPlan.withContent(name, recipesOf(householdId, recipeIds));
		mealPlanPort.save(edited);
		return viewOf(edited, membership);
	}

	private MealPlan findEditablePlan(Membership membership, UUID mealPlanId) {
		var mealPlan = findPlan(membership.householdId(), mealPlanId);
		if (!mealPlan.isEditableBy(membership)) {
			throw new MealPlanChangeForbiddenException();
		}
		return mealPlan;
	}

	private MealPlan findPlan(UUID householdId, UUID mealPlanId) {
		return mealPlanPort.find(householdId, mealPlanId).orElseThrow(NotFoundException::new);
	}

	@Override
	public void deleteMealPlan(UUID userId, UUID householdId, UUID mealPlanId) {
		findEditablePlan(HouseholdAccess.require(householdPort, userId, householdId), mealPlanId);
		mealPlanPort.delete(householdId, mealPlanId);
	}

	private static MealPlanView viewOf(MealPlan mealPlan, Membership membership) {
		return new MealPlanView(mealPlan, mealPlan.isEditableBy(membership));
	}

	private List<MealPlanRecipe> recipesOf(UUID householdId, List<UUID> recipeIds) {
		var names = recipePort.findNames(householdId, recipeIds);
		// Keeps the order of the request and adds to every ID the current name of its recipe. A recipe without one
		// is not in the household.
		return IntStream.range(0, recipeIds.size())
				.mapToObj(index -> {
					var id = recipeIds.get(index);
					var recipeName = Optional.ofNullable(names.get(id))
							.orElseThrow(() -> new UnavailableRecipeException(index));
					return new MealPlanRecipe(id, recipeName);
				})
				.toList();
	}

}
