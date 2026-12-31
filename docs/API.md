# REST API | Calibo AI Academy

Use the local base URL `http://localhost:8088` with the paths below. Use a disposable local roster for write operations. The companion [Endpoints.csv](Endpoints.csv) lists 128 controller mappings, their Java contracts and source positions. A role annotation describes an entry check. Ownership, date, assignment and account status are also enforced by the application. Treat a blank or unspecified role as requiring inspection of SecurityConfiguration and the service.

## Establish a session

1. Keep a private cookie jar. Fetch `GET /api/auth/csrf`. For CSRF-protected calls send the returned data.token under the header named by data.headerName, with the corresponding cookies.
2. Submit `POST /api/auth/login` with JSON fields `identifier` and `password` using your own test account. If HTTP 409 returns PASSWORD_CHANGE_REQUIRED, follow the initial password and OTP flow shown by the UI. Avoid saving real credentials in tools or examples.
3. Use `Authorization: Bearer <access-token>` for protected APIs. The client in frontend/src/api/apiClient.js coordinates session refresh. Use POST /api/auth/refresh with fresh CSRF state and the refresh cookie. End the session with POST /api/auth/logout.
4. Read JSON results under data. For a validation failure inspect the field details before retrying. For authorization errors check the account and assignment. On an edit conflict reload the latest version before submitting again.

## Attendance and leave

The dates and numeric IDs below are illustrative. Substitute an active local assignment and a permitted working date. Use Content-Type application/json unless uploading a file.

| Operation | Request | Expected effect |
|---|---|---|
| Mark attendance | POST /api/attendance/bulk | Save one mark per eligible learner. Repeated learner IDs in the same request are invalid. |
| Apply | POST /api/leaves | Create a pending application for the signed-in learner. A HALF_DAY request must have matching start and end dates. |
| Attach evidence | POST /api/leaves/with-document | Use multipart/form-data with application as JSON and document as a file. |
| Download | GET /api/leaves/{leaveId}/document | Return the authorized file when present. |
| Review | PATCH /api/leaves/{leaveId}/decision | Supply the current version. A rejection requires remarks. |
| Cancel | PATCH /api/leaves/{leaveId}/cancel | Learner cancels a pending request. |

### Bulk attendance body

```json
{"batchId":1,"attendanceDate":"2026-12-24","entries":[{"learnerId":11,"status":"PRESENT"},{"learnerId":12,"status":"LATE","remarks":"Arrived after roll call"}]}
```

### Leave body

```json
{"leaveType":"FULL_DAY","fromDate":"2026-12-28","toDate":"2026-12-28","reason":"Family event"}
```

### Decision body

```json
{"decision":"REJECTED","remarks":"Please correct the selected date.","version":0}
```

## Reporting

| GET path and sample filters | Scope and expected result |
|---|---|
| /api/reports/daily?date=2026-12-24&batchId=1&page=0&size=20 | Admin or assigned Trainer. Daily status totals and roster. |
| /api/reports/monthly?month=2026-12&batchId=1 | Admin or assigned Trainer. Monthly summaries and learner records. |
| /api/reports/batches/1?fromDate=2026-12-20&toDate=2026-12-31 | Admin or assigned Trainer. Batch aggregate and comparison rows. |
| /api/reports/trainer/learner?month=2026-12&batchId=1&learnerId=11 | Assigned Trainer. Individual detail for the selected month and batch. |
| /api/reports/me?fromDate=2026-12-20&toDate=2026-12-31 | Signed-in learner. Personal history and summary. |

Use POST /api/reports/export with reportType, format (CSV or EXCEL) and filters matching ReportExportRequest and ReportFilterRequest. The result is a file. Preserve the content type and download filename. The separate trainer learner export is POST /api/reports/trainer/learner/export. Confirm that the same filters and permissions apply to downloaded rows.

## Negative checks

Use two independent local sessions. A trainer outside the batch should not receive its data. A learner must not decide a leave application, change attendance, or download someone else's document. Verify that an invalid range, stale decision, duplicate mark or second approved overlapping request leaves the previously accepted record intact.


## Configurable attendance calculation (PR #57)

Admin-only GET /api/settings/application now returns attendanceCalculationPolicy. PUT /api/settings/application accepts the same optional atomic object. Omitting it preserves the current rule. For a policy-only update, use PUT /api/settings/attendance.calculation_policy:

```json
{"settingValue":{"lateCreditPercent":100,"countAbsence":true,"approvedLeaveTreatment":"EXCLUDED"}}
```

Late credit must be an integer from 0 to 100. Approved leave treatment must be EXCLUDED, COUNT_AS_ABSENT or COUNT_AS_PRESENT. A supplied policy requires all three fields and rejects extra fields. See [attendance policy](ATTENDANCE_CALCULATION_POLICY.md) for examples and implications. The endpoint count remains 128; no new routes were introduced.
