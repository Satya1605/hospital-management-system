# Hospital Management System

Desktop app for managing patients, doctors, appointments and billing.
Built with Java Swing, MySQL and FlatLaf.

## Features
- Login with hashed passwords, account lock after 5 failed attempts, auto logout when idle
- Dashboard with basic counts and an upcoming appointments list
- Patients, doctors, appointments and invoices (add / edit / delete / search)
- Double-booking check for doctors and patients
- Receipts, CSV export, light and dark theme
- Admin screens for user accounts and an audit log

## Requirements
- JDK 17+
- MySQL 8
- Maven (or the Java extension pack in VS Code, which includes it)

## Running
1. Set `db.user` and `db.password` in `config.properties`.
2. Open the folder in VS Code and run `com.hospital.Main`, or use `mvn compile exec:java`.

The `hospital_pro` database and its tables are created on first run.
Default login is `admin` / `admin123`; you are asked to change it right away.
`database/sample_data.sql` has optional demo data.

## Packages
- `db` - connection and queries
- `util` - hashing, validation, session, audit helpers
- `ui` - login, main window, dashboard, shared table screen
- `modules` - one screen per feature
