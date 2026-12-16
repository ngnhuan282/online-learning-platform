<div align="center">

# ChitChatGo — Online English Learning Platform

**Nền tảng học tiếng Anh trực tuyến toàn diện theo kiến trúc Microservices**  
*Khóa học tương tác • Luyện thi TOEIC ETS 2024 • Nghe chép chính tả Dictation • Trợ lý AI Gemini • Gamification & Thanh toán VNPay*

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19-61DAFB?style=flat-square&logo=react&logoColor=black)](https://react.dev/)
[![Vite](https://img.shields.io/badge/Vite-8-646CFF?style=flat-square&logo=vite&logoColor=white)](https://vite.dev/)
[![Material UI](https://img.shields.io/badge/MUI-9-007FFF?style=flat-square&logo=mui&logoColor=white)](https://mui.com/)
[![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?style=flat-square&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square&logo=docker&logoColor=white)](https://www.docker.com/)

[Tính năng](#chức-năng-chính) • [Giao diện](#giao-diện-hệ-thống) • [Kiến trúc](#kiến-trúc-hệ-thống) • [Điểm nổi bật kỹ thuật](#điểm-nổi-bật-kỹ-thuật) • [Cài đặt & Chạy](#hướng-dẫn-cài-đặt-và-chạy-local) • [Kiểm thử](#kiểm-thử--cicd)

<br />

<img src="docs/screenshots/home.png" alt="ChitChatGo Landing Page" width="100%" />

</div>

---

## Tổng quan

**ChitChatGo** là nền tảng học tiếng Anh trực tuyến được xây dựng theo kiến trúc **Microservices** gồm **6 module Spring Boot** (API Gateway + 5 service nghiệp vụ tách riêng cơ sở dữ liệu MySQL), giao diện **React 19 + Vite** song ngữ Việt – Anh và quy trình kiểm thử/triển khai tự động bằng **Docker Compose & GitHub Actions**.

Hệ thống bao phủ trọn vẹn vòng đời học tập và vận hành: từ khám phá khóa học, luyện thi TOEIC 7 Part, nghe chép chính tả tương tác, hỏi đáp cùng trợ lý AI, gamification giữ chân người học đến thanh toán VNPay, gói thành viên Pro và cổng quản trị phân quyền động (RBAC).

---

## Điểm nổi bật kỹ thuật

- **Kiến trúc Microservices & Database-per-Service:** Tách biệt 5 cơ sở dữ liệu độc lập (`auth_db`, `course_db`, `learning_db`, `payment_db`, `ai_db`) quản lý schema bằng **Flyway**. Toàn bộ request từ trình duyệt đi qua **Spring Cloud API Gateway** (xác thực JWT, CORS, định tuyến và kiểm tra readiness).
- **Bảo mật xác thực & Phân quyền động (RBAC):** JWT Access Token kết hợp **HttpOnly Refresh Token Rotation** (lưu dạng hash, phát hiện thu hồi/replay), đăng nhập và liên kết **Google OAuth2 (OIDC)**, quên/đặt lại mật khẩu qua SMTP có rate-limiting bền vững, phân quyền chi tiết theo vai trò tùy chỉnh kèm **Audit Log**.
- **Thanh toán an toàn & Đồng bộ liên dịch vụ:** Tích hợp **VNPay** (ký HMAC-SHA512, xác thực Return/IPN callback) và chế độ **MOCK** cho môi trường demo; chống tạo đơn trùng bằng **Idempotency Key** và bảo vệ giao tiếp nội bộ giữa các service qua `X-Internal-Service-Token`.
- **Trải nghiệm học tập chuyên sâu & Realtime:**
  - **Dictation:** Chấm điểm căn chỉnh từng từ phía server (edit distance), che đáp án cho các từ chưa hoàn thành và lưu tiến độ tự động.
  - **TOEIC ETS 2024:** Ngân hàng 10 đề Reading & 9 đề Listening, hỗ trợ luyện từng Part hoặc thi tính giờ, snapshot kết quả bài làm và tra từ điển tích hợp.
  - **AI Assistant:** Tích hợp **Google Gemini** gắn ngữ cảnh khóa học/bài học, lưu lịch sử hội thoại và kiểm soát hạn mức lượt dùng theo gói Free/Pro.
  - **Realtime & Gamification:** Đẩy thông báo realtime bằng **Server-Sent Events (SSE)**; tính chuỗi học tập (Streak) theo ngày Việt Nam, XP/cấp độ, kim cương, cửa hàng vật phẩm và Streak Freeze.
- **Lưu trữ linh hoạt & CI/CD nghiêm ngặt:** Hỗ trợ cả Local Storage và S3-compatible (**AWS S3 / Supabase Storage / RustFS**) với presigned URL; GitHub Actions tự động kiểm tra **ESLint (0 cảnh báo)**, bộ test Frontend, **Maven + JaCoCo (tối thiểu 95% line coverage trên từng module)** và **Docker Compose smoke test**.

---

## Chức năng chính

<table>
  <tr>
    <th width="50%">Học viên (Learner)</th>
    <th width="50%">Quản trị viên (Admin — <code>/admin</code>)</th>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li><strong>Xác thực &amp; Hồ sơ:</strong> Đăng ký, đăng nhập, Google OAuth2, quên/đặt lại mật khẩu, quản lý tài khoản &amp; liên kết đăng nhập.</li>
        <li><strong>Khóa học &amp; Quiz:</strong> Tìm kiếm/lọc đa tiêu chí, học thử (preview), đánh giá, học video/YouTube/văn bản/tài liệu, tiến độ học, sổ ghi chú cá nhân và làm Quiz tính giờ.</li>
        <li><strong>Luyện thi TOEIC:</strong> Học bài lý thuyết, luyện từng Part hoặc thi thử Reading/Listening, xem giải thích chi tiết &amp; tra từ điển.</li>
        <li><strong>Nghe chép chính tả:</strong> Luyện nghe video/audio theo từng câu, gợi ý từng từ, chấm điểm tức thì và lưu lịch sử.</li>
        <li><strong>Trợ lý AI:</strong> Hỏi đáp tiếng Anh theo ngữ cảnh bài học, quản lý các phiên hội thoại.</li>
        <li><strong>Gamification &amp; Cộng đồng:</strong> Streak, XP/Cấp độ, huy hiệu, bảng xếp hạng, cửa hàng khung avatar 3D/ảnh nền/Streak Freeze, diễn đàn hỏi đáp, thông báo SSE, song ngữ Việt – Anh.</li>
        <li><strong>Thanh toán &amp; Gói Pro:</strong> Mua khóa học, nạp kim cương, đăng ký gói ChitChatGo Pro hoặc nhập mã kích hoạt, lịch sử giao dịch.</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li><strong>Tổng quan &amp; Thống kê:</strong> Dashboard KPI, báo cáo đa phân hệ (doanh thu, học viên, tiến độ, hiệu quả khóa học, gói Pro, kinh tế Gem) kèm xuất file <strong>Excel</strong>.</li>
        <li><strong>Người dùng &amp; RBAC:</strong> Quản lý tài khoản (tạo/khóa/xóa), tạo vai trò tùy chỉnh với tập quyền chi tiết, tra cứu nhật ký kiểm toán (Audit Log).</li>
        <li><strong>Nội dung đào tạo:</strong> Quản lý danh mục, khóa học, trình dựng chương/bài học (Curriculum Builder), upload media local/S3, kiểm duyệt đánh giá và quản lý Quiz.</li>
        <li><strong>TOEIC &amp; Dictation:</strong> Quản lý bộ đề TOEIC (hỗ trợ import Excel/CSV &amp; kho ảnh/MP3) và quản lý bài nghe Dictation (nhập Excel mẫu / tự động quét inbox hoặc S3).</li>
        <li><strong>Vận hành &amp; Thương mại:</strong> Quản lý cửa hàng vật phẩm, quy tắc thưởng XP/Gem, gói Pro, mã kích hoạt Pro, kiểm duyệt diễn đàn, đơn hàng thanh toán và gửi thông báo hệ thống.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Giao diện hệ thống

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/courses.png" alt="Danh mục khóa học" />
      <br />
      <sub><strong>Danh mục khóa học</strong> — Tìm kiếm, lọc đa tiêu chí, đánh giá &amp; mức giá</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/toeic.png" alt="Luyện thi TOEIC" />
      <br />
      <sub><strong>Luyện thi TOEIC (ETS 2024)</strong> — 20 bộ đề Reading/Listening, chọn chế độ &amp; lời giải</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/dictation.png" alt="Luyện nghe chép chính tả" />
      <br />
      <sub><strong>Nghe chép chính tả (Dictation)</strong> — Video đồng bộ từng câu, gợi ý từng từ &amp; transcript</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/ai-assistant.png" alt="Trợ lý học tập AI" />
      <br />
      <sub><strong>Trợ lý học tập AI</strong> — Hỏi đáp theo ngữ cảnh bài học, lưu hội thoại &amp; hạn mức Pro</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/shop.png" alt="Cửa hàng vật phẩm" />
      <br />
      <sub><strong>Cửa hàng &amp; Kho đồ</strong> — Mua &amp; trang bị khung avatar 3D, ảnh nền, Streak Freeze bằng Gem</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/leaderboard.png" alt="Bảng xếp hạng học viên" />
      <br />
      <sub><strong>Bảng xếp hạng (Gamification)</strong> — Bục vinh danh Top 3, xếp hạng theo tháng &amp; toàn thời gian</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/community.png" alt="Diễn đàn học tập" />
      <br />
      <sub><strong>Diễn đàn cộng đồng</strong> — Trao đổi kiến thức, hỏi đáp gắn chủ đề &amp; trạng thái đã giải đáp</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/admin-analytics.png" alt="Trang quản trị & Thống kê" />
      <br />
      <sub><strong>Quản trị &amp; Báo cáo thống kê</strong> — Biểu đồ doanh thu, tỷ lệ đơn hàng, xuất Excel &amp; RBAC</sub>
    </td>
  </tr>
</table>

---

## Kiến trúc hệ thống

```mermaid
flowchart LR
    Client["React 19 + Vite SPA\n(:5173)"] --> GW["Spring Cloud API Gateway\n(:8080)"]

    GW --> Auth["Auth Service (:8081)"]
    GW --> Course["Course Service (:8082)"]
    GW --> Learning["Learning Service (:8083)"]
    GW --> Payment["Payment Service (:8084)"]
    GW --> AI["AI Service (:8085)"]

    Auth --> AuthDB[("auth_db")]
    Course --> CourseDB[("course_db")]
    Learning --> LearningDB[("learning_db")]
    Payment --> PaymentDB[("payment_db")]
    AI --> AiDB[("ai_db")]

    Payment -. "Internal Token" .-> Learning
    Course -. "S3 / Local" .-> Storage["AWS S3 / Supabase / RustFS"]
    Payment -. "HMAC-SHA512" .-> VNPay["VNPay Gateway"]
    AI -. "REST API" .-> Gemini["Google Gemini API"]
```

### Công nghệ sử dụng

| Tầng | Công nghệ |
| --- | --- |
| **Frontend** | React 19, Vite 8, JavaScript (JSX), Material UI 9, React Router 7, Axios, ExcelJS, KaTeX / React Markdown |
| **Backend** | Java 21, Spring Boot 4.1, Spring Cloud Gateway, Spring Security, Spring Data JPA, Flyway, JJWT, Spring Mail, Maven |
| **Database & Storage** | MySQL 8.4 (5 database riêng biệt), Local Storage / S3-compatible (AWS S3, Supabase Storage, RustFS) |
| **DevOps & Quality** | Docker, Docker Compose, Nginx, GitHub Actions CI/CD, ESLint, Node Test Runner, JUnit 5, JaCoCo (≥ 95%) |

### Cấu trúc thư mục

```text
online-learning-platform/
├── frontend/web/          # Ứng dụng React + Vite (feature-based architecture)
├── backend/
│   ├── api-gateway/       # Cổng định tuyến, xác thực JWT, CORS & health aggregation
│   ├── auth-service/      # Đăng nhập/JWT, Refresh Rotation, Google OAuth2, SMTP Reset, RBAC
│   ├── course-service/    # Danh mục, khóa học, chương/bài học, đánh giá & upload media
│   ├── learning-service/  # Ghi danh, tiến độ, Quiz, TOEIC, Dictation, SSE, Shop, Forum, Pro
│   ├── payment-service/   # Checkout, VNPay/MOCK, gói Pro, nạp Gem & thống kê thanh toán
│   └── ai-service/        # Trợ lý AI Gemini, lịch sử hội thoại & quản lý hạn mức
├── infra/                 # Dockerfile, Nginx production, MySQL init/seed & smoke scripts
├── docs/                  # Kiến trúc, hợp đồng API, hướng dẫn vận hành & ảnh giao diện
├── compose.yaml           # Docker Compose cho môi trường phát triển local
└── README.md
```

---

## Hướng dẫn cài đặt và chạy local

### Yêu cầu môi trường
- **Docker Desktop** (kèm Docker Compose)
- **Node.js 22+** và **npm**
- *(Tùy chọn, nếu build/test Backend ngoài Docker)* **JDK 21** và **Maven 3.9+**

### Bước 1: Cấu hình biến môi trường

**Backend (tại thư mục gốc project):**

```powershell
Copy-Item .env.example .env
```

Điền các biến bắt buộc trong `.env` (có thể tạo mật khẩu/secret ngẫu nhiên bằng `node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"`):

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

> Các tích hợp bên thứ ba (Google OAuth, SMTP Email, VNPay, S3, Gemini AI) có thể để trống khi chạy local. Đặt `PAYMENT_MOCK_ENABLED=true` nếu muốn thử nghiệm luồng thanh toán demo mà không cần cấu hình VNPay Sandbox.

**Frontend:**

```powershell
cd frontend\web
Copy-Item .env.example .env
```

Đảm bảo `frontend/web/.env` chứa `VITE_API_URL=http://localhost:8080`.

### Bước 2: Khởi chạy Backend và Database

Tại thư mục gốc project:

```powershell
docker compose --profile backend up --build -d
```

*(Hoặc dùng `.\infra\mysql\migrate.ps1` trên Windows PowerShell để tự động chạy Flyway, nạp lại dữ liệu mẫu và bật toàn bộ backend.)*

Kiểm tra các container và API Gateway:

```powershell
docker compose --profile backend ps
curl.exe -i http://localhost:8080/actuator/health
```

### Bước 3: Cài đặt và chạy Frontend

```powershell
cd frontend\web
npm ci
npm run dev
```

Truy cập ứng dụng tại **`http://localhost:5173`** (API Gateway: `http://localhost:8080`, MySQL: `127.0.0.1:3306`).

### Dừng hệ thống

```powershell
docker compose --profile backend down      # Dừng và giữ nguyên dữ liệu MySQL
docker compose --profile backend down -v   # Dừng và xóa sạch volume dữ liệu
```

<details>
<summary><strong>Ghi chú về dữ liệu TOEIC media và Transcript (Dictation)</strong></summary>

Hệ thống **vẫn build và chạy bình thường** ngay cả khi không có gói media TOEIC rời hoặc thư mục file Excel transcript:

- **Media TOEIC:** Toàn bộ dữ liệu văn bản của 10 đề Reading và 9 đề Listening (bài học, câu hỏi chữ, đáp án, giải thích, transcript) đã được nhúng sẵn trong backend và tự nạp khi khởi động. Khi thiếu ảnh/audio rời, giao diện hiển thị thông báo thân thiện thay vì lỗi; Admin có thể tạo đề mới, import Excel/CSV và upload ảnh/MP3 trực tiếp tại `/admin/toeic`. Nếu có 19 gói media `.tar.gz`, đặt `$env:TOEIC_ARCHIVES_DIR = '<duong-dan-thu-muc>'` rồi chạy `npm run prepare:toeic` (hoặc `npm run dev`). Chi tiết xem tại [docs/learning/TOEIC_CONTENT_CREATION.md](docs/learning/TOEIC_CONTENT_CREATION.md).
- **Transcript Dictation:** File `infra/mysql/seed-data.sql` đã nạp sẵn **15 bài nghe YouTube kèm đầy đủ transcript và mốc thời gian**. Có thể thêm bài mới qua giao diện `/admin/dictation` (hỗ trợ tải mẫu `transcript-template.xlsx`), chép file `.xlsx` vào `dictation-inbox.local/` (`DICTATION_IMPORT_HOST_DIR`) hoặc bật tự quét S3 (`DICTATION_S3_IMPORT_ENABLED=true`). Chi tiết xem tại [docs/dictation/DICTATION.md](docs/dictation/DICTATION.md).

</details>

---

## Tài khoản mẫu (Local / Demo)

Sau khi nạp dữ liệu mẫu (tự động trên volume MySQL mới hoặc chạy `.\infra\mysql\migrate.ps1`):

| Vai trò | Email | Mật khẩu | Trạng thái |
| --- | --- | --- | --- |
| Quản trị viên (`ADMIN`, `USER`) | `admin@gmail.com` | `Admin123` | `ACTIVE` |
| Học viên (`USER`) | `user@gmail.com` | `User123` | `ACTIVE` |
| Học viên bị khóa (`USER`) | `pham.thi.d@elearning.com` | `User123!` | `LOCKED` |

Chi tiết toàn bộ dữ liệu mẫu xem tại [infra/mysql/README.md](infra/mysql/README.md).

---

## Kiểm thử & CI/CD

GitHub Actions (`.github/workflows/integration.yml`) tự động chạy 3 job kiểm chứng trên mỗi PR/push:
1. **Frontend:** `npm run lint -- --max-warnings=0`, `npm test`, `npm run build`
2. **Backend:** `mvn -B -ntp -f backend/pom.xml verify` (yêu cầu **JaCoCo ≥ 95% line coverage** cho từng module)
3. **Docker Compose Integration & Production Smoke:** Kiểm thử tích hợp toàn stack, staging SPA/proxy, cấu hình production và backup/restore dữ liệu.

Chạy kiểm thử tại local:

```powershell
# Frontend (từ thư mục frontend/web)
npm run lint
npm test
npm run build

# Backend (từ thư mục gốc)
mvn -B -fae -f backend/pom.xml clean verify
```

---

## Tài liệu kỹ thuật

- [Hướng dẫn quản trị viên](docs/ADMIN_GUIDE.md)
- [Quy ước API](docs/architecture/API_CONVENTIONS.md) • [Thiết kế giao diện](docs/architecture/DESIGN.md)
- [Nội dung & media TOEIC](docs/learning/TOEIC_CONTENT_CREATION.md) • [Luyện nghe Dictation](docs/dictation/DICTATION.md)
- [Gamification & Cộng đồng](docs/learning/ENGAGEMENT_COMMUNITY.md) • [Cửa hàng vật phẩm](docs/learning/SHOP.md) • [Gói ChitChatGo Pro](docs/learning/PRO.md)
- [Trợ lý AI](docs/ai/AI_ASSISTANT.md) • [Thiết lập VNPay Sandbox](docs/payment/VNPAY_TEAM_SETUP.md)
- [Tích hợp hệ thống](docs/testing/SYSTEM_INTEGRATION.md) • [Triển khai Production](docs/deployment/PRODUCTION.md) • [Quy tắc phát triển](RULES.md)
