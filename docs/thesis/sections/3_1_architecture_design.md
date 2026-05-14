---
title: "3.1. Проєктування архітектури"
parent: "РОЗДІЛ 3. ПРОЄКТУВАННЯ ТА РЕАЛІЗАЦІЯ ВЕБ-ДОДАТКУ"
lang: uk
---

# 3.1. Проєктування архітектури

## 3.1.1. Підхід до архітектурного опису

Архітектурний опис у роботі побудовано за моделлю **C4** Саймона Брауна (Context — Containers — Components — Code) [1], яка вже стала де-факто стандартом для документації архітектури в індустрії. Модель C4 пропонує чотири рівні деталізації, кожен з яких є ціллю для свого аудиторного зрізу:

| Рівень | Аудиторія | Опис проєкту |
|---|---|---|
| 1. System Context | замовники, керівник | місце системи у зовнішньому світі |
| 2. Containers | команда розробки | основні runtime-блоки |
| 3. Components | розробники цього компоненту | внутрішнє розкладення кожного контейнера |
| 4. Code | розробники-імплементатори | UML-класи, схема БД (опціонально) |

Опис доповнено: ER-діаграмою бази даних, діаграмами послідовностей для ключових use case-сценаріїв (UC-02 чек-ін, UC-04 прив’язка Telegram), діаграмою розгортання. Діаграми у репозиторії виконані у нотації PlantUML і зберігаються в `docs/thesis/figures/`; у тексті — текстові еквіваленти.

## 3.1.2. C4 рівень 1 — System Context

Контекстна діаграма зображує систему `Quit Vape` як один «чорний ящик» з акторами та зовнішніми залежностями.

```
                 ┌─────────────────────────┐
                 │   Користувач (Web)      │──── HTTPS ────┐
                 │  (браузер, SPA React)   │               │
                 └─────────────────────────┘               │
                                                            ▼
┌──────────────────────────┐                ┌───────────────────────────┐
│   Користувач (Telegram)  │── Bot updates ─│       Quit Vape           │
│  (мобільний / десктоп)   │                │   (web-застосунок:        │
└──────────────────────────┘                │    Web SPA + REST + Bot)  │
                                            └───────┬─────────┬─────────┘
                                                    │         │
                                            HTTPS   │         │  Bot API
                                                    ▼         ▼
                                            ┌──────────┐  ┌─────────────┐
                                            │ Render / │  │  Telegram   │
                                            │ Fly.io   │  │  Bot API    │
                                            └──────────┘  └─────────────┘
```

**Актори.**
- *User (Web)* — основний користувач, що взаємодіє через браузер.
- *User (Telegram)* — той самий користувач у месенджері; ідентифікований через одноразовий код прив’язки (UC-04).
- *Administrator* — користувач з роллю `ADMIN`, окремий випадок User (Web).

**Зовнішні системи.**
- *Telegram Bot API* — публічний сервіс Telegram, з яким взаємодіє долгопулінг-клієнт.
- *Платформа розгортання* — Render або Fly.io (managed PaaS з безкоштовним Postgres).

## 3.1.3. C4 рівень 2 — Containers

Контейнерна діаграма деталізує внутрішню структуру.

```
┌──────────────────────────────────────────────────────────────────┐
│                       Quit Vape Platform                         │
│                                                                  │
│  ┌──────────────────┐                                            │
│  │   SPA (React +   │ ───── HTTPS / JSON / JWT ────┐             │
│  │  TS, Vite build) │                              ▼             │
│  └──────────────────┘                  ┌────────────────────┐    │
│                                        │   REST API +       │    │
│                                        │   Telegram bot     │    │
│                                        │   (Spring Boot 3   │    │
│  ┌──────────────────┐                  │   on JVM 21)       │    │
│  │ Telegram Bot API │◄─── long poll ───│                    │    │
│  │  (зовнішній)     │                  └─────────┬──────────┘    │
│  └──────────────────┘                            │ JDBC          │
│                                                  ▼               │
│                                       ┌──────────────────────┐   │
│                                       │  PostgreSQL 16       │   │
│                                       │  (managed або docker)│   │
│                                       └──────────────────────┘   │
└──────────────────────────────────────────────────────────────────┘
```

**Контейнери та їх характеристики:**

| Контейнер | Технологія | Стейтлес | Масштабованість |
|---|---|---|---|
| SPA | React 18 + TS 5.6 + Vite 5 (статика на CDN) | + | необмежено (CDN) |
| REST API + Bot | Spring Boot 3.3.4 / JVM 21 | + (JWT) | горизонтально 1..N |
| Database | PostgreSQL 16 | – | вертикально |

