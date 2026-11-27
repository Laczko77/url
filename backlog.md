# Fejlesztési Backlog — URL-rövidítő statisztikával

Ez a backlog a [PRD.md](./PRD.md) alapján készült, és a fejlesztés során követendő konkrét feladatokat, elfogadási kritériumokat, függőségeket és fázisokat tartalmazza.

---

## Jelmagyarázat és prioritások

* **Prioritás:**
  * `P0` — Kritikus alapfunkció / blokkoló elem
  * `P1` — Fő funkcionális vagy technikai követelmény
  * `P2` — Kiegészítő / minőségjavító feladat
* **Állapot:** `[ ]` Nyitott | `[x]` Kész
* **Commit konvenció:** Conventional Commits (`feat:`, `fix:`, `chore:`, `test:`, `docs:`, `ci:`)

---

## 0. Fázis — Projekt alapok és környezet (Setup)

- [x] **TASK-001** `[P0]` **Repo struktúra és konfigurációs alapok létrehozása**
  * **Leírás:** A PRD szerinti mappaszerkezet (`backend/`, `frontend/`, `.github/workflows/`) és a környezeti változó sablon létrehozása.
  * **Elfogadási kritériumok:**
    * Létrejön a `backend/`, `frontend/` könyvtárstruktúra.
    * Elkészül a `.env.example` jelszavak és érzékeny kulcsok nélküli mintaértékekkel.
    * A `.gitignore` lefedi a Maven (`target/`), Node (`node_modules/`, `dist/`), IDE és `.env` fájlokat.

- [x] **TASK-002** `[P0]` **Spring Boot 3.x (Java 21) projekt inicializálása**
  * **Leírás:** `backend/pom.xml` és a `com.shortener` alapcsomagok (`config`, `controller`, `dto`, `entity`, `exception`, `repository`, `service`) létrehozása.
  * **Elfogadási kritériumok:**
    * Függőségek felvéve: Spring Web, Spring Data JPA, Validation, Flyway, PostgreSQL Driver, Spring Data Redis, Springdoc OpenAPI, JUnit 5, Mockito, Testcontainers (PostgreSQL).
    * `application.yml` / `application.properties` felkészítve környezeti változókra (`SPRING_DATASOURCE_*`, `SPRING_DATA_REDIS_HOST`).
    * Az alkalmazás sikeresen fordul (`mvn test-compile`).

---

## 1. Fázis — Alap backend, adatbázis, rövidítés és átirányítás

- [x] **TASK-101** `[P0]` **Flyway adatbázis séma és indexek (`V1__init_schema.sql`)**
  * **Függőség:** `TASK-002`
  * **Leírás:** A `short_urls` és `click_events` táblák, valamint a kritikus indexek létrehozása.
  * **Elfogadási kritériumok:**
    * `short_urls` tábla: `id` (BIGSERIAL PK), `short_code` (VARCHAR(32), UNIQUE, NOT NULL), `original_url` (TEXT, NOT NULL), `custom_alias` (BOOLEAN, NOT NULL, DEFAULT FALSE), `created_at` (TIMESTAMP, NOT NULL), `expires_at` (TIMESTAMP, NULLABLE), `click_count` (BIGINT, NOT NULL, DEFAULT 0).
    * `click_events` tábla: `id` (BIGSERIAL PK), `short_url_id` (BIGINT, FK `short_urls(id) ON DELETE CASCADE`, NOT NULL), `clicked_at` (TIMESTAMP, NOT NULL), `ip_address` (VARCHAR(45)), `user_agent` (VARCHAR(512)), `browser` (VARCHAR(64)), `country` (VARCHAR(64)).
    * Indexek: `idx_short_urls_code` (UNIQUE) és `idx_click_events_url_date` (`short_url_id, clicked_at`).

- [x] **TASK-102** `[P1]` **Seed migráció létrehozása (`V2__seed_data.sql`)**
  * **Függőség:** `TASK-101`
  * **Leírás:** Mintaadatok betöltése, hogy a dashboard grafikonok és toplisták az első indítás után azonnal látványosak legyenek.
  * **Elfogadási kritériumok:**
    * 3–5 előre rövidített URL rekord a `short_urls` táblában.
    * 30–50 minta kattintás a `click_events` táblában az elmúlt 7 napra elosztva, többféle böngészővel.
    * A `short_urls.click_count` értékei összhangban vannak a hozzájuk tartozó `click_events` sorok számával.

