# Bug Tracker

**Java desktop application | Software Engineering Team Project**

A role-based bug tracking application built with Java Swing. Reporters submit issues, administrators assign them, and developers update their progress. The project demonstrates object-oriented programming, layered architecture, user-facing desktop UI development, and a complete bug-management workflow.

> **Source availability:** The complete final project is currently provided as [`BugTracker_Final.zip`](BugTracker_Final.zip). The four Java files at the repository root are an **earlier console prototype**, not the final Swing application. The final source has not yet been extracted into this repository for direct code browsing.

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
3. Extract `BugTracker_Final.zip`.
4. In a terminal, change to the extracted project folder containing `src` and the batch scripts.
5. Build and launch:

```bat
build.bat
run.bat
```

Or compile directly from the extracted project folder:

```bat
javac -d out src\Main.java src\app\*.java src\model\*.java src\repository\*.java src\service\*.java src\ui\*.java
java -cp out Main
```

**Note:** Do not compile the older Java files in this repository's root when trying to run the final Swing project. Build from the extracted final-project folder.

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

The school project used manual role-by-role GUI walkthroughs, invalid-input checks, and table refresh checks. This repository does **not** currently expose an automated test suite or CI results for the final ZIP. Data is held in memory and is not retained after the app exits.

## Screenshots

Screenshots of the login screen, reporter dashboard, admin assignment view, and developer status view are planned for this section once images are available.

## Next repository improvements

- [ ] Extract the final Swing `src/` tree from `BugTracker_Final.zip` into version-controlled files.
- [ ] Add the original `build.bat`, `run.bat`, and `test.bat` beside the extracted source.
- [ ] Verify a clean build and document test results.
- [ ] Add actual application screenshots to `docs/screenshots/`.
- [ ] Remove or archive the earlier console prototype only after confirming the final source is preserved.

---

**Project context:** Built for a software engineering course as a team project. The work covers requirements, UI development, integration, and end-to-end bug workflow demonstrations.
