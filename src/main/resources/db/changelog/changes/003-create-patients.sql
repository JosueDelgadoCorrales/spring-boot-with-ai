--liquibase formatted sql

--changeset dev-b:003-create-patients
--comment: Create the patients table
CREATE TABLE patients (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150)
);
