package cz.pulec.doma.adapters.in.web.mapper;

import cz.pulec.doma.adapters.in.web.api.model.Ingredient;
import cz.pulec.doma.adapters.in.web.api.model.ShoppingList;
import cz.pulec.doma.adapters.in.web.api.model.ShoppingLists;
import cz.pulec.doma.adapters.in.web.api.model.ShoppingListSummary;
import cz.pulec.doma.adapters.in.web.api.model.ShoppingListItemRequest;
import cz.pulec.doma.domain.model.ShoppingListItemEdit;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ShoppingListWebMapper {

	@Mapping(target = "updatedByName", source = "lastChangedBy.name")
	ShoppingList toResponse(cz.pulec.doma.domain.model.ShoppingList shoppingList);

	List<cz.pulec.doma.domain.model.Ingredient> toDomain(List<Ingredient> items);

	cz.pulec.doma.domain.model.Ingredient toIngredient(ShoppingListItemRequest item);

	default List<ShoppingListItemEdit> toEdits(List<ShoppingListItemRequest> items) {
		// Keeps the ID of an item apart from what the item should be.
		return items.stream()
				.map(item -> new ShoppingListItemEdit(Optional.ofNullable(item.getId()), toIngredient(item)))
				.toList();
	}

	default ShoppingLists toListResponse(List<cz.pulec.doma.domain.model.ShoppingListSummary> lists) {
		// Wraps the summaries in the object which the API returns.
		return new ShoppingLists(lists.stream().map(this::toResponse).toList());
	}

	ShoppingListSummary toResponse(cz.pulec.doma.domain.model.ShoppingListSummary list);

	default OffsetDateTime toOffsetDateTime(Instant instant) {
		return instant.atOffset(ZoneOffset.UTC);
	}

}
