package cz.pulec.doma.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

import cz.pulec.doma.TestcontainersConfiguration;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.ShoppingList;
import cz.pulec.doma.domain.model.ShoppingListEditor;
import cz.pulec.doma.domain.model.ShoppingListItem;
import cz.pulec.doma.domain.model.ShoppingListItemEdit;
import cz.pulec.doma.domain.model.ShoppingListSummary;
import cz.pulec.doma.domain.model.UserAccount;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

@DataJpaTest(includeFilters = @Filter(type = FilterType.REGEX,
		pattern = "cz\\.pulec\\.doma\\.adapters\\.out\\.persistence\\..*"))
@Import(TestcontainersConfiguration.class)
class ShoppingListPersistenceAdapterIT {

	@Autowired
	private ShoppingListPersistenceAdapter adapter;

	@Autowired
	private HouseholdPersistenceAdapter householdAdapter;

	@Autowired
	private UserAccountPersistenceAdapter userAccountAdapter;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	@DisplayName("The one where a saved list is read back with its items in order, by its household only.")
	void savedListIsReadBackByItsHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var list = ShoppingList.typed(household.id(), petra.id(), "Petra", "Nákup",
				List.of(ingredient("Mouka", "500.00", "g"), ingredient("Mléko", "1.50", "l"),
						new Ingredient("Sůl", Optional.empty(), Optional.empty())),
				List.of("g", "l"), Instant.parse("2027-01-02T10:00:00Z"));

		adapter.save(list);
		entityManager.flush();
		entityManager.clear();

