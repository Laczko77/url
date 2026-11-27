# PRD: URL-rövidítő statisztikával (Spring Boot + React/Angular)

## 1. Projekt áttekintés és cél
Egy skálázható szemlélettel tervezett URL-rövidítő szolgáltatás valós idejű kattintás-statisztikával és rate limitinggel. Bár a projekt mérete kompakt, kiválóan demonstrálja a **rendszertervezési (System Design) gondolkodást**: egyedi kódgenerálás (Base62), HTTP 302 átirányítás, adatbázis-indexelés, rate limiting, valamint opcionális Redis cache / aszinkron eseményfeldolgozás nagy terhelés esetére.

---

## 2. Technológiai stack és könyvtárszerkezet
* **Backend:** Java 21, Spring Boot 3.x, Maven
* **Adatbázis:** PostgreSQL 16, Spring Data JPA, Flyway
* **Gyorsítótár & Rate Limit (opcionális / ajánlott):** Redis (Spring Data Redis) vagy in-memory Bucket4j / Caffeine
* **Dokumentáció:** Springdoc OpenAPI / Swagger UI
* **Tesztelés:** JUnit 5, Mockito, Testcontainers (PostgreSQL)
* **Frontend:** React (Vite) vagy Angular dashboard + Chart.js (vagy Recharts)
* **DevOps:** Docker (multi-stage build), Docker Compose, GitHub Actions (CI)

### Javasolt projektstruktúra
```text
url-shortener/
├── backend/
│   ├── src/main/java/com/shortener/
│   │   ├── config/          # Redis, Async, RateLimit, CORS, OpenAPI
│   │   ├── controller/      # API + Redirect Controller
│   │   ├── dto/             # Request/Response Record-ok
│   │   ├── entity/          # ShortUrl, ClickEvent
│   │   ├── exception/       # Globális hibakezelés
│   │   ├── repository/      # JPA + Natív/JPQL aggregáló lekérdezések
│   │   └── service/         # Base62Encoder, ShortUrlService, AnalyticsService, RateLimiter
│   ├── src/main/resources/db/migration/
│   ├── src/test/java/
│   ├── Dockerfile
│   └── pom.xml
├── frontend/                # Dashboard (React vagy Angular)
├── .github/workflows/ci.yml
├── docker-compose.yml
├── .env.example
└── README.md
```

---

## 3. Adatbázis séma és indexelés

### Táblák (`V1__init_schema.sql`)
1. **`short_urls`**
   * `id` (BIGSERIAL, PK)
   * `short_code` (VARCHAR(32), UNIQUE, NOT NULL)
   * `original_url` (TEXT, NOT NULL)
   * `custom_alias` (BOOLEAN, NOT NULL, DEFAULT FALSE)
   * `created_at` (TIMESTAMP, NOT NULL)
   * `expires_at` (TIMESTAMP, NULLABLE)
   * `click_count` (BIGINT, NOT NULL, DEFAULT 0 — denormalizált számláló gyors listázáshoz)
2. **`click_events`**
   * `id` (BIGSERIAL, PK)
   * `short_url_id` (BIGINT, FK -> `short_urls.id` ON DELETE CASCADE, NOT NULL)
   * `clicked_at` (TIMESTAMP, NOT NULL)
   * `ip_address` (VARCHAR(45))
   * `user_agent` (VARCHAR(512))
   * `browser` (VARCHAR(64) — User-Agent-ből kinyerve)
   * `country` (VARCHAR(64) — opcionális, pl. headerből vagy mock/GeoIP)

### Kritikus indexek
* `CREATE UNIQUE INDEX idx_short_urls_code ON short_urls(short_code);`
* `CREATE INDEX idx_click_events_url_date ON click_events(short_url_id, clicked_at);` (A napi bontású `GROUP BY` statisztikák gyorsításához!)

### Seed adatok (`V2__seed_data.sql`)
* 3–5 előre rövidített URL és 30–50 minta kattintás az elmúlt 7 napra elosztva, hogy a statisztikai grafikonok azonnal látványosak legyenek.

---

## 4. Funkcionális követelmények és üzleti szabályok

### 4.1. Rövidítés és Base62 kódgenerálás
* Hosszú URL validálása (`http://` vagy `https://` protokoll kötelező).
* **Kódgenerálás:** Az adatbázis szekvencia/ID alapján **Base62** kódolás (`0-9a-zA-Z`), elkerülve a véletlenszerű ütközéseket.
* **Egyedi alias:** A felhasználó opcionálisan megadhat saját rövid kódot (pl. `my-portfolio`). Ellenőrizni kell, hogy szabad-e (ütközés esetén `409 Conflict`) és csak alfanumerikus/kötőjel karaktereket tartalmaz-e.
* **Lejárati idő:** Opcionális `expiresAt` mező. Ha egy link lejárt, az átirányítás `410 Gone` hibát ad vissza.

### 4.2. Átirányítás és kattintás-naplózás
* `GET /{shortCode}`: Megkeresi az eredeti URL-t és **HTTP `302 Found`** választ ad a `Location` fejlécben.
* **Kattintás mentése:** Minden sikeres átirányításkor rögzít egy `ClickEvent` rekordot (időpont, IP, böngésző, opcionálisan ország).
* **Nagy terhelés kezelése (Interjú-fókusz):**
  * A `shortCode -> originalUrl` feloldás gyorsítótárazható **Redisben** (TTL beállítással).
  * A kattintás-naplózás történjen **aszinkron módon** (`@Async`), hogy ne lassítsa a 302-es átirányítás válaszidejét.

