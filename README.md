# KodaDesk — HelpDesk Management System

KodaDesk adalah aplikasi RESTful HelpDesk Management System yang dibangun menggunakan Java dan Spring Boot. Aplikasi ini menyediakan fitur pengelolaan tiket bantuan, kategori, lampiran, pencarian dan penyaringan tiket, ekspor CSV, serta monitoring aplikasi.

## Fitur Utama

### 1. Pengelolaan Tiket (Ticket Management)
- Membuat, melihat, memperbarui, dan menghapus tiket.
- Pembuatan ticket number unik secara otomatis.
- Tingkat prioritas tiket: `LOW`, `MEDIUM`, `HIGH`, dan `CRITICAL`.
- Status tiket: `OPEN`, `IN_PROGRESS`, `RESOLVED`, dan `CLOSED`.
- Relasi tiket dengan kategori.
- Validasi request dan penerapan business rule.

### 2. Pengelolaan Kategori (Category Management)
- Membuat, melihat, memperbarui, dan menghapus kategori.
- Validasi data kategori.
- Kategori tersimpan di PostgreSQL dan terhubung ke support team aktif.

### 3. Pengelolaan Lampiran (Attachment Management)
- Mengunggah dan mengunduh lampiran tiket.
- Menghapus lampiran.
- Validasi ukuran dan ekstensi file.
- Verifikasi MIME type dan file signature menggunakan Apache Tika.
- Penggunaan nama file yang dibuat oleh server.
- Perlindungan terhadap path traversal.
- Lokasi penyimpanan file yang dapat dikonfigurasi.

Format file yang didukung: PDF, PNG, JPG, dan JPEG.

### 4. Pencarian, Filter, Pengurutan, dan Ekspor
- Pencarian tiket berdasarkan ticket number, judul, nama requester, dan email requester.
- Filter berdasarkan kategori, prioritas, dan status.
- Pengurutan berdasarkan judul, prioritas, status, ticket number, dan tanggal pembuatan.
- Pengurutan ascending dan descending.
- Pagination.
- Ekspor data tiket yang telah difilter ke CSV.
- CSV escaping dan perlindungan terhadap CSV formula injection.

### 5. Pemrosesan Request dan Keamanan
- Servlet Filter untuk request logging dan security headers.
- HandlerInterceptor untuk pencatatan siklus pemrosesan request.
- Spring AOP untuk mengukur waktu eksekusi service.
- Correlation ID menggunakan MDC.
- Konfigurasi CORS.
- Security headers pada HTTP response.

### 6. Logging dan Monitoring
- Logging menggunakan SLF4J dan Logback.
- Correlation ID pada application logs.
- Spring Boot Actuator.
- Endpoint health dan informasi aplikasi.
- Monitoring JVM dan HTTP metrics.
- Prometheus metrics endpoint.
- Konfigurasi informasi saat aplikasi dijalankan.

### 7. Dokumentasi API
- Dokumentasi API berbasis OpenAPI.
- Scalar sebagai antarmuka dokumentasi API.
- Eksplorasi dan pengujian endpoint secara interaktif.

### 8. Pengujian
- JUnit 5.
- Mockito.
- Spring Boot Testing.
- MockMvc untuk pengujian controller.
- Unit test untuk service, repository, validator, dan mapper.
- Integration test untuk memastikan application context dapat berjalan.

---

## Teknologi yang Digunakan

| Teknologi | Kegunaan |
|---|---|
| Java 25 | Bahasa pemrograman |
| Spring Boot 4.2.0 | Backend framework |
| Maven | Build dan dependency management |
| Spring WebMVC | Pengembangan REST API |
| Spring Validation | Validasi request |
| Spring AOP | Monitoring waktu eksekusi |
| Apache Tika 4.2.0 | Validasi konten file |
| Spring Boot Actuator | Monitoring aplikasi |
| Micrometer Prometheus | Integrasi metrics |
| SpringDoc OpenAPI | Spesifikasi dokumentasi API |
| Scalar | Antarmuka dokumentasi API |
| Lombok | Mengurangi boilerplate code |
| JUnit 5 | Pengujian |
| Mockito | Mocking dan unit testing |
| MockMvc | Pengujian controller |

