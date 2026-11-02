--liquibase formatted sql

--changeset dev-b:005-add-duration
--comment: Add the duration_minutes column to appointments
ALTER TABLE appointments ADD COLUMN duration_minutes INT DEFAULT 30;
--rollback ALTER TABLE appointments DROP COLUMN duration_minutes;
