ALTER TABLE public.users
ADD COLUMN security_version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE public.users
ADD CONSTRAINT chk_users_security_version
CHECK (security_version >= 0);

-- Increment the version whenever account security changes.

CREATE FUNCTION public.update_account_security_version()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.password_hash IS DISTINCT FROM OLD.password_hash
       OR NEW.is_active IS DISTINCT FROM OLD.is_active
       OR NEW.role IS DISTINCT FROM OLD.role
       OR NEW.email IS DISTINCT FROM OLD.email
    THEN
        NEW.security_version := OLD.security_version + 1;
    ELSE
        NEW.security_version := OLD.security_version;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_account_security_version
BEFORE UPDATE ON public.users
FOR EACH ROW
EXECUTE FUNCTION public.update_account_security_version();