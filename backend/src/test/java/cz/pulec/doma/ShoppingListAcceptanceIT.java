package cz.pulec.doma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Callable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.ResultActions;

@DisplayName("Shopping lists")
class ShoppingListAcceptanceIT extends HouseholdAcceptanceTest {

	private static final Pattern WRITTEN_INGREDIENT =
			Pattern.compile("(?<name>.*?)(?: (?<amount>[0-9.]+))?(?: (?<unit>g|kg|ml|l|ks|lžíce))?");

	@Nested
	@DisplayName("Should store items typed by hand as they were typed")
	class ShouldStoreItemsTypedByHand {

		@Test
		@DisplayName("The one where Lucie types Mléko 2 l, Mouka 500 g and Mouka 1 kg. All three stay separate, in "
				+ "this order.")
		void typedItemsStaySeparateInTheirOrder() throws Exception {
			var petra = signIn("google-petra-typed", "petra-typed@example.com");
			var householdId = createNovakovi(petra);
			invite(petra, householdId, "Lucie", "lucie-typed@example.com");
			var lucie = signIn("google-lucie-typed", "lucie-typed@example.com");
			acceptInvitation(lucie);

			var listId = createdId(createList(lucie, householdId, "Nákup", """
					[{"name":"Mléko","amount":2,"unit":"l"},
					{"name":"Mouka","amount":500,"unit":"g"},
					{"name":"Mouka","amount":1,"unit":"kg"}]"""));

			mockMvc.perform(get(listsPath(householdId) + "/" + listId).cookie(petra))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Nákup"))
					.andExpect(jsonPath("$.authorName").value("Lucie"))
					.andExpect(jsonPath("$.items[*].name", equalTo(List.of("Mléko", "Mouka", "Mouka"))))
					.andExpect(jsonPath("$.items[0].amount").value(2.0))
					.andExpect(jsonPath("$.items[1].amount").value(500.0))
					.andExpect(jsonPath("$.items[2].amount").value(1.0))
					.andExpect(jsonPath("$.items[*].unit", equalTo(List.of("l", "g", "kg"))))
					.andExpect(jsonPath("$.items[*].checked", equalTo(List.of(false, false, false))));
		}

		@Test
		@DisplayName("The one where a list without a name or without any item is refused.")
		void listWithoutNameOrItemsIsRefused() throws Exception {
			var petra = signIn("google-petra-empty-list", "petra-empty-list@example.com");
			var householdId = createNovakovi(petra);

			expectRefused(createList(petra, householdId, "   ", """
					[{"name":"Mléko"}]"""), "name", "REQUIRED");
			expectRefused(createList(petra, householdId, "Nákup", "[]"), "items", "REQUIRED");
		}

		@Test
		@DisplayName("The one where an item has a unit but no amount and is refused.")
		void unitWithoutAmountIsRefused() throws Exception {
			var petra = signIn("google-petra-unit-only", "petra-unit-only@example.com");
			var householdId = createNovakovi(petra);

			expectRefused(createList(petra, householdId, "Nákup", """
					[{"name":"Mléko","unit":"l"}]"""), "items[0].unit", "INVALID");
		}

		private void expectRefused(ResultActions response, String field, String code) throws Exception {
			response.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.errors[0].field").value(field))
					.andExpect(jsonPath("$.errors[0].code").value(code));
		}

	}

	@Nested
	@DisplayName("Should add up the same ingredients of the selected recipes")
	class ShouldAddUpSameIngredients {

		@ParameterizedTest(name = "{0} + {1} = {2}")
		@DisplayName("Ingredients of two recipes and the items of the list.")
		@CsvSource(delimiter = ';', textBlock = """
				Mouka 200 g;              Mouka 300 g;               Mouka 500 g
				Mouka 500 g;              Mouka 1 kg;                Mouka 1.5 kg
				Mléko 500 ml;             Mléko 1 l;                 Mléko 1.5 l
				Hladká mouka 200 g;       ' hladká Mouka  300 g';    Hladká mouka 500 g
				Mouka 2 lžíce;            Mouka 100 g;               Mouka 2 lžíce, Mouka 100 g
				Vejce 2;                  Vejce 3;                   Vejce 5
				Sůl;                      Sůl;                       Sůl
				Sůl;                      Sůl 10 g;                  Sůl, Sůl 10 g
				Rajče 2 ks;               Rajčata 3 ks;              Rajče 2 ks, Rajčata 3 ks
				""")
		void sameIngredientsAreAddedUp(String first, String second, String items) throws Exception {
			var kitchen = newKitchen("add-up");
			var firstRecipe = addRecipe(kitchen, "Guláš", 4, first);
			var secondRecipe = addRecipe(kitchen, "Polévka", 4, second);

			expectItems(createFromRecipes(kitchen, firstRecipe, secondRecipe), items.split(", "));
		}

