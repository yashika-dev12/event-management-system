# Event Management System (EMS)

A Java-based **Event Management System** designed to simplify event creation, management, participant registration and attendance tracking.

The project is being developed using **Core Java, Object-Oriented Programming (OOP), JDBC and MySQL**.

## Project Overview

The Event Management System aims to provide a console-based platform where users can manage events and handle participant registrations efficiently.

### Key Modules

1. **User Management**
   - User registration and login
   - User profile management
   - Role-based access (Admin, Organiser, Participant)

2. **Event Management**
   - Create and manage events
   - View available events
   - Update and delete event details
   - Categorise events

3. **Registration & Attendance**
   - Register participants for events
   - View and manage registrations
   - Cancel registrations
   - Track participant attendance

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Application development |
| OOP | Object-oriented design |
| JDBC | Database connectivity |
| MySQL | Database management |
| Git & GitHub | Version control and collaboration |

## Project Structure

```text
EventManagementSystem/
│
├── src/
│   ├── console/       # Console interface and input
│   ├── dao/           # Database operations
│   ├── database/      # JDBC connection
│   ├── model/         # Data models
│   └── service/       # Business logic
│
├── test/              # Testing files
├── database/          # SQL scripts
└── README.md
```

## Database Design

The system is planned around five main tables:

- **Users** – Stores user information and roles.
- **Events** – Stores event details.
- **Categories** – Stores event categories.
- **Registrations** – Maintains participant registrations.
- **Attendance** – Tracks event attendance.

## Development Phases

**Phase 1: Console-Based Application**
- Implement core Java functionality.
- Apply OOP concepts.
- Develop the three main modules.

**Phase 2: Database Integration**
- Create MySQL tables.
- Establish JDBC connectivity.
- Implement database operations using DAO classes.

**Future Scope**
- Develop a graphical user interface.
- Improve user experience and functionality.

## Getting Started

### Prerequisites
- Java JDK
- MySQL Server
- MySQL Connector/J
- VS Code or IntelliJ IDEA

### Setup

1. Clone the repository:

```bash
git clone <repository-url>
```

2. Open the project in your preferred Java IDE.

3. Configure your MySQL database.

4. Update database credentials in `DBConnection.java`.

5. Compile and run the application using `Main.java`.

## Team Collaboration

This project is collaboratively developed using Git and GitHub, with individual modules assigned to team members and integrated into a common codebase.

---

**Project:** Event Management System  
**Language:** Java  
**Database:** MySQL  
**Development Approach:** Console-Based Application with JDBC Integration


---

## Swing GUI & Updated Architecture

### Running the Applications
Compile all sources into `out/`:
```powershell
$files = Get-ChildItem -Path src -Filter *.java -Recurse | ForEach-Object { $_.FullName }
javac -d out -cp "lib/*" $files
```

- **Swing GUI**:
  ```powershell
  java -cp "out;lib/*" gui.EMSApplication
  ```
- **Console Application**:
  ```powershell
  java -cp "out;lib/*" Main
  ```

### Key Features
- **Security**: Salted `PBKDF2WithHmacSHA256` password hashing (`security.PasswordHasher`) with transparent legacy plain-text upgrade on login, plus role-based access control (`security.AccessControl`, `security.Session`).
- **Sorting**: `EventDTO` implements `Comparable<EventDTO>` (default date order) and `util.EventComparators` provides reusable `BY_DATE`, `BY_NAME`, and `BY_CAPACITY` comparators integrated into `EventService` and `EventManagementPanel`.
- **GUI Screens**: `LoginPanel`, `DashboardPanel`, `UserManagementPanel`, `EventManagementPanel`, and `RegistrationAttendancePanel` using `SwingWorker` for non-blocking JDBC operations.

### Running Tests
```powershell
java -cp "out;lib/*" test.ValidationTestRunner
java -cp "out;lib/*" test.SortingTestRunner
java -cp "out;lib/*" test.PasswordSecurityTestRunner
java -cp "out;lib/*" test.RealDbIntegrationTest
```
