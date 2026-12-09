# Employee Management System (Plain Java Servlets + JDBC + MySQL + Tomcat)

A full-stack **Employee Management System** web application built without Maven, Gradle, or Spring Boot—using plain **Jakarta Servlets**, **JDBC (`PreparedStatement`)**, **MySQL 8.0**, **Apache Tomcat 10.1**, and a responsive blue-and-white **HTML / CSS / JavaScript** frontend.

---

## 1. Environment Check Summary

Checked on this Windows 11 machine:
- **Java JDK 25**: Installed at `C:\Program Files\Java\jdk-25` (`javac 25.0.1`).
- **MySQL Server 8.0**: Installed at `C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe` (Ver `8.0.46`).
- **Apache Tomcat**: **Not installed** (`CATALINA_HOME` not set and no standalone Tomcat folder detected). Follow **Section 3** below to install Apache Tomcat 10.1.x before deploying `build\ems.war`.

---

## 2. Project Structure

```text
Employee Management System/
├── src/
│   ├── db.properties                        # JDBC connection configuration
│   └── com/ems/
│       ├── model/                           # Admin, Department, Employee POJOs
│       ├── database/                        # DBConnection (JDBC DriverManager)
│       ├── util/                            # PasswordUtil (PBKDF2), ValidationUtil, JsonUtil, RequestUtil
│       ├── dao/                             # AdminDAO, DepartmentDAO, EmployeeDAO (PreparedStatement)
│       ├── filter/                          # AuthFilter (session & cache protection)
│       └── servlet/                         # LoginServlet, LogoutServlet, DashboardServlet, EmployeeServlet, DepartmentServlet
├── WebContent/
│   ├── index.html                           # Redirects to login.html
│   ├── login.html                           # Admin login page
│   ├── dashboard.html                       # Metrics & recently added employees
│   ├── employees.html                     # Employee CRUD, search & department/status filters
│   ├── departments.html                   # Department CRUD
│   ├── css/style.css                        # Modern blue-and-white responsive stylesheet
│   ├── js/                                  # app.js, login.js, dashboard.js, employees.js, departments.js
│   └── WEB-INF/
│       ├── web.xml                          # Servlet, filter, and session configuration
│       ├── lib/                             # Runtime JARs (mysql-connector-j-8.3.0.jar)
│       └── classes/                         # Compiled .class files & db.properties
├── lib-compile/                             # Compile-time Servlet API JAR (not packaged in WAR)
├── sql/schema.sql                           # MySQL database, tables, constraints & seed data
├── test/com/ems/TestRunner.java             # Pure-Java test suite (39 assertions)
├── build.ps1                                # PowerShell compile + WAR build script
└── build.bat                                # Windows CMD compile + WAR build script
```

---

## 3. Installing Missing Prerequisite: Apache Tomcat 10.1.x

