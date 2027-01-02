# Meal plans and shopping lists

**As a member of a household, I want to put together meal plans from our recipes and create shopping lists from plans, from recipes or by hand, so that I do not have to add up the ingredients myself.**

Novákovi: Petra (administrator), Tomáš and Lucie (members), Jana (has not accepted the invitation). Karel is the administrator of Dvořákovi.

## Rules and Examples: Meal plans

### Rule: Should let every member with access create and view the plans of the household

- **Example:** The one where Tomáš creates "Týden 1" from Guláš and Palačinky. Petra sees both recipes in this order, Tomáš as the author and the date.
- **Example:** The one where Petra creates another plan later and it is listed above "Týden 1".
- **Counter-example:** The one where Jana has not accepted the invitation and can neither view nor create plans.

---

### Rule: Must have a name and at least one recipe, each only once

| Name | Recipes | Result |
|---|---|---|
| Týden 1 | Guláš, Palačinky | created |
| Týden 1 | Guláš, Guláš | created, Guláš is there once |
| only spaces | Guláš | refused, the name is missing |
| Týden 1 | none | refused, a recipe is missing |
| 101 characters | Guláš | refused, the name is too long |
| Týden 1 | 51 different recipes | refused, 50 is the most |

---

### Rule: Must be edited and deleted only by its author and administrators

| Plan by | Changed by | Result |
|---|---|---|
| Tomáš | Tomáš | allowed |
| Tomáš | Petra (administrator) | allowed, Tomáš stays the author |
| Tomáš | Lucie (member) | refused, she can only view it |

---

### Rule: Should lose a recipe which is deleted

- **Example:** The one where Palačinky is deleted and "Týden 1" keeps only Guláš.
- **Counter-example:** The one where the last recipe is deleted. The plan stays without recipes, and a shopping list cannot be created from it.

---

## Rules and Examples: Creating shopping lists

### Rule: Should add up the same ingredients of the selected recipes

| First recipe | Second recipe | Items |
|---|---|---|
| Mouka 200 g | Mouka 300 g | Mouka 500 g |
| Mouka 500 g | Mouka 1 kg | Mouka 1.5 kg |
| Mléko 500 ml | Mléko 1 l | Mléko 1.5 l |
| Hladká mouka 200 g | " hladká Mouka " 300 g | Hladká mouka 500 g (the first spelling) |
| Mouka 2 lžíce | Mouka 100 g | Mouka 2 lžíce, Mouka 100 g |
| Vejce 2, without a unit | Vejce 3, without a unit | Vejce 5 |
| Sůl | Sůl | Sůl |
| Sůl | Sůl 10 g | Sůl, Sůl 10 g |
| Rajče 2 ks | Rajčata 3 ks | Rajče 2 ks, Rajčata 3 ks |

- **Counter-example:** The one where a recipe for 4 portions is selected and its amounts are used as written, without recalculating.

---

### Rule: Should write a weight or a volume by its total

Kilograms and litres are used from 1 upwards when the total has at most two decimal places in them. Otherwise it is in grams or millilitres.

| Amounts in recipes | Item |
|---|---|
| 600 g + 600 g | 1.2 kg |
| 1500 g in a single recipe | 1.5 kg |
| 0.5 kg in a single recipe | 500 g |
| 400 g + 600 g | 1 kg |
| 1 kg + 5 g | 1005 g |

---

### Rule: Should keep the order of the recipes

- **Example:** The one where Guláš (Cibule, Maso) and then Polévka (Mrkev, Cibule) are selected. The list has Cibule, Maso, Mrkev.

---

### Rule: Should create the same list from plans as from their recipes

- **Example:** The one where a list from "Týden 1" has the same items as a list from Guláš and Palačinky.
- **Example:** The one where Guláš is in both selected plans and its ingredients are counted twice.
- **Counter-example:** The one where one of the selected plans has no recipes and no list is created.

---

### Rule: Should store items typed by hand as they were typed

- **Example:** The one where Lucie types Mléko 2 l, Mouka 500 g and Mouka 1 kg. All three stay separate, in this order.
- **Counter-example:** The one where a list without a name or without any item is refused.
- **Counter-example:** The one where an item has a unit but no amount and is refused.

---

### Rule: Must not change together with its recipes and plans

- **Example:** The one where Guláš is edited and "Týden 1" deleted, and the list created from them stays the same.

---

## Rules and Examples: Using shopping lists

### Rule: Should let every member with access view, edit and delete every list

- **Example:** The one where Tomáš changes an amount, adds Chléb and removes Sůl in Petra's list, and Petra sees it.
- **Example:** The one where Lucie deletes Petra's list.
- **Example:** The one where the last item is removed and the list stays empty.
- **Counter-example:** The one where Jana has not accepted the invitation and cannot view any list.

---

### Rule: Should show who created the list and who last changed it

| What happens to Petra's new list | Last changed by |
|---|---|
| nothing yet | nobody |
| Tomáš changes the name or an item | Tomáš |
| then Lucie checks off an item | still Tomáš |
| then Lucie saves it without any change | still Tomáš |

---

### Rule: Should keep an item checked off until someone undoes it

- **Example:** The one where Tomáš checks off Mléko, Petra sees it checked, and then undoes it.
- **Example:** The one where Tomáš changes the amount of the checked Mléko and it stays checked, while the added Chléb is not.
- **Counter-example:** The one where Petra has already removed Mléko and Tomáš can no longer check it off.

---

### Rule: Should let several members check off items at the same time

- **Example:** The one where Tomáš checks off Mléko and Lucie Chléb at the same moment, and both are saved.
- **Example:** The one where Lucie checks off Mléko while Petra is editing the list. Petra's changes are saved and Mléko stays checked.

---

### Rule: Must not overwrite an edit made by someone else

- **Example:** The one where Petra and Tomáš open the same list and Petra saves first. Tomáš is refused and Petra's changes stay.

---

## Rules and Examples: Plans and lists

### Rule: Should show the current name of a member, also after they leave

- **Example:** The one where Petra renames Tomáš to Tom, and his plans, lists and last changes show Tom.
- **Example:** The one where Tom is removed from the household. His plans and lists stay with his name, and only administrators can change his plans.

---

### Rule: Must not be available to another household

- **Example:** The one where Karel knows the ID of a plan, a list or an item of Novákovi and gets the same answer as for one that does not exist.
- **Counter-example:** The one where Karel puts a recipe or a plan of Novákovi into his own plan or list and is refused.

---

## Resolved decisions (for implementation)

- Technical decisions are in [plan-be-technical-decisions.md](plan-be-technical-decisions.md), limits and errors in [plan-api.md](plan-api.md).
- Out of scope: word forms and synonyms, portions, changing an existing list after its recipe changes, any LLM.
