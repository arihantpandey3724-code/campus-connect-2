# CampusConnect IIITG

Official campus utility and student services Android application for **Indian Institute of Information Technology Guwahati (IIITG)**.

---

## Features & Modules

### Student Experience
* **Authentication & Security:** Institutional `@iiitg.ac.in` email verification, dedicated Official/Admin Portal entry, and biometric/device-PIN session lock (`BiometricHelper`).
* **Grievance Redressal Portal:** Categorized issue reporting (`Boy's Hostel`, `Girl's Hostel`, `SAC`, `Academic Block`, `Others`) with urgent safety flagging, ticket tracking, and official admin remarks.
* **Academics Hub:** Gemini-powered AI Study Planner, SPI/CPI goal feasibility calculator, Course Manager, 75% Attendance Tracker, and Campus Phone Directory.
* **Hostel Hub:** Outstation Leave applications, status history with warden remarks, and Hostel Staff Directory.
* **Mess Portal:** Daily menu viewer and Mess Rebate requests with approval history and remarks.
* **Campus Notice Board:** Official institute announcements and circulars.
* **Campus Calendar:** Monthly calendar with national holidays, institute holidays, and personal events.
* **Institute Directory & Links:** Quick access to IIITG portals, campus intranet services (`172.16.0.x`), and government portals.

### Dedicated Official / Admin Console (`Stage 2`)
* **Role-Based Admin Portal Login:** Role dropdown (`Dean`, `Registrar`, `Chief Warden`, `Hostel Warden`, `Caretaker`, `Mess Committee`, `Grievance Cell`, `SAC`, `IT Cell / Super Admin`) → dynamic personnel list from Firestore → credential verification.
* **Separated `AdminShell`:** Role-scoped tabs with live KPI Overview dashboard, urgent grievance alert banner, and optional Student Preview mode.
* **Operations Consoles:**
  * *Hostel Leaves:* Search, status filters, 1-tap Call Parent, Approve/Reject with mandatory rejection remark.
  * *Mess Portal:* Weekly menu editor + Rebate approval queue with auto-calculated days count and approved CSV export/share.
  * *Grievances:* Urgent/status filters, annex/domain scoping, status updates (`Pending` / `In Progress` / `Resolved`) with official resolution remarks.
  * *Notices, Calendar & Directories:* Official announcement publisher, global holiday manager, and campus/hostel directory editors.
  * *Super Admin & Audit Logs:* In-app official roster management (add/edit/deactivate/remove roles & scopes) and immutable `audit_logs` feed.

---

## Project Structure

```text
CampusConnectIIITG/
├── app/src/main/java/com/campusconnect/iiitg/
│   ├── MainActivity.kt                  # App entry & Student vs Admin shell router
│   ├── model/                           # Models.kt, AdminModels.kt (AdminRole, AdminProfile, AuditLogEntry)
│   ├── domain/AcademicCalculators.kt    # Pure SPI/CPI & 75% attendance logic
│   ├── data/repository/                 # Auth, Admin, Notice, Mess, Hostel, Grievance, Academics, Calendar, Directory
│   ├── viewmodel/                       # StateFlow ViewModels (incl. AppSessionViewModel, AdminViewModel)
│   ├── utils/                           # BiometricHelper, IntentUtils, DateUtils
│   └── ui/
│       ├── auth/                        # AuthGate, ManualLoginScreen, AdminLoginScreen
│       ├── admin/                       # AdminShell + Dashboard, Leaves, Mess, Grievances, Notices, CampusData, TeamAndLogs
│       ├── dashboard/                   # Student DashboardScreen
│       ├── components/                  # DirectoryContactCard, DirectorySection
│       ├── academics/                   # AIStudyPlanner, GradeCalculator, CourseManager, AttendanceTab, PhoneDirectory
│       ├── hostel/                      # HostelModule, AdminLeaveCard, HostelDirectory
│       ├── mess/                        # MessModule, RebateHistoryCard
│       ├── grievance/                   # GrievanceModule, GrievanceForm, GrievanceStatusList, GrievanceTicketCard
│       ├── notice/                      # NoticeBoardModule
│       ├── calendar/                    # CalendarModule
│       ├── links/                       # LinksModule
│       ├── future/                      # FutureProjectsModule
│       └── theme/                       # Material 3 theme scaffolding
└── firebase/
    ├── firestore.rules                  # Role-scoped Cloud Firestore Security Rules (v2)
    ├── firestore.indexes.json           # Composite index definitions
    └── storage.rules                    # Firebase Storage rules
```

---

## Tech Stack

* **Language & UI:** Kotlin, Jetpack Compose, Material Design 3
* **Backend:** Firebase Authentication, Cloud Firestore (`firebase-bom:33.9.0`), Firebase Storage
* **AI:** Google Generative AI SDK (`gemini-2.5-flash`)
* **Security:** AndroidX Biometric API, Credential Manager, Role-Scoped Firestore Security Rules

---

## Local Setup

1. Add `GEMINI_API_KEY=...` inside `local.properties` (ignored by Git — never commit keys or keystores).
2. Ensure `app/google-services.json` matches your Firebase project (`campus-connect-739a7`).
3. Build with Android Studio using **JDK 21 (JetBrains Runtime)** (`C:\Program Files\Android\Android Studio\jbr`).
4. Deploy [firebase/firestore.rules](firebase/firestore.rules) and verify composite indexes from [firebase/firestore.indexes.json](firebase/firestore.indexes.json) in Firebase Console.

---

## Contributors

* Arihant Pandey
* Aryan Sharma
* Bibek Pedenti
* Diya Ahuja
