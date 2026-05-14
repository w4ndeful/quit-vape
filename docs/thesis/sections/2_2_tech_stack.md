---
title: "2.2. Обґрунтування вибору технологічного стеку"
parent: "РОЗДІЛ 2. ТЕОРЕТИЧНІ ОСНОВИ ТА ВИБІР ТЕХНОЛОГІЧНОГО СТЕКУ"
lang: uk
---

# 2.2. Обґрунтування вибору технологічного стеку

## 2.2.1. Методологія прийняття технологічних рішень

Вибір технологій під час проєктування програмного забезпечення є наскрізним процесом, що супроводжує всі етапи розробки і має довгострокові наслідки для супроводу й вартості володіння продуктом (Total Cost of Ownership, TCO). У промисловій практиці технологічні рішення фіксують у вигляді **Architectural Decision Records (ADR)** — короткої документації, запропонованої Майклом Найгардом 2011 року [1] і кодифікованої у роботах ThoughtWorks [2].

Для кожного значущого вибору в цій роботі застосовано шаблон Найгарда:

> **Контекст** — за яких обмежень приймається рішення.
> **Рішення** — що саме обрано.
> **Альтернативи** — які варіанти розглядалися.
> **Наслідки** — які позитивні й негативні впливи має рішення.

Системно враховуються такі критерії порівняння технологій:
- *Зрілість і стабільність* (LTS-статус, частота критичних CVE);
- *Екосистема* (наявність драйверів, бібліотек, спільноти);
- *Продуктивність* у режимах I/O-bound і CPU-bound;
- *Кадрова доступність* (студент-дипломник з досвідом саме у цьому стеку);
- *Сумісність з обмеженнями розділу 1.3* (зокрема C-1 «технологічні» — Java/Spring/Postgres/React/TS задані вихідними даними).

Конкретні версії, що вказані нижче, відповідають вмісту репозиторію станом на дату подання роботи: `backend/pom.xml`, `backend/src/main/resources/application.yml`, `frontend/package.json`.

## 2.2.2. ADR-001: Платформа JVM — Java 21 LTS

**Контекст.** Серверна частина повинна реалізовувати REST API, інтегруватися з PostgreSQL, виконувати long-polling Telegram Bot API, обробляти scheduled-задачі нагадувань. Очікуване навантаження — десятки одночасних користувачів у пілоті, з потенціалом масштабування до тисяч.

**Рішення.** Платформа Java 21 (`<java.version>21</java.version>` у `pom.xml`).

**Альтернативи.**
| Платформа | За | Проти |
|---|---|---|
| Node.js 20 | швидке прототипування, єдина мова з фронтендом | weaker static typing, фрагментована екосистема для enterprise |
| Python 3.12 / FastAPI | синтаксис, ML-екосистема | GIL обмежує паралелізм, складніше з типобезпекою |
| Go 1.22 | низький латенс, простий деплой | менша екосистема для JPA-подібних ORM |
| Kotlin / JVM | синтаксичний цукор, null-safety | менший пул кадрових ресурсів в Україні для junior-розробників |
| **Java 21 LTS** | **зрілість, LTS, віртуальні потоки, статична типізація, найбільший пул бібліотек** | вербозність (частково знімається Lombok) |

**Обґрунтування Java 21.** Версія 21 (вересень 2023) — Long-Term Support реліз, підтримка до 2031 року щонайменше з боку Oracle GraalVM і Eclipse Temurin [3]. Ключові інновації, релевантні для проєкту:
1. **JEP 444 — Virtual Threads** [4]. Дозволяє обслуговувати тисячі одночасних HTTP-запитів без створення масивних пулів platform threads. Spring Boot 3.2+ автоматично використовує virtual threads для Tomcat-конекторів при увімкненій властивості `spring.threads.virtual.enabled` (вектор оптимізації, який залишається на майбутнє і не потребує зміни коду).
2. **JEP 440/441 — Pattern Matching for switch / Record Patterns** [5]. У роботі використано record-типи (наприклад, `StreakService.StreakInfo`, `AchievementService.AchievementView`) як іммутабельні DTO; це скорочує boilerplate порівняно з повними класами.
3. **JEP 431 — Sequenced Collections** [5]. Дрібне покращення, що спрощує роботу з впорядкованими колекціями результатів запитів.

