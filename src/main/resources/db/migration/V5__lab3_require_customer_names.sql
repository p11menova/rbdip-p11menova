ALTER TABLE customers ADD CONSTRAINT customer_names_present
    CHECK (first_name IS NOT NULL AND last_name IS NOT NULL) NOT VALID;
