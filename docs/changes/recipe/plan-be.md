# Recipes

**As a household member, I want to add, browse and rate recipes so that my household has its recipes in one place.**

## Rules and Examples

### Rule: Must let every member with access to the household add, view and rate its recipes

- **Example:** The one where Tomáš, a member, adds „Svíčková“ and Petra sees it with Tomáš as the one who added it.
- **Counter-example:** The one where Jana has not accepted her invitation yet and the system behaves as if the recipes did not exist.

---

### Rule: Must keep recipes invisible to other households

- **Example:** The one where Karel from the Dvořákovi household knows the ID of a Novákovi recipe and gets the same answer as for one that does not exist, whether he views, rates, edits or deletes it.

---

### Rule: Must let only the member who added a recipe and administrators edit or delete it

| Who tries to change Tomáš's recipe | Result |
|---|---|
| Tomáš | allowed |
| Petra, an administrator | allowed |
| Jana, another member | refused |
| Tomáš after he was removed | behaves as if the recipe did not exist |
| Tomáš after he got access again | allowed |

---

### Rule: Must keep the recipes of a member who loses access, with their name

- **Example:** The one where Petra removes Tomáš and „Svíčková“ still shows that he added it.
- **Example:** The one where Petra edits the recipe and it still shows Tomáš, not her.

---

### Rule: Should show the current name of the member who added a recipe

- **Example:** The one where Petra renames „Tomáš“ to „Tomáš Novák“ and his recipes show the new name.

---

### Rule: Must refuse a recipe with a missing or invalid required detail

| Name | Portions | Difficulty | Ingredients | Result |
|---|---|---|---|---|
| Svíčková | 4 | high | one | saved |
| missing | 4 | high | one | refused |
| Svíčková | 0 | high | one | refused |
| Svíčková | 4 | missing | one | refused |
| Svíčková | 4 | high | none | refused |

---

### Rule: Must accept an ingredient only with a valid combination of amount and unit

The units are a fixed list set in the configuration.

| Ingredient | Amount | Unit | Result |
|---|---|---|---|
| flour | 500 | g | saved |
| eggs | 3 | none | saved |
| salt | none | none | saved |
| salt | none | g | refused |
| flour | 0 | g | refused |
| flour | 2 | not on the list | refused |

---

### Rule: Should store a new label and offer it to the whole household

- **Example:** The one where Tomáš labels a recipe „Na gril“ and Petra is then offered it.
- **Example:** The one where Petra types „na gril“ and the stored „Na gril“ is used.
- **Counter-example:** The one where the household has no labels yet and nothing is offered.
- **Counter-example:** The one where the Dvořákovi household is not offered „Na gril“.

---

### Rule: Must count one rating of 1 to 5 whole stars per member

- **Example:** The one where Tomáš gives 5 and Petra 4, and the average is 4.5 from 2 ratings.
- **Example:** The one where Tomáš changes his 5 to 3, and the average is 3.5, still from 2 ratings.
- **Example:** The one where Tomáš is removed and his rating still counts.
- **Counter-example:** The one where nobody has rated the recipe and it is unrated, not 0.
- **Counter-example:** The one where a rating of 0 or 6 is refused.

---

### Rule: Should sort recipes by name, date of creation or rating in both directions

The newest come first by default.

- **Example:** The one where „Čočka“ comes after „Cuketa“ and before „Dort“ when sorted by name.
- **Counter-example:** The one where an unrated recipe is last, whether the best or the worst rated come first.

---

### Rule: Must show every recipe exactly once across the pages

- **Example:** The one where 30 recipes at 12 per page give pages of 12, 12 and 6, even when several have the same rating.
- **Counter-example:** The one where a page size other than 12, 24 or 48 is refused.

---

### Rule: Must delete a recipe permanently, including its ratings

- **Example:** The one where Tomáš deletes „Svíčková“ and nobody in the household can open it any more.

---

## Resolved decisions (for implementation)

- **Technical decisions:** they are in [plan-be-technical-decisions.md](plan-be-technical-decisions.md).
- **Stored labels:** a label stays offered even when no recipe uses it any more. Managing labels is out of scope.
- **Out of scope:** search, filtering, entering a rating for a child without their own access, and everything else listed in [intent.md](intent.md).
