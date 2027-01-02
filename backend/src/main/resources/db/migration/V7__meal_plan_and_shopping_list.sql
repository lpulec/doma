-- The author is the account, not the member entry, the same as for a recipe.
CREATE TABLE meal_plan (
    id           uuid         PRIMARY KEY,
    household_id uuid         NOT NULL REFERENCES household (id),
    author_id    uuid         NOT NULL REFERENCES app_user (id),
    author_name  varchar(100) NOT NULL,
    name         varchar(100) NOT NULL,
    created_at   timestamptz  NOT NULL,
    version      bigint       NOT NULL DEFAULT 0
);
CREATE INDEX meal_plan_household_id_idx ON meal_plan (household_id);

-- A deleted recipe disappears from the plans. The positions of the others may then have a gap.
CREATE TABLE meal_plan_recipe (
    meal_plan_id uuid    NOT NULL REFERENCES meal_plan (id) ON DELETE CASCADE,
    recipe_id    uuid    NOT NULL REFERENCES recipe (id) ON DELETE CASCADE,
    position     integer NOT NULL,
    PRIMARY KEY (meal_plan_id, recipe_id)
);
CREATE INDEX meal_plan_recipe_recipe_id_idx ON meal_plan_recipe (recipe_id);

-- A list has no reference to recipes or plans, so that nothing can change it later.
CREATE TABLE shopping_list (
    id              uuid         PRIMARY KEY,
    household_id    uuid         NOT NULL REFERENCES household (id),
    author_id       uuid         NOT NULL REFERENCES app_user (id),
    author_name     varchar(100) NOT NULL,
    updated_by_id   uuid         REFERENCES app_user (id),
    updated_by_name varchar(100),
    name            varchar(100) NOT NULL,
    created_at      timestamptz  NOT NULL,
    version         bigint       NOT NULL DEFAULT 0,
    CONSTRAINT shopping_list_updated_by_together CHECK ((updated_by_id IS NULL) = (updated_by_name IS NULL))
);
CREATE INDEX shopping_list_household_id_idx ON shopping_list (household_id);

CREATE TABLE shopping_list_item (
    id               uuid         PRIMARY KEY,
    shopping_list_id uuid         NOT NULL REFERENCES shopping_list (id) ON DELETE CASCADE,
    position         integer      NOT NULL,
    name             varchar(100) NOT NULL,
    amount           numeric(8, 2) CHECK (amount > 0),
    unit             varchar(20),
    checked          boolean      NOT NULL DEFAULT false,
    CONSTRAINT shopping_list_item_unit_only_with_amount CHECK (unit IS NULL OR amount IS NOT NULL)
);
CREATE INDEX shopping_list_item_shopping_list_id_idx ON shopping_list_item (shopping_list_id);
