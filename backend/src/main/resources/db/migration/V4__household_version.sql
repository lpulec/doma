-- Increased when the household loses an administrator, so that two simultaneous changes cannot take away the last one.
ALTER TABLE household ADD COLUMN version bigint NOT NULL DEFAULT 0;
