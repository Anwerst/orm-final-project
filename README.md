# ORM final project

Учебная платформа для онлайн-курсов на базе **Spring Boot 4**, **Hibernate / Spring Data JPA**, **Java 25** и **PostgreSQL**.

## Архитектура

- `com.example.orm.entity` — 16 JPA-сущностей (`User`, `Profile`, `Category`, `Tag`, `Course`, `Enrollment`, `Module`, `Lesson`, `Assignment`, `Submission`, `Quiz`, `Question`, `AnswerOption`, `QuizSubmission`, `CourseReview`, `Notification`) и 4 enum'а (`Role`, `EnrollmentStatus`, `SubmissionStatus`, `QuestionType`). Все связи настроены с `fetch = FetchType.LAZY`.
- `com.example.orm.repository` — Spring Data JPA репозитории с `JOIN FETCH` и `@EntityGraph` для безопасной загрузки связанных данных при `open-in-view: false`.
- `com.example.orm.service` — транзакционная бизнес-логика (курсы, модули и уроки, запись и отписка студентов, домашние задания и оценивание, тесты `SINGLE_CHOICE` / `MULTIPLE_CHOICE`, отзывы, уведомления).
- `com.example.orm.web` — REST-контроллеры, `record`-DTO с Jakarta Validation и централизованный `GlobalExceptionHandler` (`@RestControllerAdvice`).
- `com.example.orm.config` — `DataInitializer` для автоматического наполнения демо-данными в профиле `dev`.

## Запуск

### Через Docker Compose

```bash
docker compose up --build
```

После старта Swagger UI доступен по адресу `http://localhost:8080/swagger-ui.html`.

### Переменные окружения

| Переменная | Назначение | Значение по умолчанию (`dev`) |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Активный профиль (`dev` / `test`) | `dev` |
| `DB_URL` | JDBC URL PostgreSQL | `jdbc:postgresql://localhost:5432/lms` |
| `DB_USERNAME` | Пользователь БД | `lms` |
| `DB_PASSWORD` | Пароль БД | `lms` |

## Основные REST-эндпойнты

- **Пользователи**: `POST /api/users`, `GET /api/users`, `GET /api/users/{id}`, `GET /api/users/{id}/courses`, `GET /api/users/{id}/submissions`, `GET /api/users/{id}/quiz-results`
- **Категории и курсы**: `POST /api/categories`, `GET /api/categories`, `POST /api/courses`, `GET /api/courses`, `GET /api/courses/{id}`, `PUT /api/courses/{id}`, `DELETE /api/courses/{id}`
- **Структура курса**: `POST /api/courses/{courseId}/modules`, `POST /api/modules/{moduleId}/lessons`
- **Запись и отзывы**: `POST /api/courses/{courseId}/enroll`, `DELETE /api/courses/{courseId}/enroll/{studentId}`, `GET /api/courses/{courseId}/students`, `POST /api/courses/{courseId}/reviews`, `GET /api/courses/{courseId}/reviews`
- **Задания и тесты**: `POST /api/lessons/{lessonId}/assignments`, `POST /api/assignments/{assignmentId}/submit`, `GET /api/assignments/{assignmentId}/submissions`, `PATCH /api/submissions/{submissionId}/grade`, `POST /api/modules/{moduleId}/quiz`, `POST /api/quizzes/{quizId}/take`, `GET /api/quizzes/{quizId}/results`

## Тестирование и проверка стиля

```bash
./mvnw verify
```

Также приложение покрыто 6 unit-тестами, 10 интеграционными тестами на базе Testcontainers.
