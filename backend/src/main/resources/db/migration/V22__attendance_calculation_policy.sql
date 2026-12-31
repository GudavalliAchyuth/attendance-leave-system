-- Persist the entire calculation rule together for consistent policy updates.
INSERT INTO public.system_settings (setting_key, setting_value, description)
VALUES ('attendance.calculation_policy',
        '{"lateCreditPercent":100,"countAbsence":true,"approvedLeaveTreatment":"EXCLUDED"}'::jsonb,
        'Attendance calculation policy. Defaults match BRD section 5.6; updates recalculate reports without rewriting attendance marks.');

-- Keep static chatbot guidance accurate even if an administrator changes the rule.
UPDATE public.chatbot_knowledge SET content =
    'Attendance percentage equals attended-equivalent days divided by countable resolved working days times 100. By default (BRD 5.6), Present and Late count as attended, Absent counts as unattended, and approved leave is excluded. An administrator can configure Late credit, whether Absent counts, and approved leave treatment. Pending attendance, holidays and non-working days remain excluded. Historical reports use the current rule; if countable days are zero, the percentage is unavailable.'
WHERE knowledge_key = 'rule.attendance.percentage';
UPDATE public.chatbot_knowledge SET content =
    'Under the default BRD rule, 22 working days with 16 Present, 2 Late, 2 Absent and 2 approved full-day leaves yield 18 attended-equivalent days / 20 countable working days = 90%. Custom rules can change this result.'
WHERE knowledge_key = 'rule.attendance.example';
UPDATE public.chatbot_knowledge SET content =
    'Attendance statuses are Present, Absent, Late, On Leave and Pending. Present always contributes full attendance credit; Late, Absent eligibility and approved leave treatment follow the administrator-configured calculation policy. Pending represents unresolved attendance.'
WHERE knowledge_key = 'rule.attendance.status';
UPDATE public.chatbot_knowledge SET content =
    'Approved half-day leave is excluded from eligibility by default. If the administrator configures approved leave to count, the approved half is credited or uncredited according to that rule. The remaining half requires its own resolved attendance mark.'
WHERE knowledge_key = 'rule.attendance.halfday';
