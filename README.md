# CampusConnect IIITG

Official campus utility and student services Android application for **Indian Institute of Information Technology Guwahati (IIITG)**.

## Modules
* **Authentication & Security:** Institutional `@iiitg.ac.in` email verification, admin whitelist verification, and optional biometric/device-PIN session lock.
* **Grievance Redressal Portal:** Categorized issue reporting (Boy's Hostel, Girl's Hostel, SAC, Academic Block, Others) with priority escalation and live ticket status tracking.
* **Academics Hub:** Gemini-powered AI Study Planner, SPI/CPI goal feasibility calculator, Course Manager, 75% Attendance Tracker, and Campus Phone Directory.
* **Hostel Hub:** Outstation Leave applications, approval queue, and Hostel Staff Directory.
* **Mess Portal:** Daily menu viewer/editor and Mess Rebate requests with approval history.
* **Campus Notice Board:** Official institute announcements and circulars.
* **Campus Calendar:** Monthly calendar with national holidays, institute holidays, and personal events.
* **Institute Directory & Links:** Quick access to IIITG portals, campus intranet services, and government portals.

## Tech Stack
* **Language & UI:** Kotlin, Jetpack Compose, Material Design 3
* **Backend:** Firebase Authentication, Cloud Firestore, Firebase Storage
* **AI:** Google Generative AI SDK (`gemini-2.5-flash`)
* **Security:** AndroidX Biometric API, Credential Manager

## Local Setup
1. Add your `GEMINI_API_KEY=...` in `local.properties` (never commit `local.properties` or API keys).
2. Ensure `app/google-services.json` is configured for your Firebase project.
3. Build with Android Studio (JDK 21 / JetBrains Runtime).

## Contributors
* Arihant Pandey
* Aryan Sharma
* Bibek Pedenti
* Diya Ahuja
