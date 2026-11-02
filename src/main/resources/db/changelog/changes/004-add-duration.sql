--liquibase formatted sql

--changeset dev-b:004-change
--comment: Add the duration_minutes column to appointments
ALTER TABLE appointments ADD COLUMN duration_minutes INT DEFAULT 30;
