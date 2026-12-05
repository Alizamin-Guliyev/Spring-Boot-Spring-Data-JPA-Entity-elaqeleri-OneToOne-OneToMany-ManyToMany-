# school-api

JPA-da əsas əlaqə növlərini (OneToOne, OneToMany/ManyToOne, ManyToMany) göstərən REST API.

| Modul | Əlaqə |
| --- | --- |
| User ↔ Passport | OneToOne (iki tərəfli), `Gender` enum + `GenderConverter` |
| Department → Employee | OneToMany / ManyToOne |
| Student ↔ Course | ManyToMany, `@JoinTable` (`student_course`) |
| Author ↔ AuthorBook ↔ Book | ManyToMany, ayrıca 3-cü entity (`author_book`) |

## Texnologiyalar

Java 25, Spring Boot 4 (Web MVC, Data JPA), PostgreSQL 16 (Docker Compose), Lombok, MapStruct 1.6.3.

## İşə salmaq

1. PostgreSQL-i qaldırın (port `5433`, baza `school_api`):

   ```bash
   docker compose up -d
   ```

2. Mühit dəyişənlərini verin (bax: [Mühit dəyişənləri](#mühit-dəyişənləri-jwt_secret-və-admin_password)).

3. Proqramı işə salın:

   ```bash
   ./gradlew bootRun
   ```

   Windows-da: `gradlew.bat bootRun`

Proqram `http://localhost:8080` ünvanında işləyir, bütün endpoint-lər `/JPA_Entity` ilə başlayır
(`server.servlet.context-path`). Cədvəlləri Liquibase yaradır (`src/main/resources/db/changelog`), Hibernate isə `ddl-auto: validate` ilə yalnız yoxlayır.

Endpoint-ləri yoxlamaq üçün `postman/school-api.postman_collection.json` faylını Postman-a import edin.
Sorğular yuxarıdan aşağı ardıcıllıqla işlədiləndə hamısı uğurla keçir (silmə sorğuları sonuncu qovluqdadır).

### Mühit dəyişənləri (JWT_SECRET və ADMIN_PASSWORD)

JWT secret-i və ilk admin şifrəsi kodda və git-də saxlanmır, `application.yaml` onları mühit dəyişənlərindən oxuyur:

| Dəyişən | Nə üçündür | Tələb |
| --- | --- | --- |
| `JWT_SECRET` | Tokenləri imzalayan açar (`app.jwt.secret`) | Base64, ən az 32 bayt. Qısa olsa jjwt `WeakKeyException` atır |
| `ADMIN_PASSWORD` | İlk ADMIN hesabının şifrəsi (`app.security.admin.password`) | `AdminSeeder` bazada ADMIN yoxdursa `admin` / `admin@school.az` hesabını bu şifrə ilə yaradır |

Secret yaratmaq (Git Bash): `openssl rand -base64 32`

Verilmə yolları (dəyərlər nümunədir, real dəyərləri repoya yazmayın):

- **IntelliJ IDEA:** Run → Edit Configurations… → `SchoolApplication` → *Environment variables*:
  `JWT_SECRET=<secret>;ADMIN_PASSWORD=<şifrə>`
- **PowerShell:**

  ```powershell
  $env:JWT_SECRET="<secret>"; $env:ADMIN_PASSWORD="<şifrə>"; .\gradlew.bat bootRun
  ```

- **Git Bash / Linux:**

  ```bash
  export JWT_SECRET="$(openssl rand -base64 32)" ADMIN_PASSWORD="<şifrə>"
  ./gradlew bootRun
  ```

Dəyişənlər verilməsə proqram işə düşmür (`Could not resolve placeholder 'JWT_SECRET'`).
Secret dəyişəndə əvvəl verilmiş bütün tokenlər etibarsız olur (imza tutmur, 401 ERR-2703).

### Giriş

Yalnız `POST /api/auth/register`, `/login`, `/refresh` və Swagger açıqdır, qalan bütün endpoint-lər üçün
`Authorization: Bearer <accessToken>` header-i lazımdır. Swagger-də (`/JPA_Entity/swagger-ui.html`) əvvəlcə
`/api/auth/login` ilə token alın, sonra **Authorize** düyməsinə `accessToken`-i yazın.

## Endpoint-lər

Base URL: `http://localhost:8080/JPA_Entity`

### Users / Passport

| Metod | URL | Təsvir |
| --- | --- | --- |
| POST | `/api/users` | User yarat (email unikal) |
| GET | `/api/users/{id}` | User passport ilə birlikdə |
| GET | `/api/users/by-email?email=...` | Email ilə axtarış |
| GET | `/api/users?gender=MALE` | Hamısı; gender verilsə filter |
| GET | `/api/users/without-passport` | Passportu olmayan user-lər |
| PUT | `/api/users/{id}` | Yenilə (email başqasında varsa xəta) |
| DELETE | `/api/users/{id}` | Sil (passport da silinir) |
| POST | `/api/users/{id}/passport` | Passport əlavə et |
| GET | `/api/users/{id}/passport` | User-in passportu |
| DELETE | `/api/users/{id}/passport` | Passportu sil (orphanRemoval) |

### Departments

| Metod | URL | Təsvir |
| --- | --- | --- |
| POST | `/api/departments` | Departament yarat (ad unikal) |
| GET | `/api/departments/{id}` | İşçilər ilə birlikdə |
| GET | `/api/departments` | Hamısı (işçilərsiz) |
| GET | `/api/departments/without-employees` | İşçisi olmayanlar |
| PUT | `/api/departments/{id}` | Yenilə |
| DELETE | `/api/departments/{id}` | Sil (işçisi varsa xəta) |

### Employees

| Metod | URL | Təsvir |
| --- | --- | --- |
| POST | `/api/employees` | İşçi yarat (`departmentId` body-də) |
| GET | `/api/employees/{id}` | İşçi |
| GET | `/api/employees/department/{departmentId}` | Departamentin işçiləri |
| GET | `/api/employees/salary-range?min=500&max=2000` | Maaş aralığına görə |
| GET | `/api/employees/department/{id}/average-salary` | Orta maaş |
| PUT | `/api/employees/{id}` | Yenilə (departament dəyişə bilər) |
| DELETE | `/api/employees/{id}` | Sil (departament qalır) |

### Students

| Metod | URL | Təsvir |
| --- | --- | --- |
| POST | `/api/students` | Tələbə yarat |
| GET | `/api/students/{id}` | Kurslar ilə birlikdə |
| GET | `/api/students` | Hamısı |
| GET | `/api/students/without-courses` | Heç bir kursa yazılmayanlar |
| PUT | `/api/students/{id}` | Yenilə |
| DELETE | `/api/students/{id}` | Sil (kurslar qalır) |
| POST | `/api/students/{studentId}/courses/{courseId}` | Kursa yaz |
| DELETE | `/api/students/{studentId}/courses/{courseId}` | Kursdan çıxar |

### Courses

| Metod | URL | Təsvir |
| --- | --- | --- |
| POST | `/api/courses` | Kurs yarat (title unikal) |
| GET | `/api/courses` | Hamısı |
| GET | `/api/courses/{id}` | Biri |
| GET | `/api/courses/student/{studentId}` | Tələbənin kursları |
| GET | `/api/courses/{id}/students` | Kursun tələbələri |
| GET | `/api/courses/{id}/students/count` | Kursdakı tələbə sayı |
| PUT | `/api/courses/{id}` | Yenilə |
| DELETE | `/api/courses/{id}` | Sil (əvvəlcə tələbələrlə əlaqə qırılır) |

### Authors

| Metod | URL | Təsvir |
| --- | --- | --- |
| POST | `/api/authors` | Müəllif yarat (ad+soyad unikal) |
| GET | `/api/authors/{id}` | Müəllif |
| GET | `/api/authors?country=Azerbaijan` | Hamısı; country verilsə filter |
| GET | `/api/authors/without-books` | Kitabı olmayanlar |
| GET | `/api/authors/{id}/books` | Müəllifin kitabları |
| PUT | `/api/authors/{id}` | Yenilə |
| DELETE | `/api/authors/{id}` | Sil (kitablar qalır) |

### Books

| Metod | URL | Təsvir |
| --- | --- | --- |
| POST | `/api/books` | Kitab yarat (title unikal) |
| GET | `/api/books/{id}` | Müəlliflər ilə birlikdə |
| GET | `/api/books?title=java` | Hamısı; title verilsə axtarış |
| GET | `/api/books/cheaper-than?price=20` | Qiyməti ≤ price olanlar (artan sıra) |
| PUT | `/api/books/{id}` | Yenilə |
| DELETE | `/api/books/{id}` | Sil |
| POST | `/api/books/{bookId}/authors/{authorId}` | Kitaba müəllif bağla |
| DELETE | `/api/books/{bookId}/authors/{authorId}` | Əlaqəni sil |

POST sorğuları `201 Created`, DELETE sorğuları `204 No Content` qaytarır.

## Liquibase

### Liquibase əmrləri (Gradle plugin)

Əmrlər `build.gradle`-dakı `liquibase { activities { main { ... } } }` ayarları ilə işləyir (baza `localhost:5433/school_api`, context `dev`).
Baza `docker compose up -d` ilə işləməlidir. Windows-da `gradlew.bat`, Linux/macOS-da `./gradlew`.

| Əmr | Nə edir |
| --- | --- |
| `gradlew.bat update` | Hələ tətbiq olunmamış bütün changeSet-ləri tətbiq edir |
| `gradlew.bat status` | Tətbiq olunmamış (gözləyən) changeSet-lərin sayını və siyahısını göstərir |
| `gradlew.bat validate` | Changelog-u və tətbiq olunmuş changeSet-lərin checksum-larını yoxlayır |
| `gradlew.bat rollback "-PliquibaseTag=v1.0"` | `v1.0` tag-ından sonra gələn bütün changeSet-ləri tərsinə geri alır |

Tətbiq işə düşəndə Spring Boot `update`-i özü işlədir, əmrlər əl ilə yoxlama və rollback üçündür.

### databasechangelog və databasechangeloglock

`databasechangelog` cədvəlində hər tətbiq olunmuş changeSet bir sətirdir (id, author, fayl, checksum, `exectype`, `contexts`, `tag`).
Yoxlamaq üçün:

```sql
SELECT id, author, filename, exectype, contexts, tag
FROM databasechangelog
ORDER BY orderexecuted;
```

Bütün sətirlərdə `exectype = EXECUTED`, `100-*` seed changeSet-lərində `contexts = dev`, `005-1`-də isə `tag = v1.0` olmalıdır.

`databasechangeloglock` Liquibase-in kilid cədvəlidir. Liquibase işə düşəndə burada `locked = true` yazır və bitəndə geri `false` edir,
beləliklə eyni bazaya eyni anda iki proses (məs. tətbiqin iki nüsxəsi) dəyişiklik tətbiq edə bilmir.
Proses yarıda öldürülsə kilid `true` qala bilər, onda `UPDATE databasechangeloglock SET locked = false;` ilə əl ilə açılır.

### Checksum testi

1. Artıq tətbiq olunmuş changeSet-də uzunluğu dəyişin, məs. `003-create-students-courses.yaml`-da `title VARCHAR(100)` → `VARCHAR(120)`.
2. Tətbiqi başladın: `ValidationFailedException` (… checksum was … but is now …) xətası ilə dayanır.
3. Dəyişikliyi geri qaytarın, tətbiq yenidən normal başlayır.

### Validate testi

1. Entity-də bir sütun adını müvəqqəti dəyişin, məs. `Course`-da `@Column(name = "teacher")` → `@Column(name = "teacher_name")`.
2. Tətbiqi başladın: `ddl-auto: validate` səbəbindən `SchemaManagementException: Schema validation: missing column [teacher_name] in table [courses]` ilə başlamır.
3. Adı geri qaytarın.

### Rollback testi (Liquibase Gradle plugin)

Baza `docker compose up -d` ilə işləməlidir, tətbiqin özü işləməyə bilər.

```bash
gradlew.bat rollback -PliquibaseTag=v1.0
```

`100`, `007`, `006` changeSet-ləri tərsinə geri alınır: `courses.capacity` sütunu və `audit_logs` cədvəli silinir, seed data da silinir.

```sql
SELECT column_name FROM information_schema.columns WHERE table_name = 'courses';  -- capacity yoxdur
SELECT to_regclass('audit_logs');                                                 -- null
```

Sonra geri qaytarmaq:

```bash
gradlew.bat update
```

`capacity` və `audit_logs` yenidən yaranır.

### Niyə komanda ilə işləyəndə `ddl-auto: update` təhlükəlidir?

`update` hər developerin öz entity-lərinə baxıb bazanı səssizcə dəyişir: heç bir yerdə yazılmır nə, nə vaxt, kim tərəfindən dəyişdi.
O, sütun və ya cədvəl silmir, adı dəyişəndə köhnəsini saxlayıb yenisini əlavə edir, tip dəyişikliyini də düzgün etmir,
ona görə hər developerin bazası tədricən fərqli olur və prod bazası ilə uyğunsuzluq çıxır. Geri qaytarmaq (rollback) imkanı da yoxdur.

Liquibase sxem dəyişikliklərini kodla birlikdə git-də saxlanılan, ardıcıl nömrələnmiş changeSet-lərə çevirir.
Hər baza eyni changeSet-ləri eyni ardıcıllıqla alır, `databasechangelog` hansının tətbiq olunduğunu yadda saxlayır,
checksum tətbiq olunmuş changeSet-in sonradan dəyişdirilməsini tutur, `tag` və `rollback` ilə isə istənilən versiyaya geri qayıtmaq olur.

## Second-Level (L2) Cache

Hibernate L2 cache JCache + Ehcache ilə işləyir, region-lar `src/main/resources/ehcache.xml`-dadır.

| Entity / əlaqə | Strategiya | Region |
| --- | --- | --- |
| Department | READ_WRITE | `departments` (TTL 10 dəq) |
| Course | READ_WRITE | `courses` (TTL 10 dəq) |
| Author | READ_WRITE | `authors` |
| Book | NONSTRICT_READ_WRITE | `books` (TTL 2 dəq) |
| AuthorBook | READ_WRITE | `author-books` |
| Author.authorBooks, Book.authorBooks | READ_WRITE (collection) | `author-authorBooks`, `book-authorBooks` |
| `AuthorRepository.findAllByCountry` | query cache | `default-query-results-region` |

User, Passport, Employee, Student və AuditLog cache-lənmir (Employee-nin səbəbi `Employee.java`-da yazılıb).

### Cache endpoint-ləri (`/api/cache`)

| Metod | URL | Təsvir |
| --- | --- | --- |
| GET | `/api/cache/stats` | hit / miss / put sayları, query cache sayları, hər region-dakı element sayı |
| DELETE | `/api/cache` | bütün L2 cache-i təmizləyir |
| DELETE | `/api/cache/{region}` | bir entity region-unu təmizləyir (`departments`, `courses`, `authors`, `books`, `author-books`) |
| DELETE | `/api/cache/stats` | statistikanı sıfırlayır |

### Yoxlama addımları

1. **İkinci SELECT bazaya getmir.** `DELETE /api/cache` və `DELETE /api/cache/stats`, sonra `GET /api/courses/1` iki dəfə.
   Log-da yalnız bir `select ... from courses` görünür, `/api/cache/stats`-da `courses`: `missCount = 1`, `putCount = 1`, `hitCount = 1`.
2. **findById və JOIN FETCH fərqi.** `GET /api/courses/{id}` `findById` istifadə edir, ona görə cache-dən oxunur.
   `GET /api/departments/{id}` isə `findByIdWithEmployees` (JOIN FETCH) istifadə edir. Department cache-lənsə də,
   iki dəfə çağırdıqda log-da iki SELECT görünür, çünki JPQL sorğuları L2 cache-ə baxmır.
3. **Query cache.** `GET /api/authors?country=Azerbaijan` iki dəfə: ikinci dəfə SELECT yoxdur, `queryCacheHitCount = 1`.
   Sonra `POST /api/authors` ilə yeni müəllif əlavə edin: növbəti `GET /api/authors?country=Azerbaijan`-da SQL yenidən görünür
   (`queryCacheMissCount` artır) və yeni müəllif siyahıdadır. **Niyə:** `authors` cədvəlinə INSERT olanda Hibernate
   `default-update-timestamps-region`-da bu cədvəlin son dəyişmə vaxtını yeniləyir. Query cache nəticəsi bu vaxtdan əvvəl
   yazıldığı üçün köhnəlmiş sayılır və atılır, sorğu yenidən bazaya gedir. Query cache cədvəl səviyyəsində invalidate olunur:
   cədvəldə hər hansı dəyişiklik o cədvəldən oxuyan bütün sorğu nəticələrini etibarsız edir.
4. **Bulk update region-u təmizləyir.** `GET /api/courses/1`, `/2`, `/3` → `/api/cache/stats`-da `courses.elementCount = 3`.
   Sonra `PATCH /api/courses/2/capacity?capacity=40` (`@Modifying` JPQL). Yenidən stats: `courses.elementCount = 0`.
   Yalnız 2-ci kurs dəyişsə də, Hibernate hansı sətirlərin dəyişdiyini bilmədiyi üçün bütün region-u təmizləyir.
5. **Book update.** `GET /api/books/1` → `PUT /api/books/1` yeni `price` ilə → `GET /api/books/1` yeni qiyməti qaytarır.

### Suallar

**1. First-level və second-level cache arasındakı fərq nədir? Ömrü nə qədərdir?**

First-level cache `EntityManager`-in (Hibernate `Session`) özüdür (persistence context). Həmişə aktivdir, söndürmək olmur.
Yalnız həmin tranzaksiya/EntityManager daxilində işləyir: eyni id ilə ikinci `find` bazaya getmir. Ömrü EntityManager qədərdir,
tranzaksiya bitib EntityManager bağlananda silinir, başqa sorğular onu görmür.

Second-level cache `SessionFactory` (`EntityManagerFactory`) səviyyəsindədir və bütün EntityManager-lər, yəni bütün sorğular arasında paylaşılır.
Əl ilə aktiv edilir (`@Cacheable`, region, provider). Ömrü tətbiqin ömrü qədərdir, amma hər element TTL bitəndə,
heap limiti dolanda və ya evict olunanda silinir. Entity obyektini yox, onun sahələrinin "dehydrated" surətini saxlayır.

**2. READ_ONLY, NONSTRICT_READ_WRITE, READ_WRITE arasındakı fərq nədir? Book üçün niyə NONSTRICT_READ_WRITE?**

- **READ_ONLY**: heç vaxt dəyişməyən məlumat üçün. Ən sürətlisidir, entity update edilsə xəta verir.
- **NONSTRICT_READ_WRITE**: kilid qoymur. Update commit olunandan sonra cache-dəki element sadəcə silinir (invalidate),
  növbəti oxuma bazadan gəlir. Commit ilə invalidate arasında qısa müddət başqa tranzaksiya köhnə dəyəri görə bilər.
- **READ_WRITE**: yazma zamanı elementə soft-lock qoyur, kilid olduğu müddətdə başqaları cache-dən yox, bazadan oxuyur.
  Köhnə məlumat görünmür (read committed), amma bir az daha bahalıdır.

Kitab məlumatı (ad, qiymət, səhifə sayı) nadir dəyişir və qiymətin bir anlıq köhnə görünməsi kritik deyil.
Ona görə kilid xərci olmayan NONSTRICT_READ_WRITE kifayətdir. TTL-i də qısa (2 dəq) olduğu üçün köhnə məlumat uzun qalmır.

**3. Query cache niyə tək başına işləmir və entity cache olmadan nə baş verir?**

Query cache sorğunun nəticəsində entity-lərin özünü yox, yalnız id-lərini saxlayır
(məs. `country = 'Azerbaijan'` → `[1, 2]`). Hibernate sonra hər id üçün entity-ni L2 entity cache-dən götürür.
Həm də `default-update-timestamps-region`-a baxır: cədvəl sorğudan sonra dəyişibsə, nəticəni köhnə sayıb atır.

Entity cache olmasa, id-lər cache-dən gəlir, amma hər id üçün ayrıca `SELECT ... WHERE id = ?` gedir (N+1 problemi).
Yəni bir sorğu əvəzinə N sorğu olur və query cache faydalı olmaq əvəzinə işi yavaşladır.
Ona görə `Author` entity-si də cache-lənib.

## Transaction Propagation

Ssenarilərdə tranzaksiyanın yaradılması, qoşulması və dayandırılması log-da `JpaTransactionManager` (debug) sətirlərində görünür.
Xətalar `GlobalExceptionHandler` ilə qaytarılır: 404 (tapılmadı), 400 (səhv parametr), 409 (biznes qaydası, MANDATORY).

| Ssenari | Endpoint | Metodlar |
| --- | --- | --- |
| C1 – REQUIRED | `POST /api/employees/{id}/transfer` body `{ "departmentId": 2, "raisePercent": 15 }` | `EmployeeService.transfer` → `SalaryService.raise` |
| C2 – REQUIRES_NEW | eyni sorğu | `AuditLogService.log` |
| C3 – MANDATORY | `POST /api/tx-demo/reserve-seat/{courseId}` | `EnrollmentService.reserveSeat` |

### C1 – REQUIRED

- Uğurlu: `POST /api/employees/1/transfer` `{ "departmentId": 2, "raisePercent": 15 }` → 200, işçi 2-ci departamentdə, maaş 15% artıb.
- Limit keçəndə: `POST /api/employees/4/transfer` `{ "departmentId": 2, "raisePercent": 200 }` → 409 (yeni maaş 12300 > 10000).
  Log: `Creating new transaction ... transfer` → `Participating in existing transaction` (raise) →
  `Participating transaction failed - marking existing transaction as rollback-only` → `Initiating transaction rollback`.
  Bazada işçi köhnə departamentdə qalır:

  ```sql
  SELECT id, department_id, salary FROM employees WHERE id = 4;   -- department_id = 1, salary = 4100.00
  ```

### C2 – REQUIRES_NEW

Eyni xətalı sorğudan sonra log-da `Suspending current transaction, creating new transaction ... AuditLogService.log` →
`Committing JPA transaction` → `Resuming suspended transaction` → əsas tranzaksiyanın `Rolling back` sətri görünür.

```sql
SELECT action, entity_id, status, message FROM audit_logs;   -- 4 | FAILED sətri qalıb
```

**Müqayisə:** `AuditLogService.log`-da `Propagation.REQUIRES_NEW`-u müvəqqəti `Propagation.REQUIRED` edin, tətbiqi yenidən başladın
və eyni xətalı sorğunu göndərin. Audit əsas tranzaksiyaya qoşulur və onunla birlikdə rollback olur, yeni FAILED sətri yaranmır.
Sonra `REQUIRES_NEW`-a qaytarın.

### C3 – MANDATORY

- `POST /api/tx-demo/reserve-seat/1` → 409:
  `No existing transaction found for transaction marked with propagation 'mandatory'`. Controller-də `@Transactional` yoxdur.
- Normal yol: `POST /api/students/{studentId}/courses/{courseId}` (`StudentService.enroll`, REQUIRED) içindən çağırılır və işləyir.
  "Data Structures" (id 4, capacity 3) kursuna 3 tələbə yazılır, 4-cüsü 409 alır (`Course 4 is full`).

### Self-invocation testi

1. `SalaryService.raise`-i `EmployeeService`-in içinə köçürün, `@Transactional(propagation = Propagation.REQUIRES_NEW)` verin
   və `transfer`-də `salaryService.raise(...)` əvəzinə `raise(...)` (yəni `this.raise`) çağırın.
2. Transfer sorğusunu göndərin: log-da raise üçün `Suspending current transaction, creating new transaction` sətri **yoxdur**.
   Səbəb: Spring tranzaksiyanı proxy vasitəsilə idarə edir, `this.raise(...)` proxy-dən keçmir və annotasiya nəzərə alınmır.
3. Kodu geri qaytarın (`SalaryService.raise`).

### Bonus – NESTED (edilmədi)

`Propagation.NESTED` JDBC savepoint tələb edir. `JpaTransactionManager` + Hibernate (`HibernateJpaDialect`) savepoint-i dəstəkləmir:
`NestedTransactionNotSupportedException: JpaDialect does not support savepoints`. Bunun üçün transaction manager-i
dəyişmək lazım olardı, bu isə Hissə C-dəki `JpaTransactionManager` log-larını dəyişərdi, ona görə bonus edilmədi.

### Suallar

**1. REQUIRES_NEW hansı halda connection pool-u tükəndirə bilər?**

REQUIRES_NEW xarici tranzaksiyanı dayandırır, amma onun DB connection-unu buraxmır, daxili tranzaksiya üçün pool-dan **ikinci** connection götürür.
Yəni hər belə sorğu eyni anda 2 connection tutur. Pool ölçüsü N olsa və N paralel sorğu xarici tranzaksiyanı açıb REQUIRES_NEW-a çatsa,
hamısı ikinci connection gözləyir, heç biri birincisini buraxmır, deadlock və `Connection is not available, request timed out` alınır.
Daxili REQUIRES_NEW-un içində yenə REQUIRES_NEW (zəncir) və ya dövrdə çağırış vəziyyəti daha da pisləşdirir.

**2. Checked exception atılanda Spring default olaraq rollback edirmi? rollbackFor nə vaxt lazımdır?**

Xeyr. Default olaraq Spring yalnız `RuntimeException` və `Error` üçün rollback edir, checked exception (`Exception`, `IOException` və s.)
atılanda tranzaksiya **commit** olunur. Checked exception-da da geri qaytarmaq lazımdırsa,
`@Transactional(rollbackFor = Exception.class)` (və ya konkret sinif) yazılır.
Əksinə, müəyyən runtime exception-da commit lazımdırsa, `noRollbackFor` istifadə olunur.

**3. C1-də daxili metod exception atıb, xarici metod onu catch edib udarsa nə baş verir?**

`SalaryService.raise` REQUIRED-dir və xarici tranzaksiyaya qoşulub. Exception onun proxy-sindən çıxanda Spring
ortaq tranzaksiyanı **rollback-only** kimi işarələyir (`Participating transaction failed - marking existing transaction as rollback-only`).
Xarici `transfer` exception-u catch edib normal bitirsə, Spring commit etməyə çalışır, rollback-only işarəsini görür,
tranzaksiyanı yenə də rollback edir və `UnexpectedRollbackException: Transaction silently rolled back because it has been marked as rollback-only` atır.
Yəni catch etmək dəyişiklikləri xilas etmir. Daxili addım ayrıca uğursuz ola bilməlidirsə, o REQUIRES_NEW (və ya NESTED) olmalıdır.

## Isolation Level

Hər ssenari iki paralel sorğu ilə göstərilir: biri `delayMs` qədər gözləyir (`Thread.sleep`), digəri bu müddətdə məlumatı dəyişir.
`isolation` parametrinə görə `IsolationDemoService`-də uyğun `@Transactional(isolation = ...)` metodu çağırılır.

| Ssenari | Səviyyələr | Anomaliya | Endpoint |
| --- | --- | --- | --- |
| D1 | READ_COMMITTED vs REPEATABLE_READ | Non-repeatable read | `GET /api/isolation/departments/{id}/salary-report?isolation=...&delayMs=8000` |
| D2 | READ_COMMITTED vs REPEATABLE_READ | Lost update | `POST /api/isolation/employees/{id}/raise?amount=100&isolation=...&delayMs=8000` |
| D3 | REPEATABLE_READ vs SERIALIZABLE | Write skew | `POST /api/isolation/courses/{courseId}/enroll/{studentId}?isolation=...&delayMs=8000` |

D3 üçün `100-seed-data.yaml`-a `100-7` changeSet-i əlavə olunub: "Git Basics" (id 5) kursunun `capacity`-si 1 olur.

### Skript

Postman-da iki tab sorğuları ardıcıl göndərə bilər, ona görə `scripts/isolation-demo.sh` istifadə olunur.
Tətbiq işləyərkən Git Bash-da:

```bash
bash scripts/isolation-demo.sh
```

Skript hər ssenarini əvvəl zəif, sonra güclü səviyyə ilə işlədir. Gözlənilən nəticə:

| Ssenari | Zəif səviyyə | Güclü səviyyə |
| --- | --- | --- |
| D1 | READ_COMMITTED: `firstAvg` ≠ `secondAvg` | REPEATABLE_READ: `firstAvg` = `secondAvg` |
| D2 | READ_COMMITTED: hər iki sorğu 200, amma maaş cəmi +100 artır (bir yeniləmə itir) | REPEATABLE_READ: biri 200, digəri 409 `could not serialize access due to concurrent update` |
| D3 | REPEATABLE_READ: hər iki tələbə yazılır, kursda 2 tələbə (capacity 1 aşılır) | SERIALIZABLE: biri 200, digəri 409 `could not serialize access due to read/write dependencies` |

409 cavabını `GlobalExceptionHandler` `ConcurrencyFailureException` üçün qaytarır.

### Bonus – retry

D2 və D3 endpoint-lərinə `&retry=true` əlavə etdikdə `RetryService` konflikt (409) alan əməliyyatı 3 dəfəyə qədər təkrarlayır.
`RetryService`-də `@Transactional` yoxdur, hər cəhd `IsolationDemoService`-in proxy-si ilə yeni tranzaksiyada işləyir və təzə məlumat oxuyur.
Məsələn, D2 REPEATABLE_READ + `retry=true`: ikinci sorğu təkrar cəhddə yeni maaşı oxuyur və nəticə düzgün +200 olur.
D3 SERIALIZABLE + `retry=true`: ikinci cəhd kursu dolu görür və `Course 5 is full` (409) qaytarır.

### Suallar

**1. PostgreSQL-də READ_UNCOMMITTED niyə əslində READ_COMMITTED kimi işləyir? Dirty read-i niyə göstərə bilmirik?**

PostgreSQL MVCC (multi-version concurrency control) istifadə edir: hər sətrin bir neçə versiyası saxlanılır və hər sorğu yalnız
**commit olunmuş** versiyaları görən snapshot ilə oxuyur. Commit olunmamış versiyanı oxumaq mexanizmi ümumiyyətlə yoxdur.
Ona görə PostgreSQL READ_UNCOMMITTED-i qəbul edir, amma daxildə READ_COMMITTED kimi işlədir
(ANSI buna icazə verir: səviyyə tələb olunandan güclü ola bilər). Dirty read PostgreSQL-də heç bir səviyyədə baş vermir, ona görə göstərmək olmur.

**2. PostgreSQL-in REPEATABLE_READ-i ANSI standartından nə ilə güclüdür (phantom read)?**

ANSI standartında REPEATABLE_READ yalnız artıq oxunmuş sətirlərin dəyişməməsini təmin edir, phantom read-ə (eyni şərtlə təkrar sorğuda
yeni sətirlərin görünməsinə) icazə verir. PostgreSQL-də REPEATABLE_READ tranzaksiyanın əvvəlində götürülmüş **bir snapshot** ilə işləyir
(snapshot isolation). Tranzaksiya boyu bütün sorğular eyni snapshot-u görür, ona görə başqalarının sonra commit etdiyi yeni sətirlər də görünmür.
Yəni phantom read də olmur. Üstəlik, eyni sətri başqa tranzaksiya dəyişibsə, UPDATE `could not serialize access` xətası ilə düşür (D2).
Amma write skew (D3) hələ də mümkündür, onu yalnız SERIALIZABLE (SSI) tutur.

**3. D2-ni isolation dəyişmədən necə həll etmək olar?**

- **Optimistic lock (`@Version`)**: entity-yə `@Version private Long version;` əlavə olunur. UPDATE `WHERE id = ? AND version = ?` ilə gedir.
  Başqa tranzaksiya artıq dəyişibsə, 0 sətir yenilənir və `OptimisticLockException` (`ObjectOptimisticLockingFailureException`) atılır.
  Kilid yoxdur, oxuma sürətlidir, konflikt nadir olanda yaxşıdır. Konflikt olanda əməliyyatı təkrarlamaq (retry) lazımdır.
- **Pessimistic lock (`PESSIMISTIC_WRITE`)**: repository-də `@Lock(LockModeType.PESSIMISTIC_WRITE)` ilə oxumaq `SELECT ... FOR UPDATE` göndərir.
  İkinci tranzaksiya birincinin commit-ini **gözləyir**, sonra yeni dəyəri oxuyur, ona görə nəticə düzgün +200 olur və xəta yoxdur.
  Konflikt tez-tez olanda etibarlıdır, amma sorğular növbəyə düzülür, kilid uzun saxlanılarsa performans düşür və deadlock riski var.
- Üçüncü yol: atomik update, məs. `UPDATE Employee e SET e.salary = e.salary + :amount WHERE e.id = :id`. Hesablamanı baza özü edir, oxu-yaz arası boşluq olmur.

## Stateful JWT – blacklist cache (bonus)

`JwtAuthenticationFilter` hər qorunan sorğuda `TokenBlacklistService.isBlacklisted(jti)` çağırır. Hər dəfə bazaya
getməmək üçün nəticə Caffeine cache-də **1 dəqiqə** saxlanır. Token blacklist-ə düşəndə (`blacklist(...)`) həmin
jti üçün cache-ə dərhal `true` yazılır, ona görə bu nüsxədə logout gözləmədən təsir edir.

**Niyə "blacklist-də yoxdur" (`false`) nəticəsini uzun müddət cache-ləmək təhlükəlidir?**

- `true` nəticəsi heç vaxt köhnəlmir: ləğv edilmiş token bir daha etibarlı olmur.
- `false` isə istənilən an köhnələ bilər. Tətbiqin bir neçə nüsxəsi eyni bazaya qoşulubsa, logout (və ya şifrə
  dəyişmə, admin-in hesabı söndürməsi) başqa nüsxədə olur və bu nüsxənin cache-i bundan xəbər tutmur. Cache-də
  `false` qaldıqca ləğv edilmiş token burada işləməyə davam edir.
- Yəni cache TTL-i "logout-dan sonra token ən çox nə qədər işləyə bilər" müddətidir. TTL uzun olsa (məs. 15 dəqiqə),
  stateful JWT-nin bütün mənası itər – logout-dan sonra token access tokenin bütün ömrü boyu işləyə bilər.
  Ona görə TTL qısa (1 dəqiqə) seçilib: bazaya sorğu sayı azalır, risk pəncərəsi isə kiçik qalır.
