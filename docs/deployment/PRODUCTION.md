# Chuẩn bị và vận hành production

Bản này hỗ trợ Guest / User / Admin theo đặc tả v1.3: hồ sơ đầy đủ, quản trị nội dung,
tìm kiếm/phân trang, ghi danh, học/quiz, review, thông báo, thanh toán VNPay, AI và báo cáo.
`compose.production.yaml` là overlay dùng cùng `compose.yaml`, có thể chạy trên VPS
hoặc VM cloud có Docker Compose. Không phụ thuộc một domain hay tài khoản cloud cụ thể.
Chưa triển khai ra Internet hoặc nghiệm thu dịch vụ bên ngoài trong repo.

## 1. Chuẩn bị môi trường thật

- Docker Compose 2.24.4+; Node.js 22 để chạy script vận hành. Máy cần đủ RAM cho MySQL
  và sáu JVM; các giới hạn trong Compose là mức khởi đầu, cần đo theo tải thực tế.
- Domain HTTPS thật và reverse proxy TLS trên host. Web chỉ bind loopback `8088`;
  MySQL/Gateway không publish cổng. Firewall chỉ mở 80/443 và cổng quản trị cần thiết.
- Bucket S3 private hoặc dịch vụ S3 compatible có endpoint HTTPS. Bật versioning/
  backup media ở nhà cung cấp; bản sao lưu SQL không chứa file video.
- SMTP gửi được email đặt lại mật khẩu. Google OAuth, AI và VNPay có thể để tắt;
  muốn cung cấp những chức năng đó phải cấu hình và nghiệm thu từng dịch vụ thật.

Copy `.env.production.example` thành `.env.production`; file thật bị Git ignore.
Điền `PRODUCTION_ORIGIN=https://<domain>` không có dấu `/` cuối, `RELEASE_TAG` là
commit SHA/release duy nhất, và secret riêng cho từng database/JWT/internal token.
Sinh mỗi secret bằng `node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"`.
Không dùng secret hoặc database demo cho production và không đưa credential vào chat/Git.
Trên Linux, giới hạn quyền đọc file bằng `chmod 600 .env.production`.