		@Test
		@DisplayName("The one where a recipe for 4 portions is selected and its amounts are used as written, without "
				+ "recalculating.")
		void amountsAreUsedAsWritten() throws Exception {
			var kitchen = newKitchen("portions");
			var gulas = addRecipe(kitchen, "Guláš", 4, "Mouka 200 g");

			expectItems(createFromRecipes(kitchen, gulas), "Mouka 200 g");
		}

	}

	@Nested
	@DisplayName("Should write a weight or a volume by its total")
	class ShouldWriteWeightOrVolumeByItsTotal {

		@ParameterizedTest(name = "{0} = {1}")
		@DisplayName("Amounts in recipes and the item of the list.")
		@CsvSource(delimiter = ';', textBlock = """
				Mouka 600 g + Mouka 600 g;    Mouka 1.2 kg
				Mouka 1500 g;                 Mouka 1.5 kg
				Mouka 0.5 kg;                 Mouka 500 g
				Mouka 400 g + Mouka 600 g;    Mouka 1 kg
				Mouka 1 kg + Mouka 5 g;       Mouka 1005 g
				""")
		void weightIsWrittenByItsTotal(String amounts, String item) throws Exception {
			var kitchen = newKitchen("totals");
			var recipeIds = new ArrayList<String>();
			for (var amount : amounts.split(" \\+ ")) {
				recipeIds.add(addRecipe(kitchen, "Recept " + recipeIds.size(), 4, amount));
			}

			expectItems(createFromRecipes(kitchen, recipeIds.toArray(String[]::new)), item);
		}

	}

	@Nested
	@DisplayName("Should keep the order of the recipes")
	class ShouldKeepTheOrderOfTheRecipes {

		@Test
		@DisplayName("The one where Guláš (Cibule, Maso) and then Polévka (Mrkev, Cibule) are selected. The list has "
				+ "Cibule, Maso, Mrkev.")
		void itemsFollowTheOrderOfTheRecipes() throws Exception {
			var kitchen = newKitchen("order");
			var gulas = addRecipe(kitchen, "Guláš", 4, "Cibule", "Maso");
			var polevka = addRecipe(kitchen, "Polévka", 4, "Mrkev", "Cibule");

			expectItems(createFromRecipes(kitchen, gulas, polevka), "Cibule", "Maso", "Mrkev");
		}

	}

	@Nested
	@DisplayName("Should create the same list from plans as from their recipes")
	class ShouldCreateTheSameListFromPlansAsFromTheirRecipes {

		@Test
		@DisplayName("The one where a list from \"Týden 1\" has the same items as a list from Guláš and Palačinky.")
		void listFromPlanEqualsListFromItsRecipes() throws Exception {
			var kitchen = newKitchen("from-plan");
			var gulas = addRecipe(kitchen, "Guláš", 4, "Cibule 2", "Hovězí 500 g");
			var palacinky = addRecipe(kitchen, "Palačinky", 4, "Mouka 200 g", "Cibule 1");
			var week = addPlan(kitchen, "Týden 1", gulas, palacinky);
			var expected = new String[] {"Cibule 3", "Hovězí 500 g", "Mouka 200 g"};

			expectItems(createFromRecipes(kitchen, gulas, palacinky), expected);
			expectItems(createFromPlans(kitchen, week), expected);
		}

		@Test
		@DisplayName("The one where Guláš is in both selected plans and its ingredients are counted twice.")
		void recipeInTwoPlansIsCountedTwice() throws Exception {
			var kitchen = newKitchen("two-plans");
			var gulas = addRecipe(kitchen, "Guláš", 4, "Hovězí 500 g");
			var first = addPlan(kitchen, "Týden 1", gulas);
			var second = addPlan(kitchen, "Týden 2", gulas);

			expectItems(createFromPlans(kitchen, first, second), "Hovězí 1 kg");
		}

		@Test
		@DisplayName("The one where one of the selected plans has no recipes and no list is created.")
		void planWithoutRecipesIsRefused() throws Exception {
			var kitchen = newKitchen("empty-plan");
			var gulas = addRecipe(kitchen, "Guláš", 4, "Hovězí 500 g");
			var palacinky = addRecipe(kitchen, "Palačinky", 4, "Mouka 200 g");
			var week = addPlan(kitchen, "Týden 1", gulas);
			var emptied = addPlan(kitchen, "Týden 2", palacinky);
			deleteRecipe(kitchen, palacinky);

			createFromPlans(kitchen, week, emptied)
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.errors[0].field").value("mealPlanIds[1]"))
					.andExpect(jsonPath("$.errors[0].code").value("INVALID"));
		}

	}

