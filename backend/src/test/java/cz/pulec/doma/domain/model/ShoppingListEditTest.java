package cz.pulec.doma.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShoppingListEditTest {

	private static final List<String> UNITS = List.of("l");
	private static final ShoppingListEditor TOMAS = new ShoppingListEditor(UUID.randomUUID(), "Tomáš");

	private final ShoppingListItem milk = new ShoppingListItem(UUID.randomUUID(), "Mléko",
			Optional.of(BigDecimal.ONE), Optional.of("l"), true);
	private final ShoppingListItem salt = new ShoppingListItem(UUID.randomUUID(), "Sůl", Optional.empty(),
			Optional.empty(), false);
	private final ShoppingList list = new ShoppingList(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
			"Petra", "Nákup", List.of(milk, salt), Instant.parse("2027-01-02T10:00:00Z"), 3,
			Optional.empty());

	@Test
	void keptItemStaysCheckedNewOneIsNotAndMissingOneIsRemoved() {
		var edited = list.edited(TOMAS, 3, "Sobota", List.of(new ShoppingListItemEdit(Optional.empty(), plain("Chléb")),
				edit(milk.id(), "Mléko")), UNITS);

		assertThat(edited.name()).isEqualTo("Sobota");
		assertThat(edited.items()).extracting(ShoppingListItem::name, ShoppingListItem::checked)
				.containsExactly(tuple("Chléb", false), tuple("Mléko", true));
		assertThat(edited.items().get(1).id()).isEqualTo(milk.id());
		assertThat(edited.items().get(0).id()).isNotNull().isNotEqualTo(salt.id());
		assertThat(edited).extracting(ShoppingList::id, ShoppingList::authorName, ShoppingList::createdAt,
				ShoppingList::version).containsExactly(list.id(), "Petra", list.createdAt(), 3L);
	}

	@ParameterizedTest
	@CsvSource({"unknown", "repeated"})
	void itemIdWhichIsNotInTheListOrIsThereTwiceIsRefused(String what) {
		var second = "unknown".equals(what) ? UUID.randomUUID() : milk.id();

		assertThatExceptionOfType(InvalidItemException.class)
				.isThrownBy(() -> list.edited(TOMAS, 3, "Nákup", List.of(edit(milk.id(), "Mléko"), edit(second, "Mléko")),
						UNITS))
				.extracting(InvalidItemException::index, InvalidItemException::property)
				.containsExactly(1, "id");
	}

	@Test
	void editedItemHasTheSameRulesAsATypedOne() {
		var unitWithoutAmount = new Ingredient("Mléko", Optional.empty(), Optional.of("l"));

		assertThatExceptionOfType(InvalidItemException.class)
				.isThrownBy(() -> list.edited(TOMAS, 3, "Nákup",
						List.of(new ShoppingListItemEdit(Optional.of(milk.id()), unitWithoutAmount)), UNITS))
				.extracting(InvalidItemException::index)
				.isEqualTo(0);
	}

	@Test
	void changedListIsLastChangedByTheEditor() {
		var edited = list.edited(TOMAS, 3, "Sobota", List.of(), UNITS);

		assertThat(edited.lastChangedBy()).contains(TOMAS);
	}

	@Test
	void editWhichChangesNothingKeepsTheList() {
		// The same amount, written with other decimal places.
		var sameMilk = new Ingredient("Mléko", Optional.of(new BigDecimal("1.00")), Optional.of("l"));

		var edited = list.edited(TOMAS, 3, "Nákup", List.of(
				new ShoppingListItemEdit(Optional.of(milk.id()), sameMilk), edit(salt.id(), "Sůl")), UNITS);

		assertThat(edited).isSameAs(list);
	}

	@Test
	void editOfAnotherVersionIsRefused() {
		assertThatExceptionOfType(ConcurrentChangeException.class)
				.isThrownBy(() -> list.edited(TOMAS, 2, "Sobota", List.of(), UNITS));
	}

	private static ShoppingListItemEdit edit(UUID id, String name) {
		return new ShoppingListItemEdit(Optional.of(id), plain(name));
	}

	private static Ingredient plain(String name) {
		return new Ingredient(name, Optional.empty(), Optional.empty());
	}

}
