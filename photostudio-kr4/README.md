# Фотостудия — КР 4 (Spring Security + JWT + роли) поверх КР 3 (Spring Boot + PostgreSQL + REST API)

Бэкенд на Spring Boot для информационной системы фотостудии. Работает с **той же БД `photostudio`**, что и в КР 1–2
(5 таблиц: `clients`, `photographers`, `halls`, `bookings`, `payments`), подход **Database First**:
JPA-сущности повторяют таблицы, `ddl-auto=validate` только сверяет их со схемой и ничего не меняет.

Стек (как в ПР 9–12): Spring Boot 4.1.2, Spring Web (`spring-boot-starter-webmvc`), Spring Data JPA, PostgreSQL Driver,
Validation, Lombok. Java 21, Maven.

## КР 4: Spring Security, JWT и три роли (ПР-13 и ПР-14)

API закрыт: без токена любой запрос, кроме `POST /auth/register` и `POST /auth/login`, вернёт **401**. После входа сервер
выдаёт JWT (HS256), клиент передаёт его в заголовке `Authorization: Bearer <токен>`. Роль в токене — `ADMIN`, `USER` или
`PHOTOGRAPHER`; пароль хранится в БД только как хеш BCrypt.

### Что нужно для запуска (кроме БД)

Переменная окружения **`JWT_SECRET`** — Base64 от 32 случайных байт. Ключ в репозиторий не кладётся.

| ОС | Создать ключ в текущем терминале |
|---|---|
| Windows PowerShell | `. .\scripts\gen-jwt-secret.ps1` (точка в начале обязательна) |
| Linux / macOS | `export JWT_SECRET="$(./scripts/gen-jwt-secret.sh)"` |

Сохраните одно значение и используйте его при следующих запусках: после смены ключа ранее выданные токены перестают работать.
Запускать приложение нужно **из того же терминала** (для VS Code F5 — `launch.json` берёт ключ из системной переменной
`JWT_SECRET`, поэтому её нужно задать в системе и перезапустить VS Code). Остальные настройки — в `application.properties`
(`app.jwt.issuer`, `app.jwt.ttl-seconds=900`, `app.jwt.clock-skew-seconds=0`).

### Тестовые учётные записи (создаются вместе с данными)

| Логин | Пароль | Роль | Связь |
|---|---|---|---|
| `admin` | `Admin123!` | ADMIN | — |
| `orlov` | `Photo123!` | PHOTOGRAPHER | фотограф №1 (брони 2, 11) |
| `volkova` | `Photo123!` | PHOTOGRAPHER | фотограф №2 (брони 1, 5, 9, 13) |
| `ivanov` | `Client123!` | USER | клиент №1 (брони 1, 7) |
| `smirnova` | `Client123!` | USER | клиент №2 (брони 2, 9) |

Таблица `users` создаётся автоматически (`db/init.sql`), в существующую БД из КР 1–3 она добавляется без потери данных.

### Кто что может

| Ресурс | ADMIN | USER (клиент) | PHOTOGRAPHER |
|---|---|---|---|
| `POST /auth/register`, `POST /auth/login` | без токена | без токена | без токена |
| `GET /users/me` | да | да | да |
| `POST /users/photographers` (учётка для фотографа) | да | 403 | 403 |
| `/clients` (персональные данные) | всё | 403 | 403 |
| `/photographers`, `/halls` — чтение | да | да | да |
| `/photographers`, `/halls` — создание, изменение, удаление | да | 403 | 403 |
| `GET /bookings`, `GET /bookings/{id}` | все | только свои (клиент из токена), чужая бронь — 403 | только где он назначен, чужая — 403 |
| `POST /bookings` | клиент указывается в `clientId` (обязателен) | клиент берётся из JWT, `clientId` в JSON игнорируется | 403 |
| `PUT /bookings/{id}` | да | только своя | 403 |
| `PATCH /bookings/{id}/status` | любой допустимый переход | только `CANCELLED`, только своя | только `CONFIRMED` и `COMPLETED`, только свои |
| `DELETE /bookings/{id}` | да | 403 | 403 |
| `GET /payments`, `GET /payments/{id}` | все | только по своим броням | только по своим броням |
| `POST/PUT/DELETE /payments` | да | 403 | 403 |

