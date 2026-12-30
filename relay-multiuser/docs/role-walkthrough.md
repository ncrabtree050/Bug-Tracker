# Relay Role Walkthrough

These captures show the actual Relay HTML and CSS rendered by an isolated
synthetic service. The helper uses in-memory account/issue fixtures and a fake
authenticator; its configured JDBC URL is deliberately unreachable and no
database service is called. The fixtures are not real users or issue records.

## Reporter

The Reporter sees only their own two synthetic issues. They can open the report
form, set title/description/reproduction steps/severity/priority, filter and
sort the queue, and inspect a report's history.

![Reporter queue with synthetic reports](screenshots/reporter-queue.png)

![Reporter issue submission form](screenshots/reporter-report-form.png)

![Reporter issue detail and activity](screenshots/reporter-detail.png)

## Admin

The Admin sees the complete synthetic queue, including an unassigned item to
triage. The issue detail offers assignment to active synthetic Developers; the
Accounts view demonstrates role and active-state controls plus optional
password reset. Forms are shown but not submitted in the screenshot run. The
queue has more columns than fit the walkthrough viewport; use its horizontal
scroll area to reveal reporter/owner/created columns beyond those visible in
the capture.

![Admin issue queue](screenshots/admin-queue.png)

![Admin assignment and history](screenshots/admin-assignment.png)

![Admin account directory](screenshots/admin-accounts.png)

## Developer

The Developer sees only assigned synthetic issues. The issue detail shows
activity and the status selector for that assigned work item.

![Developer assigned queue](screenshots/developer-queue.png)

![Developer status workflow and history](screenshots/developer-detail.png)

## Reproduce the Synthetic Preview

From this directory, with a JDK 17+ and the included pgJDBC JAR:

```powershell
.\test.bat --unit-only
java -cp "out;lib\*" tests.RoleWalkthroughServer
```

The helper binds only to `127.0.0.1` on an OS-selected ephemeral port. Use the
port printed by the helper. The synthetic usernames are `walkthrough_admin`,
`walkthrough_reporter`, and `walkthrough_developer`; the fake authenticator
accepts any ephemeral placeholder password of at least 12 characters. These
values work only in the isolated test helper and are not application accounts.
Stop only that helper when finished. Do not expose it or connect it to a real DB.