	@Nested
	@DisplayName("Must not change together with its recipes and plans")
	class MustNotChangeWithItsRecipesAndPlans {

		@Test
		@DisplayName("The one where Guláš is edited and \"Týden 1\" deleted, and the list created from them stays the "
				+ "same.")
		void listStaysAsItWasCreated() throws Exception {
			var kitchen = newKitchen("snapshot");
			var gulas = addRecipe(kitchen, "Guláš", 4, "Hovězí 500 g");
			var week = addPlan(kitchen, "Týden 1", gulas);
			var listId = createdId(createFromPlans(kitchen, week));

			sendJson(put(recipePath(kitchen, gulas)), kitchen.petra(), """
					{"name":"Guláš","portions":4,"difficulty":"LOW","labels":[],\
					"ingredients":[{"name":"Vepřové","amount":2,"unit":"kg"}]}""")
					.andExpect(status().isOk());
			sendJson(delete("/api/households/" + kitchen.householdId() + "/meal-plans/" + week), kitchen.petra(), "")
					.andExpect(status().isNoContent());

			mockMvc.perform(get(listsPath(kitchen.householdId()) + "/" + listId).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.items.length()").value(1))
					.andExpect(jsonPath("$.items[0].name").value("Hovězí"))
					.andExpect(jsonPath("$.items[0].amount").value(500))
					.andExpect(jsonPath("$.items[0].unit").value("g"));
		}

	}

	@Nested
	@DisplayName("Should let every member with access view, edit and delete every list")
	class ShouldLetEveryMemberViewEditAndDeleteEveryList {

		@Test
		@DisplayName("The one where Tomáš changes an amount, adds Chléb and removes Sůl in Petra's list, and Petra "
				+ "sees it.")
		void memberEditsListOfAnother() throws Exception {
			var kitchen = newKitchen("edit");
			var tomas = addMember(kitchen, "Tomáš");
			var created = body(createList(kitchen.petra(), kitchen.householdId(), "Nákup", """
					[{"name":"Mléko","amount":2,"unit":"l"},{"name":"Sůl"}]"""));
			String listId = JsonPath.read(created, "$.id");
			String milkId = JsonPath.read(created, "$.items[0].id");

			updateList(tomas, kitchen, listId, """
					{"name":"Nákup","version":%d,"items":[{"id":"%s","name":"Mléko","amount":3,"unit":"l"},\
					{"name":"Chléb"}]}""".formatted(version(created), milkId))
					.andExpect(status().isOk());

			expectStoredItems(kitchen, listId, "Mléko 3 l", "Chléb");
		}

		@Test
		@DisplayName("The one where Lucie deletes Petra's list.")
		void memberDeletesListOfAnother() throws Exception {
			var kitchen = newKitchen("delete");
			var lucie = addMember(kitchen, "Lucie");
			var listId = createdId(createList(kitchen.petra(), kitchen.householdId(), "Nákup", """
					[{"name":"Mléko"}]"""));

			sendJson(delete(listPath(kitchen, listId)), lucie, "").andExpect(status().isNoContent());

			expectNotFound(mockMvc.perform(get(listPath(kitchen, listId)).cookie(kitchen.petra())));
		}

		@Test
		@DisplayName("The one where the last item is removed and the list stays empty.")
		void listStaysWithoutItems() throws Exception {
			var kitchen = newKitchen("empty");
			var created = body(createList(kitchen.petra(), kitchen.householdId(), "Nákup", """
					[{"name":"Mléko"}]"""));
			String listId = JsonPath.read(created, "$.id");

			updateList(kitchen.petra(), kitchen, listId, """
					{"name":"Nákup","version":%d,"items":[]}""".formatted(version(created)))
					.andExpect(status().isOk());

			expectStoredItems(kitchen, listId);
		}

		@Test
		@DisplayName("The one where Jana has not accepted the invitation and cannot view any list.")
		void invitedMemberCannotViewLists() throws Exception {
			var kitchen = newKitchen("invited");
			var listId = createdId(createList(kitchen.petra(), kitchen.householdId(), "Nákup", """
					[{"name":"Mléko"}]"""));
			var email = "jana-" + UUID.randomUUID() + "@example.com";
			invite(kitchen.petra(), kitchen.householdId(), "Jana", email);
			var jana = signIn("google-" + email, email);

			expectNotFound(mockMvc.perform(get(listsPath(kitchen.householdId())).cookie(jana)));
			expectNotFound(mockMvc.perform(get(listPath(kitchen, listId)).cookie(jana)));
		}

	}