Принципова деталь: **REST API і Telegram-бот живуть у тому ж JVM-процесі**, але є окремими «вертикальними» доменами всередині гексагональної архітектури (підрозділ 2.1). Це навмисне рішення, що знижує операційну вартість пілоту й узгоджується з обмеженнями C-4, C-6 з підрозділу 1.3.

## 3.1.4. C4 рівень 3 — Components серверного контейнера

Серверний контейнер декомпозується на 7 шарово-доменних компонентів, що збігаються з пакетною структурою `com.pnu.quitvape`:

```
                       ┌────────────────────────────────────┐
                       │       web (driving adapter)        │
                       │  AuthController                    │
                       │  CheckInController                 │
                       │  CravingController                 │
                       │  AchievementController             │
                       │  UserController                    │
                       └─────────────────┬──────────────────┘
                                         │
                       ┌─────────────────▼──────────────────┐
   ┌──────────────────┐│        service (domain core)       │
   │ telegram          ││  AuthService                       │
   │ (driving + driven)││  CheckInService                    │
   │ QuitVapeBot       │←  StreakService                     │
   │                   ││  CravingService                    │
   └──────────────────┘│  AchievementService                 │
                       └─────────────────┬──────────────────┘
                                         │
                       ┌─────────────────▼──────────────────┐
                       │   repository (driven adapter)      │
                       │  UserRepository                    │
                       │  CheckInRepository                 │
                       │  CravingRepository                 │
                       │  AchievementRepository             │
                       │  UserAchievementRepository         │
                       └─────────────────┬──────────────────┘
                                         │
                       ┌─────────────────▼──────────────────┐
                       │           PostgreSQL 16            │
                       └────────────────────────────────────┘

                       ┌────────────────────────────────────┐
                       │       security (cross-cutting)     │
                       │  SecurityConfig                    │
                       │  JwtAuthFilter                     │
                       │  JwtService                        │
                       └────────────────────────────────────┘
```

**Принцип залежностей.** Стрілки спрямовані зверху вниз. Доменні сервіси (`service.*`) не знають про `web.*` і `telegram.*`; вони є *driven*-сторонами портів. Контролери і бот (`web.*`, `telegram.*`) — *driving*-сторонами: викликають сервіси через звичайні Spring DI-залежності. Це формально захищено тестом ArchUnit (див. 2.1.11).

## 3.1.5. Доменна модель і ER-діаграма

Доменна модель — серце гексагональної архітектури, тому вона документується найдетальніше. Модель кодифікована в пакеті `com.pnu.quitvape.domain` і відображається у схемі БД через JPA-анотації.

**ER-діаграма (логічна модель):**

```
   ┌─────────────────────────────────────┐
   │              app_user               │
   │─────────────────────────────────────│
   │ PK  id              BIGSERIAL       │
   │     email           VARCHAR UNIQUE  │
   │     password_hash   VARCHAR         │
   │     display_name    VARCHAR         │
   │     quit_date       DATE            │
   │     daily_vape_cost NUMERIC(10,2)   │
   │     cartridges_per_day NUMERIC(6,2) │
   │     telegram_chat_id BIGINT         │
   │     role            VARCHAR         │
   │     created_at      TIMESTAMPTZ     │
   └─────┬───────────────────────────────┘
         │ 1
         │
         │ N        ┌───────────────────────────────┐
         ├─────────►│         check_in              │
         │          │───────────────────────────────│
         │          │ PK  id          BIGSERIAL     │
         │          │ FK  user_id     BIGINT        │
         │          │     check_date  DATE          │
         │          │     status      VARCHAR       │
         │          │     note        TEXT          │
         │          │     created_at  TIMESTAMPTZ   │
         │          │ UQ  (user_id, check_date)     │
         │          └───────────────────────────────┘
         │
         │ N        ┌───────────────────────────────┐
         ├─────────►│           craving             │
         │          │───────────────────────────────│
         │          │ PK  id          BIGSERIAL     │
         │          │ FK  user_id     BIGINT        │
         │          │     occurred_at TIMESTAMPTZ   │
         │          │     intensity   SMALLINT 1-10 │
         │          │     trigger     VARCHAR       │
         │          │     note        TEXT          │
         │          │     resisted    BOOLEAN       │
         │          └───────────────────────────────┘
         │
         │ N        ┌─────────────────────┐       N   ┌─────────────────────┐
         └─────────►│  user_achievement   │◄──────────┤     achievement     │
                    │─────────────────────│           │─────────────────────│
                    │ PK user_id          │           │ PK id   BIGSERIAL   │
                    │ PK achievement_id   │           │    code VARCHAR UNQ │
                    │    awarded_at TZ    │           │    title VARCHAR    │
                    └─────────────────────┘           │    description TEXT │
                                                      │    days_clean INT   │
                                                      └─────────────────────┘
```

