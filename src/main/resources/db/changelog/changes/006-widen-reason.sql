--liquibase formatted sql

--changeset dev-a:006-widen-reason
--comment: Widen appointments.reason to 500 characters
ALTER TABLE appointments ALTER COLUMN reason SET DATA TYPE VARCHAR(500);
--rollback ALTER TABLE appointments ALTER COLUMN reason SET DATA TYPE VARCHAR(255);