	private Cookie addMember(Kitchen kitchen, String name) throws Exception {
		var email = "member-" + UUID.randomUUID() + "@example.com";
		invite(kitchen.petra(), kitchen.householdId(), name, email);
		var member = signIn("google-" + email, email);
		acceptInvitation(member);
		return member;
	}

	private static String body(ResultActions response) throws Exception {
		return response.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
	}

	private static int version(String list) {
		return JsonPath.read(list, "$.version");
	}

	private static String listPath(Kitchen kitchen, String listId) {
		return listsPath(kitchen.householdId()) + "/" + listId;
	}

	private ResultActions updateList(Cookie who, Kitchen kitchen, String listId, String json) throws Exception {
		return sendJson(put(listPath(kitchen, listId)), who, json);
	}

	private void expectStoredItems(Kitchen kitchen, String listId, String... expected) throws Exception {
		expectWritten(storedList(kitchen, listId), expected);
	}

	private static void expectWritten(String list, String... expected) {
		List<Map<String, Object>> items = JsonPath.read(list, "$.items");
		assertThat(items).map(ShoppingListAcceptanceIT::written).containsExactly(expected);
	}

	@Nested
	@DisplayName("Should show who created the list and who last changed it")
	class ShouldShowWhoCreatedAndWhoLastChangedTheList {

		@ParameterizedTest(name = "Tomáš changes {0}")
		@DisplayName("What happens to Petra's new list and who changed it last.")
		@CsvSource({"Sobota, 2", "Nákup, 3"})
		void lastChangeIsByWhoeverChangedTheNameOrAnItem(String name, int litres) throws Exception {
			var kitchen = newKitchen("changes");
			var tomas = addMember(kitchen, "Tomáš");
			var lucie = addMember(kitchen, "Lucie");
			var created = body(createList(kitchen.petra(), kitchen.householdId(), "Nákup", """
					[{"name":"Mléko","amount":2,"unit":"l"}]"""));
			String listId = JsonPath.read(created, "$.id");
			String milkId = JsonPath.read(created, "$.items[0].id");
			expectAuthorAndLastChange(kitchen, listId, null);

			var edit = """
					{"name":"%s","version":%%d,"items":[{"id":"%s","name":"Mléko","amount":%d,"unit":"l"}]}"""
					.formatted(name, milkId, litres);
			updateList(tomas, kitchen, listId, edit.formatted(version(created))).andExpect(status().isOk());
			expectAuthorAndLastChange(kitchen, listId, "Tomáš");

			check(lucie, kitchen, listId, milkId, true).andExpect(status().isNoContent());
			expectAuthorAndLastChange(kitchen, listId, "Tomáš");

			var unchanged = edit.formatted(version(storedList(kitchen, listId)));
			updateList(lucie, kitchen, listId, unchanged).andExpect(status().isOk());
			expectAuthorAndLastChange(kitchen, listId, "Tomáš");
		}

		/** Also in the overview of the lists. Nobody is written as null. */
		private void expectAuthorAndLastChange(Kitchen kitchen, String listId, String lastChangedBy)
				throws Exception {
			var list = storedList(kitchen, listId);
			assertThat((String) JsonPath.read(list, "$.authorName")).isEqualTo("Petra");
			assertThat(JsonPath.<Map<String, Object>>read(list, "$").get("updatedByName")).isEqualTo(lastChangedBy);
			var lists = mockMvc.perform(get(listsPath(kitchen.householdId())).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andReturn()
					.getResponse()
					.getContentAsString();
			assertThat(JsonPath.<Map<String, Object>>read(lists, "$.items[0]").get("updatedByName"))
					.isEqualTo(lastChangedBy);
		}

	}

	@Nested
	@DisplayName("Should keep an item checked off until someone undoes it")
	class ShouldKeepAnItemCheckedOffUntilSomeoneUndoesIt {

		@Test
		@DisplayName("The one where Tomáš checks off Mléko, Petra sees it checked, and then undoes it.")
		void checkIsSeenByOthersAndCanBeUndone() throws Exception {
			var kitchen = newKitchen("check");
			var tomas = addMember(kitchen, "Tomáš");
			var list = milkList(kitchen);

			check(tomas, kitchen, list.id(), list.milkId(), true).andExpect(status().isNoContent());
			expectChecked(kitchen, list.id(), true);

			check(kitchen.petra(), kitchen, list.id(), list.milkId(), false).andExpect(status().isNoContent());
			expectChecked(kitchen, list.id(), false);
		}