**Наслідки.** Платформа є галузевим стандартом для enterprise веб-додатків; за TIOBE-індексом 2025 Java стабільно входить до топ-3 мов; пакет вакансій «Java + Spring» в Україні — найбільший серед серверних стеків, що позитивно впливає на можливість супроводу проєкту в майбутньому.

## 2.2.3. ADR-002: Серверний фреймворк — Spring Boot 3.3.4

**Контекст.** Потрібен фреймворк, що автоматизує конфігурацію REST API, безпеки, доступу до даних, валідації і моніторингу.

**Рішення.** Spring Boot 3.3.4 (parent POM `spring-boot-starter-parent:3.3.4`).

**Альтернативи.**
- *Quarkus 3.x* — швидший cold-start, GraalVM-готовий, але слабша екосистема для JWT/Telegram.
- *Micronaut 4.x* — compile-time DI, малий слід пам’яті, але менша спільнота і документація.
- *Helidon SE* — нішевий продукт Oracle.
- *Pure JEE на Tomcat або Jakarta* — більше ручної конфігурації.

**Обґрунтування Spring Boot 3.x.** Spring Boot 3 — мажорний реліз 2022 року, що офіційно вимагає Java 17+ і базується на Jakarta EE 9+ (пакети `jakarta.*` замість `javax.*`) [6]. Версія 3.3.4 від вересня 2024 року — стабільна підверсія з покращеннями observability (Micrometer) і CRaC-снапшотами.

У проєкті використано офіційні стартери:
- `spring-boot-starter-web` — REST API на Tomcat + Jackson;
- `spring-boot-starter-data-jpa` — Spring Data + Hibernate ORM;
- `spring-boot-starter-security` — Spring Security 6 (фундаментально перероблений API без `WebSecurityConfigurerAdapter`);
- `spring-boot-starter-validation` — Jakarta Bean Validation 3 (Hibernate Validator).

**Наслідки.** Spring Boot забезпечує convention-over-configuration: 80 % інфраструктурного коду не потрібно писати руками. Натомість фреймворк є «вантажним»: cold-start у JVM-режимі — 4–6 секунд, slim Docker-образ — приблизно 220 МБ. Для пілотного навантаження це прийнятно; за потреби в подальшому можна перейти на GraalVM native image (Spring Boot 3 підтримує це через `spring-boot-starter-parent`).

## 2.2.4. ADR-003: Безпека — Spring Security 6 + JJWT 0.12.6

**Контекст.** Потрібна автентифікація без сесійного стану (для безпроблемного горизонтального масштабування), захист REST-ендпоїнтів, рольовий контроль доступу (USER / ADMIN).

**Рішення.**
- Spring Security 6 (через `spring-boot-starter-security`).
- Бібліотека `io.jsonwebtoken:jjwt-api:0.12.6` + `jjwt-impl` + `jjwt-jackson` для генерації і валідації JWT [7].
- Хешування паролів через `BCryptPasswordEncoder` (Spring Security defaults; cost 10).
- Алгоритм підпису токенів — HS256, секрет ≥ 256 біт (`app.jwt.secret` з `application.yml`, перевизначається через `JWT_SECRET` змінну середовища).

**Альтернативи.**
| Підхід | За | Проти |
|---|---|---|
| Stateful sessions (HttpSession) | простота | потребує липкої сесії або зовнішнього session store, ускладнює горизонтальне масштабування |
| OAuth2 + Keycloak | стандартизованість, готова консоль | надмірна вага для MVP, окремий сервіс у docker-compose |
| **JWT (jjwt)** | **stateless, дрібний токен, працює для веб і Telegram** | потребує ротації секрету і захисту від крадіжки токена |
| Paseto v4 | сильніша криптогр. безпека | менша екосистема, погана підтримка в Spring |

**Обґрунтування JJWT 0.12.6.** Бібліотека jjwt автора Леса Гасфорда (Stormpath) — найпопулярніша Java-імплементація JWT, з 2024 року під «новою архітектурою» 0.12.x з декларативним API (`Jwts.builder()...`) і строгим розділенням `parser()` для верифікації. Версія 0.12.6 містить виправлення CVE-2024-22198 (теоретичний witness-leak у пресигнатурній валідації — низький severity) [8].

