# Figures

Цей каталог призначено для рисунків, на які посилається `thesis.md`. На момент здачі чорнової версії рисунки відсутні (pandoc вставляє в `.docx` опис-плейсхолдер). Перед здачею в нормоконтроль додайте такі файли:

| Файл | Що зобразити |
|---|---|
| `usecase.png` | UML use case diagram застосунку (актори: User, Admin, Telegram Bot; основні варіанти використання з підрозд. 1.4). |
| `layered.png` | Класична шарова архітектура (Presentation → Business → Data Access). |
| `hexagonal.png` | Гексагональна архітектура (ports & adapters), з ядром у центрі. |
| `domain-model.png` | UML class diagram доменної моделі (User, CheckIn, Craving, Achievement, UserAchievement). |
| `er.png` | ER-діаграма таблиць PostgreSQL (`app_user`, `check_in`, `craving`, `achievement`, `user_achievement`). |
| `architecture-overview.png` | Високорівнева архітектура: Frontend (React) ↔ REST API (Spring Boot) ↔ PostgreSQL, Telegram Bot як другий вхід. |
| `components.png` | UML component diagram пакетів backend (web, telegram, service, domain, repository, security). |
| `seq-checkin.png` | UML sequence diagram сценарію «Чек-ін через веб»: Browser → CheckInController → CheckInService → CheckInRepository → DB → AchievementService. |
| `screenshot-dashboard.png` | Знімок головного дашборду (Streak, кнопки чек-іну). |
| `screenshot-cravings.png` | Знімок журналу тяги (форма + список). |
| `screenshot-stats.png` | Знімок сторінки статистики (графік Recharts). |

## Як швидко зробити

1. **UML/ER-діаграми:** [draw.io](https://app.diagrams.net) або [PlantUML](https://plantuml.com) — сорси PlantUML можна тримати поруч у `.puml`-файлах.
2. **Знімки екрану:** запустити локально (`docker compose up -d postgres`, `mvn spring-boot:run`, `npm run dev`), сфотографувати екран `Cmd+Shift+4`.
3. Покласти PNG-файли у цей каталог з тими ж іменами.
4. Перегенерувати `.docx`:
   ```
   pandoc thesis.md -o thesis.docx --toc --number-sections
   ```