		@Test
		@DisplayName("The one where Tomáš changes the amount of the checked Mléko and it stays checked, "
				+ "while the added Chléb is not.")
		void editedItemStaysChecked() throws Exception {
			var kitchen = newKitchen("check-edit");
			var tomas = addMember(kitchen, "Tomáš");
			var list = milkList(kitchen);
			check(tomas, kitchen, list.id(), list.milkId(), true).andExpect(status().isNoContent());

			updateList(tomas, kitchen, list.id(), """
					{"name":"Nákup","version":%d,"items":[{"id":"%s","name":"Mléko","amount":3,"unit":"l"},
						{"name":"Chléb"}]}""".formatted(list.version(), list.milkId()))
					.andExpect(status().isOk());

			expectWritten(storedList(kitchen, list.id()), "Mléko 3 l", "Chléb");
			expectChecked(kitchen, list.id(), true, false);
		}

		@Test
		@DisplayName("The one where Petra has already removed Mléko and Tomáš can no longer check it off.")
		void removedItemCannotBeChecked() throws Exception {
			var kitchen = newKitchen("check-removed");
			var tomas = addMember(kitchen, "Tomáš");
			var list = milkList(kitchen);
			updateList(kitchen.petra(), kitchen, list.id(), """
					{"name":"Nákup","version":%d,"items":[]}""".formatted(list.version()))
					.andExpect(status().isOk());

			check(tomas, kitchen, list.id(), list.milkId(), true).andExpect(status().isNotFound());
		}

	}

	@Nested
	@DisplayName("Should let several members check off items at the same time")
	class ShouldLetSeveralMembersCheckOffItemsAtTheSameTime {

		@Test
		@DisplayName("The one where Tomáš checks off Mléko and Lucie Chléb at the same moment, and both are saved.")
		void simultaneousChecksAreBothSaved() throws Exception {
			var kitchen = newKitchen("together");
			var tomas = addMember(kitchen, "Tomáš");
			var lucie = addMember(kitchen, "Lucie");
			var created = body(createList(kitchen.petra(), kitchen.householdId(), "Nákup", """
					[{"name":"Mléko"},{"name":"Chléb"}]"""));
			String listId = JsonPath.read(created, "$.id");
			var start = new CountDownLatch(1);

			try (var members = Executors.newFixedThreadPool(2)) {
				var milk = members.submit(
						checkAt(start, tomas, kitchen, listId, JsonPath.read(created, "$.items[0].id")));
				var bread = members.submit(
						checkAt(start, lucie, kitchen, listId, JsonPath.read(created, "$.items[1].id")));
				start.countDown();

				assertThat(milk.get()).isEqualTo(204);
				assertThat(bread.get()).isEqualTo(204);
			}

			expectChecked(kitchen, listId, true, true);
		}

		@Test
		@DisplayName("The one where Lucie checks off Mléko while Petra is editing the list. "
				+ "Petra's changes are saved and Mléko stays checked.")
		void checkDoesNotStopAnEditInProgress() throws Exception {
			var kitchen = newKitchen("while-editing");
			var lucie = addMember(kitchen, "Lucie");
			// Petra has the list open since before the check.
			var list = milkList(kitchen);
			check(lucie, kitchen, list.id(), list.milkId(), true).andExpect(status().isNoContent());

			updateList(kitchen.petra(), kitchen, list.id(), """
					{"name":"Sobota","version":%d,"items":[{"id":"%s","name":"Mléko","amount":2,"unit":"l"}]}"""
					.formatted(list.version(), list.milkId()))
					.andExpect(status().isOk());

			expectWritten(storedList(kitchen, list.id()), "Mléko 2 l");
			expectChecked(kitchen, list.id(), true);
		}

		private Callable<Integer> checkAt(CountDownLatch start, Cookie who, Kitchen kitchen, String listId,
				String itemId) {
			return () -> {
				start.await();
				return check(who, kitchen, listId, itemId, true).andReturn().getResponse().getStatus();
			};
		}

	}

	@Nested
	@DisplayName("Must not overwrite an edit made by someone else")
	class MustNotOverwriteAnEditMadeBySomeoneElse {

		@Test
		@DisplayName("The one where Petra and Tomáš open the same list and Petra saves first. "
				+ "Tomáš is refused and Petra's changes stay.")
		void laterEditOfTheSameVersionIsRefused() throws Exception {
			var kitchen = newKitchen("conflict");
			var tomas = addMember(kitchen, "Tomáš");
			var list = milkList(kitchen);
			var edit = """
					{"name":"Nákup","version":%d,"items":[{"id":"%s","name":"Mléko","amount":%%d,"unit":"l"}]}"""
					.formatted(list.version(), list.milkId());

			updateList(kitchen.petra(), kitchen, list.id(), edit.formatted(2)).andExpect(status().isOk());
			updateList(tomas, kitchen, list.id(), edit.formatted(3)).andExpect(status().isConflict());

			expectWritten(storedList(kitchen, list.id()), "Mléko 2 l");
		}

	}

