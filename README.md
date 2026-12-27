# SCAR

**SIT Class & Asset Reservation**

SCAR is a Java application planned for managing classroom and asset reservations at SIT.

## Project structure

```text
SCAR/
├── docs/                         # Project documentation and design notes
├── src/
│   ├── main/
│   │   ├── java/com/scar/
│   │   │   ├── controller/       # Application flow and request coordination
│   │   │   ├── exception/        # Domain-specific exceptions
│   │   │   ├── model/            # Domain entities and value objects
│   │   │   ├── repository/       # Data access abstractions
│   │   │   ├── service/          # Business rules and use cases
│   │   │   ├── ui/               # User interface and presentation flow
│   │   │   └── util/             # Shared utilities
│   │   └── resources/            # Runtime configuration, images, and static resources
│   └── test/java/com/scar/       # Automated tests
└── pom.xml                       # Maven project configuration
```

## Planned scope

- Classroom reservation management
- Asset reservation management
- Availability and conflict checking
- Reservation lifecycle handling
- Role-aware access for relevant users

## Technology

- Java
- Maven

## Status

The JavaFX login screen authenticates against persisted accounts through the backend authentication service. Instructor and student dashboard content currently includes clearly labeled preview data and is not loaded from the backend.

Run the login screen with `mvn javafx:run` (or the shared **SCAR Login (JavaFX)** Maven run configuration in IntelliJ). It starts the non-web Spring backend context automatically. This uses the JavaFX Maven plugin to set up the JavaFX runtime module path; a plain IntelliJ Application configuration may omit it. Run the instructor dashboard preview with `mvn javafx:run -Djavafx.mainClass=com.scar.ui.InstructorDashboardApp`, the student dashboard with `mvn javafx:run -Djavafx.mainClass=com.scar.ui.StudentDashboardApp`, and the backend without a UI with `mvn spring-boot:run` or `com.scar.ScarApplication`.

Authentication and facility services persist people, credentials, rooms, and equipment through Spring Data repositories. Passwords are stored as salted PBKDF2 hashes; room availability currently reflects resource status only and does not check reservation conflicts.

## Project Team
- Beamlak Siraw Asmare
- Getnet Tujuba Ararsa
- Guluma Hailu Kitila
- Miraj Abdenur Ahmed
- Nardos Takele
- Nathnael Ayizohibel Adamu 