- [x] **TASK-103** `[P0]` **JPA entitások és Repository réteg**
  * **Függőség:** `TASK-101`
  * **Leírás:** `ShortUrl` és `ClickEvent` entitások, valamint a `ShortUrlRepository` és `ClickEventRepository` megvalósítása.
  * **Elfogadási kritériumok:**
    * Az entitások pontosan illeszkednek a Flyway sémához.
    * `ShortUrlRepository` támogatja a `shortCode` alapú keresést, létezés-ellenőrzést, és a toplistás lekérdezést (`clickCount` szerint csökkenő sorrendben).
    * Atomi `click_count` növelő lekérdezés (`UPDATE ShortUrl s SET s.clickCount = s.clickCount + 1 WHERE s.id = :id`) a versenyhelyzetek elkerülésére.

- [x] **TASK-104** `[P0]` **Base62 kódoló/dekódoló szolgáltatás (`Base62Encoder`)**
  * **Függőség:** `TASK-002`
  * **Leírás:** Ütközésmentes Base62 (`0-9a-zA-Z`) konverter az adatbázis ID / szekvencia alapú rövid kód generálásához.
  * **Elfogadási kritériumok:**
    * `encode(long id)` és `decode(String code)` determinisztikus és bijektív (`decode(encode(x)) == x`).
    * Kezeli a `0` és nagy `long` értékeket, érvénytelen karakter esetén megfelelő kivételt dob.

- [x] **TASK-105** `[P0]` **URL validáció és globális hibakezelés (`@RestControllerAdvice`)**
  * **Függőség:** `TASK-002`
  * **Leírás:** DTO rekordok (`CreateShortUrlRequest`, `ShortUrlResponse`, stb.) validációja és egységes hibaformátum kialakítása.
  * **Elfogadási kritériumok:**
    * Csak `http://` vagy `https://` protokollal rendelkező `originalUrl` fogadható el (`400 Bad Request`).
    * `customAlias` (ha meg van adva) csak alfanumerikus és kötőjel karaktereket tartalmazhat, max. 32 karakter (`400 Bad Request`).
    * Ütköző alias: `409 Conflict`; nem létező kód: `404 Not Found`; lejárt link: `410 Gone`; rate limit túllépés: `429 Too Many Requests`.

- [x] **TASK-106** `[P0]` **Rövid URL létrehozása, listázása és törlése (`POST /api/urls`, `GET /api/urls`, `DELETE /api/urls/{shortCode}`)**
  * **Függőség:** `TASK-103`, `TASK-104`, `TASK-105`
  * **Leírás:** A rövidítő üzleti logika (`ShortUrlService`) és a REST végpontok megvalósítása.
  * **Elfogadási kritériumok:**
    * `POST /api/urls`: egyedi alias nélkül DB ID/szekvencia alapján Base62 kódot generál; egyedi aliasszal ellenőrzi a foglaltságot (`409 Conflict`). Opcionális `expiresAt` támogatott.
    * `GET /api/urls`: visszaadja a linkek listáját az összes kattintásszámmal (alapértelmezetten toplista sorrendben).
    * `DELETE /api/urls/{shortCode}`: törli a linket (és kaszkádolva a kattintásokat), nem létező kód esetén `404`.

- [x] **TASK-107** `[P0]` **HTTP 302 átirányítás és aszinkron kattintás-naplózás (`GET /{shortCode}`)**
  * **Függőség:** `TASK-103`, `TASK-105`, `TASK-106`
  * **Leírás:** Átirányító controller, `AsyncConfig` (`@EnableAsync`), `User-Agent` böngésző-kinyerés és aszinkron `ClickEvent` mentés.
  * **Elfogadási kritériumok:**
    * `GET /{shortCode}` HTTP `302 Found` választ ad a `Location` fejlécben az eredeti URL-lel.
    * Lejárt (`expiresAt < now`) link esetén `410 Gone` választ ad és nem irányít át.
    * Sikeres átirányításkor `@Async` módon menti a `ClickEvent` rekordot (időpont, IP-cím, `user_agent`, kinyert `browser`, opcionális `country`) és növeli a `click_count` értékét anélkül, hogy lassítaná a 302-es választ.

- [x] **TASK-108** `[P0]` **1. fázis Unit és Integrációs tesztek**
  * **Függőség:** `TASK-104`, `TASK-106`, `TASK-107`
  * **Leírás:** Alapvető unit tesztek és Testcontainers (PostgreSQL) alapú integrációs teszt megírása.
  * **Elfogadási kritériumok:**
    * Unit teszt: `Base62Encoder` kódolás/dekódolás helyessége.
    * Unit teszt: lejárt link (`410 Gone`), duplikált egyedi alias (`409 Conflict`), érvénytelen URL validáció.
    * Integrációs teszt: `POST /api/urls` -> `GET /{shortCode}` (302 + `Location` header ellenőrzés) -> kattintás rögzülésének ellenőrzése.
    * `mvn verify` zöld.

---

## 2. Fázis — Statisztikák, Rate Limiting, Redis Cache és Swagger