`TRUSTED_PROXY_CIDR` phải là IP/CIDR thực tế của reverse proxy mà container web nhìn thấy,
không phải `0.0.0.0/0`. Mẫu cấu hình TLS host ở
[`tls-proxy.conf.example`](../../infra/docker/tls-proxy.conf.example).
Thay hostname/certificate và xác minh IP thật trước khi mở traffic. Reverse proxy phải
ghi đè header từ client; giới hạn đăng nhập dùng IP đã được xác nhận, không tin header
do trình duyệt tự khai. Cấu hình dựa trên [NGINX limit_req](https://nginx.org/en/docs/http/ngx_http_limit_req_module.html)
và [Spring Boot forwarded headers](https://docs.spring.io/spring-boot/how-to/webserver.html).

S3 trên AWS có thể dùng IAM role: để trống cả hai access key. Với credentials tường minh,
điền đủ cặp và chỉ cấp quyền cần thiết trong bucket. Không dùng tài khoản RustFS demo.
`AWS_ENDPOINT_URL`/`AWS_PUBLIC_ENDPOINT_URL` chỉ dùng khi cần endpoint S3 compatible;
trình duyệt phải truy cập được endpoint public qua HTTPS.

## 2. Kiểm tra cấu hình, tạo admin và khởi động

### Chuẩn bị ảnh và audio TOEIC

Để deploy từ Amazon S3, upload 10 gói Reading vào `documents/toeic/ets2024/toeic-reading/`
và 9 gói Listening vào `documents/toeic/ets2024/toeic-listening/`. Giữ nguyên tên và
nội dung các file `.tar.gz`. Đặt prefix chứa cả hai thư mục trong `.env.production`.

```dotenv
TOEIC_ARCHIVES_S3_URI=s3://chitchatgo-media/documents/toeic/ets2024/
```

Cài AWS CLI v2 trên VPS. CLI lấy thông tin xác thực từ môi trường của tài khoản deploy,
ví dụ IAM role gắn với EC2. Cấp `s3:ListBucket` cho prefix và `s3:GetObject` cho 19
gói. `AWS_REGION` trong `.env.production` cần khớp region của bucket. Bucket có thể
giữ private. Xem [AWS CLI và IAM role trên EC2](https://docs.aws.amazon.com/cli/latest/userguide/cli-configure-metadata.html).

Khi đặt `TOEIC_ARCHIVES_S3_URI`, `check` kiểm tra đủ tên gói trên S3. `up` tải các gói
theo danh sách phát hành vào thư mục tạm, kiểm tra SHA-256 rồi đưa chúng vào build
Docker. Các yêu cầu ảnh và audio của trình duyệt tiếp tục đi qua `/toeic-assets/`.

Với `TOEIC_ARCHIVES_S3_URI` để trống, script đọc hai thư mục con `toeic-reading` và
`toeic-listening` từ `.tmp/toeic-data` hoặc đường dẫn `TOEIC_ARCHIVES_DIR` trong
`.env.production`. Tên và checksum của các gói nằm trong
[`toeic-archives.json`](../../frontend/web/resources/toeic-archives.json).

Nếu dữ liệu local cũ còn dùng tên thư mục Reading là `toeic`, đổi tên thư mục đó
thành `toeic-reading` trong thư mục chứa các gói. Giữ nguyên tên và nội dung từng
file `.tar.gz`; thư mục S3 gốc `documents/toeic/ets2024/` giữ nguyên.

### Lưu ảnh và audio từ Admin TOEIC

Để mỗi lần upload trong Admin lưu cả trên VPS và S3, thêm dòng sau vào
`.env.production`.

```dotenv
TOEIC_MEDIA_S3_BUCKET=chitchatgo-media
TOEIC_MEDIA_S3_PREFIX=documents/toeic/uploads/
```

Learning Service lưu bản trên ổ đĩa tại `/app/uploads/toeic` trong volume Docker
và bản S3 dưới `documents/toeic/uploads/`. Tài khoản AWS mà container dùng cần quyền
`s3:PutObject`, `s3:GetObject` và `s3:DeleteObject` trong prefix này.
Bạn có thể dùng IAM role của EC2 nếu container truy cập được IMDS, hoặc cấu hình
`TOEIC_MEDIA_AWS_ACCESS_KEY_ID` và `TOEIC_MEDIA_AWS_SECRET_ACCESS_KEY` qua `.env.production`.
Nếu dùng credentials tạm thời, thêm `TOEIC_MEDIA_AWS_SESSION_TOKEN`.
`AWS_REGION` phải khớp region của bucket.

Prefix phân biệt chữ hoa/thường: nếu dùng thư mục `documents/TOEIC`, đặt
`TOEIC_MEDIA_S3_PREFIX=documents/TOEIC/uploads/` và cấp quyền IAM cho đúng prefix
này. Giữ prefix ổn định sau khi đã upload vì database lưu tên object theo prefix
đang cấu hình. Kho Admin liệt kê các tệp do Admin upload và đã ghi vào database;
nó không tự quét hoặc quản lý các gói `.tar.gz` đã đưa lên S3 từ trước.

Trong Admin → Ngân hàng đề TOEIC → Kho ảnh và audio, upload một ảnh/MP3 rồi kiểm
tra nhãn `Local + S3`. Có thể xem trước, thay tệp và xóa tệp chưa gắn với đề hoặc
bài làm. Tệp đang được đề/bài làm tham chiếu được bảo vệ khỏi thay/xóa. Sửa nội
dung câu hỏi, đáp án hoặc transcript sẽ cập nhật database, không ghi lại file S3.
Nếu bucket hoặc IAM chưa cấu hình đúng, API báo lỗi và không công bố tệp như đã
lưu thành công trên cả hai nơi.

Bản local được ưu tiên khi phát. Khi bản local thiếu và file có bản S3, Learning
Service trả URL ký tạm thời. Docker local dùng ổ đĩa theo mặc định.
`compose.production.yaml` truyền cấu hình S3 vào Learning Service khi deploy.
`TOEIC_ARCHIVES_S3_URI` vẫn cấu hình riêng cho 19 gói bộ đề mẫu dùng khi build.

```powershell
node infra/scripts/production.mjs check --env-file .env.production --project sgsphere-production
node infra/scripts/production.mjs up --env-file .env.production --project sgsphere-production
node infra/scripts/production.mjs status --env-file .env.production --project sgsphere-production
```

Script kiểm tra cấu hình mà không in secret; `up` build image có release tag và đợi
health check. Container backend dùng non-root user, filesystem chỉ đọc, `/tmp` riêng,
drop capabilities và giới hạn RAM/PID; xem [Docker Compose services](https://docs.docker.com/reference/compose-file/services/).
Workflow sao lưu MySQL trước mỗi lần deploy. Cả khi merge vào nhánh `production` và khi bấm
**Run workflow**, workflow giữ database hiện có và để Flyway áp dụng migration khi khởi động
service. Sau khi service báo healthy, workflow cập nhật các bài Dictation mẫu và liên kết workbook.
Việc reset dữ liệu mẫu được thực hiện ở môi trường local.

Volume AI cũ thiếu quyền DDL cần [script nâng quyền theo phạm vi ai_db](../../infra/mysql/README.md).

Nếu database đã có admin, `BOOTSTRAP_ADMIN_ENABLED` có thể để `false` hoặc bỏ trống.
Tài khoản và mật khẩu hiện có được giữ trong MySQL qua các lần deploy.

Lần đầu, bật `BOOTSTRAP_ADMIN_ENABLED=true`, cung cấp email chưa được sử dụng và
mật khẩu 12+ ký tự có HOA/thường/số, tối đa 72 byte UTF-8. Bootstrap chỉ tạo khi chưa
có tài khoản mang role ADMIN; không reset mật khẩu hoặc tự nâng quyền một email đã có.
Sau khi đăng nhập thành công, đặt cờ về `false`, xóa hai giá trị bootstrap khỏi env
và chạy lại `up`. Không cần giữ tài khoản/mật khẩu mặc định công khai.

Khi nâng từ database cũ, các migration mới là Auth V10/V11, Course V8 và AI V3.
Chúng bổ sung cột/bảng, không xóa dữ liệu hay sửa migration đã áp dụng. Nếu Flyway
báo checksum khác, dừng nâng cấp để đối chiếu lịch sử và bản sao lưu; không tự `repair`.

## 3. Bật tích hợp

| Tích hợp | Cấu hình và nghiệm thu |
| --- | --- |
| Email | `MAIL_ENABLED=true`, host/port/user/password/from; kiểm tra gửi, nhận và dùng link reset trên domain thật. SMTP được yêu cầu STARTTLS, kiểm tra certificate. |
| Google | `GOOGLE_LOGIN_ENABLED=true`, client ID/secret; đăng ký callback `${PRODUCTION_ORIGIN}/api/v1/auth/google/callback/google` tại Google, kiểm tra login và liên kết tài khoản. |
| VNPay | Dùng merchant/secret production được cấp; URL live được hỗ trợ là `https://pay.vnpay.vn/vpcpay.html`. Xác nhận URL/contract với merchant. Sandbox credentials không được preflight chấp nhận như thanh toán thật. Đăng ký IPN `${PRODUCTION_ORIGIN}/api/v1/payments/vnpay/ipn`; return `/api/v1/payments/vnpay/return`; result `/payment/result` được overlay tự cấu hình. |
| AI | Điền cả key/model, đặt `AI_DAILY_REQUEST_LIMIT`. Hạn mức theo user/ngày UTC được lưu trong DB, dùng chung giữa các hội thoại/replica. Cache idempotency không tiêu thêm lượt; request đã gọi provider vẫn tính lượt khi lỗi để hạn chế retry tiêu phí. |

Để trống cả cặp cấu hình VNPay hoặc AI sẽ tắt chức năng tương ứng; lịch sử vẫn đọc được.

Với bản deploy chỉ dùng để demo, điền merchant Sandbox vào `VNPAY_TMN_CODE` và `VNPAY_HASH_SECRET`,
đặt `VNPAY_PAYMENT_URL=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html` và `VNPAY_SANDBOX_ALLOWED=true`
trong `.env.production`. Cấu hình IPN trên VNPay SIT thành `${PRODUCTION_ORIGIN}/api/v1/payments/vnpay/ipn`.
Dùng `VNPAY_SANDBOX_ALLOWED=false` hoặc bỏ biến này trên web nhận thanh toán thật.

Không mở bán khóa trả phí trước khi merchant/IPN được nghiệm thu. Không có thao tác
gán SUCCESS từ trình duyệt; callback phải được xác minh. Nghiệm thu live gồm thanh toán,
hủy/thất bại, callback lặp và Payment → Enrollment; chỉ thực hiện giao dịch thật khi
người vận hành đã cho phép số tiền/tài khoản cụ thể. Không có tích hợp refund tự động;
trạng thái provider không được giả lập bằng thao tác quản trị.

## 4. Hành vi đã hoàn thiện

- Hồ sơ có avatar URL HTTP(S), điện thoại, ngày sinh không ở tương lai và tiểu sử;
  kiểm tra ở backend, không cho sửa role/email bằng endpoint hồ sơ.
- “Ghi nhớ đăng nhập” chỉ làm refresh cookie HttpOnly có Max-Age theo TTL. Rotation
  giữ lựa chọn; mặc định vẫn là session cookie, access token vẫn ở session storage.
- Tìm kiếm chạy tại DB, trả tổng số/trang đúng với keyword, danh mục, level, giá,
  miễn phí/trả phí và mức đánh giá; UI chỉ tải trang đang xem.
- Xóa khóa học chuyển sang ARCHIVED; các bảng và enrollment không bị xóa. Khóa học
  rời catalog, không mua mới, học viên đã ghi danh vẫn học và lưu tiến độ được.
- Xóa danh mục chuyển sang ẩn, có thể bật lại ở admin; không cascade xóa khóa học.
  Ẩn danh mục chỉ bỏ danh mục khỏi bộ lọc công khai, không thu hồi quyền học.

## 5. Sao lưu và khôi phục

Tạo thư mục backup riêng có quyền truy cập hạn chế, ví dụ `backups/` đã bị Git ignore.
Dùng tên file mới cho mỗi lần chạy; script từ chối ghi đè.

```powershell
node infra/scripts/production.mjs backup --env-file .env.production --project sgsphere-production --file backups/before-release.sql.gz
```

Backup dùng một consistent snapshot cho năm schema, gồm Flyway và các tham chiếu
nghiệp vụ. Giữ cả `.sql.gz` và `.sql.gz.json` chứa SHA256. File chứa dữ liệu cá nhân,
password hash và thông tin nghiệp vụ: mã hóa khi lưu/chuyển, sao chép ra ngoài host,
giới hạn quyền đọc, đặt lịch/retention phù hợp. Backup S3/video dùng versioning hoặc
quy trình riêng của bucket. Chạy thử restore định kỳ trên stack tách biệt.

```powershell
node infra/scripts/production.mjs restore --env-file .env.production --project sgsphere-production --file backups/before-release.sql.gz --confirm-project sgsphere-production
```

Restore thay thế dữ liệu của target đã chỉ định: kiểm tra checksum trước khi dừng
ứng dụng, giữ MySQL để import, sau đó khởi động/đợi health. Nếu import lỗi, ứng dụng
được giữ dừng để tránh tiếp tục ghi vào dữ liệu chưa khôi phục xong. Chặn traffic
trước khi restore và kiểm tra đăng nhập/khóa học/giao dịch trước khi mở lại.
Không dùng `docker compose down -v` trên stack đang chứa dữ liệu thật.

Rollback image: giữ image/tag của release trước, đổi `RELEASE_TAG` và dùng Compose
`up -d --no-build --wait`. Không tự downgrade database hoặc trỏ code cũ vào schema
không tương thích. Với migration không tương thích, dùng bản sao lưu và kế hoạch
khôi phục đã thử trên stack riêng; Flyway validation vẫn phải bật.

### Nạp mẫu cho bảng xếp hạng

Sau khi bản chứa script đã deploy và Flyway đã chạy xong, có thể nạp 60 hồ sơ mẫu
từ thư mục repo trên VPS Ubuntu bằng lệnh sau.

```bash
node infra/scripts/production.mjs seed-leaderboard --env-file .env.production --project sgsphere-production --confirm-project sgsphere-production
```

Lệnh tạo bản sao lưu MySQL cùng manifest checksum trong `backups/` rồi chỉ chạy
khối `leaderboard-only` trong [seed-data.sql](../../infra/mysql/seed-data.sql).
Lệnh đồng bộ họ tên, XP và khung đại diện của 60 hồ sơ mẫu với dữ liệu local.
Nếu đã nạp các hồ sơ `Học viên mẫu 01` đến `Học viên mẫu 60`, chạy lại để cập nhật
chính các hồ sơ đó. Các tài khoản mẫu được khóa và không có thông tin đăng nhập.
Lệnh đồng bộ điểm tháng hiện tại và lịch sử XP mẫu để hiển thị ở mục Tất cả.
Chạy lại giữ nguyên số hồ sơ. Học viên thật và XP của họ vẫn được giữ nguyên.
Dòng `leaderboard_demo_members` trong kết quả dự kiến là `60`.

## 6. Kiểm tra trước khi mở traffic

1. `check` đạt; tất cả service healthy; HTTPS/certificate/redirect đúng domain.
2. Header CSP/HSTS/nosniff, cookie Secure/HttpOnly/SameSite đúng; không truy cập được
   MySQL, Gateway trực tiếp, internal paths hoặc Swagger từ Internet.
3. Đăng ký/đăng nhập, ghi nhớ phiên, đổi/reset mật khẩu và Google (nếu bật) hoạt động.
4. Tạo/preview/publish khóa học, media private, ghi danh miễn phí, học/quiz/progress,
   review, thông báo và phân quyền admin hoạt động qua HTTPS.
5. VNPay/SMTP/S3/AI thật được nghiệm thu tương ứng trước khi quảng bá chức năng.
6. Backup và restore thử đạt; có giám sát readiness, 5xx, restart/OOM, dung lượng DB,
   hạn mức AI và giao dịch SUCCESS còn chờ activation. Log không ghi secret/query.

Chạy tự động trong repo:

```powershell
mvn -f backend/pom.xml verify -B -ntp
cd frontend/web
npm run lint -- --max-warnings=0
npm test
npm run build
```

`node --test infra/scripts/production-env.test.mjs` kiểm tra các ràng buộc cấu hình.
`production-smoke.mjs --test-stack` chỉ được dùng trên stack local có thể bỏ đi,
với `PRODUCTION_SMOKE_ENV_FILE` trỏ đến env fixture. Test không thay cho nghiệm thu
HTTPS và nhà cung cấp thật. Không chạy driver fixture vào database production.
