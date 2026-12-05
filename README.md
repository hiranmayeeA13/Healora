# Healora — Personal Health Appointment Scheduler

**Website Name:** Healora (*Healthcare appointments, made simpler.*)  
**Team:** CogniHex  
**Official Problem Statement:** 35. Personal Health Appointment Scheduler  
**Category:** IARE AAT-II Object-Oriented Programming Hackathon  
**Tech Stack:** Java 26 (Core JDK, Collections, `java.time`, `com.sun.net.httpserver.HttpServer`), HTML5, CSS3, Vanilla JavaScript.

---

## 1. Project Structure

```text
AAT-IIH/
├── src/
│   └── com/
│       └── clinic/
│           ├── Main.java
│           ├── exception/
│           │   ├── NotFoundException.java
│           │   ├── SchedulingConflictException.java
│           │   └── ValidationException.java
│           ├── model/
│           │   ├── Appointment.java
│           │   ├── AppointmentStatus.java
│           │   ├── Doctor.java
│           │   ├── Patient.java
│           │   └── Person.java
│           ├── server/
│           │   └── ClinicHttpServer.java
│           ├── service/
│           │   └── AppointmentManager.java
│           ├── test/
│           │   └── AppointmentManagerTest.java
│           └── util/
│               └── JsonUtil.java
├── web/
│   ├── index.html
│   ├── styles.css
│   └── app.js
└── README.md
```

---

## 2. Setup and Execution Instructions

### Prerequisites
- Java Development Kit (JDK) 17 or higher (verified on JDK 26.0.2).

### Compile the Project
From the project root (`D:\AAT-IIH`):

```powershell
mkdir out -Force
javac -d out (Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName })
```

### Run the Application
```powershell
java -cp out com.clinic.Main
```

Then open your browser to **http://localhost:8080** (the server also attempts to open it automatically).

### Run Automated Tests
```powershell
java -cp out com.clinic.test.AppointmentManagerTest
```

---

## 3. Object-Oriented Programming (OOP) Concepts Used

1. **Abstraction (`Person.java`)**  
   `Person` is an `abstract` base class defining shared identity (`id`, `name`) and an abstract `displayInfo()` contract that subclasses must implement.
2. **Inheritance (`Patient extends Person`, `Doctor extends Person`)**  
   Both `Patient` and `Doctor` inherit common identity fields and getters/setters from `Person`, while adding domain-specific attributes (`age`, `phoneNumber` for `Patient`; `specialization` for `Doctor`).
3. **Polymorphism (`displayInfo()` & `toString()`)**  
   `Patient` and `Doctor` override `displayInfo()` to format their details differently depending on the runtime object type.
4. **Encapsulation (`Patient`, `Doctor`, `Appointment`, `AppointmentManager`)**  
   All model fields are `private` with controlled access via public constructors, getters, setters, and domain methods (`cancel()`, `clashesWith(...)`).
5. **Enumeration (`AppointmentStatus`)**  
   Models appointment states (`SCHEDULED`, `CANCELLED`) type-safely instead of using raw strings or booleans.
6. **Collections & Java Time API (`AppointmentManager`)**  
   Uses `LinkedHashMap<String, Patient>` for fast `O(1)` patient lookup and `ArrayList<Appointment>` for appointment history, paired with `LocalDate` and `LocalTime` for date/time validation and conflict detection.

---

## 4. Sample Data Loaded at Startup

- **Attending Doctor:** `D001` — `Dr. Nandini Rao` (`General Physician`)
- **Patients:**
  - `P001`: Aarav Sharma (Age 32, `9876543210`)
  - `P002`: Priya Nair (Age 28, `9123456780`)
  - `P003`: Rohan Verma (Age 45, `9988776655`)
  - `P004`: Meera Iyer (Age 54, `9011223344`)
- **Appointments:**
  - `A001`: Aarav Sharma today at `09:30` (`SCHEDULED`)
  - `A002`: Priya Nair today at `10:30` (`SCHEDULED`)
  - `A003`: Rohan Verma today at `11:30` (`CANCELLED` — slot is free)
  - `A004`: Meera Iyer tomorrow at `14:00` (`SCHEDULED`)

---

## 5. Test Cases and Expected Results

| # | Scenario | Action | Expected Result |
|---:|---|---|---|
| 1 | Register a new patient | Submit Name, Age, Phone | Patient created with auto-generated ID (`P001`, etc.) |
| 2 | Book an available appointment | Select patient, future/today date, free time, reason | Appointment created with `SCHEDULED` status and ID `A001` |
| 3 | Book at occupied date & time | Submit another booking for same date & time | Booking rejected by backend (`409 Conflict`) |
| 4 | Verify conflict message | Check UI toast / API response | Clear conflict message naming doctor, date, and time |
| 5 | Book at a different time | Submit booking for a free slot | Appointment confirmed with new unique ID |
| 6 | Cancel an existing appointment | Click Cancel on a `SCHEDULED` appointment | Status changes to `CANCELLED`; record stays in history |
| 7 | Re-book cancelled slot | Book a new appointment in the cancelled time slot | Booking succeeds because cancelled slots do not block |
| 8 | Search for a patient | Enter patient ID or name in search box | Matching patient(s) displayed |
| 9 | Display all appointments | View Appointment Management table | All `SCHEDULED` and `CANCELLED` appointments shown |
| 10 | Daily appointment list | Pick a date in Daily Appointment View | Only appointments for that date shown, distinguishing status |
| 11 | Submit empty fields | Submit blank name, reason, or missing patient | Rejected with clear `400` validation error |
| 12 | Invalid/past dates & times | Submit malformed date/time or past date | Rejected with clear format/past-date error message |

---

## 6. 5-Slide Hackathon Presentation Outline

1. **Slide 1 — Problem Statement**  
   - *35. Personal Health Appointment Scheduler*: Small clinics need a reliable register to manage patient records, book single-doctor appointments, prevent double-booking, handle cancellations, and view daily schedules.
2. **Slide 2 — Proposed Solution**  
   - A full-stack Java web application using core JDK (`HttpServer`, Collections, `java.time`) and a clean HTML5/CSS3/JS dashboard with real-time slot availability, instant conflict alerts, and printable daily reports.
3. **Slide 3 — System Architecture**  
   - **Frontend (`web/`):** Responsive healthcare dashboard communicating via `fetch` JSON APIs.  
   - **HTTP Layer (`ClinicHttpServer`):** Built-in `com.sun.net.httpserver.HttpServer` routing `/api/*` and static assets.  
   - **Service & Model Layer (`AppointmentManager`, `model/`):** In-memory `HashMap` + `ArrayList` storage, validation, and conflict engine.
4. **Slide 4 — OOP Concepts & Implementation**  
   - `Person` (Abstraction) → `Patient` & `Doctor` (Inheritance & Polymorphism via `displayInfo()`), `Appointment` (Encapsulation & `clashesWith()`), `AppointmentStatus` (Enum), and custom exceptions (`ValidationException`, `SchedulingConflictException`).
5. **Slide 5 — Demonstration & Expected Impact**  
   - Live walkthrough: Register patient → Book slot → Trigger conflict → Cancel & re-book freed slot → Print daily report. Eliminates double-booking errors and streamlines front-desk clinic operations with zero external dependencies.
