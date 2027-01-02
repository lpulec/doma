package cz.pulec.doma.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

public record ShoppingList(UUID id, UUID householdId, UUID authorId, String authorName, String name,
		List<ShoppingListItem> items, Instant createdAt, long version,
		Optional<ShoppingListEditor> lastChangedBy) {

	private static final int MAX_ITEMS = 500;
	private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999.99");

	public ShoppingList {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(householdId, "householdId");
		Objects.requireNonNull(authorId, "authorId");
		Objects.requireNonNull(authorName, "authorName");
		Objects.requireNonNull(name, "name");
		items = List.copyOf(items);
		Objects.requireNonNull(createdAt, "createdAt");
		Objects.requireNonNull(lastChangedBy, "lastChangedBy");
	}

	/** A new list of items typed by hand. They are kept as typed, nothing is added up. */
	public static ShoppingList typed(UUID householdId, UUID authorId, String authorName, String name,
			List<Ingredient> typed, Collection<String> allowedUnits, Instant createdAt) {
		for (var index = 0; index < typed.size(); index++) {
			requireValid(typed.get(index), index, allowedUnits);
		}
		return of(householdId, authorId, authorName, name, typed, createdAt);
	}

	/** A new list with an item for every ingredient, none of them checked off. */
	public static ShoppingList of(UUID householdId, UUID authorId, String authorName, String name,
			List<Ingredient> ingredients, Instant createdAt) {
		var items = ingredients.stream().map(ShoppingList::newItem).toList();
		return new ShoppingList(UUID.randomUUID(), householdId, authorId, authorName, name, items, createdAt, 0,
				Optional.empty());
	}

	private static ShoppingListItem newItem(Ingredient typed) {
		return new ShoppingListItem(UUID.randomUUID(), typed.name(), typed.amount(), typed.unit(), false);
	}

	/**
	 * The list with the new name and items, in the order of the edit. The list itself when nothing changes.
	 * An edit of another version than this one would overwrite a change which its editor has not seen.
	 */
	public ShoppingList edited(ShoppingListEditor editor, long editedVersion, String newName,
			List<ShoppingListItemEdit> edits, Collection<String> allowedUnits) {
		if (editedVersion != version) {
			throw new ConcurrentChangeException();
		}
		// The items which can still be kept, each of them only once.
		var unused = new HashMap<UUID, ShoppingListItem>();
		items.forEach(item -> unused.put(item.id(), item));
		var editedItems = new ArrayList<ShoppingListItem>();
		for (var index = 0; index < edits.size(); index++) {
			var edit = edits.get(index);
			requireValid(edit.ingredient(), index, allowedUnits);
			editedItems.add(edit.id().isEmpty()
					? newItem(edit.ingredient())
					: kept(unused.remove(edit.id().get()), edit.ingredient(), index));
		}
		if (newName.equals(name) && sameContent(editedItems)) {
			return this;
		}
		return new ShoppingList(id, householdId, authorId, authorName, newName, editedItems, createdAt, version,
				Optional.of(editor));
	}

	/** Whether the items are within the limits of their count and of their amounts. */
	public static boolean canHold(List<Ingredient> items) {
		// An item without an amount is within the limit of amounts.
		return items.size() <= MAX_ITEMS && items.stream()
				.flatMap(item -> item.amount().stream())
				.allMatch(amount -> amount.compareTo(MAX_AMOUNT) <= 0);
	}

	public ShoppingList atVersion(long newVersion) {
		return new ShoppingList(id, householdId, authorId, authorName, name, items, createdAt, newVersion,
				lastChangedBy);
	}

	private boolean sameContent(List<ShoppingListItem> others) {
		// Compares the items place by place, so that a changed order is a change too.
		return items.size() == others.size() && IntStream.range(0, items.size())
				.allMatch(index -> items.get(index).hasSameContentAs(others.get(index)));
	}

	private static void requireValid(Ingredient item, int index, Collection<String> allowedUnits) {
		item.invalidProperty(allowedUnits).ifPresent(property -> {
			throw new InvalidItemException(index, property);
		});
	}

	private static ShoppingListItem kept(ShoppingListItem item, Ingredient edited, int index) {
		if (item == null) {
			throw new InvalidItemException(index, "id");
		}
		return new ShoppingListItem(item.id(), edited.name(), edited.amount(), edited.unit(), item.checked());
	}

}
