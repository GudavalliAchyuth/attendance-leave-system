#!/bin/sh
(
set -eu
psql -v ON_ERROR_STOP=1 --username postgres --dbname attendance_db <<'SQL'
\getenv app_password APP_PASSWORD
CREATE ROLE attendance_app LOGIN PASSWORD :'app_password' NOSUPERUSER NOCREATEDB NOCREATEROLE;
ALTER DATABASE attendance_db OWNER TO attendance_app;
GRANT USAGE, CREATE ON SCHEMA public TO attendance_app;
SQL
)
