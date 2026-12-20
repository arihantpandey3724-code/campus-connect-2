# Admin Section Separation & Standalone Extraction Readiness

The Admin section in CampusConnect IIITG is strictly isolated from the Student app at authentication, routing, UI, domain, and Firestore rules layers so it can be extracted immediately into a **standalone Desktop Web Portal (React/Next.js)** or **separate Admin Android APK** once institute approval is granted.

---

## 1. Strict Separation Boundary Currently Enforced

* **Separate Login Gateways (`AuthRepository` + `AppSessionViewModel`):**
  * `ManualLoginScreen` calls `AuthRepository.login(...)`, which explicitly **rejects active `admins` accounts** (`"Official account detected. Please sign in via Official / Admin Portal Login."`) and never loads `adminProfile` into a Student session.
  * `AdminLoginScreen` calls `AuthRepository.loginAsAdmin(...)`, requiring verified email + active `admins/{email}` document + role match.
* **Zero View Switching:** `AdminShell` renders strictly administrative screens (`Overview`, `Leaves`, `Mess`, `Grievances`, `Students`, `Notices`, `Campus Data`, `Team & Logs`). There is **no** "Student Preview" or cross-mode toggle between Admin and Student shells.
* **Zero Code Cross-Dependencies:** Student modules (`ui/dashboard`, `ui/profile`, `ui/hostel`, `ui/mess`, `ui/grievance`, `ui/academics`, `ui/calendar`, `ui/notice`, `ui/links`) do **not** import anything from `ui/admin/` or `AdminViewModel` (shared rebate math lives in `domain/RebateUtils.kt`).
* **Server-Enforced Boundaries (`firebase/firestore.rules`):**
  * Student write access on institute records (`students`, `notices`, `mess_menu`, `campus_calendar`, `directory`, `hostel_directory`, `app_config/portal_controls`, `audit_logs`) is blocked; students only read their own record/shared data, submit enabled forms, and write replies strictly to `Query Raised` threads (`*/queries`).

---

## 2. How to Separate Admin Immediately Upon Institute Approval

### Option A: Standalone Desktop Web Admin Portal (`admin-web/`) — Recommended for IT Cell / Offices
1. Initialize a React / Next.js app in a sibling folder (`admin-web/`) using the existing Firebase project (`campus-connect-739a7`).
2. Reuse the **exact same Firestore collections & `firebase/firestore.rules`** with zero database migration:
   * `admins/{email}` — Role dropdown + Personnel login + Roster CRUD (`SUPER_ADMIN`)
   * `students/{email}` — Manual + Excel `.xlsx`/`.csv`/`.xml` bulk registration (`SUPER_ADMIN`)
   * `app_config/portal_controls` — Online Form Kill-Switches (`SUPER_ADMIN`)
   * `leaves`, `mess_rebates`, `all_grievances`, `urgent_alerts` + `*/queries` — Triage queues, `Verify Details`, `Raise Query`, and decisions
   * `mess_menu`, `notices`, `campus_calendar`, `directory`, `hostel_directory`, `audit_logs`
3. Deploy `admin-web` to Firebase Hosting / IIITG intranet.

### Option B: Standalone Admin Android APK (or Gradle Product Flavors)
* Move `ui/admin/`, `AdminLoginScreen.kt`, `AdminViewModel.kt`, `AdminRepository.kt`, and `AdminModels.kt` into an `:admin` flavor/app targeting the same Firebase project.

### Stripping Admin Out of the Student APK
Once the separate Admin software is live:
1. Delete `ui/admin/`, `ui/auth/AdminLoginScreen.kt`, `viewmodel/AdminViewModel.kt`, `data/repository/AdminRepository.kt`, and `model/AdminModels.kt`.
2. Remove the `"Official / Admin Portal Login"` button from `ui/auth/AuthScreens.kt`, `loginAsAdmin` / `fetchOfficialsForRole` from `AppSessionViewModel.kt`, and the `isAdminMode` branch from `MainActivity.kt`.
3. Update `admins/{email}` rule in `firebase/firestore.rules` from `allow read: if true;` to `allow read: if isAdmin();` (and gate behind Cloud Functions / Admin SDK).