	@Nested
	@DisplayName("Should show the current name of a member, also after they leave")
	class ShouldShowTheCurrentNameOfAMember {

		@Test
		@DisplayName("The one where Petra renames Tomáš to Tom, and his plans, lists and last changes show Tom.")
		void renamedMemberIsShownUnderTheNewName() throws Exception {
			var kitchen = newKitchen("renamed");
			var tomas = signedInTomas(kitchen);
			var tomasMadeThem = tomasMadeAPlanAndAList(kitchen, tomas);

			renameTomas(kitchen, tomas);

			expectShownAsTom(kitchen, tomasMadeThem);
		}

		@Test
		@DisplayName("The one where Tom is removed from the household. His plans and lists stay with his name, "
				+ "and only administrators can change his plans.")
		void removedMemberStaysNamedAndOnlyAdministratorsChangeTheirPlans() throws Exception {
			var kitchen = newKitchen("removed");
			var tomas = signedInTomas(kitchen);
			var lucie = addMember(kitchen, "Lucie");
			var tomasMadeThem = tomasMadeAPlanAndAList(kitchen, tomas);
			renameTomas(kitchen, tomas);

			sendJson(delete("/api/households/" + kitchen.householdId() + "/members/" + tomas.memberId()),
					kitchen.petra(), "")
					.andExpect(status().isNoContent());

			expectShownAsTom(kitchen, tomasMadeThem);
			var planPath = plansPath(kitchen.householdId()) + "/" + tomasMadeThem.planId();
			var plan = """
					{"name":"Týden 2","recipeIds":["%s"]}""".formatted(tomasMadeThem.recipeId());
			sendJson(put(planPath), lucie, plan).andExpect(status().isForbidden());
			sendJson(put(planPath), kitchen.petra(), plan)
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.authorName").value("Tom"));
		}

