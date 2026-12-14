# TIM PTE Academy – Backend (Spring Boot)

API của website và trang admin, viết bằng **Spring Boot 4.2 · Java 21 · Spring Data JPA ·
Spring Security (OAuth2 Resource Server, JWT)**. Thay cho mock Node (`mock-server/`) với cùng
đường dẫn và cùng dữ liệu JSON; khác biệt duy nhất là mọi câu trả lời được bọc trong
`ApiResponse` (xem dưới). `src/api/client.js` của web tự đọc được cả hai dạng.

## Chạy

Cần **Java 21** (Mac: `brew install openjdk@21`). Không cần cài Maven: dùng `./mvnw`.

```bash
cd backend
./mvnw spring-boot:run
```

API chạy ở http://localhost:8080/api. Web gọi qua Vite proxy, từ thư mục gốc của dự án:

```bash
npm run dev:spring
```

Lệnh này chạy cả backend Spring và web (http://localhost:5173). Đăng nhập admin bằng
`admin@timpte.vn` / `Tim@2026`.

| Lệnh (thư mục gốc) | Việc làm |
| --- | --- |
| `npm run dev:spring` | Backend Spring + Vite dev server trỏ `/api` sang Spring |
| `npm run api` | Chỉ chạy backend Spring (`./mvnw spring-boot:run`) |
| `npm run web:spring` | Chỉ chạy web, trỏ `/api` sang Spring (`SPRING_URL`, mặc định `http://localhost:8080`) |
| `npm run api:test` | Chạy test của backend (`./mvnw test`) |
| `npm run dev` | Như cũ: mock Node + web |

Đóng gói thành một file jar:

```bash
./mvnw -DskipTests package
```

```bash
java -jar target/tim-pte-backend-1.0.0.jar
```

### Cơ sở dữ liệu (profile)

| Profile | CSDL | Dữ liệu |
| --- | --- | --- |
| _(mặc định)_ | H2 trong bộ nhớ | Dựng lại từ `mock-server/data/*.json` mỗi lần chạy, mất khi tắt |
| `persist` | H2 file `backend/data/timpte` | Giữ giữa các lần chạy; chỉ nạp dữ liệu mẫu khi CSDL còn trống |
| `postgres` | PostgreSQL (`DB_URL`, `DB_USER`, `DB_PASSWORD`) | Như `persist` |

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=persist
```

Bảng được Hibernate tạo/cập nhật tự động (`ddl-auto: update`). Dữ liệu mẫu được đóng gói từ
`../mock-server/data/*.json` (khai báo trong `pom.xml`), nên mock Node và Spring luôn dùng chung
một bộ dữ liệu. Các mốc thời gian của dữ liệu demo (khách đăng ký, bài test) được dời về gần
hôm nay như mock Node.

### Biến môi trường

| Biến | Mặc định | Ý nghĩa |
| --- | --- | --- |
| `PORT` | `8080` | Cổng HTTP |
| `APP_JWT_SECRET` | chuỗi dev | Khoá ký JWT (HS256), **bắt buộc đổi khi chạy thật**, ít nhất 32 ký tự |
| `APP_CORS_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | Domain web được gọi API (có gửi cookie) |
| `APP_STORAGE_DIR` | `./storage` | Thư mục lưu ảnh/video tải lên và file ghi âm bài test |
| `WEB_BASE_URL` | `http://localhost:5173` | Địa chỉ website, dùng để tạo link báo cáo gửi học viên |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | — | Chỉ với profile `postgres` |

Dùng nhà cung cấp OAuth2 bên ngoài (Keycloak, Auth0…) thay cho token tự phát: đặt
`spring.security.oauth2.resourceserver.jwt.issuer-uri`. Token phải có `sub` là id của một admin
và claim `roles` (ví dụ `["ADMIN"]`).

## Kiến trúc

```
vn.timpte.backend
├── common
│   ├── response     ApiResponse (vỏ bọc mọi câu trả lời), PageResult (danh sách có phân trang)
│   ├── exception    ErrorCode (enum mã lỗi), AppException, ErrorDetail, GlobalExceptionHandler
│   ├── persistence  BaseEntity (id, createdAt/By, updatedAt/By, deletedAt), EntityAudit, JsonNodeConverter
│   ├── enums        Enums (nhãn tiếng Việt của mọi enum, như src/config/enums.js), PlacementRules
│   ├── storage      FileStorage + LocalFileStorage (file tải lên, ghi âm; hỗ trợ Range)
│   ├── html         làm sạch HTML bài viết, mục lục, thời gian đọc
│   ├── web          ListQuery (page, pageSize, sort, keyword)
│   └── util         Times, Slugs, Texts, Csv
├── security         SecurityConfig, JwtConfig, AdminJwtAuthenticationConverter, CurrentUser, PublicRateLimiter
├── auth             đăng nhập admin, phát JWT
├── seed             DataSeeder + SeedContributor (nạp dữ liệu mẫu)
├── audit            AuditLog: ghi lại mỗi thay đổi từ admin (ai, lúc nào, trước/sau)
├── undo             hoàn tác thao tác hàng loạt trong 30 giây
├── content          nội dung trang (homePage, navigation, faqs…): REST kiểu json-server
├── admin            /v1/admin/lookups, /badges, /dashboard
├── posts, media     bài viết, ảnh/video tải lên
├── courses, casestudies, leads
└── testquestions, testattempts   ngân hàng đề, bài kiểm tra đầu vào, chấm bài, báo cáo
```

Mỗi module chia theo tầng:

| Gói | Vai trò |
| --- | --- |
| `controller` | `@RestController`: đọc tham số, gọi service, bọc kết quả trong `ApiResponse` |
| `service` | **interface** của nghiệp vụ (ví dụ `LeadService`) |
| `service/impl` | lớp hiện thực interface (`LeadServiceImpl implements LeadService`), `@Transactional` |
| `repository` | interface Spring Data JPA (`extends JpaRepository<Entity, String>`) |
| `entity` | entity JPA; dữ liệu lồng nhau (mảng, object) lưu dạng JSON trong một cột |
| `dto` | record vào/ra, đúng tên trường mà web đang dùng |
| `seed` | nạp phần dữ liệu mẫu của module |

Module chỉ gọi module khác qua interface service (ví dụ lead kiểm tra khóa học qua
`CourseService`), không dùng repository của module khác.

### ApiResponse

Thành công:

```json
{ "success": true, "code": "OK", "message": "Thành công", "data": { … }, "timestamp": "2026-12-14T03:00:00.000Z" }
```

Danh sách có thêm `meta` (`page`, `pageSize`, `totalItems`, `totalPages` và bộ đếm của danh
sách, ví dụ `statusCounts`), còn `data` là mảng bản ghi của trang.

Lỗi: HTTP status theo mã lỗi.

```json
{ "success": false, "code": "VALIDATION_FAILED", "message": "Dữ liệu không hợp lệ",
  "details": [ { "field": "phoneNumber", "code": "INVALID", "message": "Số điện thoại không hợp lệ" } ],
  "timestamp": "…" }
```

File (CSV, ảnh, ghi âm) trả trực tiếp, không bọc.

### Mã lỗi và exception

`ErrorCode` là enum chứa mọi mã lỗi, mỗi mã có HTTP status và câu báo tiếng Việt mặc định
(`NOT_FOUND`, `VALIDATION_FAILED`, `UNAUTHENTICATED`, `FORBIDDEN`, `LEAD_NOT_FOUND`,
`UNDO_EXPIRED`, `TOO_MANY_REQUESTS`…). Service ném
`new AppException(ErrorCode.X)`, hoặc `new AppException(ErrorCode.X, "câu báo riêng", details)`.
`GlobalExceptionHandler` đổi mọi exception thành `ApiResponse` lỗi: `AppException`, lỗi
validate, JSON hỏng, sai phương thức, file quá lớn, không có quyền, và lỗi không lường trước
(`INTERNAL_ERROR`, chi tiết chỉ ghi log).

### Phân quyền (Spring Security + OAuth2 Resource Server)

- `POST /api/v1/admin/auth/login` (email + mật khẩu, băm scrypt) trả về `accessToken`. Đây là JWT
  HS256 do backend ký (`iss`, `sub` = id admin, `roles`, hạn 8 giờ). Sai mật khẩu 5 lần thì tài
  khoản bị khoá 15 phút.
- Mọi request khác gửi `Authorization: Bearer <token>`. Spring Security kiểm tra chữ ký, hạn
  dùng và issuer, nạp admin từ CSDL (bị khoá hoặc đã xoá thì từ chối) và đổi claim `roles` thành
  quyền `ROLE_*`.

| Đường dẫn | Quyền |
| --- | --- |
| `/api/v1/admin/**` | `ROLE_ADMIN` |
| `/api/v1/public/**`, `/api/v1/media/**` | công khai (form công khai bị giới hạn 10 lần / 10 phút / IP) |
| `GET /api/<nội dung>` | công khai |
| `POST /api/analyticsEvents` | công khai |
| ghi nội dung khác (`PUT /api/homePage`…) | `ROLE_ADMIN`. Mock Node cho ghi tự do, Spring chặt hơn |

Lỗi 401 trả `UNAUTHENTICATED` ("Vui lòng đăng nhập để tiếp tục."), lỗi 403 trả `FORBIDDEN`.

### Các module nghiệp vụ

| Module | Service (interface → `service/impl`) | API chính |
| --- | --- | --- |
| `posts` | `PostService`, `ScheduledPostPublisher` | `/v1/admin/posts…`, `/v1/public/posts…`. Bài lên lịch được đăng tự động mỗi phút |
| `media` | `MediaService` | `POST /v1/admin/media` (multipart), `GET /v1/media/:file` (hỗ trợ Range) |
| `courses` | `CourseService`, `CourseLookupService` | `/v1/admin/courses…`, `/v1/public/courses…`. Thêm `courses` vào lookups |
| `casestudies` | `CaseStudyService` | `/v1/admin/case-studies…`, `/v1/public/case-studies…` |
| `leads` | `LeadService` | `POST /v1/public/leads`, `/v1/admin/leads…`. Bộ đếm cho dashboard và badge |
| `testquestions` | `TestQuestionService`, `TestQuestionLookupService` | `/v1/admin/test-questions…`, `/v1/public/test-questions` |
| `testattempts` | `PlacementTestService` (học viên làm bài), `TestAttemptAdminService` (chấm, báo cáo), `TestRecommendationService`, `TestAnswerCountService` | `/v1/public/test-attempts…`, `/v1/public/test-reports/:token…`, `/v1/admin/test-attempts…`, `/v1/admin/test-reference` |

Module chỉ gọi nhau qua interface. Ví dụ: lead và case study kiểm tra khóa học qua
`CourseLookupService`, ngân hàng đề lấy số câu trả lời qua `TestAnswerCountService`. Các module
nối vào phần chung qua các interface nhỏ: `SeedContributor` (nạp dữ liệu mẫu của module),
`UndoHandler` (hoàn tác), `DashboardContributor` (số liệu Tổng quan, badge) và
`LookupContributor` (danh mục cho form).

## Kiểm thử

```bash
./mvnw test
```

- **Test tích hợp** (`@SpringBootTest` + MockMvc), mỗi module một bộ: đăng nhập rồi gọi danh
  sách, lỗi validate và các thao tác ghi chính. Luồng làm bài được chạy trọn: tạo bài, ghi âm,
  nộp, chấm, báo cáo, mở báo cáo công khai.
- **`JsoupHtmlContentParityTest`**: 290 mẫu HTML sinh từ bộ làm sạch của mock Node, kết quả phải
  giống hệt.
- **`ListQueryTest`**: thứ tự chữ tiếng Việt giống `localeCompare('vi')` của trình duyệt và Node.

Khi chuyển từ mock sang Spring, từng route đã được gọi song song trên mock Node và Spring với cùng
dữ liệu, rồi so kết quả. Bài viết + media: 239 mục, khóa học + case study + khách: 210 mục, bài
kiểm tra: 301 mục. Ngoài ra web và admin đã được chạy thật trên Spring: mọi trang, các form đăng
ký, làm bài, chấm bài, báo cáo, quản lý nội dung.

## Khác với mock Node

Ngoài lớp bọc `ApiResponse`:

- **Ghi nội dung trang cần quyền admin.** Ví dụ `PUT /api/homePage` cần token admin, trừ
  `POST /api/analyticsEvents`. Mock Node cho ghi tự do.
- **Thời điểm trong thao tác hàng loạt.** Mọi bản ghi trong một thao tác hàng loạt cùng một mốc
  thời gian. Mock ghi mỗi bản ghi một mốc, chênh nhau vài mili giây.
- **Request sai định dạng.** Spring trả lỗi theo chuẩn riêng ở vài ca mà web không bao giờ gửi:
  - thân request không có `Content-Type: application/json` (trả 400);
  - multipart không đọc được phần nào (trả 422 "Chưa chọn tệp.");
  - đường dẫn tệp có `%2F` (Tomcat chặn và trả 400).
- **HTML lồng sai cấu trúc.** Bộ làm sạch HTML (jsoup) sửa thẻ lồng sai theo chuẩn HTML5, nên kết
  quả có thể khác mock, nhưng vẫn đã được làm sạch. Với HTML đúng cấu trúc thì kết quả giống hệt.
- **Ngày lên lịch đăng bài** chỉ nhận dạng ISO 8601, ví dụ `2026-12-20T09:00:00.000Z`. Trang admin
  luôn gửi đúng dạng này.