### 4.3. Rate Limiting (IP-alapon)
* A `POST /api/urls` végpont védve legyen IP-alapú rate limittel (pl. max. 10 kérés / perc / IP).
* Megvalósítható Spring Filter/Interceptor szinten in-memory (pl. Bucket4j / `ConcurrentHashMap`) vagy Redis `INCR` + `EXPIRE` alapon.
* Túllépés esetén `429 Too Many Requests` válasz `Retry-After` fejléccel.

### 4.4. Statisztikák
* Linkenkénti napi kattintásszám (`SELECT DATE(clicked_at), COUNT(*) FROM click_events WHERE short_url_id = :id GROUP BY DATE(clicked_at) ORDER BY 1`).
* Böngésző szerinti megoszlás.
* Top linkek listája (összes kattintás szerint csökkenő sorrendben).

---

## 5. API Végpontok specifikációja
* `POST /api/urls` — Új rövid URL létrehozása (Body: `{ originalUrl, customAlias?, expiresAt? }`). Rate limitelt!
* `GET /{shortCode}` — HTTP 302 átirányítás + aszinkron kattintás-naplózás.
* `GET /api/urls` — Létrehozott linkek listája / Top linkek.
* `GET /api/urls/{shortCode}/stats` — Részletes statisztika (összes kattintás, napi bontás grafikonhoz, böngésző bontás).
* `DELETE /api/urls/{shortCode}` — Link törlése (cache invalidálással együtt).

---

## 6. Frontend specifikáció (Dashboard)
* **Rövidítő űrlap:** Hosszú URL mező, opcionális egyedi alias és lejárati dátum, "Rövidítés" gomb, azonnali másolás gomb a kapott rövid linkhez.
* **Top linkek táblázat:** Rövid URL, eredeti URL, kattintásszám, lejárat, "Statisztika" gomb.
* **Statisztika nézet:** Napi kattintások vonal- vagy oszlopdiagramon (Chart.js / Recharts), böngésző megoszlás.

---

## 7. Tesztelési követelmények
* **Unit tesztek:**
  * Base62 kódoló/dekódoló helyessége.
  * Lejárt link esetén `410 Gone` kezelése.
  * Duplikált egyedi alias esetén `409 Conflict`.
  * Rate limiter működése (limit felett blokkol).
* **Integrációs tesztek (Testcontainers):**
  * URL létrehozása -> `GET /{shortCode}` 302-es válasz és `Location` header ellenőrzése -> Statisztika végpont ellenőrzi a rögzített kattintást.

---

## 8. DevOps, Docker és CI/CD

### `backend/Dockerfile`
```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### `docker-compose.yml`
```yaml
services:
  db:
    image: postgres:16
    environment:
      POSTGRES_DB: shortener
      POSTGRES_USER: app
      POSTGRES_PASSWORD: app
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U app -d shortener"]
      interval: 5s
      retries: 10

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"

  api:
    build: ./backend
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/shortener
      SPRING_DATASOURCE_USERNAME: app
      SPRING_DATASOURCE_PASSWORD: app
      SPRING_DATA_REDIS_HOST: redis
    depends_on:
      db:
        condition: service_healthy
      redis:
        condition: service_started
    ports:
      - "8080:8080"
```

### `.github/workflows/ci.yml`
```yaml
name: CI
on: [push, pull_request]

jobs:
  build:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: ./backend
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 21
          cache: maven
      - run: mvn -B verify
```

---

## 9. Megvalósítási ütemterv (Antigravity fázisok)
1. **Fázis 1 (1. nap):** Base62 kódgenerálás, entitások és Flyway migrációk, rövidítő API, 302-es átirányítás, aszinkron kattintás-naplózás, unit és integrációs tesztek.
2. **Fázis 2 (2. nap):** Statisztikai lekérdezések (`GROUP BY` dátum szerint), összetett index a `click_events` táblán, IP-alapú rate limit, opcionális Redis cache, frontend dashboard grafikonnal, Docker/CI/README.

---

## 10. README sablon, Ellenőrzőlista és Interjú fókuszpontok

### README kötelező elemei
1. Egy mondatos leírás + élő demó link + CI badge.
2. Képernyőkép vagy GIF a dashboardról és grafikonról.
3. Tech stack.
4. Indítás egy paranccsal (`docker compose up --build`).
5. Swagger link / fő végpontok.
6. Tesztek futtatása (`mvn verify`).
7. **Mit tanultam / rendszertervezési döntések:** Mi történik 10 000+ kattintásnál? (Redis cache az olvasásra, `@Async` kattintásmentés, indexelés a `click_events(short_url_id, clicked_at)` oszlopokra, miért 302 és nem 301 átirányítás).

### Készre jelentés ellenőrzőlista
- [ ] `docker compose up` tiszta gépen elindítja.
- [ ] A CI zöld, és a badge a README tetején van.
- [ ] Vannak tesztek a lejáratra, ütközésre és rate limitre is.
- [ ] Nincs jelszó vagy kulcs a repóban (`.env.example` van).
- [ ] Konvencionális commitok.
- [ ] A seed adattal azonnal láthatók a statisztikai grafikonok.