- [x] **TASK-201** `[P1]` **Statisztikai lekérdezések és végpont (`GET /api/urls/{shortCode}/stats`)**
  * **Függőség:** `TASK-103`, `TASK-107`
  * **Leírás:** `AnalyticsService` és aggregáló repository lekérdezések implementálása az `idx_click_events_url_date` index kihasználásával.
  * **Elfogadási kritériumok:**
    * Visszaadja az összes kattintásszámot, az alap URL metaadatokat, a napi bontású kattintásokat (`DATE(clicked_at)`, `COUNT(*)`), és a böngésző szerinti megoszlást.
    * Nem létező `shortCode` esetén `404 Not Found`.

- [x] **TASK-202** `[P1]` **IP-alapú Rate Limiting (`POST /api/urls`)**
  * **Függőség:** `TASK-105`, `TASK-106`
  * **Leírás:** Spring Filter vagy Interceptor szintű rate limiter (pl. max. 10 kérés / perc / IP) Bucket4j (in-memory) vagy Redis `INCR` + `EXPIRE` alapon.
  * **Elfogadási kritériumok:**
    * Csak a `POST /api/urls` végpontot korlátozza kliens IP alapon (figyelembe véve az `X-Forwarded-For` fejlécet is, ha van).
    * Limit túllépésekor `429 Too Many Requests` választ és `Retry-After` fejlécet ad vissza.
    * Konfigurálható limit és időablak `application.yml`-ből (teszteléshez könnyen paraméterezhető).

- [x] **TASK-203** `[P1]` **Redis gyorsítótár feloldáshoz és cache invalidálás**
  * **Függőség:** `TASK-106`, `TASK-107`
  * **Leírás:** A `shortCode -> originalUrl` (és `expiresAt`) feloldás gyorsítótárazása Redisben TTL-lel, valamint invalidálás törléskor.
  * **Elfogadási kritériumok:**
    * `GET /{shortCode}` először a Redis cache-ből próbál feloldani; cache miss esetén DB-ből olvas és feltölti a cache-t TTL-lel.
    * `DELETE /api/urls/{shortCode}` azonnal törli a kulcsot a Redisből (cache invalidálás).
    * Redis átmeneti kiesése esetén az alkalmazás biztonságosan visszaesik az adatbázisra (graceful fallback).

- [x] **TASK-204** `[P1]` **OpenAPI / Swagger UI és CORS konfiguráció**
  * **Függőség:** `TASK-106`, `TASK-201`
  * **Leírás:** Springdoc OpenAPI konfigurálása végpont-dokumentációval, valamint CORS beállítás a frontend számára.
  * **Elfogadási kritériumok:**
    * A `/swagger-ui.html` (és `/v3/api-docs`) elérhető és minden API végpontot, DTO-t, státuszkódot pontosan dokumentál.
    * A `CorsConfig` engedélyezi a frontend originről érkező hívásokat (`GET`, `POST`, `DELETE`, stb.).

- [x] **TASK-205** `[P1]` **2. fázis Unit és Integrációs tesztek**
  * **Függőség:** `TASK-201`, `TASK-202`, `TASK-203`
  * **Leírás:** Rate limiter és statisztikai végpont tesztelése.
  * **Elfogadási kritériumok:**
    * Unit/MockMvc teszt: a rate limiter a limit felett `429` státusszal és `Retry-After` fejléccel blokkol.
    * Integrációs teszt (Testcontainers): `POST /api/urls` -> `GET /{shortCode}` -> `GET /api/urls/{shortCode}/stats` ellenőrzi a rögzített kattintást (figyelembe véve az aszinkron feldolgozást, pl. Awaitility-vel), valamint a `DELETE /api/urls/{shortCode}` utáni elérhetetlenséget.

---

## 3. Fázis — Frontend Dashboard (React + Vite)

- [x] **TASK-301** `[P1]` **React (Vite) projekt inicializálása és API kliens**
  * **Függőség:** `TASK-204`
  * **Leírás:** `frontend/` alkalmazás létrehozása Vite-tal, választott grafikonkönyvtárral (Recharts vagy Chart.js), és központi API kommunikációs réteggel.
  * **Elfogadási kritériumok:**
    * Konfigurálható backend URL (`VITE_API_BASE_URL` / Vite proxy).
    * Tiszta, reszponzív alap elrendezés (fejléc, rövidítő szekció, táblázat, statisztika nézet).

- [x] **TASK-302** `[P1]` **URL rövidítő űrlap**
  * **Függőség:** `TASK-301`, `TASK-106`
  * **Leírás:** Interaktív űrlap az új rövid linkek létrehozásához és azonnali másolásához.
  * **Elfogadási kritériumok:**
    * Mezők: hosszú URL (kötelező), egyedi alias (opcionális), lejárati dátum/idő (opcionális), "Rövidítés" gomb.
    * Sikeres létrehozás után megjeleníti a rövid linket egy "Másolás" gombbal (vágólapra másolás visszajelzéssel).
    * Érthetően megjeleníti a backend hibákat (`400` validáció, `409` foglalt alias, `429` rate limit).

