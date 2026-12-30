# Relay Issue Desk

Relay is a Java 17+ browser-based issue tracker backed by PostgreSQL. It brings
report intake, admin triage, developer assignment, and issue history into one
role-aware workspace. This review copy is a distinct addition alongside the
original Swing project; it does not replace that project.

## Features

- Reporter, Admin, and Developer dashboards selected from database account
  roles, with role and issue ownership checked on the server.
- Reporter issue submission with title, description, reproduction steps,
  severity, and priority.
- Admin queue with search, status filtering, sortable columns, reporter/owner
  fields, and assignment to active Developers.
- Developer queue limited to assigned issues, with status updates.
- Issue detail and activity history for creation, assignment, and status events.
- Admin account directory to create accounts, change roles, disable/re-enable
  accounts, and optionally reset passwords.
- PostgreSQL-generated issue IDs, versioned schema migration, transactional
  issue/history writes, and row locks for concurrent assignments/status writes.
- Responsive server-rendered HTML with local CSS and no frontend package step.

## Roles and workflow

| Role | Capabilities | Scope |
| --- | --- | --- |
| Reporter | Create, search, filter, sort, and inspect issue history | Own reports |
| Developer | Search, filter, sort, inspect history, update status | Assigned issues |
| Admin | See all issues, inspect details/history, assign/reassign Developers, manage accounts | Workspace-wide |

Admins do not create issues from the current UI; issue submission is a Reporter
workflow. Developers can choose any supported status for an assigned issue; the
service validates status and assignment but does not enforce a forward-only
state machine. Admin assignment sets `Assigned` and records assignment and
status events. Search matches title, description, issue ID, reporter username,
and Developer username, but not reproduction steps. Queue metrics reflect the
currently filtered results.

## Architecture and layout

The app uses the JDK HTTP server and JDBC without a framework runtime or
connection pool. `WebApp` renders pages and routes requests to account/issue
services. PostgreSQL stores accounts, issues, and history. Startup applies
`db/migrations/V1__core.sql` and records migration version 1.

```text
src/Main.java                 Service entry point
src/server/                   HTTP routes, services, auth, sessions, import
db/migrations/                PostgreSQL schema
web/app.css                   Responsive local styles
tests/TestSuite.java          Local and opt-in DB test runner
tests/server/                 Security/workflow/HTTP smoke tests
tests/DatabaseIntegrationSuite.java   Optional PostgreSQL integration tests
tests/RoleWalkthroughServer.java      Fake in-memory role fixture for screenshots
build.bat, run.bat, test.bat  Standard-JDK Windows scripts
lib/postgresql-42.7.15.jar    Official PostgreSQL JDBC driver
docs/role-walkthrough.md      Synthetic role guide and screenshots
```

## Prerequisites

- Windows for the supplied batch scripts.
- A standard JDK 17 or newer with `java` and `javac` on `PATH`.
- A locally managed PostgreSQL instance and a dedicated Relay database/login.
  The login needs permission to create the schema objects in the migration.
- The review copy includes the existing official pgJDBC 42.7.15 JAR in `lib/`;
  no software is installed or downloaded by the scripts. See
  `THIRD_PARTY_NOTICES.md`.

## Configure and run

1. Create a dedicated, initially empty PostgreSQL database and login. Keep
   production and test databases separate.
2. Provide these variables to the terminal/service process through the local
   secret-management mechanism. Do not put an actual password in source,
   command history, README, or chat.

   ```text
   BUGTRACKER_DB_URL=jdbc:postgresql://127.0.0.1:5432/bugtracker
   BUGTRACKER_DB_USER=<dedicated database login>
   BUGTRACKER_DB_PASSWORD=<retrieve locally from an approved secret store>
   ```

   Optional settings: `BUGTRACKER_PORT` defaults to `8080`,
   `BUGTRACKER_BIND` must resolve to loopback, and
   `BUGTRACKER_COOKIE_SECURE` defaults to `false` (set `true` behind HTTPS).
   Non-loopback bind addresses are rejected.
3. From this directory, compile:

   ```powershell
   .\build.bat
   ```

