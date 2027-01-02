package cz.pulec.doma.adapters.in.web;

import cz.pulec.doma.adapters.in.web.api.ShoppingListApi;
import cz.pulec.doma.adapters.in.web.api.model.CheckItemRequest;
import cz.pulec.doma.adapters.in.web.api.model.CreateShoppingListRequest;
import cz.pulec.doma.adapters.in.web.api.model.ShoppingList;
import cz.pulec.doma.adapters.in.web.api.model.ShoppingListFromMealPlansRequest;
import cz.pulec.doma.adapters.in.web.api.model.ShoppingListFromRecipesRequest;
import cz.pulec.doma.adapters.in.web.api.model.ShoppingLists;
import cz.pulec.doma.adapters.in.web.api.model.UpdateShoppingListRequest;
import cz.pulec.doma.adapters.in.web.mapper.ShoppingListWebMapper;
import cz.pulec.doma.adapters.in.web.security.SignedInUser;
import cz.pulec.doma.application.ports.in.CheckItemUseCase;
import cz.pulec.doma.application.ports.in.CreateShoppingListUseCase;
import cz.pulec.doma.application.ports.in.GetShoppingListUseCase;
import cz.pulec.doma.application.ports.in.UpdateShoppingListUseCase;
import cz.pulec.doma.application.ports.in.ListShoppingListsUseCase;
import cz.pulec.doma.application.ports.in.DeleteShoppingListUseCase;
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
class ShoppingListController implements ShoppingListApi {

	@NonNull
	private final CreateShoppingListUseCase createShoppingList;
	@NonNull
	private final GetShoppingListUseCase getShoppingList;
	@NonNull
	private final UpdateShoppingListUseCase updateShoppingList;
	@NonNull
	private final DeleteShoppingListUseCase deleteShoppingList;
	@NonNull
	private final ListShoppingListsUseCase listShoppingLists;
	@NonNull
	private final CheckItemUseCase checkItem;
	@NonNull
	private final ShoppingListWebMapper mapper;

	@Override
	public ResponseEntity<ShoppingList> createShoppingList(UUID householdId, CreateShoppingListRequest request) {
		var list = createShoppingList.createShoppingList(SignedInUser.id(), householdId, request.getName(),
				mapper.toDomain(request.getItems()));
		return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(list));
	}

	@Override
	public ResponseEntity<ShoppingList> getShoppingList(UUID householdId, UUID shoppingListId) {
		var list = getShoppingList.getShoppingList(SignedInUser.id(), householdId, shoppingListId);
		return ResponseEntity.ok(mapper.toResponse(list));
	}

	@Override
	public ResponseEntity<ShoppingLists> listShoppingLists(UUID householdId) {
		var lists = listShoppingLists.listShoppingLists(SignedInUser.id(), householdId);
		return ResponseEntity.ok(mapper.toListResponse(lists));
	}

	@Override
	public ResponseEntity<ShoppingList> createShoppingListFromRecipes(UUID householdId,
			ShoppingListFromRecipesRequest request) {
		var list = createShoppingList.createFromRecipes(SignedInUser.id(), householdId, request.getName(),
				request.getRecipeIds());
		return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(list));
	}

	@Override
	public ResponseEntity<ShoppingList> createShoppingListFromMealPlans(UUID householdId,
			ShoppingListFromMealPlansRequest request) {
		var list = createShoppingList.createFromMealPlans(SignedInUser.id(), householdId, request.getName(),
				request.getMealPlanIds());
		return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(list));
	}

	@Override
	public ResponseEntity<ShoppingList> updateShoppingList(UUID householdId,
			UUID shoppingListId, UpdateShoppingListRequest request) {
		var list = updateShoppingList.updateShoppingList(SignedInUser.id(), householdId, shoppingListId,
				request.getVersion(), request.getName(), mapper.toEdits(request.getItems()));
		return ResponseEntity.ok(mapper.toResponse(list));
	}

	@Override
	public ResponseEntity<Void> deleteShoppingList(UUID householdId, UUID shoppingListId) {
		deleteShoppingList.deleteShoppingList(SignedInUser.id(), householdId, shoppingListId);
		return ResponseEntity.noContent().build();
	}

	@Override
	public ResponseEntity<Void> checkShoppingListItem(UUID householdId, UUID shoppingListId, UUID itemId,
			CheckItemRequest request) {
		checkItem.checkItem(SignedInUser.id(), householdId, shoppingListId, itemId, request.getChecked());
		return ResponseEntity.noContent().build();
	}

}