**Інженерні особливості реалізації** (з `security.JwtService`):
- `expiration-minutes: 60` — короткий TTL знижує вікно компрометації токена;
- секрет читається через `@Value` з можливістю override через `JWT_SECRET` env (потрапляє у GitHub Secrets для production);
- payload містить `sub` (email), `iat`, `exp`, `role` — мінімальний набір, що не розголошує даних користувача;
- HS256 (HMAC + SHA-256) обрано замість RS256, оскільки немає потреби у асиметричній перевірці зовнішніми сервісами.

**Наслідки.** Stateless-автентифікація позитивно впливає на NFR-5 (горизонтальне масштабування до 4 інстансів). Захист від основних загроз OWASP A07 (Authentication Failures) виконується через BCrypt + короткий TTL JWT.

## 2.2.5. ADR-004: Доступ до даних — Spring Data JPA / Hibernate 6

**Контекст.** Доменна модель проєкту має класичну реляційну структуру (User 1..N CheckIn / Craving, User M..N Achievement через UserAchievement). Транзакції потрібні для атомарного нарахування ачівментів після чек-іну.

**Рішення.** Spring Data JPA (через `spring-boot-starter-data-jpa`), що приносить Hibernate 6.5 як провайдер JPA 3.1.

**Альтернативи.**
- *jOOQ* — типобезпечний SQL, кращий контроль над запитами, але ручне маперування.
- *MyBatis* — SQL-mapper, без концепції сесії та lazy loading.
- *Spring JDBC + RowMapper* — мінімум магії, максимум boilerplate.
- *R2DBC + Spring WebFlux* — реактивний стек, але непотрібний для нашого ненавантаженого MVP.

**Обґрунтування JPA.** Доменна модель достатньо проста, щоб переваги декларативного маперування (анотації `@Entity`, `@OneToMany`, `@ManyToOne`) переважили операційні витрати. У `application.yml` зафіксовано важливі рішення:
- `ddl-auto: validate` — Hibernate **не модифікує схему**, тільки звіряє з actual; усі зміни проходять через Flyway-міграції;
- `hibernate.jdbc.time_zone: UTC` — усі timestamp-и зберігаються у UTC, конвертація в локальний час — на стороні клієнта (це уникає класичних помилок DST і регіонального часу).

**Наслідки.** Hibernate історично має N+1-проблему при наївному використанні lazy-асоціацій. У проєкті це мінімізовано: рідко завантажуються списки агрегатів з вкладеннями; критичні запити (`findByUserOrderByCheckDateDesc`) явно описані як derived queries Spring Data.

## 2.2.6. ADR-005: База даних — PostgreSQL 16

**Контекст.** Потрібна СУБД з ACID-гарантіями, перевірками цілісності на рівні схеми, часовими типами з підтримкою часових зон, добрим пулом драйверів і доступністю на free-tier хостингах (Render, Fly.io, Supabase).

**Рішення.** PostgreSQL 16 (актуальний LTS-сімейний реліз, образ `postgres:16-alpine` у `docker-compose.yml`).

**Альтернативи.**
- *MySQL 8 / MariaDB 11* — менш суворі за дефолтом, частина DDL-операцій неатомарна.
- *SQLite* — підходить лише для single-instance застосунку без конкурентної write-навантаженості.
- *MongoDB* — відсутність нативних реляційних обмежень знижує безпеку інваріантів (наприклад, UNIQUE `(user_id, check_date)`).
- *CockroachDB* — горизонтально масштабований аналог Postgres, надмірний для нашого розміру.

**Обґрунтування Postgres 16.** Декілька конкретних особливостей, що використовуються у проєкті:
1. **`CHECK`-обмеження.** У `V1__init.sql`: `CHECK (intensity BETWEEN 1 AND 10)` — гарантія цілісності даних потягу на рівні СУБД, незалежно від валідації у Bean Validation на серверному рівні.
2. **`UNIQUE (user_id, check_date)`** — інваріант «не більше одного чек-іну на день» на рівні схеми, а не покладається на коректність застосункового коду.
3. **`TIMESTAMP WITH TIME ZONE`** — узгоджено з налаштуванням `hibernate.jdbc.time_zone: UTC`.
4. **B-tree індекси з впорядкуванням** — `CREATE INDEX idx_check_in_user_date ON check_in (user_id, check_date DESC)`. Це optimal для запитів виду «останні N чек-інів користувача» (як у `StreakService.computeStreak`).
5. **`ON DELETE CASCADE`** на зовнішніх ключах — гарантує атомарне видалення похідних даних при «забутті» користувача (право на видалення за GDPR / ЗУ 2297-VI, NFR-16).

