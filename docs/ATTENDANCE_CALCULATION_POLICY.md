# Configurable attendance calculation (BRD §5.6)

## Administrator workflow

Open **Admin → Settings → Attendance Calculation**. Choose the Late credit (whole 0–100 percent), whether absent time belongs in countable working days, and how approved leave should be treated. The example preview recalculates immediately. Apply **Save Settings** and confirm. Use **Restore BRD defaults**, then save and confirm, to return to the academy's specified rule.

The initial V22 policy is:

| Input | Default | Alternatives |
|---|---|---|
| Present | 100% credit | Fixed |
| Late | 100% credit | 0–100%, whole percent |
| Absent | Count as unattended | Exclude from denominator (still an Absent mark; zero credit) |
| Approved leave | Exclude approved portion | Count as unattended or count as attended |
| Pending, holidays, non-working days | Excluded | Fixed |

The formula is attended-equivalent time divided by countable resolved working time × 100, rounded to two decimal places. A zero denominator returns N/A. A pending mark makes the result provisional. For an approved half-day, apply the leave rule to the approved half and the status rule to the remaining half; unresolved time stays pending. In equivalent breakdowns, uncredited countable days include partial Late credit and any included uncredited leave. Raw status counts remain independent.

## API and persistence

Existing Admin-only GET/PUT `/api/settings/application` accepts/returns the additional `attendanceCalculationPolicy` object. Example default:

```json
{"lateCreditPercent":100,"countAbsence":true,"approvedLeaveTreatment":"EXCLUDED"}
```

Allowed leave values: `EXCLUDED`, `COUNT_AS_ABSENT`, `COUNT_AS_PRESENT`. Older clients may omit this object and leave the stored rule unchanged. A supplied object is atomic and must include all three properties. Invalid types, missing/extra properties, fractional Late credit or out-of-range values are rejected. The existing key-specific PUT `/api/settings/attendance.calculation_policy` takes the same object under `settingValue`. Both paths enforce Admin authorization and settings-update permission.

Flyway **V22** creates a JSONB setting, reusing existing settings entity metadata for who last changed the value and when. No attendance record is rewritten. The migration also clarifies the chatbot's BRD-default guidance.

All new calculations, including historical reports and regenerated exports, use the current policy (not an effective-dated historical policy). Previously saved exports and previously delivered notifications do not update. Only change these academy-wide settings with authorization; custom modes may depart from the BRD defaults. Leave approval, attendance marking, raw counts, access scope and the warning threshold are independent. Risk estimates respect whether absent time counts.

## Demo and verification

1. Use an isolated demo database, not production.
2. Confirm baseline: 22 working days, 16 Present, 2 Late, 2 Absent, 2 approved full-day leaves → 18/20 = **90.00%**.
3. Change Late credit to 50%, save, and reload. Same marks → 17/20 = **85.00%**.
4. Change approved leave to count as unattended → 17/22 = **77.27%**. Count as attended → 19/22 = **86.36%**.
5. Restore excluded leave and exclude Absent → 17/18 = **94.44%**.
6. Check the Admin, Trainer and Learner summaries, the report download, pending and half-day cases, and denied settings update attempts as non-Admin.
7. Restore the BRD defaults and verify 90.00% again.

Regression coverage: `AttendancePolicyTest`, `TrainerMonthlyReportIntegrationTest`, `DatabaseConnectionTest`, `SupportingRepositoryIntegrationTest`, and `frontend/scripts/attendance-policy.mjs`. Run the full CI suite before merging/deploying.
