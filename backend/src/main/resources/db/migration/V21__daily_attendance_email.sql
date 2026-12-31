ALTER TABLE public.alert_email_queue
    DROP CONSTRAINT alert_email_queue_kind_check,
    ADD CONSTRAINT alert_email_queue_kind_check
        CHECK (kind IN ('LOW','AT_RISK','TRAINER','APPROVED','REJECTED','DAILY'));