Because Apache Tomcat 10.1 uses the `jakarta.servlet.*` namespace (matching this project's servlets and `web.xml` version `6.0`), install **Apache Tomcat 10.1.x** (do not use Tomcat 9, which uses `javax.servlet.*`).

1. Download **Apache Tomcat 10.1.x** (64-bit Windows zip) from:
   `https://tomcat.apache.org/download-10.cgi`
2. Extract the archive to `C:\apache-tomcat-10.1` (so `C:\apache-tomcat-10.1\bin\startup.bat` exists).
3. Set environment variables in Windows **System Properties → Environment Variables**:
   - `JAVA_HOME` = `C:\Program Files\Java\jdk-25`
   - `CATALINA_HOME` = `C:\apache-tomcat-10.1`
   - Move `%JAVA_HOME%\bin` **above** `C:\Program Files\Common Files\Oracle\Java\javapath` in `Path` so `javac`, `java`, and `jar` always invoke JDK 25 directly.

---

## 4. Configuring MySQL Database (`employee_management`)

1. Ensure the **MySQL80** Windows service is running:
   ```powershell
   net start MySQL80
   ```
2. Run the SQL schema script to create the `employee_management` database, `admin`, `department`, and `employee` tables, and seed initial data:
   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < "sql\schema.sql"
   ```
3. Update `src\db.properties` with your MySQL username and password if different from `root` / `root`:
   ```properties
   db.url=jdbc:mysql://localhost:3306/employee_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
   db.username=root
   db.password=YOUR PASSWORD
   db.driver=com.mysql.cj.jdbc.Driver
   ```
   *(You can also override these without editing files via environment variables `EMS_DB_URL`, `EMS_DB_USER`, and `EMS_DB_PASSWORD`.)*

---

## 5. How to Add External JAR Files Manually (No Maven / Gradle)

A traditional Java Servlet web application uses two kinds of external JARs:

1. **Runtime JDBC Driver JAR (`WebContent\WEB-INF\lib\`)** — packaged inside the WAR so Tomcat loads it at runtime:
   - Already placed at: `WebContent\WEB-INF\lib\mysql-connector-j-8.3.0.jar`
   - If you ever download a newer MySQL Connector/J (`https://dev.mysql.com/downloads/connector/j/`), copy `mysql-connector-j-<version>.jar` into `WebContent\WEB-INF\lib\`.
2. **Compile-Time Servlet API JAR (`lib-compile\`)** — needed by `javac` to compile `HttpServlet` and `Filter`, **never** placed in `WEB-INF\lib\` (because Tomcat provides it at runtime):
   - Currently using `lib-compile\tomcat-embed-core-10.1.28.jar` for offline compilation.
   - Once you extract Tomcat 10.1, you can copy `C:\apache-tomcat-10.1\lib\servlet-api.jar` into `lib-compile\servlet-api.jar` (both `build.ps1` and `build.bat` automatically prefer `lib-compile\servlet-api.jar` or `%CATALINA_HOME%\lib\servlet-api.jar`).

**If configuring in IntelliJ IDEA / Eclipse manually:**
- Add `WebContent\WEB-INF\lib\mysql-connector-j-8.3.0.jar` as a **Project Library** (included in WAR artifact `WEB-INF/lib`).
- Add `C:\apache-tomcat-10.1\lib\servlet-api.jar` (or `lib-compile\tomcat-embed-core-10.1.28.jar`) with scope **Provided** (compile-only).

---

## 6. Compiling, Building WAR, and Running Tests

### Build using PowerShell (or CMD `build.bat`)
```powershell
.\build.ps1
```
This compiles all 17 `.java` files into `WebContent\WEB-INF\classes`, copies `src\db.properties`, and packages `build\ems.war`.

### Run the Pure-Java Test Suite
```powershell
New-Item -ItemType Directory -Force -Path "build\test-classes" | Out-Null
& "C:\Program Files\Java\jdk-25\bin\javac.exe" -encoding UTF-8 -cp "lib-compile\tomcat-embed-core-10.1.28.jar;WebContent\WEB-INF\classes;WebContent\WEB-INF\lib\*" -d "build\test-classes" "test\com\ems\TestRunner.java"
& "C:\Program Files\Java\jdk-25\bin\java.exe" -cp "build\test-classes;WebContent\WEB-INF\classes;lib-compile\tomcat-embed-core-10.1.28.jar;WebContent\WEB-INF\lib\*" com.ems.TestRunner
```

---

## 7. Deploying and Running on Apache Tomcat

1. Copy `build\ems.war` into Tomcat's `webapps` directory:
   ```powershell
   Copy-Item "build\ems.war" "C:\apache-tomcat-10.1\webapps\ems.war" -Force
   ```
2. Start Apache Tomcat:
   ```powershell
   & "C:\apache-tomcat-10.1\bin\startup.bat"
   ```
3. Open in your browser:
   - `http://localhost:8080/ems/login.html`
4. Sign in using the seeded admin credentials (hashed with PBKDF2-HMAC-SHA256 in MySQL):
   - **Username:** `admin`
   - **Password:** `Admin@123`

---

## 8. Implemented Features & Security

- **Authentication & Session Protection**: PBKDF2-HMAC-SHA256 salted password hashing (`PasswordUtil`), session fixation protection on login, `HttpOnly` session cookies, `AuthFilter` redirecting unauthenticated HTML page requests to `login.html` and returning `401` on unauthorized `/api/*` calls, no-cache headers on protected pages, and full session invalidation on logout.
- **Dashboard**: Total Employees, Active Employees, Total Departments, Department Headcount breakdown, and Recently Added Employees table.
- **Employee Management**: Full Add, View, Update, Delete CRUD for all 12 fields (`Employee ID`, `Full Name`, `Email`, `Phone Number`, `Gender`, `Date of Birth`, `Department`, `Designation`, `Salary`, `Joining Date`, `Address`, `Employment Status`), live search by Name or Employee ID, filtering by Department and Status, and server-side duplicate Employee ID & Email checks (`409 Conflict`).
- **Department Management**: Full Add, View, Update, Delete CRUD with employee counts and foreign-key-safe deletion protection.