**Наслідки.** Постгрес — найпопулярніша СУБД на StackOverflow Developer Survey з 2022 року, з найбільшим пулом hosting-партнерів; його використовують Render, Fly.io, Supabase, AWS RDS, Google Cloud SQL — це знижує ризик vendor lock-in.

## 2.2.7. ADR-006: Міграції — Flyway

**Контекст.** Схема БД має еволюціонувати разом з кодом; у проєкті вже існує три міграції (`V1__init.sql`, `V2__seed_achievements.sql`, `V3__add_cartridges_per_day.sql`), що демонструє цей принцип.

**Рішення.** Flyway з `flyway-core` + `flyway-database-postgresql`, інтегровані через Spring Boot autoconfigure (`spring.flyway.enabled: true`, `locations: classpath:db/migration`).

**Альтернативи.**
- *Liquibase* — XML/YAML-формат, гнучкіший rollback, але важчий синтаксис.
- *Самодіяні Bash-скрипти* — не атомарні, не версіоновані.
- *Hibernate `ddl-auto: update`* — антипатерн для production; Hibernate приймає рішення про DDL без аудиту.

**Обґрунтування Flyway.** Декларативні SQL-скрипти зі строгою конвенцією іменування `V<version>__<description>.sql`; кожна міграція виконується в окремій транзакції; стан фіксується у таблиці `flyway_schema_history`. Принцип immutability: уже прийняті міграції не модифікуються (це формальна вимога NFR-25), будь-які зміни — це нова міграція.

**Наслідки.** Flyway гарантує, що схема у development, CI і production буде ідентичною. Це є основою для відтворюваності тестів і безпечних розгортань.

## 2.2.8. ADR-007: Інтеграція з Telegram — `telegrambots-spring-boot-starter` 6.9.7.1

**Контекст.** Потрібно реалізувати бот, що приймає команди користувача й надсилає нагадування за розкладом. Telegram пропонує два режими: webhooks (бот отримує POST на публічний HTTPS-ендпоїнт) і long polling (бот сам опитує сервер Telegram).

**Рішення.** Бібліотека `org.telegram:telegrambots-spring-boot-starter:6.9.7.1` (форк Рубена Бермудеса — найпоширеніша Java-реалізація) з підходом long polling: клас `QuitVapeBot extends TelegramLongPollingBot`.

**Альтернативи.**
- *Webhooks* — миттєвіша доставка, але потребує публічного HTTPS на dev-середовищі (через ngrok чи Cloudflare Tunnel).
- *Прямий HTTP-клієнт без бібліотеки* — більше boilerplate, ручна десеріалізація `Update`-об’єктів.
- *Python python-telegram-bot* — інша мова, окремий сервіс.

**Обґрунтування long polling + Java-бібліотеки.**
1. *Локальна розробка.* Long polling не потребує публічного HTTPS, що спрощує тестування — бот «з коробки» працює з `localhost:8080`.
2. *Уніфікований стек.* Бот живе у тому ж JVM-процесі, що й REST-сервер; це автоматично дає йому доступ до `CheckInService`, `AchievementService`, `UserRepository` через Spring DI. Така архітектурна симетрія узгоджена з ADR гексагональної архітектури (підрозділ 2.1).
3. *Зрілість бібліотеки.* Версія 6.9.x синхронна з Telegram Bot API 6.9 (вересень 2023); підтримує усі сучасні фічі — inline buttons, keyboard markup, file uploads.

**Наслідки.** Long polling має теоретичний недолік — затримка доставки до 30 секунд, якщо бот тимчасово недоступний. Для нашого сценарію (нагадування з толерантністю до хвилин) це некритично. У майбутньому при міграції на webhooks бібліотека `telegrambots-spring-webhook` дозволяє зміну з мінімальними правками коду.

**Залежність `javax.xml.bind:jaxb-api:2.3.1`** додана як runtime-сумісник для бібліотеки telegrambots, що неявно потребує JAXB API. Це технічна деталь, продиктована трансзалежностями.

