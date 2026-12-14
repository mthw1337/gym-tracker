# 🏋️ MyGymTracker

[🇵🇱 Polski](#-polski) | [🇬🇧 English](#-english)

---

## 🇵🇱 Polski

**MyGymTracker** to nowoczesna, w pełni działająca offline aplikacja na system Android stworzona w **Kotlinie** i **Jetpack Compose**, służąca do rejestrowania treningów siłowych, śledzenia progresu oraz pomiarów ciała. Wszystkie dane przechowywane są lokalnie na urządzeniu użytkownika (zero kont, zero subskrypcji, 100% prywatności).

### ✨ Funkcje aplikacji (dla użytkownika)

* **Rejestrowanie treningów:**
    * Wybór daty oraz rodzaju treningu (np. *Push, Pull, Legs, FBW* — z automatyczną sugestią partii mięśniowych).
    * Szybkie dodawanie serii (ciężar + powtórzenia), kopiowanie poprzedniej serii jednym kliknięciem oraz obsługa **drop setów**.
    * Podgląd ostatniego wyniku z poprzedniego treningu wraz z opcją automatycznego wypełnienia oraz wyświetlanie rekordu życiowego (**PB**) przy każdym ćwiczeniu.
    * Zwinięcie ukończonych ćwiczeń w trakcie treningu dla zachowania przejrzystości.
    * Edycja i podgląd pełnej historii zapisanych treningów.
* **Wbudowany stoper przerwy (Rest Timer):**
    * Odliczanie czasu przerwy między seriami działające również w tle.
* **Statystyki i wykresy postępów:**
    * Analiza progresu siłowego dla każdego ćwiczenia: **maksymalny ciężar**, **szacowane 1RM** oraz **objętość treningowa**.
    * Wykresy zmian masy ciała (z podziałem na pomiary dzienne oraz średnie tygodniowe i miesięczne) oraz obwodów.
* **Pomiary ciała:**
    * Zapisywanie i historia masy ciała (kg) oraz 4 obwodów: **udo, brzuch, klatka piersiowa, ramię** (cm).
* **Własna baza ćwiczeń i kopia zapasowa:**
    * Dodawanie, edycja, oznaczanie ulubionych (⭐) oraz archiwizowanie ćwiczeń i planów treningowych.
    * Pełny **eksport i import bazy do pliku JSON** (łatwe przeniesienie danych na nowy telefon) oraz **eksport historii treningów do arkusza CSV**.
* **Personalizacja:**
    * Dwa języki interfejsu: **Polski** i **Angielski**.
    * Motyw **Jasny**, **Ciemny** lub **Systemowy** oraz **7 kolorów akcentu** do wyboru.

### 📱 Zrzuty ekranu

| Ekran treningu | Statystyki i wykresy | Pomiary ciała | Baza i ustawienia |
| :---: | :---: | :---: | :---: |
| ![Trening](screenshots/workout_pl.png) | ![Statystyki](screenshots/stats_pl.png) | ![Pomiary](screenshots/measurements_pl.png) | ![Ustawienia](screenshots/settings_pl.png) |


### 🛠️ Architektura i stos technologiczny

* **Język:** Kotlin
* **UI:** Jetpack Compose + Material 3 (dynamiczne motywy, `CompositionLocal` do obsługi wielojęzyczności w locie)
* **Architektura:** MVVM (`ViewModel` + `StateFlow` + warstwa `Repository`)
* **Nawigacja:** Jetpack Navigation Compose (`NavHost` + dolny pasek `NavigationBar`)
* **Baza danych:** Room (SQLite) — relacje wiele-do-wielu (ćwiczenia ↔ partie mięśniowe, rodzaje treningów ↔ partie mięśniowe), migracje i pre-populacja domyślnego słownika
* **Wykresy:** Vico Charts (`VicoLineChart`)
* **Preferencje użytkownika:** `SharedPreferences` połączone z reaktywnym `StateFlow`
* **Kopie zapasowe:** Natywny Storage Access Framework (`CreateDocument` / `OpenDocument`) — serializacja JSON oraz eksport CSV

#### Struktura projektu
```text
com.example.mygymtracker
├── data
│   ├── backup          # Eksport/import JSON oraz eksport CSV
│   ├── local           # Room Database, DAO, encje i relacje
│   ├── preferences     # Zarządzanie językiem, motywem i kolorem wiodącym
│   └── repository      # Repozytorium danych
├── ui
│   ├── components      # Wspólne komponenty (Timer, Wykresy, Okno ustawień)
│   ├── i18n            # Słownik tłumaczeń PL / EN
│   ├── navigation      # Nawigacja aplikacji
│   ├── screens         # Ekrany: workout, stats, measurements, manage
│   └── theme           # Konfiguracja MaterialTheme (jasny/ciemny + 7 palet)
└── util                # Kalkulator statystyk (1RM, objętość, średnie) i RestTimerManager