Бизнес-правила КР 3 (переходы статусов, пересечения по времени, цена и т. д.) продолжают работать: сначала проверяется
токен и роль (401/403), затем DTO (400), затем объект (404) и правила предметной области (409).

### Где в коде

```
config/        SecurityConfig (цепочка фильтров, BCrypt, AuthenticationManager, @EnableMethodSecurity),
               JwtConfig (ключ, JwtEncoder, JwtDecoder: подпись + обязательный exp + iss + sub), JwtProperties
security/      DatabaseUserDetailsService (users -> UserDetails с ROLE_...), CurrentUser (роль + «свои» данные)
service/       AuthService (вход), TokenService (выпуск JWT), RegistrationService (клиент + учётка USER),
               UserAccountService (учётка фотографа), CurrentUserService (JWT -> текущий пользователь),
               @PreAuthorize — в Booking/Payment/Client/Hall/PhotographerService
controller/    AuthController (/auth), UserController (/users); Booking/PaymentController принимают @AuthenticationPrincipal Jwt
model/         Role, User;  repository/UserRepository;  dto/ — LoginRequest, TokenResponse, RegisterUserRequest, ProfileResponse, ...
```

Поля JWT: `sub` (ID пользователя), `username`, `roles` (например `["USER"]`), `iss`, `iat`, `exp`. Время хранится в секундах
Unix. Токен без `exp`, просроченный, с чужим издателем, нечисловым `sub` или изменённой подписью отклоняется (401).

### Как проверять

* **VS Code:** `requests-security.http` — сначала три входа (раздел 1), потом остальные запросы. Старый `requests.http`
  тоже работает: в начале добавлен вход администратора, а токен подставлен во все запросы.
* **Postman:** импортируйте `photostudio-kr4.postman_collection.json`, запустите папку «1. Вход и регистрация» (токены
  сохраняются в переменные коллекции), затем остальные папки — в каждом запросе есть проверка ожидаемого кода.
* **Истечение срока:** в `application.properties` временно поставьте `app.jwt.ttl-seconds=20`, перезапустите приложение,
  получите новый токен, выполните запрос, подождите 20+ секунд и повторите с тем же токеном — будет 401. Верните `900`.
* **Тесты:** `mvn "-Dtest=JwtValidationTest,RolePermissionsTest" test` — не требуют БД и `JWT_SECRET`
  (проверяют JWT без `exp`, просроченный, чужого издателя, права ролей и владение бронью). Полный `mvn test`
  дополнительно запускает тест с БД (`ClientEntityValidationTest`), ему нужен запущенный PostgreSQL.
* **Назначить администратора вручную** (публичного эндпоинта нет): `UPDATE users SET role = 'ADMIN' WHERE username = '...'
  RETURNING id, username, role;` Новая роль попадёт в токен только после нового входа.
* **Стандартная форма входа Spring Security** (наблюдения первого запуска из ПР-13) воспроизводится на КР 3: добавьте в
  `pom.xml` только `spring-boot-starter-security` и не создавайте `SecurityConfig`; у этого проекта своя конфигурация,
  поэтому формы входа и сгенерированного пароля в нём нет.

### Частые ошибки КР 4

| Сообщение / поведение | Причина |
|---|---|
| Приложение не стартует: `Could not resolve placeholder 'JWT_SECRET'` | не задана переменная `JWT_SECRET` в окружении запуска |
| `Illegal base64 character` или `нужно минимум 32 случайных байта` | `JWT_SECRET` не Base64 или короче 32 байт (в VS Code: системная переменная не задана, в значении осталась строка `${env:JWT_SECRET}`) |
| `Schema-validation: missing table [users]` | не выполнился `db/init.sql`: проверьте `spring.sql.init.*` или выполните `sql/schema.sql` вручную |
| `/auth/login` отвечает 401 до проверки пароля | в запросе остался неверный `Authorization` — для входа и регистрации выберите No Auth |
| После перезапуска все токены недействительны | ключ `JWT_SECRET` изменился |
| `PATCH` статуса: 403 у нужной роли | роль в токене устарела — войдите заново; проверьте, что бронь «своя» |