**Інваріанти, реалізовані на рівні схеми (не лише в коді):**
- `email UNIQUE` — неможливо створити два облікові записи з тим самим email.
- `(user_id, check_date) UNIQUE` — забороняє повторні чек-іни за один день; SQL-помилка → у застосунковому коді мепиться в 409 Conflict.
- `intensity SMALLINT NOT NULL CHECK (intensity BETWEEN 1 AND 10)` — гарантія валідності потягу на рівні СУБД.
- `ON DELETE CASCADE` на `check_in.user_id`, `craving.user_id`, `user_achievement.user_id` — атомарне видалення похідних даних при «забутті» користувача (право на видалення за GDPR/ЗУ 2297-VI).

**JPA-маперування** реалізовано у класах `com.pnu.quitvape.domain.*`. Приклад (фрагмент `User.java`):

```java
@Entity
@Table(name = "app_user")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String email;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Column(name = "display_name", nullable = false)
    private String displayName;
    @Column(name = "quit_date") private LocalDate quitDate;
    @Column(name = "daily_vape_cost") private BigDecimal dailyVapeCost;
    @Column(name = "cartridges_per_day") private BigDecimal cartridgesPerDay;
    @Column(name = "telegram_chat_id") private Long telegramChatId;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Role role;
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (role == null) role = Role.USER;
    }
    public enum Role { USER, ADMIN }
}
```

**Зауваження щодо типів.** `OffsetDateTime` замість `Instant` обрано для збереження часового зсуву; це з’єднано з `hibernate.jdbc.time_zone: UTC` у `application.yml` так, що в БД усі timestamp-и нормалізуються до UTC, але домен зберігає інформацію про оригінальну часову зону клієнта (важливо для аналітики потягів за годинами доби в локальному часі).

**Агрегати DDD.** За класифікацією Евранса [2]:
- **User** — агрегат-корінь, інші сутності прив’язані до нього через `user_id`.
- **CheckIn** і **Craving** — окремі агрегати, що мають власні життєві цикли (видаляються каскадно, але не вимагають User у пам’яті при модифікації).
- **Achievement** — довідник (reference data), seed-нається з `V2__seed_achievements.sql` і не модифікується через UI.
- **UserAchievement** — асоціативна сутність з композитним ключем, не має власної бізнес-семантики поза зв’язком User-Achievement.

## 3.1.6. Доменні сервіси та контракти портів

В пакеті `service` розташовано 5 доменних сервісів, кожен з яких є реалізацією *вхідного порту* у термінах гексагональної архітектури:

| Сервіс | Призначення | Транзакційність |
|---|---|---|
| `AuthService` | реєстрація, логін, видача JWT | write |
| `CheckInService` | створення чек-іну, виборка за діапазоном | write |
| `StreakService` | обчислення серії та днів від quit-date | read-only |
| `CravingService` | створення запису потягу, агрегати | mixed |
| `AchievementService` | оцінка нарахування, список з прогресом | write |

**Принцип контракту.** Кожен публічний метод сервісу приймає **доменні об’єкти** (`User`, `LocalDate`, enum `Status`), а не DTO веб-шару. Це дозволяє Telegram-боту викликати ті ж самі сервіси без проміжного маперування. Приклад — підпис `CheckInService.submit(User user, LocalDate date, Status status, String note)`.

**Транзакційні межі.** Анотація `@Transactional` накладається на сервіси (не на репозиторії), що відповідає рекомендації Spring Reference [3]. Read-only методи мають `@Transactional(readOnly = true)` для оптимізації Hibernate (skip dirty checking).

## 3.1.7. Шар безпеки

Безпеку реалізовано трьома компонентами в пакеті `security`: `SecurityConfig`, `JwtAuthFilter`, `JwtService`.

**`SecurityConfig` — декларативна політика доступу:**

```java
@Bean
public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/auth/**", "/actuator/health").permitAll()
            .requestMatchers("/api/admin/**").hasRole("ADMIN")
            .anyRequest().authenticated())
        .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
}
```

