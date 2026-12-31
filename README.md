# House Construction Tracker

A role-based desktop application for tracking house construction projects, designed and developed by **Muhammad Hassan** as a Software Construction and Development (SCD) Lab project.

The application helps homeowners and supervisors follow a construction project from start to finish: its budget, amount spent, progress, current status, assigned workers, and site photos.

## Features

- **Role-based login** with separate views for different user roles
- **Supervisor dashboard** for an overview of assigned projects
- **Project management** — create and edit projects linked to homeowners and supervisors
- **Budget and progress tracking** — total budget, amount spent, progress percentage, and project status
- **Project history** — a record of project updates over time
- **Worker management** — maintain worker records for each project
- **Site photos** — upload and view photos documenting construction progress
- **FAQ module** — a socket-based client/server FAQ system
- **Secure passwords** — password hashing with BCrypt

## Tech Stack

- **Java** (Java Swing for the desktop UI)
- **PostgreSQL** database
- **JDBC** with a DAO (Data Access Object) architecture, parameterized queries, and transactions
- **Maven** for build and dependency management
- **JUnit** for tests
- **Socket programming** for the FAQ client/server module

## Project Structure

```
src/main/java/
├── LoginForm.java              # Entry point and role-based login
├── SupervisorDashboard.java    # Supervisor overview screen
├── WorkersManagementPanel.java # Worker management UI
├── SitePhotosPanel.java        # Site photo management UI
├── Project.java / Worker.java / User.java / SitePhoto.java   # Models
├── ProjectDAO.java / WorkerDAO.java / SitePhotoDAO.java      # Data access layer
├── DatabaseConnection.java     # PostgreSQL JDBC connection
└── FAQServer.java / FAQClient.java / FAQProtocol.java        # Socket FAQ module
```

## Getting Started

### Prerequisites

- JDK 23 or later
- Maven
- PostgreSQL running locally or on a server you can connect to

### Setup

1. Clone the repository and switch to the `hassan` branch:
   ```bash
   git clone https://github.com/hassanmeer191-star/HouseConstructionTracker.git
   cd HouseConstructionTracker
   git checkout hassan
   ```
2. Create a PostgreSQL database for the application.
3. Copy `.env.example` to `.env` in the project root and fill in your own PostgreSQL `DB_URL`, `DB_USER`, and `DB_PASSWORD`. The `.env` file is git-ignored; never commit real credentials.
4. Build and run:
   ```bash
   mvn package
   java -jar target/HouseConstructionTracker-1.0-SNAPSHOT.jar
   ```

## Author

**Muhammad Hassan** — Software Engineering undergraduate at Foundation University of Science and Technology, Rawalpindi, Pakistan.