## Участники и сущности

| Участник | Сущность | Ресурс API |
|---|---|---|
| Участник 1 | `Client` | `/clients` |
| Участник 2 | `Photographer` | `/photographers` |
| Участник 3 | `Hall` | `/halls` |
| Участник 4 | `Booking` (основная, бизнес-логика, статусы) | `/bookings` |
| Участник 3/4 (по договорённости) | `Payment` | `/payments` |

Фамилии подставьте свои. В задании требуется четыре сущности; в БД их пять, поэтому `Payment` закрепите за кем-то
из участников (или уберите: платежи ни от чего не зависят, кроме `bookings`).

## Запуск (VS Code)

Нужно: JDK 21, Maven 3.9+ (`mvn -v`), расширения из `.vscode/extensions.json`
(Extension Pack for Java, Spring Boot Extension Pack, REST Client). Дальше — **один из двух вариантов БД**.

Таблицы и тестовые данные приложение создаёт само при старте (`src/main/resources/db/init.sql`): в пустую БД добавляет
схему и данные, а если БД уже есть (из КР 1–2) — **ничего не меняет и не стирает**. Вручную выполнять SQL не обязательно.

### Вариант А. PostgreSQL в Docker (порт 5434)

```
docker compose up -d --wait
mvn spring-boot:run
```

(в VS Code: Terminal → Run Task → «PostgreSQL (Docker)», затем «Запустить API (Docker-БД)», либо F5 → «Docker (порт 5434)»).
Контейнер слушает **5434**, чтобы не конфликтовать с установленным PostgreSQL; пользователь/пароль `postgres`/`postgres`.

### Вариант Б. Свой PostgreSQL без Docker (порт 5432)

