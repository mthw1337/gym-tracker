# 🏋️ MyGymTracker

[🇵🇱 Polski](#-polski) | [🇬🇧 English](#-english)

---

## 🇵🇱 Polski

**MyGymTracker** to nowoczesna, w pełni działająca offline aplikacja na system Android, stworzona w **Kotlinie** i **Jetpack Compose**. Służy do rejestrowania treningów siłowych, śledzenia progresu oraz zapisywania pomiarów ciała. Wszystkie dane są przechowywane lokalnie na urządzeniu użytkownika — bez kont, subskrypcji i wysyłania danych do chmury.

### ✨ Funkcje aplikacji

* **Rejestrowanie treningów:**
  * Wybór daty oraz rodzaju treningu (np. *Push, Pull, Legs, FBW*) z automatyczną sugestią partii mięśniowych.
  * Szybkie dodawanie serii (ciężar + powtórzenia), kopiowanie poprzedniej serii jednym kliknięciem oraz obsługa **drop setów**.
  * Podgląd ostatniego wyniku z poprzedniego treningu, możliwość automatycznego wypełnienia danych oraz wyświetlanie rekordu życiowego (**PB**) przy każdym ćwiczeniu.
  * Zwijanie ukończonych ćwiczeń podczas treningu, aby zachować przejrzystość.
  * Edycja i przegląd pełnej historii treningów.
* **Wbudowany stoper przerw (Rest Timer):**
  * Odliczanie czasu odpoczynku między seriami, działające również w tle.
* **Statystyki i wykresy postępów:**
  * Analiza progresu siłowego dla każdego ćwiczenia: **maksymalny ciężar**, **szacowane 1RM** oraz **objętość treningowa**.
  * Wykresy zmian masy ciała (pomiary dzienne oraz średnie tygodniowe i miesięczne) i obwodów ciała.
* **Pomiary ciała:**
  * Zapisywanie masy ciała (kg) i jej historii oraz czterech obwodów (cm): **udo, brzuch, klatka piersiowa i ramię**.
* **Własna baza ćwiczeń i kopie zapasowe:**
  * Dodawanie, edycja, oznaczanie ulubionych (⭐) i archiwizowanie ćwiczeń oraz planów treningowych.
  * Pełny **eksport i import bazy do pliku JSON** (łatwe przenoszenie danych na nowy telefon) oraz **eksport historii treningów do pliku CSV**.
* **Personalizacja:**
  * Dwa języki interfejsu: **polski i angielski**.
  * Motyw **jasny**, **ciemny** lub **systemowy** oraz **7 kolorów akcentu** do wyboru.

### 📱 Zrzuty ekranu

| Ekran treningu | Statystyki i wykresy | Pomiary ciała | Baza i ustawienia |
| :---: | :---: | :---: | :---: |
| ![Trening](screenshots/workout_pl.png) | ![Statystyki](screenshots/stats_pl.png) | ![Pomiary](screenshots/measurements_pl.png) | ![Ustawienia](screenshots/settings_pl.png) |

### 🛠️ Architektura i stos technologiczny

* **Język:** Kotlin
* **UI:** Jetpack Compose + Material 3 (dynamiczne motywy, `CompositionLocal` do obsługi wielojęzyczności w locie)
* **Architektura:** MVVM (`ViewModel` + `StateFlow` + warstwa `Repository`)
* **Nawigacja:** Jetpack Navigation Compose (`NavHost` + dolny pasek `NavigationBar`)
* **Baza danych:** Room (SQLite) — relacje wiele-do-wielu (ćwiczenia ↔ partie mięśniowe, rodzaje treningów ↔ partie mięśniowe), migracje i wstępne wypełnianie domyślnego słownika
* **Wykresy:** Vico Charts (`VicoLineChart`)
* **Preferencje użytkownika:** `SharedPreferences` połączone z reaktywnym `StateFlow`
* **Kopie zapasowe:** natywny Storage Access Framework (`CreateDocument` / `OpenDocument`) — serializacja JSON i eksport CSV

#### Struktura projektu

```text
com.example.mygymtracker
├── data
│   ├── backup          # Eksport/import JSON oraz eksport CSV
│   ├── local           # Room Database, DAO, encje i relacje
│   ├── preferences     # Zarządzanie językiem, motywem i kolorem wiodącym
│   └── repository      # Repozytorium danych
├── ui
│   ├── components      # Wspólne komponenty (Timer, wykresy, okno ustawień)
│   ├── i18n            # Słownik tłumaczeń PL / EN
│   ├── navigation      # Nawigacja aplikacji
│   ├── screens         # Ekrany: workout, stats, measurements, manage
│   └── theme           # Konfiguracja MaterialTheme (jasny/ciemny + 7 palet)
└── util                # Kalkulator statystyk (1RM, objętość, średnie) i RestTimerManager
```

---

## 🇬🇧 English

**MyGymTracker** is a modern, fully offline Android application built with **Kotlin** and **Jetpack Compose**. It helps users log strength workouts, track progress, and record body measurements. All data is stored locally on the user's device — no accounts, subscriptions, or cloud uploads.

### ✨ Features

* **Workout tracking:**
  * Choose a date and workout type (e.g. *Push, Pull, Legs, FBW*), with automatic muscle-group suggestions.
  * Quickly add sets (weight + reps), copy the previous set with one tap, and record **drop sets**.
  * View the latest result from the previous workout, automatically pre-fill set details, and see the personal best (**PB**) for each exercise.
  * Collapse completed exercises during a workout to keep the screen tidy.
  * Edit and browse the complete workout history.
* **Built-in rest timer:**
  * Counts down rest periods between sets and continues running in the background.
* **Statistics and progress charts:**
  * Track strength progress for each exercise, including **maximum weight**, **estimated 1RM**, and **training volume**.
  * View body-weight trends (daily measurements and weekly/monthly averages) as well as body-circumference charts.
* **Body measurements:**
  * Record body weight (kg) and its history, along with four body measurements (cm): **thigh, abdomen, chest, and arm**.
* **Custom exercise library and backups:**
  * Add, edit, mark as favorites (⭐), and archive exercises and workout plans.
  * **Export and import the full database as a JSON file** (making it easy to transfer data to a new phone) and **export workout history to CSV**.
* **Customization:**
  * Two interface languages: **Polish and English**.
  * Choose **Light**, **Dark**, or **System** theme, with **7 accent colors** available.

### 📱 Screenshots

|            Workout screen             |          Statistics and charts          |                Body measurements                |           Library and settings           |
|:-------------------------------------:|:---------------------------------------:|:-----------------------------------------------:|:----------------------------------------:|
| ![Workout](screenshots/workout_en.png) | ![Statistics](screenshots/stats_en.png) | ![Measurements](screenshots/measurements_en.png) | ![Settings](screenshots/settings_en.png) |

### 🛠️ Architecture and technology stack

* **Language:** Kotlin
* **UI:** Jetpack Compose + Material 3 (dynamic themes, `CompositionLocal` for runtime language switching)
* **Architecture:** MVVM (`ViewModel` + `StateFlow` + `Repository` layer)
* **Navigation:** Jetpack Navigation Compose (`NavHost` + bottom `NavigationBar`)
* **Database:** Room (SQLite) — many-to-many relationships (exercises ↔ muscle groups, workout types ↔ muscle groups), migrations, and pre-population of the default dictionary
* **Charts:** Vico Charts (`VicoLineChart`)
* **User preferences:** `SharedPreferences` integrated with reactive `StateFlow`
* **Backups:** Native Storage Access Framework (`CreateDocument` / `OpenDocument`) for JSON serialization and CSV export

#### Project structure

```text
com.example.mygymtracker
├── data
│   ├── backup          # JSON import/export and CSV export
│   ├── local           # Room Database, DAOs, entities, and relationships
│   ├── preferences     # Language, theme, and accent-color management
│   └── repository      # Data repository
├── ui
│   ├── components      # Shared components (timer, charts, settings dialog)
│   ├── i18n            # PL / EN translation dictionary
│   ├── navigation      # App navigation
│   ├── screens         # Screens: workout, stats, measurements, manage
│   └── theme           # MaterialTheme configuration (light/dark + 7 palettes)
└── util                # Statistics calculator (1RM, volume, averages) and RestTimerManager
```