- [x] **TASK-303** `[P1]` **Top linkek táblázat és műveletek**
  * **Függőség:** `TASK-301`, `TASK-106`
  * **Leírás:** A létrehozott és seedelt linkek listázása kattintásszám szerinti sorrendben.
  * **Elfogadási kritériumok:**
    * Oszlopok: rövid URL (kattintható + másolás gomb), eredeti URL, kattintásszám, lejárati idő, műveletek ("Statisztika" gomb, "Törlés" gomb).
    * Új link létrehozása vagy törlése után a lista frissül.

- [x] **TASK-304** `[P1]` **Részletes statisztika nézet (Grafikonok)**
  * **Függőség:** `TASK-301`, `TASK-201`, `TASK-303`
  * **Leírás:** Egy kiválasztott rövid link napi kattintásainak és böngésző megoszlásának vizualizálása.
  * **Elfogadási kritériumok:**
    * Napi kattintások megjelenítése vonal- vagy oszlopdiagramon (Chart.js / Recharts).
    * Böngésző szerinti megoszlás megjelenítése (pl. fánk/kördiagram vagy sávdiagram).
    * A seed adatokkal (`V2__seed_data.sql`) az elmúlt 7 nap grafikonjai azonnal, hiba nélkül kirajzolódnak.

---

## 4. Fázis — DevOps, CI/CD és Dokumentáció

- [x] **TASK-401** `[P1]` **Dockerizálás (`backend/Dockerfile` és `docker-compose.yml`)**
  * **Függőség:** `TASK-102`, `TASK-203`, `TASK-304`
  * **Leírás:** Multi-stage backend Dockerfile, `docker-compose.yml` (`db`, `redis`, `api` + igény szerint `frontend` szolgáltatás), valamint tiszta gépes indíthatóság biztosítása.
  * **Elfogadási kritériumok:**
    * `backend/Dockerfile` multi-stage builddel (`maven:3.9-eclipse-temurin-21` -> `eclipse-temurin:21-jre`) elkészül.
    * `docker-compose.yml` tartalmazza a `postgres:16` healthchecket, `redis:7-alpine`-t és az `api` (valamint opcionálisan `frontend`) szolgáltatást.
    * `docker compose up --build` egy paranccsal hibátlanul elindítja a környezetet tiszta gépen is.

- [x] **TASK-402** `[P1]` **GitHub Actions CI pipeline (`.github/workflows/ci.yml`)**
  * **Függőség:** `TASK-108`, `TASK-205`
  * **Leírás:** Automatikus build és tesztfuttatás minden `push` és `pull_request` eseményre.
  * **Elfogadási kritériumok:**
    * `.github/workflows/ci.yml` futtatja a `mvn -B verify` parancsot Java 21-en Maven cache-sel (és igény szerint a frontend buildet is).
    * A CI pipeline zöld a repóban.

- [x] **TASK-403** `[P1]` **`README.md` véglegesítése és rendszertervezési dokumentáció**
  * **Függőség:** `TASK-401`, `TASK-402`
  * **Leírás:** A PRD 10. szekciója szerinti teljes körű README megírása.
  * **Elfogadási kritériumok:**
    * Tartalmazza: egy mondatos leírás, élő demó link (vagy helyőrző), CI badge a tetején.
    * Dashboard és statisztika grafikon képernyőkép vagy GIF.
    * Tech stack felsorolás.
    * Indítás egy paranccsal (`docker compose up --build`).
    * Swagger UI link és fő API végpontok összefoglalója.
    * Tesztek futtatása (`mvn verify`).
    * **"Mit tanultam / rendszertervezési döntések"** szekció (10 000+ kattintás kezelése, Redis olvasási cache, `@Async` kattintásmentés, `click_events(short_url_id, clicked_at)` összetett index, miért `302` és nem `301` átirányítás).

---

## Készre jelentés (Definition of Done) ellenőrzőlista

- [x] `docker compose up --build` tiszta gépen elindítja a teljes rendszert.
- [x] A GitHub Actions CI zöld, és a badge látható a `README.md` tetején.
- [x] Minden előírt teszt létezik és sikeres (Base62, `410 Gone` lejárat, `409 Conflict` ütközés, `429` rate limit, Testcontainers end-to-end).
- [x] Nincs jelszó vagy titkos kulcs a repóban (`.env.example` használatban).
- [x] Conventional Commits stílusú commit történet.
- [x] A seed adatokkal (`V2__seed_data.sql`) azonnal láthatók a statisztikai grafikonok a dashboardon.
