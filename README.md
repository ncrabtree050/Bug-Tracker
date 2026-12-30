# Bug Tracker — Relay Issue Desk

Relay is a browser-based, role-aware bug tracker built with Java 17+ and PostgreSQL. It brings report intake, admin triage, developer assignment, and issue history into one workspace.

[Browse Relay source](relay-multiuser/)

## Preview

These captures show the Relay interface with synthetic data in an isolated walkthrough.

![Reporter queue](relay-multiuser/docs/screenshots/reporter-queue.png)

[See the role walkthrough and more screenshots](relay-multiuser/docs/role-walkthrough.md)

## Workflow

Reporters submit and track their own issues. Administrators triage the full queue, assign developers, and manage accounts. Developers review assigned issues and update their status.

## Features

Server-side role and ownership checks protect issue access. Queues support search, filtering, and sorting. PostgreSQL stores accounts, issues, and history with versioned schema migration and transactional updates.

## Tech stack

Java 17+ and the JDK HTTP server, JDBC, PostgreSQL, and server-rendered HTML and CSS.

## Setup and testing

[Open Relay source, setup instructions, tests, and deployment limits](relay-multiuser/README.md)

The screenshots use synthetic data; they are not a hosted demo. Shared deployment has not been verified. PostgreSQL integration tests require a dedicated test database and were skipped in the local test run.
