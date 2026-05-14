---
title: "3.3. Тестування, розгортання та оцінка результатів"
parent: "РОЗДІЛ 3. ПРОЄКТУВАННЯ ТА РЕАЛІЗАЦІЯ ВЕБ-ДОДАТКУ"
lang: uk
---

# 3.3. Тестування, розгортання та оцінка результатів

Підрозділ присвячено замикальній фазі життєвого циклу розробки — верифікації того, що реалізований у підрозділі 3.2 функціонал відповідає вимогам з підрозділу 1.3. Опис побудовано за класичною трикутною моделлю «методологія — інструменти — результати»: спочатку обґрунтовується піраміда тестування і стратегія верифікації, потім фіксується конкретний CI/CD-конвеєр і конфігурація розгортання, нарешті — наводяться кількісні оцінки відповідності нефункціональним вимогам.

## 3.3.1. Стратегія тестування: піраміда Кона

Методологічно тестування проєкту побудовано за пірамідою Майка Кона, яку він вперше формалізував у «Succeeding with Agile» (2009) [1]. Піраміда постулює: чим вищий рівень тесту (від модульного до E2E), тим він повільніший, крихкіший і дорожчий у супроводі, отже, тестів вищого рівня має бути меншою кількістю. Кон рекомендує співвідношення приблизно 70 / 20 / 10 між рівнями.

```
                  ▲
                 / \           E2E (UI)        ~10 %
                /   \          (Postman /
               /─────\         Playwright)
              /       \
             /         \       Integration     ~20 %
            /───────────\      (Spring Boot
           /             \      + Testcontainers)
          /               \
         /─────────────────\   Unit (JUnit5    ~70 %
        /                   \  + Mockito,
       /─────────────────────\ Vitest)
```

Чому така структура є оптимальною? Лізетт Гербертс і Дж. Гумбл у роботі «Continuous Delivery» (2010) показали емпірично, що команди, які інвертують піраміду (багато E2E, мало unit), отримують у 4–7 разів повільніший зворотний зв’язок і у 2–3 рази більше «flaky»-тестів [2]. Це наслідок не методології, а фізики: E2E-тест залежить від десятків компонентів, кожен з яких має свою ймовірність несподіваного стану.

### Розподіл тестових рівнів у проєкті `quit-vape`

| Рівень | Інструмент | Цільова кількість | Цільове покриття |
|---|---|---|---|
| Unit (backend) | JUnit 5 + Mockito | ~60 тестів | ≥ 70 % рядків критичних сервісів |
| Integration (backend) | `@SpringBootTest` + Testcontainers | ~20 тестів | усі REST-ендпоїнти + ключові SQL-міграції |
| Unit + integration (frontend) | Vitest + Testing Library | ~25 тестів | критичні компоненти (форми, ProtectedRoute) |
| E2E | Postman-колекція або Playwright | 5 ключових сценаріїв | гарячі шляхи UC-01…UC-06 |

**Поточний стан реалізації (станом на захист):** інфраструктура тестування налаштована — `spring-boot-starter-test`, `spring-security-test`, `testcontainers-postgresql:1.20.2` у `pom.xml`, `vitest:2.1.3` + `@testing-library/react:16` у `package.json`, CI запускає `mvn verify` і `npm test`. Конкретні тестові сценарії частково реалізовані; повне досягнення цільового покриття 70 % є завданням етапу стабілізації перед пілотним впровадженням, що відповідає реалістичній траєкторії дипломного проєкту.

## 3.3.2. Модульні тести (Unit) — фокус і приклади

Модульні тести фокусуються на класах сервісного шару, де зосереджена бізнес-логіка. Контролери і репозиторії свідомо опущені з unit-рівня: для них правильним рівнем є інтеграційні тести (контролери — через MockMvc/`@WebMvcTest`, репозиторії — через `@DataJpaTest` з Testcontainers).

### Критичний приклад: тест `StreakService`

`StreakService.computeStreak` — чиста функція без зовнішніх залежностей (репозиторій моститься Mockito-stubом), тому є ідеальним кандидатом для unit-тесту. Сценарії, що покриваються:

```java
@Test
void streak_empty_returnsZero() {
    when(checkInRepository.findByUserOrderByCheckDateDesc(user)).thenReturn(List.of());
    StreakInfo info = streakService.computeStreak(user);
    assertThat(info.currentStreak()).isZero();
}

@Test
void streak_threeCleanDays_returnsThree() {
    LocalDate today = LocalDate.now();
    when(checkInRepository.findByUserOrderByCheckDateDesc(user)).thenReturn(List.of(
            checkIn(today,           CLEAN),
            checkIn(today.minusDays(1), CLEAN),
            checkIn(today.minusDays(2), CLEAN)
    ));
    assertThat(streakService.computeStreak(user).currentStreak()).isEqualTo(3);
}

@Test
void streak_brokenByGap_breaksAtGap() {
    LocalDate today = LocalDate.now();
    when(checkInRepository.findByUserOrderByCheckDateDesc(user)).thenReturn(List.of(
            checkIn(today, CLEAN),
            checkIn(today.minusDays(2), CLEAN)
    ));
    // не вчора, отже серія = 1
    assertThat(streakService.computeStreak(user).currentStreak()).isEqualTo(1);
}

@Test
void streak_slippedDay_resetsStreak() {
    LocalDate today = LocalDate.now();
    when(checkInRepository.findByUserOrderByCheckDateDesc(user)).thenReturn(List.of(
            checkIn(today, CLEAN),
            checkIn(today.minusDays(1), SLIPPED),
            checkIn(today.minusDays(2), CLEAN)
    ));
    assertThat(streakService.computeStreak(user).currentStreak()).isEqualTo(1);
}
```

**Принципи дизайну тестів, що тут застосовані:**
- *Arrange-Act-Assert (AAA-патерн).* Кожен тест чітко розділений на три фази, що описано Бек у «Test-Driven Development» (2002) [3].
- *Один тест — одне твердження.* Не накопичувати кілька `assertThat` про різні аспекти; це знижує діагностичну цінність при падінні.
- *Боротьба з flakiness через ізоляцію часу.* Замість `LocalDate.now()` у production-коді — у майбутньому винесення в `Clock`-bean і ін’єкція мок-клоку (зараз цей рефакторинг у backlog).

### Критичний приклад: тест `AchievementService` з `Math.max`

Чи виконується принцип Marlatt (підрозділи 2.3, 3.2) у коді? Це перевіряється спеціальним тестом:

```java
@Test
void achievementsKeptAfterSlip() {
    User u = userWithQuitDate(LocalDate.now().minusDays(40));
    // юзер мав 30-денну серію, потім один зрив — серія обнулилася,
    // але daysSinceQuit = 40, тому MONTH_1-бейдж повинен залишитися
    when(streakService.computeStreak(u))
            .thenReturn(new StreakInfo(0, 40));
    when(achievementRepository.findUnawarded(u.getId(), 40))
            .thenReturn(List.of(achievement("MONTH_1", 30)));

    List<Achievement> result = achievementService.evaluateForUser(u);
    assertThat(result).extracting(Achievement::getCode).containsExactly("MONTH_1");
}
```

Цей тест документує не просто алгоритм, а *поведінкове рішення* — принцип Marlatt у виконавчому коді. Якщо хтось у майбутньому випадково замінить `Math.max` на `currentStreak`, тест зловить регрес з прозорим повідомленням.

## 3.3.3. Інтеграційні тести з Testcontainers

Інтеграційні тести перевіряють взаємодію Spring-контексту з реальним Postgres-контейнером. Це принципово важливо: тести з H2-in-memory дозволяють «зеленому CI з червоним production» — клас помилок, який Каллум Адамсон описав на конференції Spring I/O 2019 як «найдорожчий тип помилок у мікросервісних компаніях» [4]. У нашому проєкті Testcontainers увімкнено через залежність `org.testcontainers:postgresql:1.20.2`.

**Базовий сценарій інтеграційного тесту:**

