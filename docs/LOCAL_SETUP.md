# Local setup and troubleshooting

[README](../README.md) · [Verification](VERIFICATION.md)

## First administrator

The Docker database starts separately from the PostgreSQL installation on Windows. On a fresh setup, check the user count after starting the stack.

```powershell
node .\tools\docker-admin.mjs status
```

If the user count is zero, run the following block once. Choose a private password with at least 12 characters and at most 72 UTF-8 bytes. The prompt hides the password. The helper passes it to a temporary API process and checks the resulting administrator record.

```powershell
$secret = Read-Host "New local administrator password" -AsSecureString
try {
    $credential = [System.Net.NetworkCredential]::new("", $secret)
    [Convert]::ToBase64String(
        [Text.Encoding]::UTF8.GetBytes($credential.Password)
    ) | node .\tools\docker-admin.mjs
} finally {
    Remove-Variable secret, credential -ErrorAction SilentlyContinue
}
node .\tools\docker-admin.mjs status
```

When the result shows one active dockeradmin account, sign in at [localhost:8088](http://localhost:8088) using `dockeradmin` and the password you chose. If users already exist, the helper refuses to create another administrator. It does not reset passwords.

## Start, inspect and stop

Run these commands individually from the repository root as needed.

| Task | PowerShell |
| --- | --- |
| Check Docker | `node .\docker-local\run.mjs check` |
| Build and start | `node .\docker-local\run.mjs up` |
| List containers | `node .\docker-local\run.mjs status` |
| Inspect recent service logs | `node .\docker-local\run.mjs logs` |
| Stop the stack | `node .\docker-local\run.mjs stop` |

The launcher creates local database and JWT credentials in `%LOCALAPPDATA%\CaliboAttendance\local-docker\secrets.json`. Keep that file private and retain it with the local installation. It contains plaintext secrets. Never add it to Git. Avoid sharing unredacted logs, browser cookies or expanded Compose configuration.

## Which environment am I using?

| Environment | Access | PostgreSQL |
| --- | --- | --- |
| Docker | localhost:8088 | Container db, database attendance_db, volume calibo-attendance-local_pgdata |
| Development | localhost:5173 with API on localhost:8080 | Windows PostgreSQL, database attendance_db |
| Regression | Local Maven test process | Windows PostgreSQL, database attendance_test_db |

The two attendance_db databases have separate users and records. Switching environments can leave a previous localhost cookie in the browser. Use a separate private window for Docker.

## Troubleshooting

- **Engine unavailable.** Open Docker Desktop, check that Linux containers are running, and run `docker info`. If WSL is unresponsive, save work in all WSL sessions, quit Docker Desktop, run `wsl --shutdown`, then reopen Docker Desktop.
- **Login rejected.** Check the environment, run the admin status command and clear autofilled credentials. On the Docker setup, use the account created for that database.
- **Dashboard is empty.** A newly created administrator has no batches, learners or trainers until you add them.
- **Roster is empty.** Check that the batch is active and the selected date falls within the assignment period.
- **API is unavailable.** Check the three container states and recent API logs. Preserve the existing volume and credentials while diagnosing startup errors.

A successful restart checks persistence across a normal stop and start. It does not establish that a lost volume can be restored. Keep backups separately if the data matters.
