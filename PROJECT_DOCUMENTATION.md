# PetCareAISys — Complete Project Documentation

## 1. Architecture & Tech Stack
- **Package**: `com.example.petcareaisys`
- **Language & UI**: Kotlin + Material3 XML layouts (`AppCompatActivity`, `ScrollView`, `ConstraintLayout`, programmatic `LinearLayout` cards, and custom `View` subclasses `GrowthChartView`, `GrowthRingView`, `PawSpinWheelView`).
- **Build System**: Gradle Kotlin DSL (`AGP 9.4.1`, `compileSdk 37`, `targetSdk 37`, `minSdk 24`, Java 11).
- **Backend & Storage**:
  - **Firebase Authentication** (online signup & online login).
  - **Cloud Firestore** (user-scoped data with Android offline persistence).
  - **Local SQLite (`LocalAuthDbHelper`) + `SharedPreferences` (`SessionManager`)** (offline login & persistent login sessions).
- **AI & ML**:
  - **Cloud AI Chatbot**: Direct REST calls to **Groq** with automatic fallback to **OpenRouter**.
  - **On-Device ML**: LiteRT / TensorFlow Lite (`pet_breed_model.tflite` + `breed_labels.json`, `pet_emotion.tflite`).

---

## 2. How Firebase Is Used

### A. Firebase Authentication
- **Signup (`SignupActivity` in `activity_signup.kt`)**:
  - Requires internet. Calls `FirebaseAuth.createUserWithEmailAndPassword(email, password)` and `updateProfile` to set `displayName`.
  - On success, caches the user (`uid`, `name`, `email`, salted `SHA-256` password hash) in local SQLite (`LocalAuthDbHelper`) and saves the active session in `SessionManager`.
- **Login (`LoginActivity.kt`)**:
  - **Online**: Calls `FirebaseAuth.signInWithEmailAndPassword(email, password)`, caches/updates the user in `LocalAuthDbHelper`, and saves the session in `SessionManager`.
  - **Offline**: Verifies email and password against `LocalAuthDbHelper` and restores the user's `uid` into `SessionManager`.
- **Persistent Session (`SplashActivity.kt`)**:
  - Checks `SessionManager.isLoggedIn(this)` (which checks both `SharedPreferences` and `FirebaseAuth.currentUser`). If logged in, navigates directly to `DashboardActivity` instead of `LoginActivity`.
- **Logout (`DashboardActivity.kt`)**:
  - Calls `FirebaseAuth.signOut()` and `SessionManager.clearSession(this)`, then clears the activity stack back to `LoginActivity`.

### B. Cloud Firestore Data Model
All user data is stored under `users/{uid}/` (using `SessionManager.getUid(this)` or `auth.currentUser?.uid`):
- `users/{uid}/pets/{petId}`: `petName`, `petType`, `breed`, `age`, `gender`, `createdAt`
  - `medicalRecords/{id}`: `vetName`, `visitDate`, `visitReason`, `diagnosis`, `treatment`, `createdAt`
  - `vaccinations/{id}`: `vaccineName`, `vaccinationDate`, `nextVaccinationDate`, `vetName`, `createdAt`
  - `dailyCare/{id}`: `careType`, `careTitle`, `careTime`, `careNotes`, `completed`, `createdAt`
- `users/{uid}/medicine_reminders/{id}`: `petName`, `medicineName`, `dosage`, `frequency`, `date`, `time`, `createdAt`
- `users/{uid}/vet_appointments/{id}`: `petName`, `vetName`, `clinicName`, `date`, `time`, `reason`, `notes`, `appointmentMillis`, `status`
- `users/{uid}/feeding_schedules/{id}`: `petName`, `mealName`, `foodName`, `quantity`, `hour`, `minute`, `createdAt`
- `users/{uid}/pet_expenses/{id}`: `petName`, `title`, `amount`, `category`, `date`, `createdAt`
- `users/{uid}/pet_weight_records/{id}`: `petName`, `weightKg`, `dateMillis`, `dobMillis`, `heightCm`, `bodyLengthCm`, `chestCm`, `neckCm`, `milestone`, `notes`, `createdAt`
- `users/{uid}/chatSessions/{sessionId}`: `title`, `createdAt`, `updatedAt`, `isPinned`, `messages`

Firestore's built-in Android offline persistence queues writes locally when offline and syncs automatically when internet returns.

---

## 3. How API Keys Are Used

API keys are **not** hardcoded in Kotlin source files:
1. Stored in `local.properties` (which is excluded from Git via `.gitignore`):
   - `GROQ_API_KEY=...`
   - `OPENROUTER_API_KEY=...`
