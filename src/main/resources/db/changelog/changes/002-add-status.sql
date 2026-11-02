--liquibase formatted sql

--changeset dev-a:002-add-status
--comment: Add the status column to appointments
ALTER TABLE appointments ADD COLUMN status VARCHAR(20) DEFAULT 'SCHEDULED' NOT NULL;