Конкретні рішення в коді й їх обґрунтування:
- `csrf().disable()` — CSRF-захист не потрібен для stateless JWT-API (атака CSRF спирається на cookie-сесії; токен у заголовку Authorization не доступний крос-сайту).
- `SessionCreationPolicy.STATELESS` — Spring не створює `HttpSession`; це є технічним підтвердженням NFR-5 (горизонтальне масштабування без sticky-session).
- Правило `"/api/auth/**" permitAll()` — реєстрація і логін без токена.
- `"/actuator/health" permitAll()` — для healthchecks Render/Fly.io.
- `"/api/admin/**" hasRole("ADMIN")` — рольовий захист на рівні URL; додатково через `@PreAuthorize` на конкретних методах за потреби.
- `anyRequest().authenticated()` — реалізує принцип «deny by default» з OWASP A01 [4].

**`JwtAuthFilter` — встановлення SecurityContext:** фільтр виконує `Authorization: Bearer <token>` → `Claims` → `User` (через `UserRepository.findByEmail`) → `UsernamePasswordAuthenticationToken` з ролю `ROLE_USER` або `ROLE_ADMIN`. Якщо токен невалідний (`JwtException`) — `SecurityContextHolder.clearContext()`, тобто request йде далі як неавтентифікований і буде відхилений правилами `authorizeHttpRequests`.

**`JwtService` — підпис і парсинг:** використовує JJWT 0.12.x API (`Jwts.builder().subject(...).claim(...).signWith(key).compact()`); ключ — HMAC-SHA256, формується з конфігурованого секрету через `Keys.hmacShaKeyFor(...)`. Payload містить: `sub` (email), `uid` (id), `role`, `iat`, `exp`. Час життя — 60 хв (`app.jwt.expiration-minutes: 60`).

**Принципи безпеки за OWASP ASVS 4.0 [5]:**
- V2 Authentication: BCrypt cost 10, JWT 60 хв.
- V3 Session Management: stateless, без httpOnly cookies.
- V4 Access Control: deny by default, ролевий контроль.
- V9 Communication: HTTPS обов’язковий у production (термінується на рівні Render/Fly.io проксі).

## 3.1.8. Діаграма послідовності — UC-02 «Щоденний чек-ін через Web»

Послідовність викликів від UI до БД для основного сценарію використання:

```
User      SPA (React)     CheckInController     CheckInService     CheckInRepository    AchievementService
 │             │                  │                    │                  │                     │
 │ click ────►│                  │                    │                    │                     │
 │             │ POST /api/check-ins                  │                    │                     │
 │             │  {date, status: CLEAN}                │                    │                     │
 │             │─────────────────►│                    │                    │                     │
 │             │  (header: Authorization: Bearer …)    │                    │                     │
 │             │                  │ submit(user, ...) │                    │                     │
 │             │                  │───────────────────►│                    │                     │
 │             │                  │                    │ save(checkIn)     │                     │
 │             │                  │                    │───────────────────►│                     │
 │             │                  │                    │◄───────────────────│                     │
 │             │                  │                    │ evaluateForUser(user)                    │
 │             │                  │                    │─────────────────────────────────────────►│
 │             │                  │                    │                    findUnawarded(...)    │
 │             │                  │                    │                    save(UserAchievement) │
 │             │                  │                    │◄─────────────────────────────────────────│
 │             │                  │◄───────────────────│                                          │
 │             │  201 + CheckInDto │                                                              │
 │             │◄─────────────────│                                                              │
 │  toast +    │                                                                                   │
 │  оновл.     │                                                                                   │
 │  дашборду   │                                                                                   │
```

Ключові ноти:
- *JwtAuthFilter* виконується перед `CheckInController`, ін’єктить `User` у `@AuthenticationPrincipal`.
- *AchievementService.evaluateForUser* викликається всередині тієї ж транзакції, що й створення чек-іну (анотація `@Transactional` на `CheckInService.submit`).
- Якщо chek-ін уже існує (`UNIQUE (user_id, check_date)`) — Hibernate кидає `DataIntegrityViolationException`, що мапиться у HTTP 409 через `@ControllerAdvice`-обробник (`web.GlobalExceptionHandler`).

## 3.1.9. Діаграма послідовності — UC-04 «Прив’язка Telegram»

Сценарій унікальний тим, що в ньому беруть участь обидва канали — Web і Bot.