		private Tomas signedInTomas(Kitchen kitchen) throws Exception {
			var signIn = addMember(kitchen, "Tomáš");
			var household = mockMvc.perform(get("/api/households/" + kitchen.householdId()).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andReturn()
					.getResponse()
					.getContentAsString();
			List<String> memberIds = JsonPath.read(household, "$.members[?(@.name == 'Tomáš')].id");
			List<String> emails = JsonPath.read(household, "$.members[?(@.name == 'Tomáš')].email");
			return new Tomas(signIn, memberIds.getFirst(), emails.getFirst());
		}

		/** Tomáš creates a plan and a list, and changes a list of Petra. */
		private Made tomasMadeAPlanAndAList(Kitchen kitchen, Tomas tomas) throws Exception {
			var recipeId = addRecipe(kitchen, "Guláš", 4, "Maso 1 kg");
			var planId = createdId(postJson(tomas.signIn(), plansPath(kitchen.householdId()), """
					{"name":"Týden 1","recipeIds":["%s"]}""".formatted(recipeId)));
			var ownListId = createdId(createList(tomas.signIn(), kitchen.householdId(), "Nákup",
					"""
					[{"name":"Sůl"}]"""));
			var petrasList = milkList(kitchen);
			updateList(tomas.signIn(), kitchen, petrasList.id(), """
					{"name":"Sobota","version":%d,"items":[]}""".formatted(petrasList.version()))
					.andExpect(status().isOk());
			return new Made(recipeId, planId, ownListId, petrasList.id());
		}

		private void renameTomas(Kitchen kitchen, Tomas tomas) throws Exception {
			// The e-mail stays, so Tomáš keeps their access.
			sendJson(put("/api/households/" + kitchen.householdId() + "/members/" + tomas.memberId()),
					kitchen.petra(), """
					{"name":"Tom","type":"ADULT","role":"MEMBER","email":"%s"}""".formatted(tomas.email()))
					.andExpect(status().isOk());
		}

		private void expectShownAsTom(Kitchen kitchen, Made made) throws Exception {
			mockMvc.perform(get(plansPath(kitchen.householdId()) + "/" + made.planId()).cookie(kitchen.petra()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.authorName").value("Tom"));
			assertThat((String) JsonPath.read(storedList(kitchen, made.ownListId()), "$.authorName"))
					.isEqualTo("Tom");
			var changed = storedList(kitchen, made.changedListId());
			assertThat((String) JsonPath.read(changed, "$.authorName")).isEqualTo("Petra");
			assertThat((String) JsonPath.read(changed, "$.updatedByName")).isEqualTo("Tom");
		}

		private record Tomas(Cookie signIn, String memberId, String email) {
		}

		private record Made(String recipeId, String planId, String ownListId, String changedListId) {
		}

	}

	@Nested
	@DisplayName("Must not be available to another household")
	class MustNotBeAvailableToAnotherHousehold {

		@Test
		@DisplayName("The one where Karel knows the ID of a plan, a list or an item of Novákovi and gets the same "
				+ "answer as for one that does not exist.")
		void otherHouseholdGetsNotFound() throws Exception {
			var novakovi = newKitchen("foreign-novakovi");
			var karel = newKitchen("foreign-karel");
			var recipeId = addRecipe(novakovi, "Guláš", 4, "Maso 1 kg");
			var planId = addPlan(novakovi, "Týden 1", recipeId);
			var list = milkList(novakovi);
			var karelsList = milkList(karel);
			var karelsRecipeId = addRecipe(karel, "Palačinky", 4, "Mouka 1 kg");
			var plan = """
					{"name":"Týden 2","recipeIds":["%s"]}""".formatted(karelsRecipeId);
			var edit = """
					{"name":"Sobota","version":%d,"items":[]}""".formatted(list.version());

			// Through the household of Novákovi, and through Karel's own one with their IDs.
			for (var householdId : List.of(novakovi.householdId(), karel.householdId())) {
				var planPath = plansPath(householdId) + "/" + planId;
				var listPath = listsPath(householdId) + "/" + list.id();
				expectNotFound(mockMvc.perform(get(planPath).cookie(karel.petra())));
				expectNotFound(sendJson(put(planPath), karel.petra(), plan));
				expectNotFound(sendJson(delete(planPath), karel.petra(), ""));
				expectNotFound(mockMvc.perform(get(listPath).cookie(karel.petra())));
				expectNotFound(sendJson(put(listPath), karel.petra(), edit));
				expectNotFound(sendJson(delete(listPath), karel.petra(), ""));
				expectNotFound(check(karel.petra(), householdId, list.id(), list.milkId()));
			}
			expectNotFound(mockMvc.perform(get(plansPath(novakovi.householdId())).cookie(karel.petra())));
			expectNotFound(mockMvc.perform(get(listsPath(novakovi.householdId())).cookie(karel.petra())));
			// The item of Novákovi in Karel's own list.
			expectNotFound(check(karel.petra(), karel.householdId(), karelsList.id(), list.milkId()));

			expectWritten(storedList(novakovi, list.id()), "Mléko 1 l");
			expectChecked(novakovi, list.id(), false);
			mockMvc.perform(get(plansPath(novakovi.householdId()) + "/" + planId).cookie(novakovi.petra()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Týden 1"));
		}

		@Test
		@DisplayName("The one where Karel puts a recipe or a plan of Novákovi into his own plan or list and is "
				+ "refused.")
		void foreignRecipeOrPlanIsRefused() throws Exception {
			var novakovi = newKitchen("borrowed-novakovi");
			var karel = newKitchen("borrowed-karel");
			var recipeId = addRecipe(novakovi, "Guláš", 4, "Maso 1 kg");
			var planId = addPlan(novakovi, "Týden 1", recipeId);
			var karelsRecipeId = addRecipe(karel, "Palačinky", 4, "Mouka 1 kg");
			var karelsPlanId = addPlan(karel, "Týden 1", karelsRecipeId);
			var plan = """
					{"name":"Týden 2","recipeIds":["%s","%s"]}""".formatted(karelsRecipeId, recipeId);

			expectInvalid(postJson(karel.petra(), plansPath(karel.householdId()), plan), "recipeIds[1]");
			expectInvalid(sendJson(put(plansPath(karel.householdId()) + "/" + karelsPlanId), karel.petra(), plan),
					"recipeIds[1]");
			expectInvalid(createFromRecipes(karel, recipeId), "recipeIds[0]");
			expectInvalid(createFromPlans(karel, planId), "mealPlanIds[0]");
		}

		private ResultActions check(Cookie who, String householdId, String listId, String itemId)
				throws Exception {
			return sendJson(put(listsPath(householdId) + "/" + listId + "/items/" + itemId + "/checked"), who, """
					{"checked":true}""");
		}

		private void expectInvalid(ResultActions response, String field) throws Exception {
			response.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.errors[0].field").value(field))
					.andExpect(jsonPath("$.errors[0].code").value("INVALID"));
		}

	}

	private static String plansPath(String householdId) {
		return "/api/households/" + householdId + "/meal-plans";
	}

	/** A list as somebody who has just opened it knows it. */
	private record MilkList(String id, String milkId, int version) {
	}

	private MilkList milkList(Kitchen kitchen) throws Exception {
		var created = body(createList(kitchen.petra(), kitchen.householdId(), "Nákup", """
				[{"name":"Mléko","amount":1,"unit":"l"}]"""));
		return new MilkList(JsonPath.read(created, "$.id"), JsonPath.read(created, "$.items[0].id"),
				version(created));
	}

	private void expectChecked(Kitchen kitchen, String listId, Boolean... checked) throws Exception {
		assertThat(JsonPath.<List<Boolean>>read(storedList(kitchen, listId), "$.items[*].checked"))
				.containsExactly(checked);
	}

	private String storedList(Kitchen kitchen, String listId) throws Exception {
		return mockMvc.perform(get(listPath(kitchen, listId)).cookie(kitchen.petra()))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
	}

	private ResultActions check(Cookie who, Kitchen kitchen, String listId, String itemId, boolean checked)
			throws Exception {
		return sendJson(put(listPath(kitchen, listId) + "/items/" + itemId + "/checked"), who, """
				{"checked":%s}""".formatted(checked));
	}

	private record Kitchen(Cookie petra, String householdId) {
	}

	private Kitchen newKitchen(String suffix) throws Exception {
		// The rows of a parameterized test need a household each.
		var id = suffix + "-" + UUID.randomUUID();
		var petra = signIn("google-" + id, id + "@example.com");
		return new Kitchen(petra, createNovakovi(petra));
	}

	/** Each ingredient is written as its name, optionally followed by an amount and a unit. */
	private String addRecipe(Kitchen kitchen, String name, int portions, String... ingredients) throws Exception {
		var json = Arrays.stream(ingredients).map(ShoppingListAcceptanceIT::ingredientJson)
				.collect(Collectors.joining(",", "[", "]"));
		return createdId(postJson(kitchen.petra(), "/api/households/" + kitchen.householdId() + "/recipes", """
				{"name":"%s","portions":%d,"difficulty":"LOW","labels":[],"ingredients":%s}"""
				.formatted(name, portions, json)));
	}

	private static String ingredientJson(String written) {
		var parts = WRITTEN_INGREDIENT.matcher(written);
		assertThat(parts.matches()).as("ingredient %s", written).isTrue();
		var json = new StringBuilder("{\"name\":\"%s\"".formatted(parts.group("name")));
		Optional.ofNullable(parts.group("amount")).ifPresent(amount -> json.append(",\"amount\":" + amount));
		Optional.ofNullable(parts.group("unit")).ifPresent(unit -> json.append(",\"unit\":\"%s\"".formatted(unit)));
		return json.append('}').toString();
	}

	private String addPlan(Kitchen kitchen, String name, String... recipeIds) throws Exception {
		return createdId(postJson(kitchen.petra(), "/api/households/" + kitchen.householdId() + "/meal-plans", """
				{"name":"%s","recipeIds":%s}""".formatted(name, idArray(recipeIds))));
	}

	private void deleteRecipe(Kitchen kitchen, String recipeId) throws Exception {
		sendJson(delete(recipePath(kitchen, recipeId)), kitchen.petra(), "")
				.andExpect(status().isNoContent());
	}

	private static String recipePath(Kitchen kitchen, String recipeId) {
		return "/api/households/" + kitchen.householdId() + "/recipes/" + recipeId;
	}

	private static String idArray(String... ids) {
		return Arrays.stream(ids).map("\"%s\""::formatted).collect(Collectors.joining(",", "[", "]"));
	}

	private ResultActions createFromPlans(Kitchen kitchen, String... planIds) throws Exception {
		return postJson(kitchen.petra(), listsPath(kitchen.householdId()) + "/from-meal-plans", """
				{"name":"Nákup","mealPlanIds":%s}""".formatted(idArray(planIds)));
	}

	private ResultActions createFromRecipes(Kitchen kitchen, String... recipeIds) throws Exception {
		return postJson(kitchen.petra(), listsPath(kitchen.householdId()) + "/from-recipes", """
				{"name":"Nákup","recipeIds":%s}""".formatted(idArray(recipeIds)));
	}

	/** Compares the items with their written form, for example "Mouka 1.5 kg". */
	private void expectItems(ResultActions response, String... expected) throws Exception {
		expectWritten(body(response), expected);
	}

	private static String written(Map<String, Object> item) {
		// Joins the parts an item has, writing an amount without trailing zeros.
		return Stream.of(item.get("name"), item.get("amount"), item.get("unit"))
				.filter(Objects::nonNull)
				.map(part -> part instanceof Number number
						? new BigDecimal(number.toString()).stripTrailingZeros().toPlainString()
						: part.toString())
				.collect(Collectors.joining(" "));
	}

	private static String listsPath(String householdId) {
		return "/api/households/" + householdId + "/shopping-lists";
	}

	private ResultActions createList(Cookie who, String householdId, String name, String items) throws Exception {
		return postJson(who, listsPath(householdId), """
				{"name":"%s","items":%s}""".formatted(name, items));
	}

}