		assertThat(adapter.find(household.id(), list.id())).contains(list);
		assertThat(adapter.find(UUID.randomUUID(), list.id())).isEmpty();
	}

	@Test
	@DisplayName("The one where saving a list again changes its items in place and never whether they are checked.")
	void savingAgainChangesTheItemsInPlace() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var list = ShoppingList.typed(household.id(), petra.id(), "Petra", "Nákup",
				List.of(ingredient("Mléko", "1.00", "l"), ingredient("Mouka", "500.00", "g")), List.of("g", "l"),
				Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(list);
		flushAndClear();
		var milk = list.items().getFirst();
		var edited = new ShoppingList(list.id(), household.id(), petra.id(), "Petra", "Sobota",
				List.of(new ShoppingListItem(UUID.randomUUID(), "Chléb", Optional.empty(), Optional.empty(), false),
						new ShoppingListItem(milk.id(), "Mléko", Optional.of(new BigDecimal("2.00")),
								Optional.of("l"), true)),
				list.createdAt(), 0, Optional.empty());

		adapter.save(edited);
		flushAndClear();

		var saved = adapter.find(household.id(), list.id()).orElseThrow();
		assertThat(saved.name()).isEqualTo("Sobota");
		assertThat(saved.items()).extracting(ShoppingListItem::name, ShoppingListItem::checked)
				.containsExactly(tuple("Chléb", false), tuple("Mléko", false));
		assertThat(saved.items().get(1).id()).isEqualTo(milk.id());
		assertThat(saved.items().get(1).amount()).contains(new BigDecimal("2.00"));
	}

	@Test
	@DisplayName("The one where lists are listed from the newest and deleted by their household only.")
	void listsAreListedNewestFirstAndDeletedByTheirHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		// Saved neither from the oldest nor from the newest.
		var lists = List.of(2, 3, 1).stream()
				.map(day -> ShoppingList.typed(household.id(), petra.id(), "Petra", "Nákup " + day,
						List.of(ingredient("Mléko", "1.00", "l")), List.of("l"),
						Instant.parse("2027-01-0%dT10:00:00Z".formatted(day))))
				.toList();
		lists.forEach(adapter::save);
		flushAndClear();
		var newest = lists.get(1);

		adapter.delete(UUID.randomUUID(), newest.id());
		flushAndClear();
		assertThat(adapter.findSummaries(household.id())).extracting(ShoppingListSummary::name)
				.containsExactly("Nákup 3", "Nákup 2", "Nákup 1");

		adapter.delete(household.id(), newest.id());
		flushAndClear();
		assertThat(adapter.findSummaries(household.id())).extracting(ShoppingListSummary::name)
				.containsExactly("Nákup 2", "Nákup 1");
		assertThat(adapter.findSummaries(UUID.randomUUID())).isEmpty();
	}

	@Test
	@DisplayName("The one where who changed the list is read back, with the list and among the lists.")
	void lastChangeIsReadBack() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var list = ShoppingList.typed(household.id(), petra.id(), "Petra", "Nákup",
				List.of(ingredient("Mléko", "1.00", "l")), List.of("l"), Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(list);
		flushAndClear();
		var editor = new ShoppingListEditor(petra.id(), "Petra");

		adapter.save(list.edited(editor, 0, "Sobota", List.of(), List.of()));
		flushAndClear();

		assertThat(adapter.find(household.id(), list.id()).orElseThrow().lastChangedBy()).contains(editor);
		assertThat(adapter.findSummaries(household.id())).singleElement()
				.extracting(ShoppingListSummary::updatedByName)
				.isEqualTo(Optional.of("Petra"));
	}

	@Test
	@DisplayName("The one where an item is checked off and back, only in its own list and household.")
	void itemIsCheckedOffInItsListAndHouseholdOnly() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var list = ShoppingList.typed(household.id(), petra.id(), "Petra", "Nákup",
				List.of(ingredient("Mléko", "1.00", "l")), List.of("l"), Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(list);
		flushAndClear();
		var milk = list.items().getFirst().id();

		assertThat(adapter.setChecked(UUID.randomUUID(), list.id(), milk, true)).isFalse();
		assertThat(adapter.setChecked(household.id(), UUID.randomUUID(), milk, true)).isFalse();
		assertThat(adapter.setChecked(household.id(), list.id(), UUID.randomUUID(), true)).isFalse();
		assertThat(adapter.find(household.id(), list.id())).contains(list);
		assertThat(adapter.setChecked(household.id(), list.id(), milk, true)).isTrue();
		var checked = adapter.find(household.id(), list.id()).orElseThrow();
		assertThat(checked.items()).extracting(ShoppingListItem::checked).containsExactly(true);
		assertThat(checked.version()).isZero();
		assertThat(adapter.setChecked(household.id(), list.id(), milk, false)).isTrue();
		assertThat(adapter.find(household.id(), list.id())).contains(list);
	}

	@Test
	@DisplayName("The one where changing only the amount of an item increases the version.")
	void changeOfAnItemIncreasesTheVersion() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var list = ShoppingList.typed(household.id(), petra.id(), "Petra", "Nákup",
				List.of(ingredient("Mléko", "1.00", "l")), List.of("l"), Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(list);
		flushAndClear();
		var editor = new ShoppingListEditor(petra.id(), "Petra");
		var milk = Optional.of(list.items().getFirst().id());
		// The first edit also writes who changed the list, the second one by the same member changes the item only.
		adapter.save(list.edited(editor, 0, "Nákup",
				List.of(new ShoppingListItemEdit(milk, ingredient("Mléko", "2.00", "l"))), List.of("l")));
		flushAndClear();
		var once = adapter.find(household.id(), list.id()).orElseThrow();

		adapter.save(once.edited(editor, once.version(), "Nákup",
				List.of(new ShoppingListItemEdit(milk, ingredient("Mléko", "3.00", "l"))), List.of("l")));
		flushAndClear();

		assertThat(adapter.find(household.id(), list.id()).orElseThrow().version()).isGreaterThan(once.version());
	}

	@Test
	@DisplayName("The one where the list was changed between loading and saving an edit.")
	void editOfAListChangedMeanwhileIsRefused() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var list = ShoppingList.typed(household.id(), petra.id(), "Petra", "Nákup", List.of(), List.of(),
				Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(list);
		flushAndClear();
		var edited = adapter.find(household.id(), list.id()).orElseThrow()
				.edited(new ShoppingListEditor(petra.id(), "Petra"), 0, "Sobota", List.of(), List.of());
		// Stands for the change of another request, which the loaded entity does not know about.
		entityManager.getEntityManager()
				.createNativeQuery("update shopping_list set version = version + 1")
				.executeUpdate();

		assertThatExceptionOfType(ConcurrentChangeException.class).isThrownBy(() -> adapter.save(edited));
	}

	@Test
	@DisplayName("The one where a renamed member is shown under the new name, and the version stays.")
	void memberIsRenamedAsAuthorAndLastEditor() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var list = ShoppingList.typed(household.id(), petra.id(), "Petra", "Nákup", List.of(), List.of(),
				Instant.parse("2027-01-02T10:00:00Z"));
		// A new list has no last change, so it is saved first and changed after that.
		adapter.save(list);
		flushAndClear();
		adapter.save(list.edited(new ShoppingListEditor(petra.id(), "Petra"), 0, "Sobota", List.of(), List.of()));
		flushAndClear();
		var version = adapter.find(household.id(), list.id()).orElseThrow().version();

		adapter.renameMember(UUID.randomUUID(), petra.id(), "Cizí");
		adapter.renameMember(household.id(), petra.id(), "Péťa");
		flushAndClear();

		var renamed = adapter.find(household.id(), list.id()).orElseThrow();
		assertThat(renamed.authorName()).isEqualTo("Péťa");
		assertThat(renamed.lastChangedBy()).contains(new ShoppingListEditor(petra.id(), "Péťa"));
		assertThat(renamed.version()).isEqualTo(version);
	}

	@Test
	@DisplayName("The one where an item is checked off between loading and saving an edit, and stays checked.")
	void checkMadeDuringAnEditIsKept() {
		var petra = saveAccount();
		var household = saveHousehold(petra);
		var list = ShoppingList.typed(household.id(), petra.id(), "Petra", "Nákup",
				List.of(ingredient("Mléko", "1.00", "l")), List.of("l"), Instant.parse("2027-01-02T10:00:00Z"));
		adapter.save(list);
		flushAndClear();
		var edited = adapter.find(household.id(), list.id()).orElseThrow()
				.edited(new ShoppingListEditor(petra.id(), "Petra"), 0, "Sobota", List.of(
						new ShoppingListItemEdit(Optional.of(list.items().getFirst().id()),
								ingredient("Mléko", "2.00", "l"))), List.of("l"));
		// Stands for the check of another request, which the loaded entity does not know about.
		entityManager.getEntityManager()
				.createNativeQuery("update shopping_list_item set checked = true")
				.executeUpdate();

		adapter.save(edited);
		flushAndClear();

		assertThat(adapter.find(household.id(), list.id()).orElseThrow().items())
				.extracting(ShoppingListItem::checked)
				.containsExactly(true);
	}

	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}

	private static Ingredient ingredient(String name, String amount, String unit) {
		return new Ingredient(name, Optional.of(new BigDecimal(amount)), Optional.of(unit));
	}

	private UserAccount saveAccount() {
		var id = UUID.randomUUID();
		var account = new UserAccount(id, id + "@example.com", id.toString());
		userAccountAdapter.save(account);
		return account;
	}

	private Household saveHousehold(UserAccount founder) {
		var household = Household.found("Novákovi", founder, "Petra");
		householdAdapter.save(household);
		return household;
	}

}