1. Установите PostgreSQL (<https://www.postgresql.org/download/>), запомните пароль пользователя `postgres`.
2. **Создайте пустую БД `photostudio`** — любым способом:
   - pgAdmin: правый клик на *Databases* → *Create* → *Database…* → имя `photostudio` → Save;
   - скрипт (создаст БД и сразу заполнит её):
     Windows `.\scripts\create-db.ps1 -Password "ваш_пароль"`, Linux/macOS `PGPASSWORD=ваш_пароль ./scripts/create-db.sh`;
   - psql: `psql -U postgres -c "CREATE DATABASE photostudio"`.
3. Задайте пароль и запустите с профилем `local`:

   ```powershell
   $env:DB_PASSWORD = "ваш_пароль"
   mvn spring-boot:run "-Dspring-boot.run.profiles=local"
   ```

   Linux/macOS: `DB_PASSWORD=ваш_пароль mvn spring-boot:run -Dspring-boot.run.profiles=local`.
   В VS Code: F5 → «свой PostgreSQL (порт 5432)» (пароль в `.vscode/launch.json`, поле `DB_PASSWORD`) или задача
   «Запустить API (свой PostgreSQL)».

Если PostgreSQL слушает не 5432 — задайте `DB_URL`, например `jdbc:postgresql://localhost:5433/photostudio`.

### Настройки подключения

| Что | Где |
|---|---|
| По умолчанию (Docker) | `application.properties`: `localhost:5434/photostudio`, `postgres`/`postgres` |
| Свой PostgreSQL | `application-local.properties` (профиль `local`): `localhost:5432/photostudio` |
| Переопределение | переменные окружения `DB_URL`, `DB_USER`, `DB_PASSWORD` |

Ручной вариант без автоинициализации: `psql -U postgres -d photostudio -f sql/schema.sql`, затем `-f sql/data.sql`
(`schema.sql` пересоздаёт таблицы — данные удаляются).

### После запуска

- Приложение: <http://localhost:8080>. Запросы — `requests.http` (кнопка «Send Request», расширение REST Client).
- Тесты: `mvn test` (`ClientEntityValidationTest` обращается к БД; для своего PostgreSQL:
  `mvn test "-Dspring.profiles.active=local"`).

### Частые ошибки

| Сообщение | Причина |
|---|---|
| `database "photostudio" does not exist` | не создана БД (шаг 2 варианта Б) |
| `password authentication failed` | неверный `DB_PASSWORD` |
| `Connection refused` | PostgreSQL не запущен или другой порт (проверьте `DB_URL`) |
| `Schema-validation: ...` | таблицы в БД не совпадают с `sql/schema.sql` |
| `Port 8080 was already in use` | задайте `APP_PORT=8081` или остановите другой экземпляр |

## Структура

```
src/main/java/ru/mirea/photostudio/
├── PhotostudioApplication.java
├── model/        JPA-сущности (Client, Photographer, Hall, Booking, Payment) и enum (SessionType, BookingStatus, PaymentMethod)
├── repository/   Spring Data JPA: JpaRepository + JpaSpecificationExecutor (фильтры), запросы по имени метода и @Query
├── service/      бизнес-логика, проверки правил, фильтрация/сортировка; service/pricing — расчёт цены (паттерн «Декоратор»)
├── controller/   REST-контроллеры (принимают параметры и DTO, вызывают сервис)
├── dto/          Create…Request, Update…Request, …Response, …Filter, ChangeBookingStatusRequest, DeleteResponse
├── exception/    ResourceNotFoundException, BusinessRuleException, InvalidQueryException, GlobalExceptionHandler
└── util/         QuerySupport (сортировка, LIKE-поиск, проверка диапазонов)
sql/schema.sql, sql/data.sql    схема и тестовые данные (ручной запуск);  docker-compose.yml — PostgreSQL в Docker
src/main/resources/db/init.sql  то же, но идемпотентно: выполняется при старте приложения
scripts/create-db.ps1|.sh       создание БД в своём PostgreSQL (без Docker)
requests.http                   запросы для проверки (успех и все виды ошибок);  docs/er-diagram.png — ER-диаграмма
```

Путь данных: `Controller` (параметры, `@Valid` DTO) → `Service` (правила, `@Transactional`) → `Repository` (Hibernate → PostgreSQL)
→ сущность → `Response` DTO. Зависимости передаются через конструкторы (`@RequiredArgsConstructor`). Сущности наружу не отдаются.

## API

Для каждого ресурса (`objects` = `clients`, `photographers`, `halls`, `bookings`, `payments`):

| Операция | Запрос | Успех |
|---|---|---|
| Создание | `POST /objects` | 201 Created, DTO объекта |
| Чтение по ID | `GET /objects/{id}` | 200, DTO |
| Список | `GET /objects` (+ фильтры, `sort`, `direction`) | 200, список DTO (пустой — `[]`) |
| Редактирование | `PUT /objects/{id}` | 200, DTO |
| Удаление | `DELETE /objects/{id}` | 200, `{"id": 5, "deleted": true}` |
| Смена статуса | `PATCH /bookings/{id}/status` с `{"status": "CONFIRMED"}` | 200, DTO |

Пароли и другие закрытые поля в БД отсутствуют, поэтому исключений из публичного поиска/сортировки нет.

### Сортировка

`?sort=<поле>&direction=asc|desc`. По умолчанию `sort=id`, `direction=asc`; при равных значениях порядок по `id`.
Неизвестное поле или направление → **400** с перечнем допустимых значений.

| Ресурс | Допустимые поля `sort` |
|---|---|
| clients | `id, fullName, phone, email, vip, registeredAt` |
| photographers | `id, fullName, phone, email, specialization, hourlyRate, active` |
| halls | `id, name, capacity, hourlyPrice, description` |
| bookings | `id, clientId, photographerId, hallId, sessionType, status, startTime, endTime, participants, totalPrice, comment, createdAt` |
| payments | `id, bookingId, amount, method, paidAt` |

### Фильтры

Все необязательные, при нескольких условиях — логическое «И»; работают вместе с сортировкой; нет совпадений → `200 []`.
Строки — **поиск по части строки без учёта регистра**; даты — `ГГГГ-ММ-ДДTЧЧ:ММ:СС`, интервал включает границы;
«от больше до» → 400.

| Ресурс | Параметры |
|---|---|
| clients | `id`, `fullName`, `phone`, `email` (часть строки), `vip` (true/false), `registeredFrom`, `registeredTo` |
| photographers | `id`, `fullName`, `phone`, `email`, `specialization` (enum), `hourlyRateMin`, `hourlyRateMax`, `active` |
| halls | `id`, `name`, `description`, `capacityMin`, `capacityMax`, `hourlyPriceMin`, `hourlyPriceMax` |
| bookings | `id`, `clientId`, `photographerId`, `hallId` (связи — по ID), `sessionType`, `status` (enum), `startFrom/startTo`, `endFrom/endTo`, `createdFrom/createdTo`, `participantsMin/Max`, `priceMin/Max`, `comment` (часть строки) |
| payments | `id`, `bookingId`, `method` (enum), `amountMin`, `amountMax`, `paidFrom`, `paidTo` |

Значения enum: `SessionType` — PORTRAIT, FAMILY, LOVE_STORY, PRODUCT, CORPORATE, WEDDING;
`BookingStatus` — CREATED, CONFIRMED, COMPLETED, CANCELLED; `PaymentMethod` — CARD, CASH, TRANSFER.

## Валидация и ошибки

Все ошибки возвращаются через `GlobalExceptionHandler` (`@RestControllerAdvice`) в формате `ProblemDetail`;
для ошибок полей добавляется `errors: [{field, message}]`. Текст SQL и stack trace клиенту не отдаются.

| Ситуация | Ответ |
|---|---|
| Неверный тип параметра (`/clients/abc`, `?status=UNKNOWN`), битый JSON, неизвестный enum/дата в теле, нарушение ограничений DTO или параметров (`@NotBlank`, `@Positive`, `@Size`, `@Email`…), неверный `sort`/`direction`, диапазон «от > до» | **400** |
| Объект по ID или связанный объект из тела (клиент, фотограф, зал, бронирование) не найден | **404** |
| Нарушено правило предметной области или конфликт с текущим состоянием | **409** |

Уровни проверок: DTO (`@Valid`) и параметры метода (до входа в контроллер) → правила в сервисе (нужны данные из БД)
→ ограничения JPA-модели при сохранении (`@NotBlank`, `@NotNull`…; тест `ClientEntityValidationTest`) → ограничения PostgreSQL.
Если операция отклонена — данные в БД не меняются (`@Transactional`, проверки до `save`).

### Бизнес-правила (409)

- **Client:** телефон и email уникальны; нельзя удалить клиента с бронированиями.
- **Photographer:** телефон и email уникальны; нельзя перевести в «не работает» при активных будущих бронированиях;
  нельзя удалить фотографа с бронированиями.
- **Hall:** название уникально; нельзя удалить зал с бронированиями.
- **Booking:** фотограф должен работать; окончание позже начала, один день; не в прошлом; студия 09:00–21:00; длительность
  1–8 ч, кратна 30 мин; участников не больше вместимости зала; фотограф и зал не заняты другим активным бронированием;
  статусы CREATED→CONFIRMED|CANCELLED, CONFIRMED→COMPLETED|CANCELLED; подтвердить можно только будущее, завершить — начавшееся;
  завершённое/отменённое не изменяется; нельзя удалить подтверждённое/завершённое или с платежами.
  Статус `CREATED`, ID и **стоимость** назначает сервер: часы × (ставка фотографа + цена зала) × коэффициент типа съёмки,
  +20 % в выходные, −10 % для VIP.
- **Payment:** нельзя принять платёж по отменённому бронированию; сумма не больше остатка к оплате; платёж по
  завершённому/отменённому бронированию нельзя изменить; платёж по завершённому нельзя удалить. Дату платежа ставит сервер.
