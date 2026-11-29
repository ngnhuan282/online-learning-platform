# Khởi tạo, migration và dữ liệu mẫu

Chuẩn bị file `.env` ở root theo `.env.example`, rồi bật Docker. Script `migrate.ps1` dùng `compose.yaml` của checkout này và chờ backend báo healthy.

## Khởi tạo hoặc làm mới database local

Chạy cùng một lệnh tại root cho cả hai trường hợp.

```powershell
.\infra\mysql\migrate.ps1
```

- **Chưa có bảng ứng dụng** — tạo schema bằng Flyway, khởi động backend và nạp dữ liệu mẫu.
- **Đã có bảng ứng dụng** — dừng backend, **xóa toàn bộ dữ liệu và lịch sử Flyway** trong `auth_db`, `course_db`, `learning_db`, `payment_db` và `ai_db`, rồi tạo lại schema, khởi động backend và nạp dữ liệu mẫu.

Các database ngoài danh sách và volume lưu file upload được giữ lại.

Script nhận `-ProjectName` và `-EnvFile` khi chạy một stack local riêng với cổng và thông tin kết nối riêng.

## Docker Compose và import SQL

Khi cần khởi động backend và giữ dữ liệu hiện có, dùng `docker compose --profile backend up --build -d`. Trên volume MySQL mới, lệnh Docker Compose tự nạp dữ liệu mẫu và Flyway ghi baseline V1. Script `migrate.ps1` để Flyway tạo schema trước khi nạp dữ liệu mẫu.

[`seed-data.sql`](seed-data.sql) có thể import trực tiếp vào MySQL 8.4. File tạo schema nếu thiếu và nạp dữ liệu mẫu trong một transaction, với rollback nếu đụng ID hoặc khóa tự nhiên.

Mỗi service tiếp tục sở hữu migration Flyway trong `src/main/resources/db/migration/`. Các bản V1 lần lượt tạo 12 bảng Auth, 6 bảng Course, 43 bảng Learning, 6 bảng Payment và 4 bảng AI.

## Tài khoản mẫu

| Email | Mật khẩu | Quyền / trạng thái |
| --- | --- | --- |
| `admin@gmail.com` | `Admin123` | `ADMIN` + `USER`, `ACTIVE` |
| `user@gmail.com` | `User123` | `USER`, `ACTIVE` |
| `tran.thi.b@elearning.com` | `User123!` | `USER`, `ACTIVE` |
| `le.van.c@elearning.com` | `User123!` | `USER`, `ACTIVE` |
| `pham.thi.d@elearning.com` | `User123!` | `USER`, `LOCKED` |
| `hoang.van.e@elearning.com` | `User123!` | `USER`, `ACTIVE` |
| 12 học viên `@chitchatgo.vn` khác | `User123!` | `USER`, `ACTIVE` |

Đây là thông tin đăng nhập công khai dành cho phát triển (mật khẩu lưu dạng BCrypt hash). Seed tìm user theo email và role theo tên, giữ nguyên ID và tên hồ sơ đã tồn tại.

## Quy mô dữ liệu mẫu

Các bảng nghiệp vụ và RBAC có ít nhất 15 dòng mẫu mỗi bảng. Các bảng `auth_db.roles`, `learning_db.engagement_settings` và `learning_db.learning_admin_actor_locks` có số dòng theo cấu hình hệ thống. `learning_db.dictation_audio` dành cho bài MP3 cũ và để trống khi nạp mới.

| Database | Dữ liệu sau khi chạy `seed-data.sql` |
| --- | --- |
| `auth_db` | 62 `users`, 63 `user_roles`, 54 `permissions`, 54 `role_permissions`, 18 `refresh_tokens` (hết hạn/thu hồi), 16 `admin_audit_logs`, 15 `user_external_identities`, 15 `google_link_intents`, 15 `oauth_login_codes`, 15 `password_reset_tokens`, 15 `password_reset_rate_limits` |
| `course_db` | 15 `categories`, 18 `courses` (16 `PUBLISHED`, 1 `DRAFT`, 1 `ARCHIVED`), 36 `sections`, 54 `lessons`, 24 `lesson_resources`, 33 `reviews` khớp `avg_rating`/`review_count` |
| `learning_db` | 20 `enrollments`, 16 `payment_enrollment_receipts`, 26 `lesson_progress`, 16 `quizzes`, 32 `quiz_questions`, 128 `quiz_options`, 18 `quiz_attempts`, 34 `quiz_answers`, 20 `notifications`, 62 `learner_profiles`, 86 `learning_xp_events`, 25 `learning_activity_days`, 20 `learner_rewards`, 15 `community_topics`, 18 `community_posts`, 24 `community_comments`, 15 `shop_items`, 28 `shop_inventory`, 18 `shop_purchases`, 16 `learning_frozen_days`, 15 `pro_memberships`, 18 `pro_grants`, 16 `pro_activation_codes`, 15 `pro_activation_attempts`, 15 `engagement_reward_rules`, 15 `learner_admin_adjustments`, 16 `learning_admin_audit`, 15 `gem_topup_receipts`, 15 `toeic_exams`, 16 `toeic_attempts`, 16 `toeic_lesson_progress`, 18 `toeic_notes`, 15 `toeic_media`, 15 bài YouTube cùng phiên bản và liên kết workbook, 16 `dictation_attempts`, 37 `dictation_responses` |
| `payment_db` | 15 `pro_plans` (3 gói gốc đang mở bán + 12 gói chiến dịch), 36 `orders` (17 `COURSE`, 4 `PRO`, 15 `GEM_TOPUP`), 36 `order_items`, 36 `payments` (`MOCK`), 36 `payment_transactions`, 15 `payment_admin_audit` |
| `ai_db` | 16 `ai_conversations`, 32 `ai_messages` (16 `USER` + 16 `AI`), 16 `ai_usage_logs`, 16 `ai_daily_usage` |

Bảng xếp hạng có 60 học viên mẫu, gồm 16 tài khoản học viên đã có trong seed và 44 hồ sơ chỉ dùng để hiển thị thứ hạng. Sau mỗi lần nạp seed, XP mẫu xuất hiện trong tháng hiện tại và danh sách hiển thị 20 học viên mỗi trang.

## Kiểm chứng độc lập

```powershell
mvn -f backend/pom.xml verify -B -ntp
docker compose --profile backend build auth-service course-service learning-service payment-service ai-service
python infra/mysql/verify-seed.py
```