4. Provision the first Admin in a terminal that supports masked password
   input. This applies the migration and refuses a second initial Admin when
   an active Admin exists:

   ```powershell
   java -cp "out;lib\*" server.AdminSetup
   ```

   Choose a username, display name, and a new 12-128 character password. No
   default/demo credentials or HTTP bootstrap endpoint exist. Do not rerun
   `AdminSetup` to restart the app.
5. Start Relay:

   ```powershell
   .\run.bat
   ```

   Open <http://127.0.0.1:8080/> on the application computer, then use
   **Accounts** to create Reporter and Developer accounts.

The service applies migrations at startup. Missing JDBC/configuration,
unavailable PostgreSQL, or insufficient schema permission prevents startup.
`build.bat` recreates `out/`; it is generated build output, not user storage.

## Tests

Run the local tests without invoking database integration logic:

```powershell
.\test.bat --unit-only
```

This compiles and runs password hashing, authorization, session/rate-limit,
issue validation, legacy parser, and synthetic HTTP smoke checks. The HTTP test
uses fake account/issue services on an ephemeral loopback port and does not
connect to PostgreSQL.

The PostgreSQL suite runs only when all three dedicated variables are set:

```text
BUGTRACKER_TEST_DB_URL=jdbc:postgresql://127.0.0.1:5432/bugtracker_test
BUGTRACKER_TEST_DB_USER=<dedicated test database role>
BUGTRACKER_TEST_DB_PASSWORD=<retrieve locally from a secret manager>
```

Its guard requires a localhost URL, `test` in the database name, no URL-inline
credentials, and no caller-selected schema. The test role must be able to
create/drop schemas. The suite creates one random schema, applies the real
migration twice, tests account roles and issue/workflow/history behavior,
exercises concurrent IDs/assignments/status writes, verifies persistence across
service instances, and drops only that generated schema. Use a disposable test
database. The DB suite does not use `BUGTRACKER_DB_*`.

## Synthetic role walkthrough

`docs/role-walkthrough.md` contains actual Relay screenshots generated from
in-memory fake accounts/issues by `tests/RoleWalkthroughServer.java`. The helper
binds to an ephemeral loopback port and never calls the database. Its fixture
usernames begin with `walkthrough_`; it accepts an ephemeral placeholder
password of at least 12 characters. Those inputs are fake and valid only in the
temporary walkthrough service. Never expose that helper to a network.

## Legacy issue import

The prior Swing copy used a Base64 line file at `data/bugs.db`. Relay does not
import it automatically and the importer does not modify/delete the source.
Back up both source and target database first, then create accounts with
matching usernames and correct Reporter/Developer roles. Old passwords/roles
are not imported.

```powershell
java -cp "out;lib\*" server.LegacyImporter "C:\path\to\bugs.db"
```

Issue IDs and history text are preserved transactionally. Missing/incorrectly
roled accounts and ID collisions roll back. SHA-256 makes importing the exact
same file a no-op; edited snapshots can collide with preserved IDs. Legacy
timestamps had no timezone and use the importer host's local timezone. The old
format did not record event actors.

## Security and deployment limits

- Passwords use PBKDF2-HMAC-SHA-256, random salts, 210,000 iterations, and
  12-128 character validation.
- Sessions are in-memory, eight hours, and invalidated on restart. Current
  account role/active state is refreshed; account edits revoke that account's
  sessions.
- Login has bounded one-use 15-minute form tokens, session CSRF tokens, and
  per-source/user in-process throttling. Explicit foreign Origins are rejected.
- Cookies are HttpOnly/SameSite=Strict; Secure is enabled by
  `BUGTRACKER_COOKIE_SECURE=true` behind HTTPS. Responses set CSP, no-sniff,
  frame, referrer, and no-store headers.
- The app binds to loopback only. No TLS proxy, public listener, firewall rule,
  external identity provider, password recovery, durable/distributed session
  store, connection pool, or multi-instance coordination is supplied.
- No shared/multi-computer deployment is verified. For remote use, design and
  operate an HTTPS reverse proxy and secure PostgreSQL/network/backups
  separately; do not make the Java listener public.

## Verification status

The source project owner reports a previous local PostgreSQL integration pass
and a successful local sign-in. In this review packet, the standard-JDK build
and `test.bat --unit-only` passed. The PostgreSQL suite was not rerun here;
rerun it against a disposable test DB after the latest login-token changes.
Neither local result proves a shared/public deployment.