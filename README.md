# Library Management System

A desktop library circulation application built with Java Swing and MySQL. It manages a book catalog, member records, issue and return history, inventory counts, and overdue fines.

## Features

- Dark Swing interface with dashboard, catalog, members, issuing, and returns
- Admin and librarian circulation access; student accounts can view the catalog
- Prepared statements for database queries
- Atomic issue and return operations with inventory bounds
- Rs. 5 per overdue day, calculated from the due and return dates
- BCrypt password hashes and environment based database configuration
- Maven build and unit tests for authorization, inventory rules, password hashing, and fines

There are no separate Fines, Reports, or user-management screens in the current application. Fines are shown during return processing. Books and members can be added, edited, searched, and deleted when they are not referenced by circulation history.

## Screenshots

| Login | Dashboard |
| --- | --- |
| ![Login](docs/screenshots/01-login.png) | ![Dashboard](docs/screenshots/02-dashboard.png) |

| Books | Add Book |
| --- | --- |
| ![Books](docs/screenshots/03-books.png) | ![Add Book](docs/screenshots/04-add-book.png) |

| Issue Book | Return Book |
| --- | --- |
| ![Issue Book](docs/screenshots/05-issue-book.png) | ![Return Book](docs/screenshots/06-return-book.png) |

| Members | Issue Book (member list) |
| --- | --- |
| ![Members](docs/screenshots/07-members.png) | ![Issue Book member list](docs/screenshots/08-issue-book-members.png) |

| Return confirmation |
| --- |
| ![Return confirmation](docs/screenshots/09-return-confirm.png) |

## Technologies

- Java 11 language/API target (build with JDK 11 or newer)
- Java Swing (no JavaFX or NetBeans AbsoluteLayout dependency)
- Maven
- MySQL 8
- MySQL Connector/J 8.3.0
- jBCrypt 0.4
- JUnit 5

## Project structure

The repository root is the project root. It contains `pom.xml`.

```text
LibraryMS/
├── database/
│   └── schema.sql
├── src/
│   ├── main/java/com/library/
│   └── test/java/com/library/
├── .env.example
├── .gitignore
├── pom.xml
└── README.md
```

## Requirements

- JDK 11 or newer
- Maven 3.8 or newer
- MySQL 8.x

## Database setup

1. Run `database/schema.sql` using a MySQL administration account. It creates `library_db`, the tables, constraints, and repeatable sample books and members. It does not create a default user account.
2. Create a restricted application account. For a local-only development database, run the following as a MySQL administrator and replace the password with a unique secret:

   ```sql
   CREATE USER 'library_app'@'localhost' IDENTIFIED BY 'choose-a-unique-password';
   GRANT SELECT, INSERT, UPDATE ON library_db.* TO 'library_app'@'localhost';
   GRANT DELETE ON library_db.books TO 'library_app'@'localhost';
   GRANT DELETE ON library_db.members TO 'library_app'@'localhost';
   ```

   Reuse an existing account if appropriate; MySQL will reject `CREATE USER` if the name already exists. The application account does not need schema administration privileges.

### Existing database migration

Back up the existing database first. For the original schema that stored passwords in `users.password`, run the application once with `--migrate-passwords` (instructions below). The migration needs a database account with `ALTER` permission; use a temporary migration account or administrator credentials for this one-time command, then restore the restricted runtime account. It BCrypt-hashes each existing password, adds `password_hash`, removes the old plaintext column after confirming every row was migrated, and expands the role enum to include `STUDENT`. Existing user rows and IDs remain in place. Do not run this command against a database with an unrelated custom `users` table.

From a terminal after packaging, run `java -jar target/library-management-system-1.0.0.jar --migrate-passwords`.

The migration is a one-time operation; it is safe to run again after it succeeds. If it fails, it reports an error and retains the legacy password column so you can restore the backup or investigate before retrying.

## Configuration

The application reads three environment variables:

- `LIBRARY_DB_URL`
- `LIBRARY_DB_USER`
- `LIBRARY_DB_PASSWORD`

`.env.example` shows the expected format and contains placeholders only. Java does not load `.env` files automatically. Set the variables in your shell or in IntelliJ's Run Configuration. For local MySQL in PowerShell:

```powershell
$env:LIBRARY_DB_URL = 'jdbc:mysql://localhost:3306/library_db?serverTimezone=UTC&sslMode=DISABLED'
$env:LIBRARY_DB_USER = 'library_app'
$env:LIBRARY_DB_PASSWORD = 'your-local-password'
```

`sslMode=DISABLED` is suitable only for a local development server. Configure TLS for a remote database and keep credentials out of source control.

## Initial administrator

After installing the schema and setting the database environment variables, create the first administrator from a real terminal so password input stays hidden:

```powershell
mvn -q package
java -jar target/library-management-system-1.0.0.jar --create-admin
```

The setup command refuses to create an administrator if any user row already exists. It does not invent a username or password. On an old database, run the password migration before launching the GUI; existing account credentials are retained as BCrypt hashes.

## Run in IntelliJ IDEA

1. Choose **File → Open** and select the repository folder that contains `pom.xml`.
2. Allow IntelliJ to import the Maven project and download the declared dependencies.
3. In **Run → Edit Configurations**, create a Maven or Application configuration and set `LIBRARY_DB_URL`, `LIBRARY_DB_USER`, and `LIBRARY_DB_PASSWORD` in its environment.
4. To migrate original plaintext accounts, run `com.library.Main` with program argument `--migrate-passwords` once.
5. If there are no users, run `com.library.Main` with program argument `--create-admin` from a terminal that supports hidden console input.
6. Run `com.library.Main` with no arguments to start the login screen.

The project uses the standard Maven source roots `src/main/java` and `src/test/java`; no hand-created IntelliJ module file is required.

## Build and tests

From this directory:

```shell
mvn clean test
mvn clean package
```

The package phase creates `target/library-management-system-1.0.0.jar`, an executable shaded JAR containing declared runtime dependencies.

Unit tests cover password hash verification, role authorization, inventory quantity rules, and fine calculations. They do not connect to MySQL. Sign-in, schema migration, and issue/return database integration require a separately configured MySQL database and credentials.

## Security notes

- No default login or database password is shipped.
- Passwords are stored as BCrypt hashes; account setup accepts a minimum of 12 characters.
- The UI restricts student navigation and write controls, and DAO mutation methods enforce role checks.
- Issue and return changes run in database transactions and roll back when either side fails.
- Database credentials are supplied at runtime and `.env` is ignored by Git.
