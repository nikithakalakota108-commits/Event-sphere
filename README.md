# EventSphere — Intelligent Event Planning and Coordination System

**EventSphere** is a JavaFX desktop application built with Java 17, JavaFX 21, SQLite, JDBC, and Maven. It provides administrators and event organizers with a centralized system for managing events, guests, invitations, venues, vendors, budgets, schedules, resource allocations, service packages, and analytical reports.

---

## Architecture & Technology Stack

- **Language:** Java 17
- **Desktop GUI:** JavaFX 21 (FXML views + external JavaFX CSS design system)
- **Database:** Embedded SQLite via JDBC (`org.xerial:sqlite-jdbc`) with enforced foreign keys (`PRAGMA foreign_keys = ON`)
- **PDF Reporting:** OpenPDF (`com.github.librepdf:openpdf`)
- **Build & Dependency Management:** Apache Maven
- **Design Patterns:** MVC (`model`, `view`, `controller`), DAO (`dao`), Service Layer (`service`), Transaction Management (`DatabaseConnection.executeInTransaction`), and Salted PBKDF2 Password Hashing (`PasswordUtil`)

### Package Structure

```text
src/main/java/com/eventsphere
├── Launcher.java                # Non-Application entrypoint
├── Main.java                    # JavaFX Application bootstrap
├── config/
│   ├── AppConfig.java           # Loads/saves external config/db.properties
│   ├── DatabaseConnection.java  # JDBC connections & atomic transactions
│   └── DatabaseInitializer.java # Safe schema, admin seed & sample data init
├── model/                       # Domain entities & DashboardStats DTO
├── dao/                         # PreparedStatement-based JDBC DAOs
├── service/                     # Business logic, conflict detection, CSV/PDF export
├── controller/                  # FXML screen controllers
├── validation/                  # Input & date/time interval validation
├── util/                        # PasswordUtil (PBKDF2), SessionManager & SqlTypeUtil
└── view/                        # SceneManager, IconUtil, NotificationToast, DialogHelper, StatusBadgeCell

src/main/resources
├── css/                         # theme.css, components.css, login.css
├── fxml/                        # login, main_shell, dashboard, events, guests, venues, vendors, budgets, scheduling, packages, reports, users
└── database/                    # schema.sql & sample_data.sql
```

---

## Implemented Modules

1. **Authentication & Role-Based Access (`LoginController`, `UserController`, `AuthService`)**
   - Login by username or email, show/hide password toggle, salted `PBKDF2WithHmacSHA256` hashing.
   - Two roles: **Administrator** (full access + User Account administration & DB setup) and **Event Organizer**.
2. **Dashboard (`DashboardController`)**
   - Live database KPIs: Total Events, Upcoming Events, Completed Events, Total Guests, Total Vendors, Total Allocated Budget & Tracked Expenses.
   - Event Status Distribution `PieChart`, Upcoming Event Calendar filter, Recent Events, and Recent Activity Logs.
3. **Event Management (`EventController`, `EventService`)**
   - Full CRUD, search, type/status filtering, detailed event summary dialog, invalid date/time validation, venue capacity checks, and venue overlap conflict blocking.
4. **Guest & RSVP Management (`GuestController`, `GuestService`)**
   - Master guest directory CRUD, duplicate-email prevention, assigning guests to events, and tracking Invitation Status (`Pending`, `Sent`, `Delivered`, `Failed`) and RSVP Status (`Pending`, `Confirmed`, `Declined`, `Maybe`).
5. **Venue Management (`VenueController`, `VenueService`)**
   - Venue CRUD, search/status filtering, and live Date/Time Availability Window lookup.
6. **Vendor Coordination (`VendorController`, `VendorService`)**
   - Vendor CRUD across 6 service categories and event-vendor assignment with overlapping schedule conflict detection.
7. **Budget & Expense Tracking (`BudgetController`, `BudgetService`)**
   - Event budget allocation, expense CRUD, remaining balance & utilization percentage calculation, plus Category `PieChart` and Allocated vs. Spent `BarChart`.
8. **Scheduling & Resource Allocation (`SchedulingController`, `SchedulingService`)**
   - Uses `TreeMap<LocalDate, List<ScheduleItem>>` and `PriorityQueue<ScheduleItem>` for chronological timeline execution.
   - Detects overlapping Venue, Vendor, and Resource task conflicts and validates available resource inventory across overlapping events.
9. **Service Packages (`PackageController`, `PackageService`)**
   - Supports **Basic Package**, **Premium Package**, and **Custom Package** configurations with add-ons that automatically update event budgets and allocate default package resources transactionally.
10. **Reports & Activity Logs (`ReportController`, `ReportService`)**
    - Generates Event Summary, Guest, Vendor, Budget, Execution, and Activity History reports with **CSV** and **PDF** export.

---

## Prerequisites & Setup

### 1. Prerequisites
- **JDK 17** or newer
- **Apache Maven 3.8+**

*(No external database server installation is required — SQLite runs embedded out-of-the-box via JDBC!)*

### 2. External Database Configuration
Database settings are stored outside source code in `config/db.properties` (see `config/db.properties.example`):

```properties
db.path=data/eventsphere.db
db.autoInit=true
```

On first launch, `DatabaseInitializer` automatically creates `data/eventsphere.db`, runs `schema.sql`, creates the initial Administrator and Organizer accounts, and loads sample demonstration data.

---

## Default Demonstration Credentials

- **Administrator:** `admin` / `Admin@123`
- **Event Organizer:** `organizer` / `Organizer@123`

*(Sample events, venues, vendors, packages, guests, budgets, resources, and schedules are provided strictly for academic demonstration.)*

---

## Build, Test, and Run Commands

```bash
# Compile & run unit + SQLite integration tests
mvn test

# Launch the JavaFX desktop application
mvn javafx:run
```
