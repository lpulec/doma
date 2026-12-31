-- E-mails are stored in lower case. The Google subject is the permanent ID of a Google account.
CREATE TABLE app_user (
    id             uuid         PRIMARY KEY,
    email          varchar(254) NOT NULL UNIQUE,
    google_subject varchar(255) UNIQUE
);
