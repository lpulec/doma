package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.MealPlanApi;
import cz.pulec.doma.adapters.in.web.api.model.MealPlan;
import cz.pulec.doma.adapters.in.web.api.model.MealPlanRequest;
import cz.pulec.doma.adapters.in.web.api.model.MealPlans;
import cz.pulec.doma.adapters.in.web.mapper.MealPlanWebMapper;
import cz.pulec.doma.adapters.in.web.security.SignedInUser;
import cz.pulec.doma.application.ports.in.CreateMealPlanUseCase;
import cz.pulec.doma.application.ports.in.DeleteMealPlanUseCase;
import cz.pulec.doma.application.ports.in.GetMealPlanUseCase;
import cz.pulec.doma.application.ports.in.ListMealPlansUseCase;
import cz.pulec.doma.application.ports.in.UpdateMealPlanUseCase;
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
class MealPlanController implements MealPlanApi {

	@NonNull
	private final CreateMealPlanUseCase createMealPlan;
	@NonNull
	private final GetMealPlanUseCase getMealPlan;
	@NonNull
	private final ListMealPlansUseCase listMealPlans;
	@NonNull
	private final UpdateMealPlanUseCase updateMealPlan;
	@NonNull
	private final DeleteMealPlanUseCase deleteMealPlan;
	@NonNull
	private final MealPlanWebMapper mapper;

	@Override
	public ResponseEntity<MealPlan> createMealPlan(UUID householdId, MealPlanRequest request) {
		var plan = createMealPlan.createMealPlan(SignedInUser.id(), householdId, request.getName(),
				request.getRecipeIds());
		return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(plan));
	}

	@Override
	public ResponseEntity<MealPlan> getMealPlan(UUID householdId, UUID mealPlanId) {
		var plan = getMealPlan.getMealPlan(SignedInUser.id(), householdId, mealPlanId);
		return ResponseEntity.ok(mapper.toResponse(plan));
	}

	@Override
	public ResponseEntity<MealPlans> listMealPlans(UUID householdId) {
		var plans = listMealPlans.listMealPlans(SignedInUser.id(), householdId);
		return ResponseEntity.ok(mapper.toResponse(plans));
	}

	@Override
	public ResponseEntity<MealPlan> updateMealPlan(UUID householdId, UUID mealPlanId, MealPlanRequest request) {
		var plan = updateMealPlan.updateMealPlan(SignedInUser.id(), householdId, mealPlanId, request.getName(),
				request.getRecipeIds());
		return ResponseEntity.ok(mapper.toResponse(plan));
	}

	@Override
	public ResponseEntity<Void> deleteMealPlan(UUID householdId, UUID mealPlanId) {
		deleteMealPlan.deleteMealPlan(SignedInUser.id(), householdId, mealPlanId);
		return ResponseEntity.noContent().build();
	}

}
