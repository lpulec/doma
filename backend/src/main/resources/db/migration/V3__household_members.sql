CREATE TABLE household (
    id   uuid         PRIMARY KEY,
    name varchar(100) NOT NULL
);

-- A member is linked to an account only while they have access to the household. E-mails are stored in lower case.
CREATE TABLE member (
    id           uuid         PRIMARY KEY,
    household_id uuid         NOT NULL REFERENCES household (id),
    user_id      uuid         UNIQUE REFERENCES app_user (id),
    name         varchar(100) NOT NULL,
    type         varchar(10)  NOT NULL,
    role         varchar(10)  NOT NULL,
    email        varchar(254),
    access       varchar(10)  NOT NULL,
    UNIQUE (household_id, email),
    CONSTRAINT member_user_only_when_accepted CHECK ((user_id IS NOT NULL) = (access = 'ACCEPTED')),
    CONSTRAINT member_child_is_not_admin CHECK (NOT (type = 'CHILD' AND role = 'ADMIN')),
    CONSTRAINT member_adult_has_email CHECK (type <> 'ADULT' OR email IS NOT NULL)
);
