# Life Link – Organ Donation Management System (Java version)

The same pages and features as the original browser version, with a Java backend and a MySQL database.

## Setup (once)

1. Start XAMPP and start **MySQL** (no password is needed on a fresh install).
2. Open http://localhost/phpmyadmin, click `lifelink_db` (create it first if it doesn't exist), go to **Import**, and import `sql/schema.sql`. This creates the tables and the sample donors and recipients.
3. Put `mysql-connector-j-8.4.0.jar` inside the `lib` folder.

## Run

In Terminal, from this folder:

```
./run.sh
```

Then open:
- Home page: http://localhost:8080
- Admin: http://localhost:8080/admin.html (username `admin`, password `admin123`)
- Hospital: http://localhost:8080/admin.html and use the Hospital login (username `hospital`, password `hospital123`)

Do not open `index.html` directly from the folder; the pages must be opened through http://localhost:8080.

If MySQL uses a password, start the app with:

```
LIFELINK_DB_PASSWORD=yourpassword ./run.sh
```

## How it works

- **Browser (web/):** `index.html`, `style.css` and `script.js` show the forms and tables. `script.js` sends form data to the Java server and draws the results.
- **Java server (src/lifelink/Main.java):** serves the pages and the `/api/` routes. It validates data, creates matches, and updates hospital reviews.
- **Database access (src/lifelink/Db.java):** opens the MySQL connection with JDBC.
- **Database (sql/schema.sql):** `donors`, `recipients`, `matches` and `notifications` tables.

## Matching rules

A donor and recipient match when blood group, organ, donor availability and medical declaration (Fit) all agree. The score is:
- Blood group matched: 30, organ matched: 30
- Same location: 15, different location: 5
- Priority: Critical 15, High 10, Medium 8, Low 5
- Donor age 45 or under: 10, over 45: 5

Score 90 or more is a Strong Match, 75 or more is a Good Match, and anything less needs review.