---

## Struktur Proyek

Kode dikelompokkan berdasarkan fitur, kemudian berdasarkan layer. Ticket comments, attachments, dan histories merupakan fitur terpisah agar tanggung jawab ticket tetap terfokus.

```text
HelpDeskManagementSystem/
├── src/
│   ├── main/
│   │   ├── java/com/example/HelpDeskManagementSystem/
│   │   │   ├── auth/{controller,service}/
│   │   │   ├── category/{controller,dto,entity,mapper,repository,service}/
│   │   │   ├── role/{controller,entity,repository,service}/
│   │   │   ├── supportteam/{controller,entity,mapper,repository,service}/
│   │   │   ├── supportteammember/{controller,entity,mapper,repository,service}/
│   │   │   ├── ticket/{controller,dto,entity,mapper,query,repository,service}/
│   │   │   ├── ticketattachment/{controller,dto,entity,repository,service}/
│   │   │   ├── ticketcomment/{controller,dto,entity,mapper,repository,service}/
│   │   │   ├── tickethistory/{dto,entity,mapper,repository,service}/
│   │   │   ├── user/{controller,entity,repository,security,service}/
│   │   │   ├── config/
│   │   │   ├── exceptions/
│   │   │   └── ...
│   │   └── resources/
│   │       ├── db/migration/
│   │       ├── db/dev/
│   │       └── Http/
│   └── test/
├── pom.xml
└── README.md
```

Setiap fitur memiliki layer yang sesuai, seperti controller untuk HTTP, service untuk aturan bisnis, repository untuk persistence, entity untuk model database, serta DTO/mapper untuk kontrak API. File lampiran disimpan di filesystem; metadata tiket dan fitur lainnya disimpan di PostgreSQL.

## Database dan Konfigurasi

Aplikasi memakai PostgreSQL untuk persistence dan Flyway untuk versioning schema. Hibernate memakai `ddl-auto=validate`; perubahan schema harus dibuat sebagai migrasi baru, bukan dibuat otomatis oleh Hibernate. Jangan mengubah migrasi Flyway yang sudah pernah dijalankan pada database; tambahkan versi migrasi baru.

Profile `dev` menjalankan migrasi umum dari `db/migration` dan seed khusus development dari `db/dev`. Profile `prod` hanya memakai migrasi umum. Migrasi historis V4 pernah membuat sample accounts pada database lama; file migrasi itu tetap dipertahankan agar checksum Flyway tetap valid. Migrasi terbaru menonaktifkan akun legacy tersebut di semua profile, lalu mengaktifkannya kembali hanya pada profile `dev`.

Salin `.env.example` ke `.env`, lalu atur nilai lokal yang diperlukan (jangan commit `.env`):

```properties
SPRING_PROFILES_ACTIVE=dev
DB_URL=jdbc:postgresql://localhost:5432/helpdesk_db
DB_USERNAME=helpdesk
DB_PASSWORD=<password-lokal>
JWT_SECRET=<secret-acak-minimal-32-byte>
```

`DB_POOL_MAX_SIZE` dan `DB_POOL_MIN_IDLE` dapat diatur untuk konfigurasi connection pool. Profile `prod` juga memerlukan `CORS_ALLOWED_ORIGIN`. Buat database dan user PostgreSQL sebelum menjalankan aplikasi.

Jalankan menggunakan profile dev:

```bash
mvn spring-boot:run
```

