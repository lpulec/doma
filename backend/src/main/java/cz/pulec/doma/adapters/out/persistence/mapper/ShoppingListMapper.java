package cz.pulec.doma.adapters.out.persistence.mapper;

import cz.pulec.doma.adapters.out.persistence.ShoppingListEntity;
import cz.pulec.doma.adapters.out.persistence.ShoppingListItemEntity;
import cz.pulec.doma.adapters.out.persistence.ShoppingListSummaryRow;
import cz.pulec.doma.domain.model.ShoppingList;
import cz.pulec.doma.domain.model.ShoppingListEditor;
import cz.pulec.doma.domain.model.ShoppingListItem;
import cz.pulec.doma.domain.model.ShoppingListSummary;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ShoppingListMapper {

	@Mapping(target = "lastChangedBy", expression = "java(toEditor(entity))")
	ShoppingList toDomain(ShoppingListEntity entity);

	ShoppingListSummary toSummary(ShoppingListSummaryRow row);

	default Optional<ShoppingListEditor> toEditor(ShoppingListEntity entity) {
		return Optional.ofNullable(entity.getUpdatedById())
				.map(userId -> new ShoppingListEditor(userId, entity.getUpdatedByName()));
	}

	@Mapping(target = "updatedById", ignore = true)
	@Mapping(target = "updatedByName", ignore = true)
	@Mapping(target = "version", ignore = true)
	ShoppingListEntity toEntity(ShoppingList shoppingList);

	@Mapping(target = "position", ignore = true)
	ShoppingListItemEntity toEntity(ShoppingListItem item);

	/** Changes the name and the items. An item which stays keeps its entity, so its row is updated. */
	default void updateEntity(ShoppingList shoppingList, ShoppingListEntity entity) {
		entity.setName(shoppingList.name());
		shoppingList.lastChangedBy().ifPresent(editor -> {
			entity.setUpdatedById(editor.userId());
			entity.setUpdatedByName(editor.name());
		});
		var saved = entity.getItems().stream()
				.collect(Collectors.toMap(ShoppingListItemEntity::getId, Function.identity()));
		var items = new ArrayList<ShoppingListItemEntity>();
		for (var position = 0; position < shoppingList.items().size(); position++) {
			var item = shoppingList.items().get(position);
			var target = Optional.ofNullable(saved.get(item.id())).orElseGet(() -> toEntity(item));
			updateItem(item, target);
			target.setPosition(position);
			items.add(target);
		}
		entity.getItems().clear();
		entity.getItems().addAll(items);
	}

	@Mapping(target = "position", ignore = true)
	@Mapping(target = "checked", ignore = true)
	void updateItem(ShoppingListItem item, @MappingTarget ShoppingListItemEntity entity);

	/** The place of an item in the list is stored with it. */
	default List<ShoppingListItemEntity> toEntities(List<ShoppingListItem> items) {
		var entities = new ArrayList<ShoppingListItemEntity>();
		for (var position = 0; position < items.size(); position++) {
			var entity = toEntity(items.get(position));
			entity.setPosition(position);
			entities.add(entity);
		}
		return entities;
	}

}
