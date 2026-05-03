# OTP Service

Сервис генерации и проверки OTP-кодов с ролями `ADMIN` и `USER`.

## Стек

- Java 17+
- Maven
- PostgreSQL 17
- JDBC
- `com.sun.net.httpserver`
- SLF4J + Logback
- Jakarta Mail / Angus Mail
- JSMPP
- Telegram Bot API через `java.net.http.HttpClient`

## Что реализовано

- регистрация пользователей;
- запрет регистрации второго администратора;
- логин с выдачей токена ограниченного срока действия;
- авторизация по заголовку `Authorization: Bearer <token>`;
- разграничение доступа по ролям;
- admin API:
  - изменение конфигурации OTP;
  - получение списка пользователей без администраторов;
  - удаление пользователя вместе с его OTP-кодами через `ON DELETE CASCADE`;
- user API:
  - генерация OTP-кода для операции;
  - отправка через `EMAIL`, `SMS`, `TELEGRAM`, `FILE`;
  - валидация OTP-кода;
- статусы OTP: `ACTIVE`, `EXPIRED`, `USED`;
- хранение паролей и OTP-кодов в виде BCrypt-хеша;
- scheduler, который регулярно переводит просроченные OTP в `EXPIRED`;
- логирование запросов, ошибок и основных действий.

## Структура проекта

```text
otp-service/
├── pom.xml
├── docker-compose.yml
├── sql/schema.sql
├── src/main/java/com/example/otp/
│   ├── Main.java
│   ├── api/
│   ├── dao/
│   ├── dto/
│   ├── model/
│   ├── scheduler/
│   ├── service/
│   └── util/
└── src/main/resources/
    ├── application.properties
    ├── email.properties
    ├── sms.properties
    ├── telegram.properties
    └── logback.xml
```

## Запуск PostgreSQL 17

Вариант через Docker:

```bash
docker compose up -d
```

При первом запуске автоматически выполнится `sql/schema.sql`.

Если база уже создана вручную:

```bash
createdb -U postgres otp_db
psql -U postgres -d otp_db -f sql/schema.sql
```

## Настройка приложения

Файл `src/main/resources/application.properties`:

```properties
db.url=jdbc:postgresql://localhost:5432/otp_db
db.user=postgres
db.password=postgres

server.port=8080
scheduler.expire.interval.seconds=60

token.ttl.minutes=60
```

Для email настройте `src/main/resources/email.properties`.

Для SMS через SMPPsim настройте `src/main/resources/sms.properties`.

Для Telegram настройте `src/main/resources/telegram.properties`:

```properties
telegram.bot.token=YOUR_BOT_TOKEN
telegram.api.url=https://api.telegram.org/bot%s/sendMessage
```

У пользователя должен быть заполнен `telegramChatId`.

## Сборка и запуск

```bash
mvn clean package
java -jar target/otp-service-1.0.0.jar
```

После запуска сервер доступен на порту `8080`.

## API

### Регистрация

`POST /api/auth/register`

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "login": "admin",
    "password": "123456",
    "role": "ADMIN",
    "email": "admin@example.com"
  }'
```

Регистрация обычного пользователя:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "login": "user1",
    "password": "123456",
    "role": "USER",
    "email": "user@example.com",
    "phone": "79000000000",
    "telegramChatId": "123456789"
  }'
```

### Логин

`POST /api/auth/login`

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "login": "admin",
    "password": "123456"
  }'
```

Ответ:

```json
{
  "token": "uuid-token",
  "expiresAt": "2026-04-25T23:00:00"
}
```

Далее используйте токен так:

```http
Authorization: Bearer uuid-token
```

## Admin API

### Получить OTP-конфигурацию

`GET /api/admin/otp-config`

```bash
curl http://localhost:8080/api/admin/otp-config \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

### Изменить OTP-конфигурацию

`PUT /api/admin/otp-config`

```bash
curl -X PUT http://localhost:8080/api/admin/otp-config \
  -H "Authorization: Bearer ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "codeLength": 6,
    "lifetimeSeconds": 300
  }'
```

### Получить список обычных пользователей

`GET /api/admin/users`

```bash
curl http://localhost:8080/api/admin/users \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

### Удалить пользователя

`DELETE /api/admin/users/{id}`

```bash
curl -X DELETE http://localhost:8080/api/admin/users/2 \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

## User API

Все запросы требуют токен обычного пользователя `USER`.

### Сгенерировать OTP

`POST /api/user/otp/generate`

Канал `FILE`:

```bash
curl -X POST http://localhost:8080/api/user/otp/generate \
  -H "Authorization: Bearer USER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "operationId": "PAYMENT_123",
    "channel": "FILE"
  }'
```

После этого код появится в файле `otp-codes.txt` в корне проекта.

Канал `EMAIL`:

```json
{
  "operationId": "PAYMENT_123",
  "channel": "EMAIL"
}
```

Канал `SMS`:

```json
{
  "operationId": "PAYMENT_123",
  "channel": "SMS"
}
```

Канал `TELEGRAM`:

```json
{
  "operationId": "PAYMENT_123",
  "channel": "TELEGRAM"
}
```

### Проверить OTP

`POST /api/user/otp/validate`

```bash
curl -X POST http://localhost:8080/api/user/otp/validate \
  -H "Authorization: Bearer USER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "operationId": "PAYMENT_123",
    "code": "123456"
  }'
```

Ответ:

```json
{
  "valid": true
}
```

После успешной проверки код получает статус `USED`.

## Проверка сценария через FILE-канал

1. Запустить PostgreSQL:

```bash
docker compose up -d
```

2. Собрать и запустить приложение:

```bash
mvn clean package
java -jar target/otp-service-1.0.0.jar
```

3. Зарегистрировать администратора.
4. Зарегистрировать пользователя.
5. Залогиниться пользователем.
6. Вызвать `/api/user/otp/generate` с каналом `FILE`.
7. Открыть `otp-codes.txt`, взять код.
8. Вызвать `/api/user/otp/validate`.

## Примечания

- Пароли пользователей не хранятся в открытом виде.
- OTP-коды тоже не хранятся в открытом виде, в БД сохраняется BCrypt-хеш.
- Для тестирования быстрее всего использовать канал `FILE`.
- Для SMS нужен запущенный SMPPsim или совместимый эмулятор.
- Для Telegram нужно создать бота через BotFather и получить `chatId` пользователя.
