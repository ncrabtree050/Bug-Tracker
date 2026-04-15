Bug Reporting System, Sprint 2 Rewrite

Structure
- src/Main.java
- src/model/User.java
- src/model/Bug.java
- src/repository/UserRepository.java
- src/repository/BugRepository.java
- src/service/AuthService.java
- src/service/BugService.java
- src/service/AssignmentService.java
- src/ui/LoginUI.java
- src/ui/ReporterUI.java
- src/ui/AdminUI.java
- src/ui/DeveloperUI.java

How to Compile
1. Open terminal in the bugtracker_rewrite folder.
2. Run:
   javac -d out src/Main.java src/model/*.java src/repository/*.java src/service/*.java src/ui/*.java

How to Run
3. Run:
   java -cp out Main

Test Users
- reporter
- admin
- dev

Implemented End-to-End User Stories
1. Reporter submits a bug.
2. Admin views and assigns a bug.
3. Developer views assigned bugs and updates bug status.

Architecture Mapping
Client/UI Layer:
- LoginUI
- ReporterUI
- AdminUI
- DeveloperUI

Server/Service Layer:
- AuthService
- BugService
- AssignmentService

Data Layer:
- UserRepository
- BugRepository
- User
- Bug