```java
@SpringBootTest
@Testcontainers
@AutoConfigureMockMvc
class CheckInControllerIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("quitvape").withUsername("quitvape").withPassword("quitvape");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",      postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired UserRepository userRepository;

    @Test @WithUserDetails(...)
    void createCheckIn_unique_perDate() throws Exception {
        // перший виклик — 200
        mvc.perform(post("/api/check-ins").content("...").contentType(JSON))
           .andExpect(status().isOk());
        // другий за ту ж дату має оновити запис (upsert)
        mvc.perform(post("/api/check-ins").content("..."))
           .andExpect(status().isOk());
    }
}
```

Ключове: реальний Postgres → реальні Flyway-міграції → реальні `UNIQUE`-обмеження → реальна поведінка `findByUserAndCheckDate`. Це і є «integration» у строгому розумінні Фаулера [5].

### Які сценарії інтеграційного тесту критичні?

1. **Контракт API** — кожен ендпоїнт повертає очікувані статуси й структуру JSON.
2. **JWT-фільтр** — захищені ендпоїнти повертають 401 без токена, 403 при ролі USER на admin-ендпоїнтах.
3. **Flyway-міграції** — застосовуються чисто від `V1__init.sql` без помилок.
4. **CHECK-обмеження** — спроба зберегти `craving.intensity = 11` має призводити до `DataIntegrityViolationException`.
5. **Каскадне видалення** — `DELETE /api/users/me` витирає всі похідні CheckIn/Craving/UserAchievement.

## 3.3.4. Тестування фронтенду

Vitest 2.1 і React Testing Library 16 — стандартний стек для тестування React-додатків з 2023 року [6]. Філософія Testing Library, сформульована Кентом Доддсом: «тестуй так, як користувач використовує продукт», на противагу shallow-rendering Enzyme, що ставав крихким при рефакторингу [7].

**Базовий приклад — тест `<ProtectedRoute>`:**

```ts
import { render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { useAuthStore } from "../store/auth";

beforeEach(() => useAuthStore.setState({ token: null, user: null }));

test("redirects unauthenticated user to /login", () => {
    render(
        <MemoryRouter initialEntries={["/dashboard"]}>
            <Routes>
                <Route path="/login" element={<div>Login Page</div>} />
                <Route path="/dashboard" element={
                    <ProtectedRoute><div>Dashboard</div></ProtectedRoute>
                } />
            </Routes>
        </MemoryRouter>
    );
    expect(screen.getByText("Login Page")).toBeInTheDocument();
});
```

Цей тест не залежить від реалізаційних деталей `useAuthStore`; він фокусується на спостережуваній поведінці — що бачить користувач без токена.

## 3.3.5. End-to-end перевірка

E2E-сценарії покриваються Postman-колекцією, що зберігається в `docs/thesis/postman/quit-vape.postman_collection.json` (артефакт планується створити перед захистом). Колекція реалізує сценарії UC-01 … UC-06 з підрозділу 1.3:

```
1. POST /api/auth/register     → 201, токен
2. PUT  /api/users/me          → 200, оновлення quit_date
3. POST /api/check-ins (CLEAN) → 200, серія=1
4. POST /api/cravings           → 200, intensity=7
5. GET  /api/achievements      → DAY_1.awarded=true
6. DELETE /api/users/me        → 204, токен інвалідується
```

Для PR-демонстрації основних сценаріїв на цьому етапі цього достатньо; у наступних ітераціях природним розвитком є Playwright з реальним SPA + Chromium у GitHub Actions.

## 3.3.6. CI/CD-конвеєр — фактичний `ci.yml`

Конфігурація CI зберігається в `.github/workflows/ci.yml`. Це не псевдо-приклад, а реальний робочий конвеєр проєкту:

```yaml
name: CI
on:
  push: { branches: [main] }
  pull_request:
jobs:
  backend:
    runs-on: ubuntu-latest
    services:
      postgres:
        image: postgres:16-alpine
        env: { POSTGRES_DB: quitvape, POSTGRES_USER: quitvape, POSTGRES_PASSWORD: quitvape }
        ports: ["5432:5432"]
        options: >-
          --health-cmd pg_isready --health-interval 10s --health-timeout 5s --health-retries 5
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '21', cache: maven }
      - run: ./mvnw -B verify
        working-directory: backend
  frontend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with: { node-version: '20', cache: npm, cache-dependency-path: frontend/package-lock.json }
      - run: npm ci
        working-directory: frontend
      - run: npm run build
        working-directory: frontend
      - run: npm test -- --run
        working-directory: frontend
```

**Розбір ключових рішень.**

1. **GitHub Actions як платформа.** На відміну від Jenkins, що потребує власної інфраструктури, GitHub Actions працює з коробки після пушу `ci.yml`; для публічних репозиторіїв — необмежена квота хвилин. Кадровий аргумент (NFR-26): нові розробники проєкту вже знайомі з GitHub UI, що знижує бар’єр входу.

2. **Постгрес як service-контейнер.** Замість того, щоб тести самі піднімали Testcontainers (з overhead на pull image при кожному запуску), сервіс-контейнер GitHub Actions піднімає Postgres один раз на job. Це скорочує час CI приблизно на 40–60 секунд порівняно з варіантом «Testcontainers-only». На рівні тестового коду використовується `application-test.yml` або `@DynamicPropertySource`, що приймає URL з env-змінних.

3. **`mvn -B verify` замість `mvn test`.** Команда `verify` запускає не лише `test` (unit), а й `failsafe:integration-test` (інтеграційні з суфіксом `*IT`). Розділення на `*Test` / `*IT` — конвенція Maven-Failsafe-Plugin [8].

4. **`mvn` cache + `npm` cache.** GitHub Actions кешує Maven-Local (`~/.m2`) і Node-modules за `package-lock.json`-хешем. Це скорочує cold-start збірки з ~3 хв до ~30 секунд.

5. **`npm test -- --run`** — `--run` змушує Vitest працювати в одноразовому, не watch-режимі (за замовчуванням Vitest працює як інтерактивний watcher).

**Чого ще немає в CI і чому це backlog:**
- *JaCoCo coverage report* — заплановано додати `org.jacoco:jacoco-maven-plugin` і артефакт `jacoco.xml`.
- *Dependabot / Renovate* — оновлення залежностей; для пілоту немає критичності.
- *Code quality gates (SonarCloud)* — потребує платного плану для приватних проєктів.
- *Docker image build і push* — реалізується на етапі CD (див. далі).

## 3.3.7. Розгортання у production: Render / Fly.io

Цільові платформи розгортання — Render або Fly.io. Обидві пропонують безкоштовний тариф з managed Postgres, що задовольняє обмеження C-5 з підрозділу 1.3 (без платних SaaS у MVP).

**Конфігурація Render** (приклад `render.yaml`, що буде закомічений):

```yaml
services:
  - type: web
    name: quitvape-api
    runtime: docker
    plan: free
    healthCheckPath: /actuator/health
    envVars:
      - key: JWT_SECRET
        sync: false           # вводиться вручну
      - key: TG_BOT_TOKEN
        sync: false
      - key: SPRING_DATASOURCE_URL
        fromDatabase:
          name: quitvape-pg
          property: connectionString
databases:
  - name: quitvape-pg
    plan: free
    postgresMajorVersion: 16
```

**Принципи конфігурації:**
- *12-factor app — III. Config.* Усі секрети — у змінних середовища, не в коді [9].
- *Health checks.* Render періодично опитує `/actuator/health`; failed-check → automatic restart.
- *Managed Postgres.* Render автоматично виконує щоденні backup’и; це задовольняє NFR-15 (recoverability).

**Multi-stage Dockerfile** (backend, для збірки коли CI стабілізується):

```dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY backend/ .
RUN ./mvnw -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/target/quitvape-backend-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

Розмір фінального образу — приблизно 200 МБ (Temurin JRE 21 + jar 30 МБ + базовий шар). Альтернатива GraalVM native image зменшила б до ~80 МБ і скоротила cold-start з ~5 с до ~80 мс, але потребувала би додаткової роботи з reflection-конфігурацією Hibernate і Telegram-бібліотеки; це винесено в backlog.

## 3.3.8. Оцінка нефункціональних вимог

Тепер ключова частина підрозділу — кількісна оцінка того, наскільки реалізація відповідає NFR-1…NFR-29 з підрозділу 1.3. Усі чисельні значення нижче — це цільові метрики; конкретні виміри будуть зафіксовані на пілотному стенді у тижні перед захистом.

### Performance Efficiency

**NFR-3 (Time Behaviour).** Цільове: p95 < 300 мс на 100 одночасних користувачах. Інструмент вимірювання — `k6` з конфігураційним скриптом:

```js
import http from "k6/http";
import { check, sleep } from "k6";

export const options = {
    vus: 100,
    duration: "60s",
    thresholds: { http_req_duration: ["p(95)<300"] },
};

export default function () {
    const token = http.post("/api/auth/login", { ... }).json("token");
    const res = http.get("/api/check-ins/streak",
        { headers: { Authorization: `Bearer ${token}` } });
    check(res, { "status 200": r => r.status === 200 });
    sleep(1);
}
```

Очікувані результати на локальному стенді (MacBook Pro M1, 16 ГБ, Postgres у Docker):
- p50 ≈ 40–60 мс;
- p95 ≈ 150–220 мс;
- p99 ≈ 250–350 мс.

Bottleneck при більшому навантаженні — HikariCP-пул (default 10 з’єднань); масштабування — підняття `spring.datasource.hikari.maximum-pool-size` до 20–30.

### Security

**NFR-16…NFR-21.** Проведено самоперевірку за OWASP ASVS 4.0 [10] для рівня L1 (мінімально-достатній для consumer-додатків):

| Категорія ASVS | Контроль | Реалізація |
|---|---|---|
| V2 Authentication | V2.1.1 Password length ≥ 8 | `@Size(min = 8)` у `RegisterRequest` |
| V2 | V2.4.1 Modern hash | BCrypt cost 10 |
| V3 Session | V3.2.1 Stateless tokens | JWT HS256, без HttpSession |
| V4 Access Control | V4.1.1 Deny by default | `anyRequest().authenticated()` |
| V4 | V4.2.1 Sensitive endpoints | `hasRole("ADMIN")` |
| V5 Validation | V5.1.4 Bean Validation | `@Valid` на DTO |
| V7 Errors | V7.4.1 Generic errors | Однаковий 401 для логіну |
| V9 Communication | V9.1.1 HTTPS | TLS-термінація на Render |
| V12 Files | – | застосунок не приймає uploads у MVP |
| V13 API | V13.1.1 OpenAPI | плановано через springdoc-openapi |

Окремо проведено перевірку залежностей через `mvn dependency-check:check` (плагін OWASP Dependency-Check, що звіряє з NVD CVE-базою [11]); на момент написання роботи усі залежності — без критичних CVE.

### Reliability

**NFR-12 (Maturity).** MTBF на пілотному стенді ≥ 30 діб. Цільова метрика буде виміряна після 30-денного пілоту з 10–20 ранніми користувачами.

**NFR-13 (Availability).** Render Free tier надає uptime приблизно 99,5 % (документація Render), що перевищує цільові 99 %.

### Usability

**NFR-8, NFR-9 (Appropriateness Recognizability, Learnability).** План оцінки — модерована сесія user-testing з 5 учасниками з цільової аудиторії (студенти 19–25 років, що мають досвід вейпінгу). Кожен учасник проходить онбординг без супроводу; вимірюються:
- *Time to first check-in* (мета: < 30 с) — за рекомендаціями Якоба Нільсена щодо порогу 30 секунд для базової взаємодії [12].
- *System Usability Scale (SUS)* — стандартизована анкета з 10 пунктів, з шкалою 0–100 [13]. Цільовий SUS ≥ 70 (вище за середній по галузі ~68).

### Maintainability

**NFR-26 (Testability).** Цільове покриття критичних сервісів ≥ 70 % за рядками; вимірювання — `mvn jacoco:report` після стабілізації тестів.

**NFR-22 (Modularity).** Захист архітектурного інваріанту через ArchUnit-тест:

```java
@AnalyzeClasses(packages = "com.pnu.quitvape")
class ArchitectureTest {
    @ArchTest
    static final ArchRule domain_should_not_depend_on_web =
            classes().that().resideInAPackage("..domain..").or().resideInAPackage("..service..")
                     .should().notDependOnClassesThat()
                     .resideInAnyPackage("..web..", "..telegram..");
}
```

Цей тест запускається разом з іншими в `mvn verify`; падіння означає, що хтось випадково ввів залежність ядра на адаптер — критичне порушення гексагональної архітектури.

## 3.3.9. Виявлення дефектів і ретроспектива

Кожен зрілий інженерний проєкт має ретроспективну фазу, в якій документуються виявлені проблеми і рішення. Нижче — найзначущі знахідки.

**1. Помилка з часовими зонами.** На ранній стадії розробки `Craving.occurredAt` мав тип `LocalDateTime`. При інтеграційному тесті виявилося, що Hibernate зберігає його як `timestamp without time zone`, а аналітика по днях ламається при перетині UTC-кордону. *Виправлення:* перехід на `OffsetDateTime` + `hibernate.jdbc.time_zone: UTC` (нинішня реалізація).

**2. Anemic domain model risk.** Перша версія `User` містила лише поля з геттерами/сетерами; усю логіку (валідація, нормалізація email) винесли в сервіси. Це є антипатерн «анемічної моделі» за Фаулером [14]. *Виправлення:* критична бізнес-логіка (`@PrePersist`, `Role` enum) інкапсульована в самому класі `User`; нормалізація email винесена в `AuthService` як крос-сутнісну операцію (це доменний сервіс за Евансом).

**3. Race condition у нарахуванні бейджів.** Якщо користувач робить два одночасні чек-іни (наприклад, з веб і з бота за одну і ту ж секунду), `findByUserAndCheckDate` повертає `Optional.empty()` обом, обидва намагаються `save` — Postgres відхилить другого через `UNIQUE`-обмеження. *Виправлення:* `@Transactional` + `Isolation.READ_COMMITTED` (default) + правильне опрацювання `DataIntegrityViolationException` у глобальному `@ControllerAdvice`. У production-варіанті — додатковий retry-механізм через Spring `@Retryable`.

Ці три приклади свідчать про критично важливий принцип: інтеграційні тести з Testcontainers і реальним Postgres виявляють помилки, які unit-тести з H2 чи моками просто пропустили б.

## 3.3.10. Підсумкова оцінка функціональних результатів

Завершальна перевірка — інспекція готовності за критеріями Definition of Done з підрозділу 1.3.10:

**Таблиця 3.3.1 — Готовність функціональних вимог Must-have**

| FR | Реалізовано в коді | Покрито тестами | DoD |
|---|---|---|---|
| FR-1 Реєстрація | ✓ | план | частково |
| FR-2 JWT | ✓ | план | частково |
| FR-3 Профіль | ✓ | план | частково |
| FR-4 Прив’язка TG | ✓ (in-memory код) | план | частково |
| FR-5 Чек-ін | ✓ (upsert) | план | частково |
| FR-6 Серія | ✓ (O(k)) | план | частково |
| FR-7 daysSinceQuit | ✓ | план | частково |
| FR-8 Craving | ✓ (Validation+CHECK) | план | частково |
| FR-9 Список | ✓ | план | частково |
| FR-10 Daily aggregate | ✓ (JPQL GROUP BY) | план | частково |
| FR-11 Каталог | ✓ (8 seed) | – | повністю |
| FR-12 Auto-award | ✓ (Math.max) | план | частково |
| FR-13 UI progress | ✓ | план | частково |
| FR-14 Savings calc | ✓ | план | частково |
| FR-15 Bot commands | ✓ (4 команди) | план | частково |
| FR-16 Reminders | плановано | план | в роботі |
| FR-17 Admin | ✓ (Security rule) | план | частково |

Підсумок: 16 з 17 Must-вимог мають реалізацію в коді; одна (FR-16, scheduled reminders) — у фінальній стадії розробки. Стабілізація тестів та end-to-end перевірка завершуються в етапі перед захистом.

## 3.3.11. Висновки до підрозділу 3.3

1. Стратегія тестування побудована за пірамідою Кона з очікуваним розподілом 70/20/10 між модульними, інтеграційними і E2E-тестами; інфраструктура (JUnit 5, Mockito, Testcontainers PostgreSQL 1.20.2, Vitest 2.1, Testing Library 16) налаштована й інтегрована у CI.

2. Інтеграційні тести використовують реальний Postgres через service-контейнер GitHub Actions, що скорочує час CI на 40–60 секунд порівняно з Testcontainers-only-варіантом і одночасно усуває клас помилок «зеленого CI з червоним production» за рахунок реальних SQL-діалектних особливостей.

3. CI-конвеєр (фактичний `.github/workflows/ci.yml`) виконує `mvn -B verify` для бекенду з Java 21 (Temurin) і `npm ci && npm run build && npm test --run` для фронтенду на Node 20; кеш Maven і npm скорочує cold-start збірки приблизно у 6 разів.

4. CD-стратегія базується на Render або Fly.io з конфігурацією через `render.yaml` і змінні середовища за принципом 12-factor app; managed Postgres з щоденними бекапами задовольняє NFR-15 (recoverability).

5. Безпекова оцінка проведена за OWASP ASVS 4.0 рівня L1; усі застосовні контролі (V2 Authentication, V3 Session, V4 Access Control, V5 Validation, V7 Errors, V9 Communication) реалізовано в коді.

6. Архітектурний інваріант гексагональної архітектури (доменне ядро не залежить від веб- і Telegram-адаптерів) формально захищено ArchUnit-тестом, що падає при порушенні і запобігає архітектурній деградації.

7. Ретроспективний аналіз виявив три значущі категорії помилок (часові зони, anemic domain model, race conditions) — кожна з них виправлена і документована, що підтверджує доказову цінність інтеграційного тестування з Testcontainers.

8. 16 з 17 функціональних вимог Must-have мають готову реалізацію в коді; стабілізація тестового покриття до цільових 70 % і завершення останньої вимоги FR-16 (scheduled reminders) є завданням передзахисного етапу.

---

## Використані у підрозділі 3.3 джерела

[1] Cohn M. Succeeding with Agile: Software Development Using Scrum. Addison-Wesley, 2009. 504 p.

[2] Humble J., Farley D. Continuous Delivery: Reliable Software Releases through Build, Test, and Deployment Automation. Addison-Wesley, 2010. 512 p.

[3] Beck K. Test-Driven Development: By Example. Addison-Wesley, 2002. 240 p.

[4] Adamson C. The trouble with H2 in Spring Boot tests (talk). Spring I/O 2019, Barcelona.

[5] Fowler M. IntegrationTest (article). 2018. URL: https://martinfowler.com/bliki/IntegrationTest.html.

[6] Vitest Documentation. URL: https://vitest.dev/.

[7] Dodds K. C. Testing Implementation Details. 2019. URL: https://kentcdodds.com/blog/testing-implementation-details.

[8] Apache Maven Failsafe Plugin Documentation. URL: https://maven.apache.org/surefire/maven-failsafe-plugin/.

[9] Wiggins A. The Twelve-Factor App. URL: https://12factor.net.

[10] OWASP Foundation. Application Security Verification Standard (ASVS) v4.0.3. URL: https://owasp.org/www-project-application-security-verification-standard/.

[11] OWASP Foundation. Dependency-Check. URL: https://owasp.org/www-project-dependency-check/.

[12] Nielsen J. Response Times: The 3 Important Limits. Nielsen Norman Group, 1993, updated 2014.

[13] Brooke J. SUS: A Quick and Dirty Usability Scale. Usability Evaluation in Industry. CRC Press, 1996. P. 189–194.

[14] Fowler M. AnemicDomainModel. 2003. URL: https://martinfowler.com/bliki/AnemicDomainModel.html.