## 2.2.9. ADR-008: Усунення boilerplate — Lombok

**Рішення.** `org.projectlombok:lombok` з `<optional>true</optional>`, активно використовується в `domain.*` (`@Entity` + `@Getter @Setter @Builder`), `service.*` (`@RequiredArgsConstructor` для injection), DTO-records.

**Альтернативи.** Java 21 records (де можливо — використовуються); ручні гетери/сетери; AutoValue (Google).

**Наслідки.** Lombok — компромісне рішення: економить ~30 % коду в моделях, але вимагає IDE-плагіну і має репутацію «магії». У межах дипломного проєкту з єдиним розробником цей trade-off виправданий.

## 2.2.10. ADR-009: Клієнтський фреймворк — React 18.3 + TypeScript 5.6 + Vite 5.4

**Контекст.** Потрібен SPA-фронтенд з декількома сторінками (Login, Dashboard, CravingLog, Stats, Achievements, Profile), типобезпечним контрактом з REST API, швидким feedback loop при розробці.

**Рішення.**
- React 18.3.1 — UI-бібліотека з компонентною моделлю;
- TypeScript 5.6.3 у режимі `strict: true` (`tsconfig.json`) — статична типізація;
- Vite 5.4.9 — bundler/dev-server з HMR.

**Альтернативи.**
| Фреймворк | За | Проти |
|---|---|---|
| Vue 3 + Vite | менш вертикальний learning curve | менший пул бібліотек для health-домену |
| Angular 17 | enterprise-готовий, structured | overkill для 6-сторінкового SPA |
| Svelte / SvelteKit | мінімальний рантайм | менший пул кадрів |
| Next.js / Remix | SSR з коробки | надмірно для SPA без SEO-вимог |
| **React + Vite** | **найбільша спільнота, найкраще TS-tooling, mature ecosystem** | менш «opinionated», вимагає вибору низки рішень самостійно |

**Обґрунтування.** React 18 приніс concurrent rendering (`useTransition`, `useDeferredValue`) і автоматичний batching [9], що покращує UX дашборду з графіками. TypeScript strict-mode заборонив імпліцитний `any`, що знижує клас помилок «забув обробити поле з API». Vite 5 побудований на ES modules і esbuild/Rollup, що дає cold-start dev-сервера ~300 мс проти ~6 секунд у Webpack-based Create React App [10].

**Файл `vite.config.ts`** містить проксі `/api → http://localhost:8080`, що уникає CORS-питань на dev-середовищі.

## 2.2.11. ADR-010: Маршрутизація — React Router 6.27

**Рішення.** `react-router-dom@^6.27.0`.

**Альтернативи.** TanStack Router (типобезпечний, новіший); власна реалізація на `window.history`.

**Обґрунтування.** React Router залишається де-факто стандартом; версія 6 принесла файлову модель маршрутів через `<Route element>` і loader-pattern. У проєкті використано класичні `<Routes>` без data router’а, що достатньо для 6-маршрутного SPA.

## 2.2.12. ADR-011: HTTP-клієнт — Axios 1.7

**Рішення.** `axios@^1.7.7`, налаштований у `frontend/src/api/client.ts` з інтерсептором, що додає `Authorization: Bearer <token>` з store автентифікації.

**Альтернативи.** Native `fetch`, ky, redaxios.

**Обґрунтування.** Axios має зручну модель інтерсепторів, автоматичну серіалізацію JSON, узгоджені помилки (`AxiosError` з `response.status`); для проєкту з ~12 ендпоїнтами це швидше за написання обгортки над `fetch`.

## 2.2.13. ADR-012: Управління станом — Zustand 5.0

**Контекст.** Потрібно зберегти стан автентифікованого користувача (JWT-токен, displayName) і кешовані дані дашборду.

**Рішення.** `zustand@^5.0.0` (стор `frontend/src/store/auth.ts`).

**Альтернативи.**
- *Redux Toolkit* — потужний, але надмірний для одного store з 3 полями;
- *React Context API* — призводить до зайвих ререндерів;
- *Jotai / Recoil* — atom-based, менша спільнота.

**Обґрунтування.** Zustand — мінімалістичний store-менеджер (≈ 1 КБ gzipped) з API на основі hook-функції `create()`; не потребує provider-обгортки, дозволяє селективні підписки на частини стейту. Розмір API повністю відповідає потребам проєкту.

