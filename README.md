# ChitChatGo – Online Learning Platform

**ChitChatGo** là nền tảng học tiếng Anh trực tuyến xây dựng theo kiến trúc **Microservices**. Hệ thống gồm giao diện web **React + Vite**, 5 dịch vụ backend **Spring Boot** định tuyến qua **API Gateway** và cơ sở dữ liệu **MySQL 8.4**.

---

## 1. Chức năng chính

### Dành cho học viên
- **Tài khoản & Xác thực:** Đăng ký, đăng nhập (JWT Access Token + HttpOnly Refresh Token Rotation), đăng nhập/liên kết Google OAuth2, quên/đặt lại mật khẩu qua Email, quản lý hồ sơ cá nhân.
- **Khóa học & Học tập:** Tìm kiếm, lọc, xem chi tiết, học thử (preview) và đánh giá khóa học; ghi danh, học bài video/YouTube/văn bản/tài liệu, theo dõi tiến độ, sổ ghi chú cá nhân (`/my-notes`), làm bài kiểm tra trắc nghiệm (Quiz) tính giờ và xem lại đáp án.
- **Luyện thi TOEIC (`/exams/toeic`):** Bộ đề Reading & Listening (ETS 2024), bài học hướng dẫn, luyện từng Part hoặc thi thử tính giờ, tự động chấm điểm kèm giải thích chi tiết và tra từ điển trực tiếp.
- **Nghe chép chính tả (`/dictation`):** Luyện nghe chia câu theo video/audio, nhập bản chép, đối chiếu và chấm độ chính xác từng từ.
- **Trợ lý AI (`/ai-assistant`):** Hỏi đáp tiếng Anh tích hợp Gemini theo ngữ cảnh khóa học/bài học, lưu lịch sử hội thoại và quản lý hạn mức theo ngày.
- **Gamification, Cửa hàng & Cộng đồng:** Streak theo ngày, XP, cấp độ, huy hiệu thành tích (`/achievements`), bảng xếp hạng (`/leaderboard`), cửa hàng vật phẩm (`/shop` — khung avatar, ảnh nền, streak freeze bằng kim cương), diễn đàn hỏi đáp (`/community`), thông báo realtime (SSE), hỗ trợ giao diện song ngữ Việt – Anh.
- **Thanh toán & Gói ChitChatGo Pro (`/pro`):** Mua khóa học, nạp kim cương, đăng ký gói Pro mở khóa khóa trả phí hoặc nhập mã kích hoạt; hỗ trợ VNPay và chế độ MOCK (demo/test), xem lịch sử giao dịch.

### Dành cho quản trị viên (`/admin`)
- Dashboard & thống kê tổng quan, quản lý tài khoản, vai trò & phân quyền chi tiết (RBAC), nhật ký kiểm toán (Audit Log).
- Quản lý danh mục, khóa học, chương/bài học (upload media local hoặc S3), kiểm duyệt đánh giá, quản lý Quiz, ngân hàng đề TOEIC (hỗ trợ import Excel/CSV) và bài Dictation.
- Quản lý cửa hàng vật phẩm, quy tắc thưởng XP/kim cương, gói Pro, mã kích hoạt Pro, kiểm duyệt diễn đàn, quản lý đơn hàng thanh toán và gửi thông báo hệ thống.

---

## 2. Kiến trúc & Công nghệ

```text
React + Vite (:5173)
       │
       ▼
API Gateway (:8080)
       ├── Auth Service     (:8081) ──► auth_db
       ├── Course Service   (:8082) ──► course_db
       ├── Learning Service (:8083) ──► learning_db
       ├── Payment Service  (:8084) ──► payment_db
       └── AI Service       (:8085) ──► ai_db
```

- **Frontend:** React 19, Vite 8, JavaScript/JSX, Material UI, React Router, Axios.
- **Backend:** Java 21, Spring Boot 4, Spring Cloud Gateway, Spring Security, Spring Data JPA, Flyway, JWT, Maven.
- **Cơ sở dữ liệu & Hạ tầng:** MySQL 8.4, Docker, Docker Compose, lưu trữ Local / S3-compatible (AWS S3, Supabase Storage, RustFS).

### Cấu trúc thư mục

