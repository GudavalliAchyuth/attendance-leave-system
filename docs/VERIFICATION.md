# Verification record

[README](../README.md) · [Local setup](LOCAL_SETUP.md)

## 1 January 2027 · Attendance policy release

[Application commit 8118fc1](https://github.com/GudavalliAchyuth/attendance-leave-system/commit/8118fc19c23d86d5dec2a032ad077fcd4f965fc9) · [GitHub Actions run 53045791230](https://github.com/GudavalliAchyuth/attendance-leave-system/actions/runs/53045791230)

All three jobs passed on this application revision.

| Check | Result |
| --- | --- |
| Java 21 and PostgreSQL 17 | 1,439 tests passed with zero failures, errors or skips. Flyway applied migrations through V22. |
| Frontend | Lint and build passed. Chromium and WebKit passed 40 mobile report checks. The isolated settings test covered preview, validation, save and restore. |
| Containers | Docker builds, Trivy scan and isolated smoke checks passed. |

The release checks returned HTTP 200 for the application and CSRF endpoint and HTTP 401 for unauthenticated access to application settings. The isolated tests use sample data. A full live three-role walkthrough remains a separate manual check.

## Recorded results on 19 December 2026

| Check | Evidence | Result |
| --- | --- | --- |
| Backend regression before the chatbot update | Maven reported 1,194 tests, 0 failures, 0 errors and 0 skipped. The total includes 17 refresh-token concurrency tests. | Passed |
| Frontend before the chatbot update | ESLint and the production build completed. | Passed |
| Development activity tracking | Two QA batch creations and five assignments each matched one activity event. | Passed |
| Conflict handling | Overlapping assignments blocked confirmation. Duplicate batch codes blocked creation. | Passed for tested examples |
| Docker startup | Web, API and database started. The web page and CSRF route responded through Nginx. | Passed |
| Docker administrator | The initial admin signed in and opened the dashboard. | Passed |
| Docker restart | After stop and up, the database reported one user and one active dockeradmin. The dashboard reopened. | Passed |
| Updated chatbot and final full suite | Confirm the cases below and capture a new run for the final commit. | Pending |

The Docker packaging build skips Maven tests. The earlier regression count belongs to the version tested before the chatbot changes.

## Final regression run

Use Windows PowerShell in the project root with Node.js 22, JDK 21 and the Maven wrapper. Install frontend dependencies first if necessary. Start local PostgreSQL on port 5432. Use a dedicated, disposable `attendance_test_db` owned by `attendance_app`. Tests can change its contents.

```powershell
npm.cmd --prefix frontend ci
if ($LASTEXITCODE -ne 0) { throw "Frontend dependency installation failed" }
$secret = Read-Host "Local test database password" -AsSecureString
try {
    $env:TEST_DB_PASSWORD = [System.Net.NetworkCredential]::new("", $secret).Password
    node .\tools\regression.mjs
    if ($LASTEXITCODE -ne 0) { throw "Regression checks failed" }
} finally {
    Remove-Item Env:TEST_DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Variable secret -ErrorAction SilentlyContinue
}
```

Record the current Git commit, frontend results and Maven summary. Investigate unexpected skipped tests or changes in the test count.

## Final browser checks

1. Log out, then sign in again as an administrator. Ask “How many batches were there in total?” and “How many learners were there?” Compare each answer with the dashboard in the same environment.
2. Ask “Did the new batches get updated?” Check the saved batch names or empty-state message. A list of saved batches alone does not establish when each was edited.
3. After a response, type a follow-up without clicking the input. Repeat while deliberately moving focus elsewhere. The assistant should respect that choice.

## Before GitHub submission

Run `git status --short`, `git diff --check` and `git diff --cached --stat`. Review the actual staged diff. Exclude generated backups, secrets, local environment files, database dumps, personal screenshots, node_modules and build directories. Verify that both Dockerfiles, the database init script, Maven wrapper, lockfile and documentation links are present.
