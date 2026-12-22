INSERT INTO public.system_settings (setting_key, setting_value, description)
VALUES ('attendance.warning_target_percent', '75'::jsonb,
        'Monthly attendance target for low attendance and early warning alerts, from 1 to 99 percent.');
