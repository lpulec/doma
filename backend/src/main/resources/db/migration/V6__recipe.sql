-- The author is the account, not the member entry, which is deleted on removal. The name is kept with the recipe.
CREATE TABLE recipe (
    id           uuid         PRIMARY KEY,
    household_id uuid         NOT NULL REFERENCES household (id),
    author_id    uuid         NOT NULL REFERENCES app_user (id),
    author_name  varchar(100) NOT NULL,
    name         varchar(100) COLLATE "cs-x-icu" NOT NULL,
    portions     integer      NOT NULL CHECK (portions >= 1),
    difficulty   varchar(10)  NOT NULL,
    instructions varchar(10000),
    notes        varchar(10000),
    created_at   timestamptz  NOT NULL,
    version      bigint       NOT NULL DEFAULT 0
);
CREATE INDEX recipe_household_id_idx ON recipe (household_id);

CREATE TABLE recipe_ingredient (
    recipe_id uuid         NOT NULL REFERENCES recipe (id) ON DELETE CASCADE,
    position  integer      NOT NULL,
    name      varchar(100) NOT NULL,
    amount    numeric(8, 2) CHECK (amount > 0),
    unit      varchar(20),
    PRIMARY KEY (recipe_id, position),
    CONSTRAINT recipe_ingredient_unit_only_with_amount CHECK (unit IS NULL OR amount IS NOT NULL)
);

-- The name key is the name in lower case, computed by the application.
CREATE TABLE label (
    id           uuid        PRIMARY KEY,
    household_id uuid        NOT NULL REFERENCES household (id),
    name         varchar(30) COLLATE "cs-x-icu" NOT NULL,
    name_key     varchar(30) NOT NULL,
    UNIQUE (household_id, name_key)
);

CREATE TABLE recipe_label (
    recipe_id uuid NOT NULL REFERENCES recipe (id) ON DELETE CASCADE,
    label_id  uuid NOT NULL REFERENCES label (id),
    PRIMARY KEY (recipe_id, label_id)
);

CREATE TABLE recipe_rating (
    recipe_id uuid     NOT NULL REFERENCES recipe (id) ON DELETE CASCADE,
    user_id   uuid     NOT NULL REFERENCES app_user (id),
    stars     smallint NOT NULL CHECK (stars BETWEEN 1 AND 5),
    PRIMARY KEY (recipe_id, user_id)
);
