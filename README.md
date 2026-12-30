# Bug Tracker

**Multi-user update:** [Relay Issue Desk](relay-multiuser/) is a browser-based Java/PostgreSQL version. See its README for setup and tests.

**Java desktop application | Software Engineering Team Project**

A role-based bug tracking application built with Java Swing. Reporters submit issues, administrators assign them, and developers update their progress. The project demonstrates object-oriented programming, layered architecture, user-facing desktop UI development, and a complete bug-management workflow.

> **Browse the final application:** [`src/`](src/) contains the original Swing source. The original build, run, and manual-test scripts are at the repository root. The earlier console version is preserved in [`archive/console-prototype/`](archive/console-prototype/).

## Features

| Role | Workflow |
| --- | --- |
| Reporter | Sign in, submit bugs with reproducible steps, severity and priority, and view submitted reports |
| Admin | View reports and assign bugs to developer accounts |
| Developer | View assigned reports and update status through In Progress, Testing, Resolved or Closed |

- Java Swing login screen and separate role-specific dashboards.
- Username/password demo accounts with a role determined by the account.
- Tabular bug views, assignment controls, and in-app notification banners.
- Clear model, repository, service, and UI layers.
- Session-based, in-memory data storage.

## Tech stack

- **Language:** Java
- **Desktop UI:** Swing
- **Architecture:** Layered design using models, repositories, services and UI components
- **Build:** Java compiler (`javac`), Windows batch scripts

## Run the final desktop app (Windows)

1. Install a Java Development Kit (JDK) and confirm both `java -version` and `javac -version` work in a terminal.
2. Download or clone this repository.
3. Open a terminal in the repository root, which contains `src` and the batch scripts.
4. Build and launch (tested with JDK 17.0.19):

```bat
build.bat
run.bat
```

Or compile directly from the repository root:

```bat
javac -d out src\Main.java src\app\*.java src\model\*.java src\repository\*.java src\service\*.java src\ui\*.java
java -cp out Main
```

In PowerShell, use `.\build.bat` and `.\run.bat`. Resize or maximize the app if the reporter form is clipped at the default window size.

## Demo accounts

These are local demonstration accounts, **not production credentials**.

| Role | Username | Password |
| --- | --- | --- |
| Reporter | `reporter01` | `123` |
| Admin | `admin01` | `123` |
| Developer | `teesee23` | `123` |
| Developer | `dev02` | `123` |

Authentication in this academic demo should not be considered production-grade security.

## End-to-end demo

1. Log in as **Reporter**. Submit a bug with a title, description, reproduction steps, severity and priority. Find the report in the reporter's list.
2. Log in as **Admin**. Find the new bug and assign it to `teesee23` or `dev02`.
3. Log in as the selected **Developer**. View the assigned bug and change its status.
4. Confirm the status change appears in the appropriate dashboard.

## Final-project architecture

```text
src/
├── Main.java
├── app/
│   └── AppContext.java
├── model/
│   ├── Bug.java
│   └── User.java
├── repository/
│   ├── BugRepository.java
│   └── UserRepository.java
├── service/
│   ├── AuthService.java
│   ├── BugService.java
│   └── AssignmentService.java
└── ui/
    ├── LoginFrame.java
    ├── ReporterFrame.java
    ├── AdminFrame.java
    ├── DeveloperFrame.java
    ├── BugTableModel.java
    └── BaseFrame.java
```

The UI collects and displays data. Services coordinate application behavior. Repositories hold users and bugs for the active session. Models define application entities.

## Testing and project scope

The original `test.bat` builds and launches the GUI for manual testing. It is not an automated test suite.

The added `tests/WorkflowTest.java` checks login, required fields, assignment, report filtering, and status updates. A clean build and **29 automated checks passed** on Windows with JDK 17.0.19. See [test results and limitations](docs/TEST_RESULTS.md).

```bat
build.bat
javac -cp out -d out tests\WorkflowTest.java
java -cp out WorkflowTest
```

Data is held in memory and is not retained after the app exits. Demo passwords are stored in plaintext. Service methods are not a hardened authorization boundary. This remains an academic desktop demonstration.

## Screenshots

Actual captures of the running Swing application, using synthetic demo reports. The source UI is unchanged. Capture details and reproduction steps are in [docs/screenshots/README.md](docs/screenshots/README.md).

### Login

![Login screen](docs/screenshots/login.png)

### Reporter

![Reporter dashboard with submitted reports](docs/screenshots/reporter.png)

### Admin

![Admin assignment dashboard](docs/screenshots/admin.png)

### Developer

![Developer dashboard with an in-progress report](docs/screenshots/developer.png)

## Source preservation

All 15 Java files and three original batch scripts match the supplied local `BugTracker_Final.zip` byte for byte. See the [preservation record](docs/SOURCE_PRESERVATION.md). The existing repository ZIP is retained. Compiled classes and the bundled JDK are excluded from the source tree.

---

**Project context:** Built for a software engineering course as a team project. The work covers requirements, UI development, integration, and end-to-end bug workflow demonstrations.