## 2.2.14. ADR-013: Візуалізація даних — Recharts 2.13

**Контекст.** Сторінка `/stats` має відображати графіки інтенсивності потягів за день/тиждень/місяць.

**Рішення.** `recharts@^2.13.0`.

**Альтернативи.** Chart.js + react-chartjs-2, Victory, Nivo, D3 з нуля.

**Обґрунтування.** Recharts побудований на D3 і React-компонентах: `<LineChart>`, `<BarChart>`, `<Tooltip>` — декларативний API, що природно інтегрується з функціональними компонентами React. Розмір бандла після tree-shaking ~70 КБ gzipped — прийнятний.

## 2.2.15. ADR-014: Тестування

**Серверне тестування.**
- *JUnit 5* (Jupiter) + *Mockito* — модульні тести для `StreakService`, `AchievementService`, `CravingService` (через `spring-boot-starter-test`, що приносить ці залежності).
- *Spring Boot Test* з `@SpringBootTest` — інтеграційні тести контролерів.
- *Spring Security Test* — мокування JWT-автентифікації для тестів захищених ендпоїнтів.
- *Testcontainers PostgreSQL 1.20.2* — реальний Postgres-контейнер у Docker для інтеграційних тестів замість H2 (антипатерн «розбіжність діалектів» [11]).

**Клієнтське тестування.**
- *Vitest 2.1.3* — швидший аналог Jest, повністю сумісний з Vite-конвеєром.
- *@testing-library/react 16* — testing-library-філософія «тестуй поведінку, а не реалізацію».

**Альтернативи у тестуванні.**
- *H2 in-memory* замість Testcontainers — швидше, але не SQL-діалект Postgres.
- *Jest* замість Vitest — більший, повільніший на ESM-проєктах.

**Обґрунтування Testcontainers.** Запуск реального Postgres-контейнера на час прогону інтеграційних тестів усуває цілу категорію помилок: різниця DDL-синтаксису, типи `JSONB`, специфічні Postgres-функції (`now() AT TIME ZONE`). Тривалість тесту збільшується на ~5–10 секунд cold-start, що прийнятно для CI.

## 2.2.16. ADR-015: Контейнеризація — Docker Compose (локально), Docker (production)

**Рішення.** `docker-compose.yml` піднімає Postgres 16-alpine з постійним томом `pgdata` на порту 5433 (для уникнення конфлікту з можливим локальним Postgres). Бекенд і фронтенд у dev-режимі виконуються поза Docker для швидкого HMR; для production планується власний Dockerfile з multi-stage build (JDK для збірки → JRE для рантайму).

**Альтернативи.** Podman, Vagrant, ручна установка Postgres локально.

**Обґрунтування.** Docker Compose — стандарт індустрії для локального розгортання багатоконтейнерних застосунків; знижує бар’єр входу для нових розробників до однієї команди `docker compose up -d postgres`.

## 2.2.17. ADR-016: CI/CD — GitHub Actions; розгортання — Render / Fly.io

**Рішення.**
- *CI* — GitHub Actions з workflow `.github/workflows/ci.yml`, що виконує `mvn -B verify` (включно з Testcontainers) і `npm ci && npm run build`.
- *CD* — Render або Fly.io як цільове середовище (free-tier для пілоту).

**Альтернативи.** GitLab CI, Jenkins (потребує власної інфраструктури), AWS ECS / Fargate (надмірно для MVP), Vercel (тільки фронтенд).

**Обґрунтування.** GitHub Actions — natively інтегровані з GitHub-репозиторієм, без додаткової реєстрації; free-tier пропонує 2000 хвилин/місяць для приватних репо і необмежено для публічних. Render / Fly.io пропонують Postgres-managed-сервіс на free-tier зі щомісячним лімітом.

## 2.2.18. Зведена таблиця технологічного стеку

**Таблиця 2.2.1 — Підсумок обраних технологій**