```text
online-learning-platform/
├── frontend/web/       # Ứng dụng React + Vite
├── backend/            # 6 Maven module (api-gateway và 5 microservice)
├── infra/              # Dockerfile, cấu hình Nginx, script MySQL/seed và kiểm thử
├── docs/               # Tài liệu kiến trúc, hợp đồng API và hướng dẫn triển khai
├── compose.yaml        # Docker Compose cho môi trường local
├── .env.example        # Mẫu biến môi trường backend
└── README.md
```

---

## 3. Yêu cầu môi trường

- **Docker Desktop** (kèm Docker Compose)
- **Node.js 22+** và **npm**
- *(Tùy chọn, chỉ cần khi build/test Backend trực tiếp ngoài Docker)* **JDK 21** và **Maven 3.9+**

---

## 4. Hướng dẫn cài đặt và chạy project

### Bước 1: Cấu hình biến môi trường

**1. Backend (tại thư mục gốc project):**

```powershell
Copy-Item .env.example .env
```

Mở file `.env` và điền các biến bắt buộc (có thể tạo chuỗi ngẫu nhiên bằng lệnh `node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"`):

```dotenv
MYSQL_ROOT_PASSWORD=<mat-khau-root>
AUTH_DB_PASSWORD=<mat-khau-auth-db>
COURSE_DB_PASSWORD=<mat-khau-course-db>
LEARNING_DB_PASSWORD=<mat-khau-learning-db>
PAYMENT_DB_PASSWORD=<mat-khau-payment-db>
AI_DB_PASSWORD=<mat-khau-ai-db>

JWT_SECRET=<chuoi-ngau-nhien-toi-thieu-32-byte>
INTERNAL_SERVICE_TOKEN=<chuoi-ngau-nhien-khac-toi-thieu-32-byte>
CORS_ALLOWED_ORIGINS=http://localhost:5173
```

> Các tích hợp bên thứ ba (Google OAuth, SMTP Email, VNPay, S3, Gemini AI) có thể để trống khi chạy local. Để bật thanh toán mô phỏng cho demo, đặt `PAYMENT_MOCK_ENABLED=true`. Không commit file `.env` lên Git.

**2. Frontend:**

```powershell
cd frontend\web
Copy-Item .env.example .env
```

Đảm bảo nội dung `frontend/web/.env` trỏ đúng về API Gateway:

```dotenv
VITE_API_URL=http://localhost:8080
```

### Bước 2: Khởi chạy Backend và Database

Quay lại thư mục gốc project và chạy Docker Compose (lần đầu hoặc sau khi sửa code backend):

```powershell
docker compose --profile backend up --build -d
```

Hoặc dùng script tự động khởi tạo schema Flyway, nạp dữ liệu mẫu và bật toàn bộ backend trên PowerShell (lưu ý: lệnh này reset dữ liệu 5 database local nếu đã tồn tại):

```powershell
.\infra\mysql\migrate.ps1
```

Kiểm tra trạng thái các container và API Gateway:

```powershell
docker compose --profile backend ps
curl.exe -i http://localhost:8080/actuator/health
```

### Bước 3: Cài đặt và chạy Frontend

Mở terminal mới:

```powershell
cd frontend\web
npm ci
npm run dev
```

Truy cập ứng dụng tại **`http://localhost:5173`** (API Gateway tại `http://localhost:8080`, MySQL tại `127.0.0.1:3306`).

### Dừng hệ thống

```powershell
# Dừng và giữ nguyên dữ liệu MySQL
docker compose --profile backend down

# Dừng và xóa toàn bộ volume dữ liệu (chỉ dùng khi muốn reset sạch DB)
docker compose --profile backend down -v
```

---

## 5. Dữ liệu TOEIC và Transcript (Dictation)

Hệ thống **vẫn build và chạy bình thường** ngay cả khi không có gói media TOEIC rời hoặc thư mục file Excel transcript:

### Media luyện thi TOEIC
- **Khi không có gói media rời:** Toàn bộ dữ liệu văn bản của 10 đề Reading và 9 đề Listening (bài học, câu hỏi chữ, đáp án, giải thích, transcript) đã được đóng gói sẵn trong backend và tự nạp khi khởi động. Các câu cần ảnh minh họa hoặc audio Listening sẽ hiển thị thông báo chưa có tệp trên máy thay vì gây lỗi. Admin vẫn có thể tạo đề mới, import Excel/CSV và upload ảnh/MP3 trực tiếp tại `/admin/toeic`.
- **Khi có bộ gói media (`.tar.gz`):** Đặt thư mục chứa hai thư mục con `toeic-reading/` (10 file `test01.tar.gz`–`test10.tar.gz`) và `toeic-listening/` (9 file `.tar.gz`), rồi khai báo `TOEIC_ARCHIVES_DIR` trước khi chạy frontend để tự động kiểm tra checksum và giải nén vào `frontend/web/public/toeic-assets/`:

