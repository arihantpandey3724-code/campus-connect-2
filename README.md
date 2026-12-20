# CampusConnect IIITG

Official campus utility and student services Android application for **Indian Institute of Information Technology Guwahati (IIITG)**.

---

## Features & Modules

### Student Experience
* **Authentication & Security:** Institutional `@iiitg.ac.in` email verification, dedicated Official/Admin Portal entry, and biometric/device-PIN session lock (`BiometricHelper`).
* **My Official IIITG Record (`students`):** Read-only view of official academic, hostel, and emergency contact details managed exclusively by IT Cell.
* **Grievance Redressal Portal:** Categorized issue reporting (`Boy's Hostel`, `Girl's Hostel`, `SAC`, `Academic Block`, `Others`) with urgent safety flagging, compact summary cards, full detail sheets with query replies, and live form pause banners.
* **Academics Hub:** Gemini-powered AI Study Planner, SPI/CPI goal feasibility calculator, Course Manager, 75% Attendance Tracker, and Campus Phone Directory.
* **Hostel Hub:** Outstation Leave applications (with optional return date & reason), compact history cards opening detail sheets with verification badges & official query replies, and Hostel Staff Directory.
* **Mess Portal:** Daily menu viewer and Mess Rebate requests with detail sheets, query replies, and approval history.
* **Campus Notice Board:** Official institute announcements and circulars.
* **Campus Calendar:** Monthly calendar with national holidays, institute holidays, and personal events.
* **Institute Directory & Links:** Quick access to IIITG portals, campus intranet services (`172.16.0.x`), and government portals.

### Dedicated Official / Admin Console (`Stage 2`)
* **Role-Based Admin Portal Login:** Role dropdown (`Dean`, `Registrar`, `Chief Warden`, `Hostel Warden`, `Caretaker`, `Mess Committee`, `Grievance Cell`, `SAC`, `IT Cell / Super Admin`) → dynamic personnel list from Firestore → credential verification.
* **Separated `AdminShell`:** Strictly isolated admin-only console (no Student view switching) with role-scoped tabs, clickable KPI Overview cards, clickable Role Permissions shortcuts, Online Form Portal Kill-Switches (`SUPER_ADMIN`), and urgent grievance alert banner.
* **Standalone Extraction Ready:** See [ADMIN_SEPARATION_READINESS.md](ADMIN_SEPARATION_READINESS.md) for extracting the Admin portal into a separate Web App (`admin-web/`) or standalone Admin APK upon institute approval.
* **IIITG Student Directory (`Students` Tab):** Full searchable student directory for active officials; **Add Manually (one-by-one), Edit, Verify, Delete, and Bulk Import via Excel (`.xlsx`), `.csv`, or `.xml`** restricted strictly to `IT Cell / Super Admin` (`SUPER_ADMIN`).
* **Operations Consoles & Request Detail Sheets:**
  * *Compact Queues + Detailed Review Modal:* All Leave, Mess Rebate, and Grievance cards open a detail sheet displaying joined IIITG Student Profile context, verification action (`Verify Details`), official query thread (`Raise Query` + live Student Reply), and optional remarks/reasons for final decisions (`Approve` / `Reject` / `Resolve`).
  * *Mess Portal:* Weekly menu editor + Rebate approval queue with auto-calculated days count and approved CSV export/share.
  * *Notices, Calendar & Directories:* Official announcement publisher, global holiday manager, and campus/hostel directory editors.
  * *Super Admin & Audit Logs:* In-app official roster management (add/edit/deactivate/remove roles & scopes) and immutable `audit_logs` feed.

---

## Project Structure

```text
CampusConnectIIITG/
├── app/src/main/java/com/campusconnect/iiitg/
│   ├── MainActivity.kt                  # App entry & Student vs Admin shell router
│   ├── model/                           # Models.kt, AdminModels.kt, CampusModels.kt (StudentProfile, PortalControls, Query)
│   ├── domain/AcademicCalculators.kt    # Pure SPI/CPI & 75% attendance logic
│   ├── data/repository/                 # Auth, Admin, Student, PortalConfig, RequestDetail, Notice, Mess, Hostel, Grievance, Academics, Calendar, Directory
│   ├── viewmodel/                       # StateFlow ViewModels (incl. AppSessionViewModel, AdminViewModel)
│   ├── utils/                           # BiometricHelper, IntentUtils, DateUtils, StudentBulkParser (CSV/XML)
│   └── ui/
│       ├── auth/                        # AuthGate, ManualLoginScreen, AdminLoginScreen
│       ├── admin/                       # AdminShell + Dashboard, Leaves, Mess, Grievances, Students, Notices, CampusData, TeamAndLogs
│       ├── dashboard/                   # Student DashboardScreen
│       ├── profile/                     # StudentProfileScreen
│       ├── components/                  # DirectoryContactCard, DirectorySection, RequestDetailDialog, PortalPausedBanner
│       ├── academics/                   # AIStudyPlanner, GradeCalculator, CourseManager, AttendanceTab, PhoneDirectory
│       ├── hostel/                      # HostelModule, HostelDirectory
│       ├── mess/                        # MessModule
│       ├── grievance/                   # GrievanceModule, GrievanceForm, GrievanceStatusList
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
