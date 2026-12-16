# IronCore Gym Management System

A database-driven desktop application built with **Java Swing**, **SQLite**, and **JDBC** to manage gym members, fee payments, and workout logs.

## Features
- **Overview Dashboard**: Live counts of total members, payments, and workout logs.
- **Members Management**: Add, edit, delete, search, and view member profiles.
- **Payments Management**: Track membership fee payments linked to registered members.
- **Workout Logs**: Record member training sessions and assessments.
- **Relational Integrity**: Uses SQLite foreign keys (`ON DELETE CASCADE`) and parameterized `PreparedStatement` queries.

## Prerequisites
- Java 17 or higher (JDK 17+)
- Apache Maven 3.8+

## Project Structure
```text
GymManagementSystem/
├── pom.xml
├── README.md
├── .gitignore
├── database/
│   └── schema.sql
└── src/
    └── main/
        └── java/
            └── Main.java
```

## How to Run
Open a terminal inside the `GymManagementSystem` folder and run:

```bash
mvn compile exec:java
```

On the first run, the application automatically creates `gym_management.db` in the project directory with foreign-key enforcement enabled.