```powershell
cd frontend\web
$env:TOEIC_ARCHIVES_DIR = 'D:\toeic-data'
npm run prepare:toeic   # giải nén thủ công (bắt buộc đủ 19 gói)
npm run dev             # hoặc chạy trực tiếp, predev sẽ tự giải nén
```

Chi tiết xem tại [docs/learning/TOEIC_CONTENT_CREATION.md](docs/learning/TOEIC_CONTENT_CREATION.md).

### Transcript luyện nghe chép chính tả (Dictation)
- **Chạy được ngay với dữ liệu mẫu:** File `infra/mysql/seed-data.sql` đã nạp sẵn **15 bài nghe YouTube kèm đầy đủ transcript và mốc thời gian**, không phụ thuộc vào thư mục `dictation-inbox.local/` hay S3. Nếu thư mục `dictation-inbox.local/` chưa tồn tại, Docker Compose tự mount thư mục rỗng và service bỏ qua an toàn.
- **Thêm bài nghe mới bằng 3 cách:**
  1. **Qua giao diện quản trị (`/admin/dictation`):** Nhập trực tiếp hoặc tải mẫu Excel (`transcript-template.xlsx`) và import file `.xlsx` kèm link YouTube/audio.
  2. **Tự động quét thư mục local:** Chép các file `.xlsx` đúng mẫu vào `dictation-inbox.local/` (hoặc thư mục cấu hình qua biến `DICTATION_IMPORT_HOST_DIR` trong `.env`); `learning-service` tự quét mỗi 15 giây và xuất bản bài hợp lệ.
  3. **Tự động quét từ S3:** Đặt `DICTATION_S3_IMPORT_ENABLED=true`, cấu hình `AWS_S3_BUCKET` và `DICTATION_S3_PREFIX` (mặc định `documents/transcripts/`) trong `.env`.

Chi tiết định dạng Excel và cơ chế chấm điểm xem tại [docs/dictation/DICTATION.md](docs/dictation/DICTATION.md).

---

## 6. Tài khoản mẫu (môi trường local/demo)

Sau khi nạp dữ liệu mẫu (mặc định khi khởi tạo volume MySQL mới hoặc chạy `.\infra\mysql\migrate.ps1`):

| Vai trò | Email | Mật khẩu | Trạng thái |
| --- | --- | --- | --- |
| Quản trị viên (`ADMIN`, `USER`) | `admin@gmail.com` | `Admin123` | `ACTIVE` |
| Học viên (`USER`) | `user@gmail.com` | `User123` | `ACTIVE` |
| Học viên bị khóa (`USER`) | `pham.thi.d@elearning.com` | `User123!` | `LOCKED` |

Chi tiết toàn bộ dữ liệu mẫu xem tại [infra/mysql/README.md](infra/mysql/README.md).

---

## 7. Build và Kiểm thử

**Frontend (trong `frontend/web`):**

```powershell
npm run lint
npm test
npm run build
```

**Backend (tại thư mục gốc):**

```powershell
mvn -B -fae -f backend/pom.xml clean verify
```

---

## 8. Tài liệu liên quan

- [Hướng dẫn quản trị viên](docs/ADMIN_GUIDE.md)
- [Quy ước API](docs/architecture/API_CONVENTIONS.md) & [Thiết kế giao diện](docs/architecture/DESIGN.md)
- [Nội dung & media TOEIC](docs/learning/TOEIC_CONTENT_CREATION.md) & [Luyện nghe Dictation](docs/dictation/DICTATION.md)
- [Hướng dẫn tích hợp hệ thống](docs/testing/SYSTEM_INTEGRATION.md)
- [Hướng dẫn triển khai Production](docs/deployment/PRODUCTION.md)
- [Thiết lập VNPay Sandbox](docs/payment/VNPAY_TEAM_SETUP.md)
- [Quy tắc phát triển dự án](RULES.md)
