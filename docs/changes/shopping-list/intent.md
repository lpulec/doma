# Meal plans and shopping lists

As a member of a household I want to put together meal plans from our recipes and create shopping lists from plans, from recipes or by hand, so that I do not have to add up the ingredients myself.

## Scope

### Meal plan („Stravovací plán“)
- A simple named group of recipes. It contains:
  - name,
  - list of chosen recipes of the household,
  - date of creation and who created it, both filled in by the application.
- A plan can be edited and deleted.

### Shopping list („Nákupní seznam“)
- It contains:
  - name,
  - items, each with a name and optionally an amount and a unit, the same as an ingredient of a recipe,
  - date of creation, who created it and who last updated it, all filled in by the application.
- It can be created in three ways:

| Created from the screen | Input | Items |
|---|---|---|
| **Recepty** | one or more selected recipes | added up from the ingredients |
| **Stravovací plány** | one or more selected plans | added up from the ingredients of all their recipes |
| **Nákupní seznamy** | typed by hand, neither recipes nor plans can be selected | as typed |

- Adding up the ingredients is done by the BE, with the same logic for recipes and plans.
- Every shopping list can be edited and deleted, no matter how it was created.
- An item can be checked off as already placed in the basket, and the check can be undone. Several members may check off items of one list at the same time.

### Screens
- **Stravovací plány:** a new tab of **Stravování** next to **Recepty**. It lists the plans and is the only place where a plan can be created. Plans are also edited and deleted in this tab. They can be selected here, the button „Vytvořit nákupní seznam“ creates a list from them.
- **Recepty:** the existing list gains the selection of recipes and the button „Vytvořit nákupní seznam“.
- **Nákupní seznamy:** a new item of the main navigation, right below **Stravování**. It shows the lists of the household and allows creating one by hand.
- **Detail of a shopping list:** opens only by clicking a list on the **Nákupní seznamy** screen. The list is edited and its items are checked off here.

## Out of scope
- Any call to an LLM, see [Future use of an LLM](#future-use-of-an-llm).
- Planning by days, lunches and dinners, recommending recipes, diners and recalculating portions.
- Merging different forms of a name (rajče, rajčata) and rounding up pieces.
- „Mám doma“, staples, price estimate, offline mode.
- Updating an existing shopping list after a change of a recipe or a plan.

## How to verify
- A member creates a plan from several recipes. Another member of the household sees it, including who created it and when.
- A list created from two recipes contains the ingredients of both, and an ingredient they share is there once with the total amount.
- A list created from a plan has the same items as a list created by selecting the same recipes.
- A list can be created from several plans at once. A recipe which is in two of them is counted twice.
- 500 g and 1 kg of flour give 1.5 kg. 2 tablespoons and 100 g of flour stay separate.
- A list with custom items can be created on the **Nákupní seznamy** screen, without any recipe or plan being offered.
- Items of a list can be changed, added and removed. The changes are still there after a reload and another member sees them.
- An item checked off as placed in the basket stays checked after a reload and for other members. The check can be undone.
- Two members check off different items of one list at the same time and both checks are saved.
- After a member edits a list created by someone else, the list shows who created it and who last updated it. Checking off an item does not change who last updated it.
- A plan can be edited and deleted by the member who created it and by an administrator. Another member is not offered these actions and the API refuses them.
- Any member with access can delete a shopping list.
- Editing or deleting a recipe or a plan does not change the existing shopping lists.
- Recipes selected on one page of the list stay selected after moving to another page.
- Plans and lists of one household cannot be viewed, changed or used from another, even when someone knows their ID.

## Decisions

From the assignment:

1. **Navigation.** Shopping lists are a separate item of the main navigation. This replaces decision 6 in [login/intent.md](../login/intent.md), which expected a subsection of **Stravování**. Meal plans stay a subsection.
2. **Plan without days.** Simpler than task 5 in `docs/tobe-spec/todolist.md`, the days can be added later.
3. **BE logic only.** The ingredients are added up by fixed rules, without an LLM.

Proposed and confirmed by the user:

4. **Adding up.** Ingredients are the same when their names match regardless of letter case and surrounding spaces. Amounts are added up in the same unit, or in units that convert exactly (g and kg, ml and l). Other units stay as separate items. An ingredient without an amount is listed once, separately from the one with an amount.
5. **Portions.** The amounts are used as written in the recipe, for its number of portions.
6. **Snapshot.** A shopping list is independent of its recipes and plans once created.
7. **Required details.** A plan needs a name and at least one recipe, each recipe is in it once. A shopping list needs a name and at least one item when it is created. For a list created from recipes or plans the application offers a name, which can be changed.
8. **After creating a list** from recipes or plans, the user goes to the **Nákupní seznamy** screen with the new list at the top, not to its detail.
9. **Permissions.** Every member with access views and creates plans and lists. Every member with access edits and deletes shopping lists, because the household shops together. A plan is edited and deleted by whoever created it and by administrators, the same as a recipe.
10. **Deleted recipe.** It disappears from the plans. A plan may be left without recipes, no list can be created from it then.
11. **Last updated by.** Only a change of the name or the items of a shopping list changes who last updated it. Checking off an item or undoing the check does not.

## Future use of an LLM

Planned through OpenRouter, not a part of this change. Recommended places, the most useful first:

| Where | What the LLM would do | Why not fixed rules |
|---|---|---|
| **Adding up ingredients** | say which names mean the same ingredient (rajče, rajčata, „cibule žlutá“) | Czech word forms and synonyms cannot be covered by simple rules |
| **Order of the items** | assign each item a shop department (vegetables, bakery, dairy) | names are free text, a dictionary would never be complete |
| **Typing items by hand** | split „2 kg brambor, mléko a 10 vajec“ into items | the input is free text |
| **Creating a plan** | suggest recipes that go well together | variety is hard to express by rules; the basic recommendation in `docs/tobe-spec/spec-stravovani.md` does not need an LLM |

Start with the first one. It improves the main result of this change and serves both recipes and plans, because their logic is shared.

- **Not suitable:** adding amounts and converting units. The LLM only groups the names, the BE does the calculation, so the result is exact and testable.
- **Without the LLM** (an outage, a timeout, an invalid answer) the list is created by the fixed rules from decision 4.
- **Privacy:** only names of ingredients or recipes are sent, never data about the household and its members.
- **What to prepare now:** keep deciding whether two ingredients are the same in one place of the domain logic, separate from adding up the amounts. An out port and its adapter are added only with the LLM.
