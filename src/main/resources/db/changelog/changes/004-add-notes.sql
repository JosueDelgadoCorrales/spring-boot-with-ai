--liquibase formatted sql

--changeset dev-a:004-change
--comment: Add the notes column to appointments
ALTER TABLE appointments ADD COLUMN notes VARCHAR(500);
