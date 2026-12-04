**Język / Language:** [Polski](#ecoenergy--planer-zielonego-ładowania-ev-i-system-rezerwacji-ładowarek) | [English](#ecoenergy--green-ev-charging-planner-and-charger-booking-system)

---

# EcoEnergy — Planer zielonego ładowania EV i system rezerwacji ładowarek

Aplikacja webowa typu fullstack zrealizowana w ramach zadania rekrutacyjnego **Codibly IT Academy 2026**. System wykorzystuje 30-minutowe prognozy generacji energii z publicznego brytyjskiego API Carbon Intensity do analizy 3-dniowego miksu energetycznego, wyznaczania najczystszego ciągłego okna ładowania samochodu elektrycznego (1–6 h) oraz bezkolizyjnego zarządzania rezerwacjami ładowarek w relacyjnej bazie danych PostgreSQL.

---

## Spis treści

- [Przegląd systemu](#przegląd-systemu)
- [Wdrożenie w chmurze](#wdrożenie-w-chmurze)
- [Architektura systemu](#architektura-systemu)
- [Kluczowe decyzje projektowe](#kluczowe-decyzje-projektowe)
- [Specyfikacja REST API](#specyfikacja-rest-api)
- [Testy](#testy)
- [Dodatki](#dodatki)
- [Struktura projektu](#struktura-projektu)
- [Uruchomienie i konfiguracja](#uruchomienie-i-konfiguracja)

---

## Przegląd systemu

System łączy bieżące prognozy 30-minutowe z publicznego [UK Carbon Intensity API](https://carbon-intensity.github.io/api-definitions/?shell#get-generation-from-to) z trwałym systemem rezerwacji stacji ładowania, rozdzielonym na dwie niezależne aplikacje w jednym monorepo:

- **Analiza 3-dniowego miksu energetycznego**: Agreguje półgodzinne interwały dla dziś, jutra i pojutrza dla wszystkich 9 źródeł wytwarzania w Wielkiej Brytanii, wylicza łączny udział 5 źródeł czystej energii (`biomass`, `nuclear`, `hydro`, `wind`, `solar`), wizualizuje podział paliw na dziennych wykresach kołowych i wyróżnia najczystszy dzień na ładowanie.
- **Kalkulator najlepszego okna ładowania (1–6 h)**: Przeszukuje prognozę na przestrzeni dwóch kolejnych dni (z obsługą okien nocnych przechodzących przez północ), znajdując ciągłe okno od `2` do `12` slotów o najwyższym średnim udziale czystej energii, z możliwością przeniesienia wybranego terminu jednym kliknięciem do formularza rezerwacji.
- **Zarządzanie rezerwacjami ładowarek**: Zasiewa na starcie 4 stacje ładowania przez migracje Flyway, pozwala wybrać konkretną ładowarkę, zarezerwować termin 1–6 pełnych godzin w przyszłości, przeglądać zajęte przedziały na interaktywnym kalendarzu miesięcznym, eksportować rezerwacje i je anulować.

---

## Wdrożenie w chmurze

- **Aplikacja Frontendowa (Vercel)**: https://eco-energy-three.vercel.app
- **Dokumentacja Backendu — Swagger UI (Render)**: https://ecoenergy-69qo.onrender.com/swagger-ui.html
- **Endpoint diagnostyczny (Render)**: https://ecoenergy-69qo.onrender.com/api/health
- **Baza danych w chmurze**: PostgreSQL 17 na platformie Supabase (`eu-west-1` Session Pooler)

> **Uwaga dotycząca zimnego startu (Cold Start)**: Kontener backendu działa na darmowym planie Render i przechodzi w stan uśpienia po 15 minutach bezczynności. Pierwsze żądanie po przerwie może potrwać około 30–60 sekund, zanim instancja JVM się wybudzi.

---

## Architektura systemu

```text
+-----------------------------------------------------------------------------------+
|                        FRONTEND SPA (Vercel — frontend/)                          |
|  React 19 + TypeScript (strict) + Vite + TanStack Query + Recharts                |
|  - EnergyMixSection i wykresy kołowe 3 dni   - OptimalWindowSection (1-6h)        |
|  - Miesięczny BookingsCalendar + ładowarki   - BookingForm, BookingList, .ics/CSV |
|  - Słowniki dwujęzyczne (PL / EN)            - Motyw Jasny / Ciemny (CSS Vars)    |
+-----------------------------------------------------------------------------------+
                                         |
                                         | HTTPS REST / JSON (/api/*)
                                         v
+-----------------------------------------------------------------------------------+
|                    BACKEND API (Render Docker — backend/)                         |
|  Java 21 + Spring Boot 4.0.10                                                     |
|                                                                                   |
|  Warstwa Web (api/)                   Czysta Domena OOP (domain/)                 |
|  - EnergyController                   - FuelType (5 czystych / 4 pozostałe)       |
|  - ChargerController                  - Niezmienniki TimeInterval i OneInterval   |
|  - BookingController                  - EnergyReportCreator (agregacja 3 dni)     |
|  - HealthController                   - ChargingWindowFinder (okno przesuwne)     |
|  - GlobalExceptionHandler             - BookingService + zdarzenia audytowe       |
+-----------------------------------------------------------------------------------+
                    |                                           |
                    | HTTPS GET /generation/{from}/{to}         | JDBC / SSL (Pula: 5)
                    v                                           v
+---------------------------------------+   +---------------------------------------+
|       UK Carbon Intensity API         |   |     PostgreSQL 17 (Supabase Cloud)    |
|  Opakowane przez CachedEnergyForecast:|   |  - Flyway V1 (schemat + btree_gist)   |
|  - 15-min cache świeżości (Caffeine)  |   |  - Flyway V2 (seed 4 stacji UK)       |
|  - Bufor awaryjny stale-on-error      |   |  - Blokada kolizji EXCLUDE USING GIST |
+---------------------------------------+   +---------------------------------------+
```

---

## Kluczowe decyzje projektowe

### 1. Wydzielona czysta domena OOP i wstrzykiwany `Clock`
Obliczenia (`FuelType`, `TimeInterval`, `OneInterval`, `EnergyReportCreator`, `ChargingWindowFinder`) oraz port `EnergyForecast` w pakiecie `domain.energy` nie zależą od Spring Web, klientów HTTP ani JPA. `FuelType` enkapsuluje klasyfikację 5 czystych paliw (`biomass`, `nuclear`, `hydro`, `wind`, `solar`), a rekord `TimeInterval` wymusza niezmiennik `left < right`, logikę półotwartych przedziałów `[left, right)` oraz sprawdzanie ciągłości `isAdjacentTo`. Zegar `java.time.Clock` jest wstrzykiwany przez `TimeConfig`, co zapewnia w 100% powtarzalne testy przejść przez północ i blokady rezerwacji w przeszłości.

### 2. Spójna obsługa stref czasowych (`Europe/London` i UTC)
Komunikacja REST API oraz kolumny `TIMESTAMPTZ` w PostgreSQL przechowują i przesyłają znaczniki czasu w standardzie ISO-8601 UTC (`Instant`). Grupowanie interwałów na dni (`dziś`, `jutro`, `pojutrze`) oraz formatowanie dat i godzin w interfejsie użytkownika odbywa się konsekwentnie w strefie `Europe/London`, zgodnie z brytyjską siecią energetyczną (zarówno dla GMT, jak i BST).

### 3. Ciągłe okno przesuwne i odporność na braki danych z FAQ
Ponieważ brytyjskie API publikuje prognozy na ok. 48 godzin w przód i może zwrócić niepełny trzeci dzień lub pominąć pojedyncze sloty:
- **Niepełne dni**: `EnergyReportCreator` wylicza średnią z faktycznie zwróconych slotów danego dnia (`complete = false`, `partialdata = true` dla `< 48` slotów) zamiast dzielić na sztywno przez `48` lub rzucać błąd.
- **Wykrywanie luk w danych**: `ChargingWindowFinder` przesuwa okno o rozmiarze `durationHours * 2` po przedziale `[now, startOf(today + 2 days))` i dla każdej sąsiedniej pary weryfikuje `previous.isAdjacentTo(next)`, odrzucając okna przerwane luką w danych API.
- **Wzorzec Dekorator i cache (`CachedEnergyForecast`)**: Opakowuje adapter `CarbonIntensityApi` (timeouty `5s`) pamięcią podręczną Caffeine o TTL równym 15 minut oraz buforem awaryjnym *stale-on-error* (`data = true`), zwracającym ostatnią poprawną prognozę w razie chwilowej awarii API UK. Przy błędzie zewnętrznego API na zimnym starcie `GlobalExceptionHandler` zwraca kontrolowany kod `503 FORECAST_UNAVAILABLE`.

### 4. Bazodanowa ochrona przed wyścigami (`EXCLUDE USING GIST`)
Samo sprawdzenie `SELECT` po stronie aplikacji jest podatne na błędy wyścigu (TOCTOU) przy równoczesnych żądaniach na ten sam słupek. Poza blokadą wiersza (`findByIdForUpdate`) i walidacją w serwisie, migracja `V1__init_schema.sql` zakłada w silniku PostgreSQL ograniczenie wykluczające oparte o rozszerzenie `btree_gist`:
```sql
CONSTRAINT no_overlapping_active_bookings EXCLUDE USING GIST (
    charger_id WITH =,
    tstzrange(start_time, end_time, '[)') WITH &&
) WHERE (status = 'ACTIVE')
```
Przedziały lewostronnie domknięte `[)` pozwalają na stykające się rezerwacje (np. `12:00–14:00` i `14:00–16:00`), dopuszczają równoległe rezerwacje na różnych ładowarkach, ignorują wiersze `CANCELLED` i gwarantują atomową blokadę konfliktu tłumaczoną na `409 BOOKING_CONFLICT`. Encja `BookingEntity` chroni swój stan metodami `createActive(...)` i `cancel()`, a `BookingService` publikuje zdarzenia `BookingCreatedEvent` oraz `BookingCancelledEvent` odbierane przez `BookingAuditListener`.

### 5. Spójny kontrakt błędów i lekki kontener produkcyjny
Wszystkie błędy backendu zwracają ujednolicony obiekt `ErrorResponse(status, code, message, timestamp)` mapowany we frontendzie na klasę `ApiError` i tłumaczony na komunikaty PL/EN po polu `error.code`. Rozmiar puli HikariCP ustawiono na `5` pod limity chmurowego poolera, a produkcyjny obraz Docker korzysta z `eclipse-temurin:21-jre-alpine` oraz flag `-XX:MaxRAMPercentage=75.0 -XX:+UseSerialGC` dopasowanych do limitu 512 MB RAM.

---

## Specyfikacja REST API

| # | Metoda i ścieżka | Kody HTTP | Opis |
| :-: | :--- | :---: | :--- |
| 1 | `GET /api/health` | `200` | Status działania serwisu (`UP`) i aktualny czas UTC serwera |
| 2 | `GET /api/energy-mix` | `200, 503` | Średnie udziały 9 źródeł na 3 dni, % czystej energii, `cleanestday`, flagi `partialdata` i `data` |
| 3 | `GET /api/charging-window?hours=1..6` | `200, 400, 503` | Najczystsze ciągłe okno ładowania (`start`, `end`, `timeframe`, `cleanenergypercentage`) |
| 4 | `GET /api/chargers` | `200` | Lista dostępnych stacji ładowania zainicjalizowanych w bazie PostgreSQL |
| 5 | `GET /api/bookings` | `200` | Lista rezerwacji (opcjonalne filtry `chargerId`, `from`, `to`, `includeCancelled`) |
| 6 | `POST /api/bookings` | `201, 400, 404, 409` | Utworzenie rezerwacji 1–6 h w przyszłości na siatce `:00`/`:30` bez nakładania terminów |
| 7 | `DELETE /api/bookings/{id}` | `204, 404` | Anulowanie rezerwacji (`status = CANCELLED`) i natychmiastowe zwolnienie terminu |

---

## Testy

Zestaw testów pokrywa obszary o najwyższym ryzyku błędu — niezmienniki domeny, odporność na niestabilne API zewnętrzne, współbieżność zapisu w bazie oraz obsługę błędów w UI:

- **Backend (`65` testów JUnit 5)**:
  - **Testy jednostkowe domeny (`domain/energy`, `domain/booking`, `domain/exception`)**: Weryfikują 5 czystych paliw, matematykę przedziałów `[left, right)` i `isAdjacentTo`, uśrednianie niepełnych dni, rozstrzyganie remisów, luki w slotach oraz przejścia przez północ w ułamku sekundy z użyciem `FakeEnergyForecast` i zamrożonego `Clock`.
  - **Testy integracyjne HTTP i cache (`CarbonIntensityApiTest`, `CachedEnergyForecastTest`, `EnergyControllerWireMockIntegrationTest`)**: Przy użyciu **WireMock** sprawdzają mapowanie JSON-a z API UK, 15-minutowy cache Caffeine, awaryjny tryb *stale-on-error* po błędzie `500` oraz odpowiedź `503 FORECAST_UNAVAILABLE` na zimnym starcie.
  - **Testy integracyjne bazy i wyścigów (`ChargerControllerIntegrationTest`, `BookingIntegrationTest`)**: Uruchamiają migracje Flyway na rzeczywistym kontenerze **Testcontainers (`postgres:17-alpine`)**, testują pełny cykl `POST`/`GET`/`DELETE` (`201`, `400`, `404`, `409`, `204`) oraz synchronizują **10 równoczesnych wątków przez `CountDownLatch`** uderzających w ten sam termin tej samej ładowarki, potwierdzając dokładnie **`1` sukces (`201`) i `9` odrzuceń (`409 Conflict`)**.
- **Frontend (`11` testów Vitest + React Testing Library)**:
  - **Testy komponentów (`EnergyMixSection.test.tsx`, `OptimalWindowSection.test.tsx`, `BookingForm.test.tsx`)**: Sprawdzają wyróżnienie najczystszego dnia, niepełną liczbę slotów (`20/48`), alert `503`, zmianę okna `2h -> 4h`, ukrywanie wyboru godzin przy braku połączenia oraz zlokalizowane komunikaty PL/EN dla błędu `409 BOOKING_CONFLICT`.
  - **Testy aplikacji klienckiej (`calendar.test.ts`, `exporters.test.ts`)**: Weryfikują przycinanie nocnych rezerwacji na granicy doby, równoległe rezerwacje różnych ładowarek, budowę siatki miesiąca, format RFC 5545 `.ics` oraz cytowanie CSV z nagłówkiem UTF-8 BOM.

---

## Dodatki

- **Tryb jasny i ciemny**: Przełącznik motywu zapisywany w `localStorage` (`ecoenergy-theme`) z wykrywaniem preferencji systemowych i wzmocnionym kontrastem obramowań w trybie ciemnym.
- **Responsywny układ (RWD)**: Skondensowany widok desktopowy mieszczący cały panel na ekranie laptopa oraz układ jednokolumnowy dla ekranów mobilnych (`<= 900px`).
- **Dwujęzyczny interfejs (PL / EN)**: Pełne tłumaczenie etykiet, nazw paliw, dni tygodnia, formatu dat oraz kodów błędów zwracanych przez backend.
- **Eksport rezerwacji do kalendarza (`.ics`) i arkusza (`.csv`)**: Pobieranie pojedynczych rezerwacji w standardzie RFC 5545 (Google/Apple/Outlook) oraz pełnej listy do pliku CSV z UTF-8 BOM pod MS Excel.
- **Własne wykresy i kalendarz miesięczny**: Dzienne wykresy kołowe udziału 9 źródeł energii w bibliotece Recharts oraz interaktywny kalendarz miesięczny zintegrowany z wyborem ładowarki.
- **Dokumentacja OpenAPI i GitHub Actions CI**: Interaktywne Swagger UI pod `/swagger-ui.html` oraz równoległy potok CI uruchamiający testy backendu (Testcontainers) i frontendu (TS, oxlint, Vitest, build).

---

## Struktura projektu

```text
EcoEnergy/
├── .github/workflows/ci.yml        # Potok GitHub Actions CI (Gradle/Testcontainers + TS/oxlint/Vitest/Vite)
├── docker-compose.yml              # Lokalny kontener PostgreSQL 17 (baza: EcoEnergy)
├── README.md                       # Dokumentacja projektu (PL / EN)
├── backend/                        # Osobna aplikacja Spring Boot 4.0.10 REST API (Java 21)
│   ├── Dockerfile                  # Wieloetapowy build Docker (JDK 21 build -> JRE 21 Alpine runtime)
│   ├── build.gradle                # Zależności, toolchain Java 21, JUnit 5 oraz JaCoCo
│   └── src/
│       ├── main/java/com/ecoenergy/ecoenergyapi/
│       │   ├── api/                # Kontrolery REST, rekordy DTO, GlobalExceptionHandler
│       │   ├── config/             # TimeConfig (Clock), EnergyConfig (RestClient), CorsConfig
│       │   ├── domain/
│       │   │   ├── booking/        # ChargerEntity, BookingEntity, BookingService, zdarzenia audytu
│       │   │   ├── energy/         # FuelType, TimeInterval, OneInterval, kalkulatory, port
│       │   │   └── exception/      # Hierarchia wyjątków EcoEnergyException i enum ErrorCodes
│       │   └── infrastructure/
│       │       └── energyapi/      # Adapter CarbonIntensityApi i dekorator CachedEnergyForecast
│       ├── main/resources/
│       │   ├── application.yaml    # Konfiguracja bazy, HikariCP, portu, Carbon API oraz CORS
│       │   └── db/migration/       # V1__init_schema.sql (btree_gist) i V2__seed_chargers.sql
│       └── test/                   # Testy JUnit 5, FakeEnergyForecast, WireMock, Testcontainers
└── frontend/                       # Osobna aplikacja SPA w React 19 + TypeScript (strict) + Vite
    ├── package.json                # Skrypty (dev, build, lint, test) i zależności
    ├── vite.config.ts              # Proxy deweloperskie /api -> localhost:8080 i konfiguracja Vitest
    └── src/
        ├── api/client.ts           # Generyczny klient apiFetch<T> i klasa ApiError
        ├── components/             # Komponenty miksu, wykresów, okna ładowania i rezerwacji
        ├── hooks/                  # Hooki TanStack Query (useEnergy, useBookings) oraz useTheme
        ├── i18n/                   # Typowane słowniki PL/EN, provider i translator błędów API
        ├── types/api.ts            # Kontrakty TypeScript DTO oraz metadane źródeł energii
        └── utils/                  # Konwersje strefy UK, obliczenia kalendarza, eksportery .ics/.csv
```

---

## Uruchomienie i konfiguracja

### 1. Wymagania wstępne
- **JDK 21** (OpenJDK / Eclipse Temurin 21)
- **Docker i Docker Compose** (dla lokalnego PostgreSQL 17 oraz testów Testcontainers)
- **Node.js 22+** oraz `npm`

### 2. Uruchomienie lokalne

1. Uruchom lokalny kontener PostgreSQL 17:
   ```bash
   docker compose up -d
   ```

2. Uruchom backend Spring Boot (`http://localhost:8080`):
   ```bash
   cd backend
   ./gradlew bootRun
   ```

3. W drugim terminalu zainstaluj zależności i uruchom frontend Vite (`http://localhost:5173`):
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

### 3. Uruchomienie testów automatycznych

1. Testy jednostkowe, WireMock i Testcontainers po stronie backendu:
   ```bash
   cd backend
   ./gradlew test jacocoTestReport
   ```

2. Sprawdzenie typów TypeScript, lintera, testów Vitest i buildu produkcyjnego frontendu:
   ```bash
   cd frontend
   npx tsc --noEmit && npm run lint && npm test -- --run && npm run build
   ```

### 4. Zmienne środowiskowe

| Zmienna | Aplikacja | Wartość lokalna (domyślna) | Wartość produkcyjna (chmura) |
| :--- | :--- | :--- | :--- |
| `DB_URL` | Backend | `jdbc:postgresql://localhost:5432/EcoEnergy` | `jdbc:postgresql://<supabase-pooler-host>:5432/postgres?sslmode=require` |
| `DB_USER` | Backend | `user` | `postgres.<project-ref>` |
| `DB_PASSWORD` | Backend | `password` | Hasło bazy danych Supabase |
| `CORS_ALLOWED_ORIGINS` | Backend | `http://localhost:5173` | `https://eco-energy-three.vercel.app` |
| `PORT` | Backend | `8080` | Wstrzykiwany automatycznie przez Render |
| `VITE_API_URL` | Frontend | puste (działa proxy Vite `/api`) | `https://ecoenergy-69qo.onrender.com` |

---
---

# EcoEnergy — Green EV Charging Planner and Charger Booking System

A fullstack web application built for the **Codibly IT Academy 2026** recruitment task, designed for electric vehicle drivers to inspect the 3-day UK electricity generation mix, calculate the cleanest continuous 1–6 hour charging window, and manage collision-free EV charger reservations backed by PostgreSQL.

---

## Table of Contents

- [Overview](#overview)
- [Live Deployment](#live-deployment)
- [System Architecture](#system-architecture)
- [Key Design Decisions](#key-design-decisions)
- [REST API Specification](#rest-api-specification)
- [Tests](#tests)
- [Extras](#extras)
- [Project Structure](#project-structure)
- [Setup and Running](#setup-and-running)

---

## Overview

The system combines live 30-minute generation forecasts from the public [UK Carbon Intensity API](https://carbon-intensity.github.io/api-definitions/?shell#get-generation-from-to) with persistent charger scheduling across two decoupled applications in a single monorepo:

- **3-Day Energy Mix Analysis**: Aggregates half-hour forecast intervals for today, tomorrow, and the day after tomorrow across all 9 UK generation sources, computes the combined share of the 5 clean sources (`biomass`, `nuclear`, `hydro`, `wind`, `solar`), renders per-day donut charts, and highlights the cleanest day to charge.
- **Optimal Charging Window Calculator (1–6h)**: Scans forecasted half-hour intervals across two consecutive days (including overnight windows crossing midnight) to locate the continuous window of `2` to `12` slots with the highest average clean energy percentage, with one-click handoff into the booking form.
- **Charger Reservation Management**: Seeds 4 UK charging stations via Flyway, lets drivers select a station, reserve a 1–6 hour slot in the future, inspect booked time blocks on an interactive monthly calendar, export reservations, and cancel active bookings with immediate slot release.

---

## Live Deployment

- **Frontend Application (Vercel)**: https://eco-energy-three.vercel.app
- **Backend Swagger UI (Render)**: https://ecoenergy-69qo.onrender.com/swagger-ui.html
- **Backend Health Endpoint (Render)**: https://ecoenergy-69qo.onrender.com/api/health
- **Cloud Database**: PostgreSQL 17 hosted on Supabase (`eu-west-1` Session Pooler)

> **Cold-Start Note**: The backend container runs on Render's free tier and spins down after 15 minutes of inactivity. The initial request after an idle period may take approximately 30–60 seconds while the JVM container wakes up.

---

## System Architecture

```text
+-----------------------------------------------------------------------------------+
|                        FRONTEND SPA (Vercel — frontend/)                          |
|  React 19 + TypeScript (strict) + Vite + TanStack Query + Recharts                |
|  - EnergyMixSection & Per-Day Donut Charts   - OptimalWindowSection (1-6h)        |
|  - Monthly BookingsCalendar & Charger Stack  - BookingForm, BookingList, .ics/CSV |
|  - Bilingual Dictionary (PL / EN)            - Light / Dark Theme (CSS Variables) |
+-----------------------------------------------------------------------------------+
                                         |
                                         | HTTPS REST / JSON (/api/*)
                                         v
+-----------------------------------------------------------------------------------+
|                    BACKEND API (Render Docker — backend/)                         |
|  Java 21 + Spring Boot 4.0.10                                                     |
|                                                                                   |
|  Web Layer (api/)                     Pure OOP Domain (domain/)                   |
|  - EnergyController                   - FuelType (5 clean / 4 non-clean sources)  |
|  - ChargerController                  - TimeInterval & OneInterval invariants     |
|  - BookingController                  - EnergyReportCreator (3-day aggregation)   |
|  - HealthController                   - ChargingWindowFinder (sliding window)     |
|  - GlobalExceptionHandler             - BookingService + Domain Audit Events      |
+-----------------------------------------------------------------------------------+
                    |                                           |
                    | HTTPS GET /generation/{from}/{to}         | JDBC / SSL (Pool: 5)
                    v                                           v
+---------------------------------------+   +---------------------------------------+
|       UK Carbon Intensity API         |   |     PostgreSQL 17 (Supabase Cloud)    |
|  Wrapped by CachedEnergyForecast:     |   |  - Flyway V1 (schema + btree_gist)    |
|  - 15-min Caffeine fresh cache        |   |  - Flyway V2 (4 seeded UK chargers)   |
|  - Stale-on-error fallback buffer     |   |  - EXCLUDE USING GIST overlap guard   |
+---------------------------------------+   +---------------------------------------+
```

---

## Key Design Decisions

### 1. Pure OOP Domain Model and Deterministic Clock
Core energy calculations (`FuelType`, `TimeInterval`, `OneInterval`, `EnergyReportCreator`, `ChargingWindowFinder`) and the `EnergyForecast` port live in `domain.energy` with zero dependencies on Spring Web, HTTP clients, or JPA. `FuelType` encapsulates clean-fuel classification (`biomass`, `nuclear`, `hydro`, `wind`, `solar`), while `TimeInterval` enforces `left < right`, half-open `[left, right)` overlap math, and `isAdjacentTo` checks. `java.time.Clock` is injected through `TimeConfig` so midnight transitions and past-booking checks remain 100% deterministic in tests.

### 2. Time Zone Alignment (`Europe/London` and UTC)
All REST payloads and PostgreSQL `TIMESTAMPTZ` columns exchange timestamps in ISO-8601 UTC (`Instant`). Day boundaries (`today`, `tomorrow`, `day after tomorrow`) and UI date/time formatting consistently use `Europe/London` so 30-minute intervals match the UK electricity grid across both GMT and BST.

### 3. Continuous Sliding Window and FAQ Upstream Resilience
Because the UK Carbon Intensity API publishes roughly 48 hours ahead and may omit individual slots or return a partial third day:
- **Partial Days**: `EnergyReportCreator` averages clean and per-fuel shares over the slots actually returned for each day (`complete = false`, `partialdata = true` when `< 48` slots) rather than dividing by `48` or failing when day 3 is incomplete.
- **Gap Detection**: `ChargingWindowFinder` slides a window of `durationHours * 2` slots across `[now, startOf(today + 2 days))` and verifies `previous.isAdjacentTo(next)` for every adjacent pair, rejecting windows split by missing API data.
- **Decorator Caching (`CachedEnergyForecast`)**: Wraps `CarbonIntensityApi` (`5s` connect/read timeouts) with a 15-minute Caffeine cache and retains the last valid forecast as an emergency fallback (`data = true`) during temporary 5xx/network failures. If the upstream API fails on a cold start with an empty cache, `GlobalExceptionHandler` returns a clean `503 FORECAST_UNAVAILABLE` response.

### 4. Database-Level Concurrency Protection (`EXCLUDE USING GIST`)
Application-level `SELECT` checks alone are susceptible to TOCTOU race conditions when two requests target the same charger simultaneously. In addition to row locking (`findByIdForUpdate`) and service validation, `V1__init_schema.sql` enforces a PostgreSQL exclusion constraint via `btree_gist`:
```sql
CONSTRAINT no_overlapping_active_bookings EXCLUDE USING GIST (
    charger_id WITH =,
    tstzrange(start_time, end_time, '[)') WITH &&
) WHERE (status = 'ACTIVE')
```
Using half-open `[)` ranges allows back-to-back reservations (for example `12:00–14:00` and `14:00–16:00`), permits simultaneous reservations on different chargers, ignores `CANCELLED` rows, and translates concurrent database conflicts into `409 BOOKING_CONFLICT`. `BookingEntity` guards state transitions via `createActive(...)` and `cancel()`, while `BookingService` publishes `BookingCreatedEvent` and `BookingCancelledEvent` to `BookingAuditListener`.

### 5. Structured Error Contract and Lean Deployment
All backend errors return a uniform `ErrorResponse(status, code, message, timestamp)` payload mapped on the client to `ApiError` with localized PL/EN messages. HikariCP `maximum-pool-size` is capped at `5` for cloud pooler limits, and the Docker runtime uses `eclipse-temurin:21-jre-alpine` with `-XX:MaxRAMPercentage=75.0 -XX:+UseSerialGC` to fit within 512 MB containers.

---

## REST API Specification

| # | Method & Endpoint | HTTP Codes | Description |
| :-: | :--- | :---: | :--- |
| 1 | `GET /api/health` | `200` | Service health status (`UP`) and server UTC timestamp |
| 2 | `GET /api/energy-mix` | `200, 503` | 3-day fuel share averages, clean energy %, `cleanestday`, and `partialdata` / `data` flags |
| 3 | `GET /api/charging-window?hours=1..6` | `200, 400, 503` | Cleanest continuous charging window (`start`, `end`, `timeframe`, `cleanenergypercentage`) |
| 4 | `GET /api/chargers` | `200` | List of available EV charging stations seeded in PostgreSQL |
| 5 | `GET /api/bookings` | `200` | Active bookings (optional `chargerId`, `from`, `to`, `includeCancelled` filters) |
| 6 | `POST /api/bookings` | `201, 400, 404, 409` | Create a 1–6h booking aligned to `:00`/`:30` in the future without overlaps |
| 7 | `DELETE /api/bookings/{id}` | `204, 404` | Cancel a booking (`status = CANCELLED`) and free its time window |

---

## Tests

Testing focuses on the highest-risk parts of the domain, external API integration, database concurrency, and UI error states:

- **Backend (`65` JUnit 5 Tests)**:
  - **Domain Unit Tests (`domain/energy`, `domain/booking`, `domain/exception`)**: Verify the exact 5 clean fuel types, `TimeInterval` adjacency and half-open overlap boundaries, partial day averaging, window tie-breaking, missing-slot gaps, and overnight midnight crossings in milliseconds using `FakeEnergyForecast` and a fixed `Clock`.
  - **HTTP Adapter & Cache Integration (`CarbonIntensityApiTest`, `CachedEnergyForecastTest`, `EnergyControllerWireMockIntegrationTest`)**: Uses **WireMock** to test UK API JSON parsing, 15-minute Caffeine cache hits, stale fallback (`data = true`) after an upstream `500`, and `503 FORECAST_UNAVAILABLE` on cold-start failures.
  - **Database & Race-Condition Integration (`ChargerControllerIntegrationTest`, `BookingIntegrationTest`)**: Runs real Flyway migrations on **Testcontainers (`postgres:17-alpine`)**, verifies full `POST`/`GET`/`DELETE` validation (`201`, `400`, `404`, `409`, `204`), and synchronizes **10 concurrent threads with `CountDownLatch`** against the same charger and time window to assert that **exactly 1 thread receives `201 Created` and 9 threads receive `409 Conflict`**.
- **Frontend (`11` Vitest + React Testing Library Tests)**:
  - **UI Component Flows (`EnergyMixSection.test.tsx`, `OptimalWindowSection.test.tsx`, `BookingForm.test.tsx`)**: Cover cleanest-day highlighting, incomplete day slot display (`20/48`), `503` error alerts, `2h -> 4h` window switching, hiding duration controls when offline, and localized PL/EN `409 BOOKING_CONFLICT` messages.
  - **Client-Side Tests (`calendar.test.ts`, `exporters.test.ts`)**: Verify midnight-clamped calendar blocks, simultaneous bookings across distinct chargers, monthly grid cell offsets, RFC 5545 `.ics` output, and `.csv` escaping with UTF-8 BOM.

---

## Extras

- **Light and Dark Theme**: Persisted in `localStorage` (`ecoenergy-theme`) with automatic OS `prefers-color-scheme` detection and high-contrast dark borders.
- **Responsive Layout (RWD)**: Compact desktop dashboard tailored to fit laptop screens alongside a single-column mobile layout (`<= 900px`).
- **Bilingual Interface (PL / EN)**: Full Polish and English translations across UI labels, fuel types, calendar weekdays, date formatting, and backend error codes.
- **Calendar (`.ics`) and Spreadsheet (`.csv`) Export**: Per-booking RFC 5545 iCalendar download for Google/Apple/Outlook calendars and UTF-8 BOM CSV export for Excel.
- **Custom Visualizations & Monthly Calendar**: Per-day 9-fuel Recharts donut charts with shared legend plus an interactive monthly booking calendar paired with vertical charger selection.
- **OpenAPI Docs & Automated CI**: Swagger UI exposed at `/swagger-ui.html` and GitHub Actions workflow running backend Testcontainers and frontend TypeScript/lint/Vitest/build checks on every push.

---

## Project Structure

```text
EcoEnergy/
├── .github/workflows/ci.yml        # GitHub Actions CI (Gradle/Testcontainers + TS/oxlint/Vitest/Vite)
├── docker-compose.yml              # Local PostgreSQL 17 container (db: EcoEnergy)
├── README.md                       # Project documentation (PL / EN)
├── backend/                        # Standalone Spring Boot 4.0.10 REST API (Java 21)
│   ├── Dockerfile                  # Multi-stage Docker build (JDK 21 build -> JRE 21 Alpine runtime)
│   ├── build.gradle                # Dependencies, Java 21 toolchain, JUnit 5, and JaCoCo config
│   └── src/
│       ├── main/java/com/ecoenergy/ecoenergyapi/
│       │   ├── api/                # REST controllers, DTO records, GlobalExceptionHandler
│       │   ├── config/             # TimeConfig (Clock), EnergyConfig (RestClient), CorsConfig
│       │   ├── domain/
│       │   │   ├── booking/        # ChargerEntity, BookingEntity, BookingService, audit events
│       │   │   ├── energy/         # FuelType, TimeInterval, OneInterval, calculators, port
│       │   │   └── exception/      # EcoEnergyException hierarchy and ErrorCodes enum
│       │   └── infrastructure/
│       │       └── energyapi/      # CarbonIntensityApi adapter and CachedEnergyForecast decorator
│       ├── main/resources/
│       │   ├── application.yaml    # Datasource, HikariCP, port, Carbon API, and CORS settings
│       │   └── db/migration/       # V1__init_schema.sql (btree_gist) and V2__seed_chargers.sql
│       └── test/                   # JUnit 5 unit tests, FakeEnergyForecast, WireMock, Testcontainers
└── frontend/                       # Standalone React 19 + TypeScript (strict) + Vite SPA
    ├── package.json                # Scripts (dev, build, lint, test) and dependencies
    ├── vite.config.ts              # Dev /api proxy to localhost:8080 and Vitest jsdom setup
    └── src/
        ├── api/client.ts           # Generic apiFetch<T> client and ApiError class
        ├── components/             # EnergyMix, EnergySourcesChart, OptimalWindow, Bookings UI
        ├── hooks/                  # TanStack Query hooks (useEnergy, useBookings) and useTheme
        ├── i18n/                   # Typed PL/EN dictionaries, provider, and error translator
        ├── types/api.ts            # Strict TypeScript DTO contracts and fuel metadata
        └── utils/                  # UK timezone helpers, calendar slot math, .ics/.csv exporters
```

---

## Setup and Running

### 1. Prerequisites
- **JDK 21** (OpenJDK / Eclipse Temurin 21)
- **Docker & Docker Compose** (for local PostgreSQL 17 and running Testcontainers)
- **Node.js 22+** and `npm`

### 2. Running Locally

1. Start the local PostgreSQL 17 container:
   ```bash
   docker compose up -d
   ```

2. Start the Spring Boot backend (`http://localhost:8080`):
   ```bash
   cd backend
   ./gradlew bootRun
   ```

3. In a second terminal, install dependencies and start the Vite frontend (`http://localhost:5173`):
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

### 3. Running Automated Tests

1. Run backend unit, WireMock, and Testcontainers tests:
   ```bash
   cd backend
   ./gradlew test jacocoTestReport
   ```

2. Run frontend type-checking, linting, Vitest suite, and production build:
   ```bash
   cd frontend
   npx tsc --noEmit && npm run lint && npm test -- --run && npm run build
   ```

### 4. Environment Variables

| Variable | Target | Local Default | Production Value |
| :--- | :--- | :--- | :--- |
| `DB_URL` | Backend | `jdbc:postgresql://localhost:5432/EcoEnergy` | `jdbc:postgresql://<supabase-pooler-host>:5432/postgres?sslmode=require` |
| `DB_USER` | Backend | `user` | `postgres.<project-ref>` |
| `DB_PASSWORD` | Backend | `password` | Supabase database password |
| `CORS_ALLOWED_ORIGINS` | Backend | `http://localhost:5173` | `https://eco-energy-three.vercel.app` |
| `PORT` | Backend | `8080` | Injected automatically by Render |
| `VITE_API_URL` | Frontend | empty (uses Vite `/api` proxy) | `https://ecoenergy-69qo.onrender.com` |
