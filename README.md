# CampusConnect IIITG

Official campus utility and student services Android application for **Indian Institute of Information Technology Guwahati (IIITG)**.

---

## Features & Modules

* **Authentication & Security:** Institutional `@iiitg.ac.in` email verification, admin whitelist verification, and biometric/device-PIN session lock (`BiometricHelper`).
* **Grievance Redressal Portal:** Categorized issue reporting (`Boy's Hostel`, `Girl's Hostel`, `SAC`, `Academic Block`, `Others`) with urgent safety flagging and live status tracking.
* **Academics Hub:** Gemini-powered AI Study Planner, SPI/CPI goal feasibility calculator, Course Manager, 75% Attendance Tracker, and Campus Phone Directory.
* **Hostel Hub:** Outstation Leave applications, approval queue, and Hostel Staff Directory.
* **Mess Portal:** Daily menu viewer/editor and Mess Rebate requests with approval history.
* **Campus Notice Board:** Official institute announcements and circulars.
* **Campus Calendar:** Monthly calendar with national holidays, institute holidays, and personal events.
* **Institute Directory & Links:** Quick access to IIITG portals, campus intranet services (`172.16.0.x`), and government portals.

---

## Project Structure

```text
CampusConnectIIITG/
├── app/src/main/java/com/campusconnect/iiitg/
│   ├── MainActivity.kt                  # App entry & session router
│   ├── model/Models.kt                  # Notice & Contact data models
│   ├── domain/AcademicCalculators.kt    # Pure SPI/CPI & 75% attendance logic
│   ├── data/repository/                 # Firebase Auth, Firestore & Gemini repositories
│   ├── viewmodel/                       # StateFlow ViewModels per module
│   ├── utils/                           # BiometricHelper, IntentUtils, DateUtils
│   └── ui/
│       ├── auth/                        # AuthGate & ManualLoginScreen
│       ├── dashboard/                   # DashboardScreen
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
├── firebase/
│   ├── firestore.rules                  # Hardened Cloud Firestore Security Rules (v2)
│   ├── firestore.indexes.json           # Composite index definitions
│   └── storage.rules                    # Firebase Storage rules
```

---

## Tech Stack

* **Language & UI:** Kotlin, Jetpack Compose, Material Design 3
* **Backend:** Firebase Authentication, Cloud Firestore (`firebase-bom:33.9.0`), Firebase Storage
* **AI:** Google Generative AI SDK (`gemini-2.5-flash`)
* **Security:** AndroidX Biometric API, Credential Manager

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