```
User-Web    SPA      UserController     UserService     Repo      User-Telegram     QuitVapeBot     UserService
 │           │            │                  │            │              │                │                │
 │ click     │            │                  │            │              │                │                │
 │ "link TG" │            │                  │            │              │                │                │
 │──────────►│            │                  │            │              │                │                │
 │ POST /api/users/me/telegram-link          │            │              │                │                │
 │           │────────────►│                  │            │              │                │                │
 │           │              issueLinkCode()  │            │              │                │                │
 │           │              ─────────────────►            │              │                │                │
 │           │                                save(code, userId)         │                │                │
 │           │                                ────────────►              │                │                │
 │           │              ◄──── code "Q7X4" ────────────               │                │                │
 │           │◄─── code ──│                                              │                │                │
 │  показано "Q7X4"        │                                              │                │                │
 │           │            │                                              │ /link Q7X4    │                │
 │           │            │                                              │──────────────►│                │
 │           │            │                                              │               │ linkByCode(...) │
 │           │            │                                              │               │ ───────────────►│
 │           │            │                                              │               │ save(chatId)    │
 │           │            │                                              │               │ ◄───────────────│
 │           │            │                                              │ "Прив’язано!" │                │
 │           │            │                                              │◄──────────────│                │
```

**Реалізаційні деталі:**
- Код прив’язки — UUID-фрагмент (4–6 символів), збережений в short-lived cache (`Caffeine` або in-memory `Map` з TTL 10 хв) у `UserService`. Це навмисне рішення *проти* окремої таблиці БД, оскільки коди ефемерні й їх не потрібно персистити.
- `telegramChatId` колонка `app_user.telegram_chat_id` (вже в схемі `V1__init.sql`) приймає значення `Update.getMessage().getChatId()` з API.
- Після прив’язки бот має право надсилати повідомлення цьому користувачеві (Telegram забороняє надсилання ботом, доки користувач сам не написав боту першим).

## 3.1.10. Архітектура клієнта (SPA)

SPA побудовано у класичній стороні React-додатків з функціональними компонентами і хуками; стейт-менеджер — Zustand (ADR-012). Структура `frontend/src`:

```
src/
├─ api/
│  └─ client.ts         ── axios instance з інтерсептором JWT
├─ components/
│  └─ Layout.tsx        ── загальна навігація, посилання маршрутів
├─ pages/
│  ├─ Login.tsx
│  ├─ Dashboard.tsx     ── картки днів/грошей/серії; календар чек-інів
│  ├─ CravingLog.tsx    ── журнал потягів
│  ├─ Stats.tsx         ── графіки Recharts
│  ├─ Achievements.tsx  ── список 8 бейджів
│  └─ Profile.tsx       ── профіль, прив’язка Telegram
├─ store/
│  └─ auth.ts           ── Zustand store: { token, user, login, logout }
├─ App.tsx              ── react-router-dom Routes
└─ main.tsx
```

**Маршрутизація і захист маршрутів.** У `App.tsx` визначено публічний маршрут `/login` і приватні `/dashboard`, `/cravings`, `/stats`, `/achievements`, `/profile`. Приватні маршрути обгорнуто в `<ProtectedRoute>`-компонент, який перевіряє `useAuthStore(s => s.token)` і у разі відсутності — редиректить на `/login` через `<Navigate replace />`.

**Контракт з бекендом.** Усі DTO бекенда (java-`record`) дзеркально описані в TypeScript-типах у `src/api/types.ts`. Це ручне дублювання — компроміс для дипломного проєкту; у production-варіанті природним наступним кроком є генерація типів з OpenAPI-схеми (`openapi-typescript`).

## 3.1.11. Розгортання — Deployment view

```
   GitHub repo ────► GitHub Actions (CI)
        │                  │
        │           ┌──────┴──────┐
        │           │             │
        │     mvn verify    npm run build
        │      (Java 21)    (Vite static)
        │           │             │
        │           ▼             ▼
        │     docker build      Push static
        │     -t backend         to CDN /
        │           │            Render static site
        │           ▼
        │    Render web service
        │     (1 instance)
        │           │
        │           ▼
        │  PostgreSQL on Render
        │  (managed instance, daily backups)
        │
        └─► docs.thesis (pandoc — для роботи у docx)
```

