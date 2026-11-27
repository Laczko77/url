# LinkPulse — URL-rövidítő statisztikával

[![CI](https://github.com/Laczko77/url/actions/workflows/ci.yml/badge.svg)](https://github.com/Laczko77/url/actions/workflows/ci.yml)

Skálázható szemlélettel tervezett, teljes stackes URL-rövidítő szolgáltatás és valós idejű forgalmi analitikai dashboard Base62 kódolással, HTTP 302 átirányítással, IP-alapú rate limitinggel és Redis gyorsítótárral.

> **Előnézet / Demó:** Helyi indítás után a dashboard a `http://localhost:3000`, az API és a Swagger UI pedig a `http://localhost:8080/swagger-ui.html` címen érhető el (élő felhős demó nincs publikálva).

![LinkPulse Dashboard előnézet](docs/dashboard-preview.png)

---

## Technológiai stack

* **Backend:** Java 21, Spring Boot 3.4, Spring Web, Spring Data JPA, Spring Validation, Maven
* **Adatbázis & Migráció:** PostgreSQL 16, Flyway (`V1__init_schema.sql`, `V2__seed_data.sql`)
* **Gyorsítótár & Rate Limit:** Redis 7 (Spring Data Redis, graceful fallback), csúszó időablakos in-memory IP rate limiter
* **API Dokumentáció:** Springdoc OpenAPI / Swagger UI
* **Tesztelés:** JUnit 5, Mockito, Spring MockMvc, Awaitility, Testcontainers (PostgreSQL + Redis)
* **Frontend:** React 18, TypeScript, Vite, Recharts, Lucide Icons, Nginx
* **DevOps & CI/CD:** Docker (multi-stage buildek), Docker Compose, GitHub Actions

---

## Indítás egy paranccsal (Docker Compose)

Tiszta gépen (elég csak a Docker Desktop / Docker Engine) az alábbi paranccsal elindítható a teljes rendszer (`db`, `redis`, `api`, `frontend`):

```bash
docker compose up --build
```

Indítás után elérhető szolgáltatások:
* **Frontend Dashboard:** http://localhost:3000 (a seedelt adatokkal azonnal láthatóak az elmúlt 7 nap kattintási grafikonjai)
* **Backend API:** http://localhost:8080
* **Swagger UI:** http://localhost:8080/swagger-ui.html
* **OpenAPI JSON:** http://localhost:8080/v3/api-docs

### Környezeti változók és helyi fejlesztői futtatás

A repó nem tartalmaz éles jelszavakat vagy titkos kulcsokat; a konfigurációs sablon a [`.env.example`](.env.example) fájlban található:

```bash
cp .env.example .env
```

Fejlesztői módban külön is indítható a backend és a frontend (futó PostgreSQL és opcionális Redis mellett):

```bash
# Backend (8080-as port)
cd backend
mvn spring-boot:run

# Frontend (5173-as port, /api proxyval a 8080-as portra)
cd frontend
npm install
npm run dev
```

---

## Fő API végpontok

A részletes, interaktív API-dokumentáció a `/swagger-ui.html` útvonalon érhető el.

| Metódus | Végpont | Leírás | Státuszkódok |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/urls` | Új rövid URL létrehozása (`originalUrl`, opcionális `customAlias`, `expiresAt`). IP-alapon rate limitelt. | `201`, `400`, `409`, `429` (`Retry-After`) |
| `GET` | `/{shortCode}` | Átirányítás az eredeti URL-re (`Location` fejléc) és aszinkron kattintás-naplózás. | `302`, `404`, `410` (lejárt link) |
| `GET` | `/api/urls` | Létrehozott linkek listázása kattintásszám szerint csökkenő sorrendben. | `200` |
| `GET` | `/api/urls/{shortCode}/stats` | Összes kattintás, napi bontás és böngésző szerinti megoszlás. | `200`, `404` |
| `DELETE` | `/api/urls/{shortCode}` | Link és kapcsolódó kattintások törlése azonnali Redis cache invalidálással. | `204`, `404` |

---

## Tesztek futtatása

### Backend (Unit, WebMvc és Testcontainers integrációs tesztek)

```bash
cd backend
mvn verify
```

Lefedett forgatókönyvek többek között:
* `Base62Encoder` bijektív kódolás és dekódolás
* URL protokoll- és alias-validáció (`400 Bad Request`), egyedi alias ütközés (`409 Conflict`), lejárt link (`410 Gone`)
* IP-alapú rate limiter (`429 Too Many Requests` + `Retry-After`, `X-Forwarded-For` kezelés)
* Redis cache találat, TTL kezelés, `DELETE` utáni invalidálás és Redis-kiesés esetén adatbázis-fallback
* End-to-end Testcontainers (PostgreSQL + Redis) teszt: létrehozás → `302` átirányítás → aszinkron statisztika ellenőrzése Awaitility-vel → törlés

### Frontend típusellenőrzés és production build

```bash
cd frontend
npm ci
npm run build
```

---

## Mit tanultam / Rendszertervezési döntések

Egy URL-rövidítőnél az olvasási (átirányítási) forgalom jellemzően nagyságrendekkel nagyobb, mint az írási (létrehozási) forgalom. Az alábbi tervezési döntések biztosítják, hogy a rendszer **10 000+ kattintás** és nagyobb terhelés mellett is gyors és megbízható maradjon:

1. **Ütközésmentes Base62 kódgenerálás adatbázis-szekvenciából:**
   Véletlenszerű stringek próbálgatása helyett a PostgreSQL `short_code_seq` szekvenciájából képzett Base62 (`0-9a-zA-Z`) azonosítók determinisztikusan, felesleges újrapróbálkozások nélkül garantálják az egyediséget.
2. **Redis olvasási cache és hibatűrő fallback:**
   A `GET /{shortCode}` hívások először a Redis `short_url:{shortCode}` kulcsát nézik meg (a lejárati időhöz igazított TTL-lel), így a forró linkek adatbázis-terhelés nélkül feloldhatók. Törléskor (`DELETE`) a kulcs azonnal törlődik, Redis-kiesés esetén pedig az alkalmazás `500ms` timeout után biztonságosan visszaesik a PostgreSQL-re.
3. **Aszinkron (`@Async`) kattintás-naplózás és atomi számláló:**
   A HTTP `302` válasz kiküldése előtt a rendszer nem várja meg a `click_events` beszúrását és a `User-Agent` elemzését: a naplózás dedikált `clickTrackingExecutor` szálon fut (`AsyncConfig`), a toplistához használt `click_count` pedig atomi `UPDATE short_urls SET click_count = click_count + 1` művelettel frissül versenyhelyzetek nélkül.
4. **Összetett adatbázis-index a statisztikákhoz (`idx_click_events_url_date`):**
   A `click_events(short_url_id, clicked_at)` összetett index lehetővé teszi, hogy a napi bontású (`GROUP BY DATE(...)`) statisztikai lekérdezések nagy eseményszám mellett is hatékonyan, teljes táblaszkennelés nélkül fussanak le.
5. **Miért `302 Found` és nem `301 Moved Permanently`?**
   A `301`-es átirányítást a böngészők tartósan gyorsítótárazzák, így az ismételt kattintások el sem jutnának a szerverhez — ezzel elvesznének az analitikai adatok, és a link lejárata vagy törlése sem érvényesülne azonnal. A `302 Found` biztosítja, hogy minden átirányítás mérhető és kontrollálható maradjon.
6. **IP-alapú Rate Limiting (`POST /api/urls`):**
   A `RateLimitFilter` csúszó időablakos algoritmussal védi a link-létrehozó végpontot (figyelembe véve az `X-Forwarded-For` proxy fejlécet), így megakadályozza a tömeges visszaéléseket (`429 Too Many Requests` + `Retry-After` fejléc).

---

## Továbbfejlesztési lehetőségek

Bár a jelenlegi megoldás teljesíti a projekt minden funkcionális és DevOps követelményét, éles vagy nagyobb léptékű produkciós környezetben az alábbi irányokban érdemes továbbfejleszteni:

* **Elosztott Rate Limiting Redis alapon:** Több backend példány (horizontális skálázás) esetén az in-memory `ConcurrentHashMap` helyett Redis `INCR` + `EXPIRE` vagy atomi Lua script használata, hogy a limitek példányokon átívelően is egységesek legyenek.
* **Fenntartott aliasok és szekvencia-igazítás:** Rendszer-útvonalak (`api`, `swagger-ui`, `v3`, `actuator`) tiltása egyedi aliasként, valamint a `short_code_seq` szekvencia explicit léptetése a `V2__seed_data.sql` végén.
* **Adatvédelem (GDPR):** A `click_events` táblában a nyers kliens IP-címek helyett maszkolt vagy sózott hash formátumú tárolás.
* **Dashboard UX finomítások:** Törlés előtti megerősítő dialógus, ablakfókuszra / rövid link megnyitása után történő automatikus statisztika-frissítés, valamint a Recharts bundle külön chunkba választása (`manualChunks`).
* **Frontend tesztlefedettség:** Komponens- és end-to-end tesztek hozzáadása Vitest / Playwright segítségével.