Profile production:

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=prod"
```

Jangan gunakan kredensial sample atau secret development untuk deployment.

---

## Persyaratan

Sebelum menjalankan aplikasi, pastikan perangkat sudah memiliki:

- Java Development Kit (JDK) 25.
- Apache Maven.
- Git.

Periksa instalasi melalui terminal:

```bash
java -version
mvn -version
git --version
```

## Instalasi

Clone repository:

```bash
git clone <URL_REPOSITORY_GITHUB>
```

Masuk ke direktori proyek:

```bash
cd HelpDeskManagementSystem
```

## URL Aplikasi

Aplikasi berjalan pada:

```text
http://localhost:8080
```

Konfigurasi CORS development mengizinkan origin berikut:

```text
http://localhost:5173
http://localhost:5174
```

HTTP method yang diizinkan:

```text
GET, POST, PUT, PATCH, DELETE, OPTIONS
```

Header yang diizinkan:

```text
Content-Type, Authorization, Accept, X-Correlation-ID
```

### Penyimpanan Lampiran

Direktori default yang dikonfigurasi untuk penyimpanan file lampiran:

```text
./storage/attachments
```

Ukuran maksimal satu file adalah 5 MB.

---

## Dokumentasi API

KodaDesk menggunakan Scalar sebagai antarmuka dokumentasi API interaktif.

Jalankan aplikasi terlebih dahulu, kemudian akses:

| Resource | URL |
|---|---|
| Scalar UI | `http://localhost:8080/scalar` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |

Melalui Scalar, pengguna dapat melihat daftar endpoint, memeriksa struktur request dan response, serta mencoba API secara langsung.

---

## Daftar Endpoint API

Seluruh endpoint aplikasi menggunakan base path `/api`.

### Ticket Endpoints

| Method | Endpoint | Deskripsi |
|---|---|---|
| POST | `/api/tickets` | Membuat tiket |
| GET | `/api/tickets` | Mencari dan melakukan pagination tiket |
| GET | `/api/tickets/{id}` | Mengambil tiket berdasarkan ID |
| GET | `/api/tickets/report/{reportNumber}` | Mengambil tiket berdasarkan ticket number |
| PUT | `/api/tickets/{id}` | Memperbarui tiket |
| DELETE | `/api/tickets/{id}` | Menghapus tiket |
| GET | `/api/tickets/export` | Mengekspor tiket ke CSV |

#### Parameter Pencarian dan Pagination

| Parameter | Deskripsi |
|---|---|
| `search` | Pencarian berdasarkan ticket number, judul, nama requester, atau email |
| `categoryId` | Filter berdasarkan ID kategori |
| `priority` | Filter berdasarkan prioritas tiket |
| `status` | Filter berdasarkan status tiket |
| `sortBy` | Kolom yang digunakan untuk pengurutan |
| `direction` | Arah pengurutan: `ASC` atau `DESC` |
| `page` | Nomor halaman dimulai dari 0, default `0` |
| `size` | Jumlah data per halaman, default `10`, maksimal `100` |

Contoh request:

```http
GET /api/tickets?search=network&priority=HIGH&status=OPEN&page=0&size=10
```

Pembuatan tiket memerlukan `categoryId`, `title`, `description`, `ticketType`, dan `priority`. Identitas requester diambil dari access token JWT; client tidak mengirim `requesterId`.

Registrasi requester menerima `username`, `fullName`, `email`, `phone` (opsional), dan `password`. `employeeNumber` dibuat otomatis oleh backend dan dikembalikan pada response; client tidak boleh meminta pengguna mengisinya.

### Ringkasan dan Workflow Ticket

| Method | Endpoint | Deskripsi |
|---|---|---|
| GET | `/api/tickets/summary` | Jumlah tiket per status dan total, dibatasi sesuai akses pengguna |
| POST | `/api/tickets/{id}/assign` | Supervisor menugaskan agent |
| POST | `/api/tickets/{id}/start` | Agent mulai mengerjakan |
| POST | `/api/tickets/{id}/hold` | Agent menahan tiket dengan alasan |
| POST | `/api/tickets/{id}/continue` | Agent melanjutkan pekerjaan |
| POST | `/api/tickets/{id}/resolve` | Agent menyelesaikan tiket dengan ringkasan |
| POST | `/api/tickets/{id}/reopen` | Requester membuka kembali tiket yang resolved |
| POST | `/api/tickets/{id}/confirm` | Requester mengonfirmasi penyelesaian |
| POST | `/api/tickets/{id}/cancel` | Membatalkan tiket dengan alasan |
| GET | `/api/tickets/{id}/histories` | Melihat riwayat perubahan ticket |
| POST/GET | `/api/tickets/{ticketId}/comments` | Membuat/membaca komentar dan internal note |

