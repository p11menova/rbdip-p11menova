ALTER TABLE customers
    ADD COLUMN first_name VARCHAR(255),
    ADD COLUMN last_name VARCHAR(255);

CREATE FUNCTION customer_name_separator(value TEXT) RETURNS INTEGER
LANGUAGE SQL IMMUTABLE STRICT
AS $$
    SELECT CASE
        WHEN strpos(value, ' ') = length(value) THEN 0
        ELSE strpos(value, ' ')
    END;
$$;

CREATE FUNCTION sync_customer_names() RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    split_at INTEGER;
    use_full_name BOOLEAN;
BEGIN
    IF TG_OP = 'INSERT' THEN
        use_full_name := NEW.first_name IS NULL OR NEW.last_name IS NULL;
    ELSE
        use_full_name := NEW.full_name IS DISTINCT FROM OLD.full_name
            AND NEW.first_name IS NOT DISTINCT FROM OLD.first_name
            AND NEW.last_name IS NOT DISTINCT FROM OLD.last_name;
    END IF;

    IF use_full_name THEN
        split_at := customer_name_separator(NEW.full_name);
        IF split_at = 0 THEN
            NEW.first_name := NEW.full_name;
            NEW.last_name := '';
        ELSE
            NEW.first_name := left(NEW.full_name, split_at - 1);
            NEW.last_name := substr(NEW.full_name, split_at + 1);
        END IF;
    ELSE
        NEW.full_name := CASE WHEN NEW.last_name = '' THEN NEW.first_name
                              ELSE NEW.first_name || ' ' || NEW.last_name END;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER sync_customer_names
BEFORE INSERT OR UPDATE OF full_name, first_name, last_name ON customers
FOR EACH ROW EXECUTE FUNCTION sync_customer_names();
