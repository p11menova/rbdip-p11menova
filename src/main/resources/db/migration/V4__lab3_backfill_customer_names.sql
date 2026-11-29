UPDATE customers
SET first_name = CASE
        WHEN customer_name_separator(full_name) = 0 THEN full_name
        ELSE left(full_name, customer_name_separator(full_name) - 1)
    END,
    last_name = CASE
        WHEN customer_name_separator(full_name) = 0 THEN ''
        ELSE substr(full_name, customer_name_separator(full_name) + 1)
    END
WHERE first_name IS NULL OR last_name IS NULL;