Response ringkasan berisi `total` dan `counts` untuk setiap status (`OPEN`, `IN_PROGRESS`, `PENDING`, `RESOLVED`, `CLOSED`, `CANCELLED`).

### Autentikasi dan Akses

| Method | Endpoint | Deskripsi |
|---|---|---|
| POST | `/api/auth/login` | Login dan memperoleh bearer JWT |
| GET | `/api/auth/me` | Melihat identitas user yang sedang login |
| POST | `/api/auth/register` | Registrasi requester pada profile development saja |

Gunakan header `Authorization: Bearer <token>` untuk endpoint terlindungi. Scope ticket mengikuti role:

| Role | Akses data ticket |
|---|---|
| `REQUESTER` | Ticket yang dibuat sendiri |
| `AGENT` | Ticket yang ditugaskan kepada agent |
| `SUPERVISOR` | Ticket dari support team yang diawasi |
| `ADMIN` | Seluruh ticket |

Assignment dan perubahan ticket menggunakan field `version` dari response untuk mendeteksi update bersamaan. Perubahan status dilakukan melalui workflow ticket agar aturan transisi dan history tetap diterapkan.

### Category Endpoints

| Method | Endpoint | Deskripsi |
|---|---|---|
| POST | `/api/categories` | Membuat kategori |
| GET | `/api/categories` | Mengambil seluruh kategori |
| GET | `/api/categories/{id}` | Mengambil kategori berdasarkan ID |
| PUT | `/api/categories/{id}` | Memperbarui kategori |
| DELETE | `/api/categories/{id}` | Menghapus kategori |

Pembuatan dan pembaruan kategori memerlukan `code`, `name`, dan `supportTeamId`.

### Attachment Endpoints

| Method | Endpoint | Deskripsi |
|---|---|---|
| POST | `/api/tickets/{ticketId}/attachments` | Mengunggah lampiran tiket |
| GET | `/api/tickets/{ticketId}/attachments` | Mengambil daftar lampiran tiket |
| GET | `/api/attachments/{attachmentId}/download` | Mengunduh lampiran |
| DELETE | `/api/attachments/{attachmentId}` | Menghapus lampiran |

Untuk mengunggah file, gunakan format `multipart/form-data` dengan nama field:

```text
file
```

---

## Monitoring Aplikasi

KodaDesk menyediakan endpoint Spring Boot Actuator untuk monitoring aplikasi.

| Endpoint | Deskripsi |
|---|---|
| `/actuator/health` | Status kesehatan aplikasi |
| `/actuator/info` | Informasi aplikasi |
| `/actuator/metrics` | Daftar metrics aplikasi |
| `/actuator/prometheus` | Metrics dalam format Prometheus |

Contoh request:

```http
GET http://localhost:8080/actuator/health
```

---

## Menjalankan Pengujian

Untuk menjalankan seluruh test:

```bash
mvn clean test
```

Test suite mencakup:

- Attachment service dan validator.
- Attachment repository.
- Attachment controller.
- Category service dan controller.
- Ticket service dan controller.
- Ticket mapper.
- CSV exporter.
- Spring application context.

---

## Catatan Penyimpanan Data

Ticket, category, user, support team, comment, attachment metadata, dan history tersimpan secara persisten di PostgreSQL. Konten file attachment disimpan pada direktori filesystem yang dikonfigurasi dan tidak ikut disimpan di database.

---

## Weekly 11 — Approval, Notification, Audit Logging & Streaming Reports

Migrasi Flyway `V10__weekly11_database_extension.sql` menambahkan kolom `categories.requires_approval` serta tabel `ticket_approvals`, `notifications`, dan `audit_logs` (termasuk `correlation_id` pada audit log). Hibernate tetap memakai `ddl-auto=validate`.

### Endpoint Baru

