# Organ Donation Management System

A web-based system for managing organ donor registrations, recipient requests, compatibility matching, and hospital review. The application is built with Java, uses MySQL for data storage, and provides a browser-based interface for donors, recipients, administrators, and hospitals.

Developed as a Project Based Learning (PBL) project for the BCA (Semester V) programme, Graphic Era Hill University, Haldwani Campus.

## Team

- Bhumi Goel (24042987)
- Kumari Priya (240421124)
- Astha Joshi (24042683)

## Features

- Donor and recipient registration with form validation
- Automatic organ matching based on blood group, organ type, donor availability, and medical fitness
- Match scoring out of 100 using blood group, organ, location, priority, and donor age
- Administrator dashboard with statistics, notifications, and match records
- Hospital review of matches: approve, reject, or request more details
- Persistent data storage in MySQL through JDBC

## Technology Stack

- Frontend: HTML, CSS, JavaScript
- Backend: Java (built-in HTTP server)
- Database: MySQL (via XAMPP)
- Database connectivity: JDBC with MySQL Connector/J 8.4.0

## Project Structure

- `src/`: Java source code (server, database connection, matching logic)
- `web/`: Frontend files (HTML, CSS, JavaScript)
- `sql/schema.sql`: Database schema and sample data
- `lib/`: Required JDBC driver (MySQL Connector/J)
- `run.sh`: Script to compile and start the application

## Setup

1. Install and start MySQL using XAMPP.
2. Open phpMyAdmin at http://localhost/phpmyadmin.
3. Import `sql/schema.sql`. This creates the database and sample records.
4. Download `mysql-connector-j-8.4.0.jar` and place it in the `lib/` folder.
5. Open a terminal in the project folder and run:

   ./run.sh

6. Open a browser and go to http://localhost:8080.

## Default Login Details

- Administrator: username `admin`, password `admin123`
- Hospital: username `hospital`, password `hospital123`

## Matching Rules

A donor and a recipient are matched only when:

- Blood groups are the same
- Organ types are the same
- The donor is marked as Available
- The donor is medically Fit

Each match is scored out of 100. Blood group contributes 30 points, organ type 30, location 15 (5 if different), recipient priority up to 15, and donor age up to 10.

Match status is shown as Strong Match (90 and above), Good Match (75 to 89), or Needs Review (below 75).

## Known Limitations

- Donor consent and recipient hospital preference are not yet implemented.
- Login credentials are fixed for demonstration and are not stored securely.