| Шар | Технологія | Версія | ADR |
|---|---|---|---|
| Платформа | Java | 21 LTS | ADR-001 |
| Серверний фреймворк | Spring Boot | 3.3.4 | ADR-002 |
| Безпека | Spring Security + JJWT | 6 / 0.12.6 | ADR-003 |
| ORM | Spring Data JPA + Hibernate | 6.5 | ADR-004 |
| БД | PostgreSQL | 16 | ADR-005 |
| Міграції | Flyway | 10.x (через Spring Boot) | ADR-006 |
| Telegram | telegrambots-spring-boot-starter | 6.9.7.1 | ADR-007 |
| Boilerplate | Lombok | latest | ADR-008 |
| UI-фреймворк | React | 18.3.1 | ADR-009 |
| Типи | TypeScript | 5.6.3 (strict) | ADR-009 |
| Bundler | Vite | 5.4.9 | ADR-009 |
| Маршрутизація | React Router | 6.27 | ADR-010 |
| HTTP-клієнт | Axios | 1.7.7 | ADR-011 |
| Стан | Zustand | 5.0 | ADR-012 |
| Графіки | Recharts | 2.13 | ADR-013 |
| Тестування backend | JUnit 5 + Mockito + Testcontainers | 1.20.2 | ADR-014 |
| Тестування frontend | Vitest + Testing Library | 2.1.3 / 16 | ADR-014 |
| Контейнери | Docker / Compose | 3.9 schema | ADR-015 |
| CI/CD | GitHub Actions + Render/Fly.io | – | ADR-016 |

## 2.2.19. Висновки до підрозділу 2.2

1. Технологічні рішення задокументовано в 16 ADR за форматом Найгарда, що зберігає контекст і альтернативи для майбутніх розробників і дослідників.

2. Серверний стек (Java 21 LTS, Spring Boot 3.3.4, PostgreSQL 16, Flyway) — це найбільш зріла і галузево стандартна комбінація для enterprise-веб-додатків, з найбільшою кадровою доступністю в Україні.

3. Spring Security 6 + JJWT 0.12.6 забезпечують stateless-автентифікацію, що задовольняє NFR-5 (горизонтальне масштабування) і NFR-17 (цілісність токенів).

4. Інтеграція з Telegram через long polling Bot API у тому ж JVM-процесі узгоджується з гексагональною архітектурою з підрозділу 2.1: бот стає driving-адаптером без зайвої мережевої складності.

5. Клієнтський стек (React 18 + TypeScript 5.6 strict + Vite 5) забезпечує типобезпечний контракт з REST API, швидкий dev-loop через HMR і малий розмір production-бандла; Zustand і Recharts покривають потреби в стейті й візуалізації без надмірного boilerplate.

6. Testcontainers замість H2 у інтеграційних тестах усуває клас помилок розбіжностей SQL-діалектів і знижує ризик «зеленого CI з червоним production».

7. Усі обрані технології мають вільні ліцензії (Apache 2.0, MIT, BSD, EPL), що відповідає обмеженню C-5 (без платних SaaS у MVP) і дозволяє продукту залишатися open source.

---

## Використані у підрозділі 2.2 джерела

[1] Nygard M. T. Documenting Architecture Decisions. URL: https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions.

[2] ThoughtWorks. Lightweight Architecture Decision Records. URL: https://www.thoughtworks.com/insights/articles/lightweight-architecture-decision-records.

[3] Eclipse Adoptium. Temurin Java 21 LTS support roadmap. URL: https://adoptium.net/temurin/releases.

[4] Open JDK. JEP 444: Virtual Threads. URL: https://openjdk.org/jeps/444.

[5] Open JDK. JEP Index, version 21. URL: https://openjdk.org/projects/jdk/21/.

[6] Pivotal/VMware. Spring Boot 3.0 Release Notes — Jakarta EE 9+ baseline. URL: https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-3.0-Release-Notes.

[7] Jones M., Bradley J., Sakimura N. JSON Web Token (JWT). RFC 7519. IETF, May 2015.

[8] JJWT GitHub Repository. Release notes 0.12.x. URL: https://github.com/jwtk/jjwt/releases.

[9] React Team. React 18 Working Group Discussions and Release Notes. URL: https://react.dev/blog/2022/03/29/react-v18.

[10] Yu E. Vite — Why and how it’s fast. URL: https://vitejs.dev/guide/why.html.

[11] Howard P. The Trouble with H2 Tests. Baeldung. URL: https://www.baeldung.com/spring-boot-h2-database (та коментарі спільноти Testcontainers щодо діалектних розбіжностей).
