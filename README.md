# Event Management System (EMS)

A Java and MySQL application for managing college events: user accounts, event creation, participant registration and attendance tracking. It has both a **Swing desktop GUI** and a **console** interface.

## Features

| Module | What it does |
|---|---|
| **User Management** | Sign up, log in, view and update profiles |
| **Event Management** | Create, view, update, delete, categorise and sort events |
| **Registration & Attendance** | Register for events, cancel, check status, mark and view attendance |

Across all modules:

- **Role-based access control** for Admin, Organiser and Participant
- **Salted password hashing** (PBKDF2WithHmacSHA256). Older plain-text passwords are upgraded at login
- **Input validation and custom exceptions**, with technical errors written to `logs/ems-errors.log`
- **Seat limits**: the capacity check and registration run in one transaction, so an event cannot be overbooked

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17+ | Application development |
| Swing | Desktop GUI |
| JDBC (MySQL Connector/J, in `lib/`) | Database connectivity |
| MySQL 8.0.19+ | Database |
| Git & GitHub | Version control and collaboration |

## ER Diagrams

### 1. Entity Relationship overview

Rectangles are entities, diamonds are relationships, and `1`, `M` and `0..1` show how many take part.

```mermaid
flowchart LR
    U[USER]
    C[CATEGORY]
    E[EVENT]
    R[REGISTRATION]
    A[ATTENDANCE]

    O{Organises}
    B{Belongs to}
    M{Makes}
    F{Is for}
    H{Has}

    U ---|1| O
    O ---|M| E
    C ---|1| B
    B ---|M| E
    U ---|1| M
    M ---|M| R
    E ---|1| F
    F ---|M| R
    R ---|1| H
    H ---|0..1| A
```

A user can register for many events and an event can have many users. The `Registrations` table resolves this many-to-many relationship.

### 2. Database schema (tables, columns and keys)

```mermaid
erDiagram
    users ||--o{ Events : organises
    Categories ||--o{ Events : groups
    users ||--o{ Registrations : makes
    Events ||--o{ Registrations : receives
    Registrations ||--o| Attendance : has

    users {
        INT user_id PK
        VARCHAR name
        VARCHAR email UK
        VARCHAR password "hashed"
        VARCHAR role "ADMIN, ORGANISER, PARTICIPANT"
    }

    Categories {
        INT category_id PK
        VARCHAR category_name UK
    }

    Events {
        INT event_id PK
        INT organizer_id FK "users.user_id"
        INT category_id FK "Categories.category_id"
        VARCHAR event_name
        TEXT description
        DATE event_date
        VARCHAR venue
        INT capacity "greater than 0"
        VARCHAR status "UPCOMING, ONGOING, COMPLETED, CANCELLED"
    }

    Registrations {
        INT registration_id PK
        INT user_id FK "users.user_id"
        INT event_id FK "Events.event_id"
        DATE registration_date
        VARCHAR status "REGISTERED, CANCELLED"
    }

    Attendance {
        INT attendance_id PK
        INT registration_id FK,UK "Registrations.registration_id"
        VARCHAR status "PRESENT, ABSENT"
    }
```

**Rules enforced by the database** (see [`schema.sql`](schema.sql)):

- A user can have only one registration per event: `UNIQUE (user_id, event_id)`. Registering again after cancelling reuses the same row.
- A registration can have only one attendance record: `registration_id` is unique.
- A user, category or event that is still referenced by another row cannot be deleted (`ON DELETE RESTRICT`).
- Deleting a registration also deletes its attendance record (`ON DELETE CASCADE`).

## Roles and Permissions

| Action | Admin | Organiser | Participant |
|---|:---:|:---:|:---:|
| View events | Yes | Yes | Yes |
| Create events | Yes | Yes | No |
| Update or delete events | Any | Own only | No |
| Register or cancel a registration | Anyone | No | Self only |
| View registrations for an event, mark and view attendance | Any event | Own events | No |
| View or update a profile | Any | Own | Own |

## Project Structure

```text
event-management-system/
├── src/
│   ├── Main.java      # Console entry point
│   ├── gui/           # Swing screens (entry point: EMSApplication)
│   ├── console/       # Console menus and input
│   ├── service/       # Business logic
│   ├── dao/           # SQL queries
│   ├── database/      # JDBC connection and startup checks
│   ├── model/         # Data models
│   ├── dto/           # Objects passed between layers
│   ├── validation/    # Input and business-rule checks
│   ├── exception/     # Custom exceptions and error handling
│   ├── security/      # Session, access control, password hashing
│   ├── util/          # Date, validation and sorting helpers
│   └── test/          # Test programs
├── database/          # Extra SQL scripts
├── lib/               # MySQL Connector/J
├── schema.sql         # Creates the database and all tables
└── db.properties.example
```

The layers call each other in one direction:

```mermaid
flowchart LR
    UI[gui / console] --> S[service] --> D[dao] --> DB[(MySQL)]
```

## Getting Started

### Prerequisites

- JDK 17 or newer
- MySQL Server 8.0.19 or newer, running

### 1. Clone the repository

```bash
git clone https://github.com/yashika-dev12/event-management-system.git
```

```bash
cd event-management-system
```

### 2. Create the database

This creates the `event_management` database, its five tables and six default categories.

macOS or Linux:

```bash
mysql -u root -p < schema.sql
```

On Windows, open `schema.sql` in MySQL Workbench and run it.

### 3. Add your database password

Copy `db.properties.example` to `db.properties` and set `db.password`. Git ignores this file, so your password is not committed. The environment variables `DB_URL`, `DB_USER` and `DB_PASSWORD` can be used instead and take priority.

### 4. Compile

macOS or Linux:

```bash
javac -d out -cp "lib/*" $(find src -name "*.java")
```

Windows (PowerShell):

```powershell
javac -d out -cp "lib/*" (Get-ChildItem src -Filter *.java -Recurse).FullName
```

### 5. Run

The classpath separator is `:` on macOS and Linux and `;` on Windows.

| Interface | macOS / Linux | Windows |
|---|---|---|
| GUI | `java -cp "out:lib/*" gui.EMSApplication` | `java -cp "out;lib/*" gui.EMSApplication` |
| Console | `java -cp "out:lib/*" Main` | `java -cp "out;lib/*" Main` |

### 6. Create the first Admin

Sign up in the application, put that account's email in [`database/make_admin.sql`](database/make_admin.sql), and run the script once. Log in again to get Admin access.

## Running the Tests

The tests are plain Java programs. Compile first, then run (use `;` instead of `:` on Windows):

```bash
java -cp "out:lib/*" test.ValidationTestRunner
```

```bash
java -cp "out:lib/*" test.SortingTestRunner
```

```bash
java -cp "out:lib/*" test.PasswordSecurityTestRunner
```

`test.RealDbIntegrationTest` also needs a running MySQL database. It adds temporary records and removes them when it finishes.

## Future Scope

- Move the build to Maven
- Convert the test programs to JUnit
