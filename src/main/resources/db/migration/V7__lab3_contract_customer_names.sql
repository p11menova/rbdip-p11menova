LOCK TABLE customers IN ACCESS EXCLUSIVE MODE;

DROP TRIGGER sync_customer_names ON customers;

ALTER TABLE customers
    ALTER COLUMN first_name SET NOT NULL,
    ALTER COLUMN last_name SET NOT NULL,
    DROP COLUMN full_name;

ALTER TABLE customers DROP CONSTRAINT customer_names_present;

DROP FUNCTION sync_customer_names();
DROP FUNCTION customer_name_separator(TEXT);