**Конфігурація через змінні середовища** (NFR-28 — installability):
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` — реквізити Postgres;
- `JWT_SECRET` — секрет токенів (з GitHub Secrets → Render env vars);
- `TG_BOT_USERNAME`, `TG_BOT_TOKEN` — токен бота від `@BotFather`.

Локальні дефолти (для розробки) задані в `application.yml` з нотацією `${ENV_VAR:default}`, що дозволяє запускати застосунок без проблем у dev-середовищі без секретів.

## 3.1.12. Якісні атрибути архітектури — як їх задовольняє рішення

Зведення архітектурних рішень з посиланнями на NFR з підрозділу 1.3:

| NFR | Архітектурне рішення |
|---|---|
| NFR-3 Performance | індекси `idx_check_in_user_date`, `idx_craving_user_time`; O(k)-алгоритм серії; readonly tx |
| NFR-5 Scalability | stateless JWT, відсутність HttpSession, single shared DB |
| NFR-13 Availability | health-check endpoint `/actuator/health`; managed PaaS auto-restart |
| NFR-14 Fault Tolerance | Telegram-бот ізольовано від REST (помилка `TelegramApiException` логується, не блокує REST) |
| NFR-15 Recoverability | щоденні бекапи Postgres на Render; Flyway-міграції відтворюють схему |
| NFR-16..21 Security | HTTPS, BCrypt, JWT HS256, deny-by-default Spring Security, OWASP ASVS V2/V3/V4/V9 |
| NFR-22 Modularity | пакетна структура domain/service/repository/web/telegram/security без циклів (ArchUnit) |
| NFR-23 Reusability | сервіси викликаються з двох адаптерів (web + Telegram) без дублювання |
| NFR-25 Modifiability | Flyway-міграції; нові поля — нова V*-міграція без зміни старих |
| NFR-28 Installability | docker compose up -d postgres + mvn spring-boot:run + npm run dev |

## 3.1.13. Висновки до підрозділу 3.1

1. Архітектурний опис побудовано за моделлю C4 Саймона Брауна на трьох рівнях деталізації — Context, Containers, Components, доповнено ER-діаграмою, діаграмами послідовностей і view розгортання.

2. На рівні контейнерів REST API і Telegram-бот живуть у тому ж JVM-процесі — це навмисне рішення, узгоджене з гексагональною архітектурою (підрозділ 2.1) і обмеженнями ресурсів дипломного проєкту.

3. Доменна модель формалізована як 5 агрегатів (User як корінь, CheckIn, Craving, Achievement як довідник, UserAchievement як асоціація) з інваріантами, які забезпечуються одночасно на рівнях БД (UNIQUE, CHECK, FK CASCADE) і застосункового коду (JPA, Bean Validation).

4. Шар безпеки реалізовано трьома компонентами (`SecurityConfig`, `JwtAuthFilter`, `JwtService`) у пакеті `security` з принципами OWASP ASVS 4.0: deny-by-default, stateless JWT, BCrypt, обов’язковий HTTPS у production.

5. Послідовності викликів для ключових use case-сценаріїв (UC-02 чек-ін, UC-04 прив’язка Telegram) показують, як гексагональна архітектура природньо підтримує два рівноправні канали взаємодії: один контроллер веб, один обробник Telegram-команди викликають однакові сервіси `CheckInService`, `UserService`.

6. Клієнтська архітектура SPA побудована на функціональних компонентах React 18, Zustand для стейту і React Router 6 для маршрутизації з захищеними маршрутами через `<ProtectedRoute>`-обгортку.

7. Розгортання організоване через GitHub Actions CI → Render/Fly.io з managed Postgres; конфігурація через змінні середовища відповідає 12-factor app patterns; локальний запуск — однією командою `docker compose + mvn + npm`.

8. Усі нефункціональні вимоги з підрозділу 1.3 (продуктивність, масштабованість, безпека, модульність, підтримуваність, інсталюваність) мають конкретне архітектурне рішення, документоване у зведеній таблиці 3.1.

---

## Використані у підрозділі 3.1 джерела

[1] Brown S. The C4 Model for Software Architecture. URL: https://c4model.com.

[2] Evans E. Domain-Driven Design: Tackling Complexity in the Heart of Software. Addison-Wesley, 2003. 560 p.

[3] Pivotal/VMware. Spring Framework Reference Documentation — Transaction Management Best Practices. URL: https://docs.spring.io/spring-framework/reference/data-access/transaction.html.

[4] OWASP Foundation. OWASP Top 10 — 2021: A01:2021-Broken Access Control. URL: https://owasp.org/Top10/A01_2021-Broken_Access_Control/.

[5] OWASP Foundation. OWASP Application Security Verification Standard (ASVS) v4.0.3. URL: https://owasp.org/www-project-application-security-verification-standard/.