| Method | Endpoint | Akses | Deskripsi |
|---|---|---|---|
| GET | `/api/approvals` | SUPERVISOR, ADMIN | Mencari pengajuan approval |
| GET | `/api/approvals/{id}` | SUPERVISOR, ADMIN | Detail approval dalam scope tim |
| GET | `/api/approvals/ticket/{ticketId}` | SUPERVISOR, ADMIN | Approval berdasarkan ticket |
| POST | `/api/approvals/{id}/approve` | SUPERVISOR | Menyetujui approval (`version` wajib) |
| POST | `/api/approvals/{id}/reject` | SUPERVISOR | Menolak approval (`version` dan `rejectionReason` wajib) |
| GET | `/api/notifications` | Semua role | Notifikasi milik pengguna sendiri |
| GET | `/api/notifications/unread-count` | Semua role | Jumlah notifikasi belum dibaca |
| PATCH | `/api/notifications/{id}/read` | Semua role | Menandai notifikasi sendiri sebagai dibaca |
| POST | `/api/notifications/read-all` | Semua role | Menandai semua notifikasi sendiri sebagai dibaca |
| GET | `/api/audit-logs` | ADMIN | Pencarian, filter, sort, dan pagination audit log (append-only) |
| GET | `/api/reports/tickets` | SUPERVISOR, ADMIN | Ticket Report (CSV streaming) |
| GET | `/api/reports/approvals` | SUPERVISOR, ADMIN | Approval Report (CSV streaming) |

`GET /api/tickets/export` kini memakai Apache Commons CSV, DTO projection, `StreamingResponseBody`, batching dengan urutan konsisten, UTF-8, `Content-Disposition`, `Cache-Control: no-store`, serta pencegahan CSV formula injection. Akses dibatasi pada ADMIN (seluruh data) dan SUPERVISOR (support team yang diawasinya). Setiap export yang diizinkan mencatat `REPORT_EXPORT_REQUESTED` pada audit log.

### Integrasi Email Eksternal

Konfigurasi melalui environment variable (lihat `.env.example`):

```properties
EXTERNAL_EMAIL_BASE_URL=
EXTERNAL_EMAIL_API_KEY=
EXTERNAL_EMAIL_CONNECT_TIMEOUT_MS=2000
EXTERNAL_EMAIL_READ_TIMEOUT_MS=3000
EXTERNAL_EMAIL_MAX_ATTEMPTS=3
EXTERNAL_EMAIL_RETRY_DELAY_MS=250
```

Kosongkan `EXTERNAL_EMAIL_BASE_URL` untuk menonaktifkan pengiriman email tanpa mengganggu proses bisnis. `ExternalEmailClient` memakai `RestClient` dengan connection/read timeout dan retry terbatas untuk kegagalan sementara (`ResourceAccessException`, HTTP 429/502/503/504). Event `@TransactionalEventListener(phase = AFTER_COMMIT)` dan `@Async("notificationTaskExecutor")` memastikan notifikasi dan email hanya berjalan setelah commit; kegagalan provider tidak membatalkan perubahan ticket/approval dan tidak mencatat API key ke log atau audit log.

### Strategi Penyimpanan Token JWT (Frontend)

Ketika frontend React diintegrasikan, gunakan **in-memory access token** pada modul authentication state (bukan `localStorage`/`sessionStorage`), kirim melalui header `Authorization: Bearer <token>`, dan hapus state saat logout atau saat menerima HTTP 401/token expired. Untuk sesi yang bertahan setelah reload, gunakan **refresh token yang disimpan pada HttpOnly, Secure, SameSite cookie** yang dikelola server (bukan dapat dibaca JavaScript); jika backend belum menyediakan refresh endpoint, pengguna melakukan login ulang setelah reload. Simpan base URL API pada variabel environment frontend (mis. `VITE_API_BASE_URL`) dan jangan pernah menyimpan API key eksternal di frontend.

---

## Pengembangan Selanjutnya

Untuk contoh request workflow, lihat [`Weekly10.http`](./src/main/resources/Http/Weekly10.http). Endpoint API membutuhkan bearer JWT kecuali endpoint autentikasi dan resource yang dikonfigurasi untuk publik. Registration hanya aktif di profile development. Akses ticket dibatasi berdasarkan role dan kepemilikan/tim; status ticket harus diubah melalui endpoint workflow, bukan update umum.

---

## Lisensi

Proyek ini dikembangkan sebagai bagian dari kegiatan pembelajaran backend development bootcamp.