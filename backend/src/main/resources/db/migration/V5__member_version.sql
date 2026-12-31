-- Increased by every change of the member, so that the later of two simultaneous changes is refused.
ALTER TABLE member ADD COLUMN version bigint NOT NULL DEFAULT 0;
