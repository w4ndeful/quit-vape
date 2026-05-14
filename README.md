# Quit Vape

Веб-застосунок для підтримки користувачів у процесі відмови від вейпінгу.

## Стек

- **Backend:** Java 21, Spring Boot 3, Spring Security (JWT), Spring Data JPA, Flyway, PostgreSQL
- **Frontend:** React 18, TypeScript, Vite, React Router, Axios, Recharts
- **Інфраструктура:** Docker Compose (локально), GitHub Actions (CI), Render/Fly.io (CD)
- **Інтеграції:** Telegram Bot API (нагадування, щоденні чек-іни)

## Запуск локально

```bash
docker compose up -d postgres
cd backend && ./mvnw spring-boot:run
cd frontend && npm install && npm run dev
```

## Структура

- `backend/` — Spring Boot REST API
- `frontend/` — React SPA
- `docs/thesis/` — пояснювальна записка дипломного проєкту