2. Read by `app/build.gradle.kts` at build time and injected into `BuildConfig`:
   - `BuildConfig.GROQ_API_KEY`
   - `BuildConfig.OPENROUTER_API_KEY`
3. Consumed in `ChatbotActivity.kt` (`generatePetCareReply`):
   - **Primary (Groq)**: Sends `POST https://api.groq.com/openai/v1/chat/completions` with `Authorization: Bearer <GROQ_API_KEY>`. Defaults to `llama-3.1-8b-instant` and automatically discovers enabled chat models via `GET https://api.groq.com/openai/v1/models` if a model returns `400`/`403`/`404`.
   - **Fallback (OpenRouter)**: If Groq fails or returns empty, automatically falls back to `POST https://openrouter.ai/api/v1/chat/completions` with `Authorization: Bearer <OPENROUTER_API_KEY>`, trying `openai/gpt-4o`, `openai/gpt-4o-mini`, and `openrouter/free`.
   - **Pet-Only Restriction**: `PET_ONLY_SYSTEM_INSTRUCTION` is sent as the `system` role message, restricting answers to pet and pet-care topics and replying `"Please ask questions related to Pet and pet care."` for off-topic questions.

---

## 4. How Each Functionality Works

### A. Your Pet Care
- **Add Pet (`AddPetActivity`)**: Creates or edits (`petId` extra) a pet profile in Firestore.
- **My Pets (`MyPetsActivity`)**: Lists all pets with Edit and Delete (with confirmation dialog).
- **Daily Care (`DailyCareActivity`)**: Creates daily tasks (Feeding, Water, Walking/Exercise, Grooming, Medicine) per pet and lets users mark tasks as completed.
- **Feeding Schedule (`FeedingScheduleActivity` + `FeedingReminderReceiver`)**: Saves meal schedules and sets daily `AlarmManager` notifications that automatically reschedule for the next day.

### B. Health and Wellness
- **Medical Records (`MedicalRecordsActivity`)**: Logs vet visits, diagnoses, and treatments per pet.
- **Vaccination Records (`VaccinationRecordsActivity`)**: Tracks vaccine dates, next due dates, and vet names per pet.
- **Medicine Reminder (`MedicineReminderActivity` + `MedicineReminderReceiver`)**: Real-time Firestore listener (`addSnapshotListener`) with today/total counters, edit/delete dialogs, and `AlarmManager` notifications.
- **Vet Appointment (`VetAppointmentActivity` + `VetAppointmentReceiver`)**: Separates Upcoming vs. History appointments, supports editing, marking Complete/Cancelled, and scheduling/canceling alarms.

### C. Growth and Tracking
- **Pet Expenses (`PetExpenseActivity`)**: Logs expenses in `Rs.`, calculates Total, Current Month, and Average spend, and renders a per-category percentage breakdown.
- **Pet Growth (`PetGrowthActivity`, `GrowthRingView`, `GrowthChartView`)**: Logs weight, height, body length, chest, neck, DOB, milestones, and notes; groups records case-insensitively by pet name and plots weight change percentage and weight-over-time charts.

### D. Smart AI Studio (Internet-Gated on Dashboard)
`DashboardActivity` checks `ConnectivityManager` (`NET_CAPABILITY_INTERNET` + `NET_CAPABILITY_VALIDATED`) before opening any Smart AI Studio feature; if offline, it displays an `"Internet Required"` dialog:
- **AI Breed Identification (`AIBreedActivity`)**: Letterboxes a pet photo to `224x224`, runs `pet_breed_model.tflite` against 37 breeds in `breed_labels.json`, and displays breed-specific care tips.
- **AI Pet Chatbot (`ChatbotActivity`)**: PawPal AI chat with Groq/OpenRouter, quick-prompt chips, and a slide-over History drawer (Pinned/Recent chats, Rename, Pin/Unpin, Delete, Restore).
- **Emotion Detective (`PetEmotionActivity`)**: Runs `pet_emotion.tflite` on a background thread to classify `Angry`, `Happy`, `Relaxed`, or `Sad` with confidence score and care tip.

### E. Fun and Personality
- **PawSpin (`PawSpinActivity` + `PawSpinWheelView`)**: 12-segment animated prize wheel limited to 1 spin per day via `SharedPreferences` (`PawSpinPreferences`).
- **Personality Quiz (`PetPersonalityQuizActivity`)**: 7-question quiz scoring 5 personality archetypes (`PLAYFUL`, `CURIOUS`, `SOCIAL`, `CALM`, `ROYAL`) with a custom result dialog.
