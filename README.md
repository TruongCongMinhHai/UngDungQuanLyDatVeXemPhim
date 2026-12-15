# CineNow – Ứng dụng đặt vé xem phim trực tuyến

Hệ thống **CineNow** do **Nhóm StarBuck** phát triển, bao gồm ứng dụng di động **Android (Kotlin)**, **ASP.NET Core Web API**, **ASP.NET Core MVC Web Admin** và cơ sở dữ liệu **SQL Server (`CineMatchDB`)**.

Ứng dụng hỗ trợ người dùng khám phá phim, chọn rạp – suất chiếu, đặt vé và chọn ghế trực tuyến, đồng thời tích hợp các tính năng nổi bật: **SmartSeat**, **CineMatch**, **CineTogether**, **CineConnect** và **Thông báo** theo thời gian thực qua RESTful API.

---

## Thông tin nhóm

- **Nhóm:** StarBuck
- **Lớp học phần:** `126LTTD01`

| STT | Họ và tên | MSSV | Vai trò & Module chính |
| --- | --- | --- | --- |
| 1 | Trương Công Minh Hải | `2415053122315` | Nhóm trưởng – Auth, Home, Movie, CineMatch, SQL, WebAPI/WebAdmin khung & Danh mục, Tích hợp hệ thống |
| 2 | Nguyễn Thành Nguyên | `2415053122331` | Booking, Seat, CineConnect (Android + WebAPI) & WebAdmin Booking/Sơ đồ ghế |
| 3 | Nguyễn Tấn Chinh | `2415053122301` | Profile, CineTogether, Tickets, Thông báo (Android + WebAPI) & WebAdmin Users/Tickets/Notifications/Rooms |

---

## Kiến trúc hệ thống

Hệ thống sử dụng **một Solution Visual Studio duy nhất (`CineNow.sln`)** chứa 2 project ASP.NET Core độc lập:

```text
                 ┌───────────────────┐
                 │   SQL Server      │
                 │   CineMatchDB     │
                 └─────────▲─────────┘
                           │
                  Entity Framework Core
                           │
                 ┌─────────┴─────────┐
                 │  CineNow.WebAPI   │  (http://localhost:5150)
                 │  ASP.NET Core API │
                 └─────────▲─────────┘
                           │
                    HTTP / REST API
                      ┌────┴─────┐
                      │          │
               ┌──────┴─────┐ ┌──┴──────────┐
               │ Android    │ │ WebAdmin    │  (http://localhost:5250)
               │ Kotlin     │ │ ASP.NET MVC │
               │ Retrofit   │ │ HttpClient  │
               └────────────┘ └─────────────┘
```

### Cấu trúc thư mục

```text
UngDungQuanLyDatVeXemPhim/
├── CineNow.sln                 # Visual Studio Solution (WebAPI + WebAdmin)
├── CineNow.WebAPI/             # ASP.NET Core Web API (.NET 10) + EF Core + Swagger + JWT
├── CineNow.WebAdmin/           # ASP.NET Core MVC (.NET 10) gọi WebAPI qua HttpClient (không DbContext)
├── CineNow/                    # Ứng dụng Android (Kotlin, ViewBinding, Navigation, Retrofit)
├── Database/
│   ├── dtb_CineNow.sql         # Script tạo DB CineMatchDB (42 bảng, View, Trigger, 4 Stored Procedures)
│   ├── seed_dev_data.sql       # Dữ liệu mẫu gốc (rạp, phòng, ghế, 5 phim đầu, user test, voucher)
│   ├── seed_extra_movies.sql   # Bổ sung 6 phim từ poster sẵn có + nghệ sĩ + suất chiếu
│   └── README.md
└── README.md
```

---

## Chức năng chính

### 1. Ứng dụng Android (`CineNow/`)
- **A. Tài khoản & Xác thực:** Đăng nhập, đăng ký, xác minh tài khoản, quên mật khẩu, đặt lại mật khẩu, đăng xuất (JWT + Refresh Token).
- **B. Trang chủ, Khám phá & Thông báo:**
  - Lọc phim theo khu vực, Phim Đang Chiếu, Phim Sắp Chiếu (bật/tắt nhắc nhở), tìm kiếm & lọc phim, xem chi tiết phim (diễn viên, đánh giá).
  - Màn hình **Thông báo** (mở từ chuông Header có chấm đỏ chưa đọc): hỗ trợ 4 nhóm **CineConnect**, **CineTogether**, **Đặt vé**, **Nhắc lịch phim**; hỗ trợ đọc từng thông báo, **Đọc tất cả** và điều hướng đúng màn hình liên quan.
- **C. Đặt vé & SmartSeat:** Chọn rạp – suất chiếu, thiết lập **SmartSeat** gợi ý cụm ghế chuẩn theo loại ghế & khu vực, sơ đồ ghế trực quan, giữ ghế tạm thời, áp dụng voucher, thanh toán mô phỏng và xuất vé kèm mã QR.
- **D. CineMatch:** Khảo sát sở thích (tâm trạng, thể loại, quy mô nhóm) và gợi ý phim kèm phần trăm khớp gu.
- **E. CineTogether (Phòng riêng tư):** Tạo phòng sinh mã riêng (`CT-XXXX`), mời bạn bè trực tiếp từ danh sách bạn CineConnect hoặc chia sẻ mã phòng, thành viên & trưởng nhóm đề xuất tối đa **5 phim/phòng**, bình chọn trực tiếp (1 phiếu/người, được đổi trước khi chốt), xử lý hòa phiếu và trưởng nhóm chốt phim.
- **F. Vé của tôi:** Quản lý vé sắp xem, lịch sử xem phim và chi tiết vé điện tử (mã QR đồng bộ).
- **G. Cá nhân:** Xem & chỉnh sửa hồ sơ, đổi mật khẩu.
- **H. CineConnect:** Khám phá bạn cùng gu từ dữ liệu thật, gửi/chấp nhận/từ chối/hủy lời mời kết bạn, danh sách bạn bè, trò chuyện 1-1 và gửi lời mời xem phim.

### 2. Web Admin (`CineNow.WebAdmin/`)
- Đăng nhập phân quyền `ADMIN` qua JWT (`/api/auth/login`).
- **Dashboard & Trạng thái API:** Kiểm tra kết nối WebAPI + SQL Server, thống kê người dùng, doanh thu, vé, thông báo, phòng CineTogether.
- **Quản trị danh mục:** Thêm/sửa/xóa **Phim & Thể loại**, **Rạp chiếu, Phòng chiếu & Suất chiếu**.
- **Quản trị nghiệp vụ:** Quản lý **Đơn đặt vé (Booking)** & dọn giữ ghế quá hạn, **Sơ đồ ghế theo suất**, **Người dùng** (xem & khóa/mở khóa), **Vé & Lịch sử**, **Thông báo hệ thống**, **Giám sát phòng CineTogether**.

---

## Hướng dẫn cài đặt và chạy dự án

### Yêu cầu môi trường
- **Microsoft SQL Server** (SQL Server Express / Developer) + SSMS.
- **.NET 10 SDK** và **Visual Studio 2022/2026** (workload *ASP.NET and web development*).
- **Android Studio** (JDK 17, Android Emulator hoặc thiết bị Android).

### Bước 1: Khởi tạo cơ sở dữ liệu (`CineMatchDB`)

> **Cảnh báo:** File `Database/dtb_CineNow.sql` có chứa lệnh `SINGLE_USER WITH ROLLBACK IMMEDIATE` và `DROP DATABASE CineMatchDB`. Chỉ chạy trên môi trường cài mới hoặc sau khi đã sao lưu dữ liệu.

Mở **SQL Server Management Studio (SSMS)** và chạy lần lượt 3 file trong thư mục `Database/`:
1. `Database/dtb_CineNow.sql` *(tạo database `CineMatchDB` và cấu trúc 42 bảng, view, trigger, stored procedures)*
2. `Database/seed_dev_data.sql` *(nạp rạp, phòng, ghế, 5 phim gốc, voucher và tài khoản test)*
3. `Database/seed_extra_movies.sql` *(bổ sung 6 phim mới + nghệ sĩ + suất chiếu)*

### Bước 2: Cấu hình chuỗi kết nối SQL Server cho WebAPI
1. Sao chép file `CineNow.WebAPI/appsettings.Development.json.example` thành `CineNow.WebAPI/appsettings.Development.json` (file này đã được `.gitignore`, không đẩy lên Git).
2. Cập nhật `ConnectionStrings:DefaultConnection` theo đúng tên SQL Server instance trên máy của bạn (ví dụ `Server=localhost;Database=CineMatchDB;Trusted_Connection=True;TrustServerCertificate=True;`).

### Bước 3: Chạy đồng thời `CineNow.WebAPI` và `CineNow.WebAdmin` bằng Visual Studio
1. Mở file `CineNow.sln` bằng Visual Studio.
2. Chuột phải vào Solution **`CineNow`** → **Properties** → **Startup Project**.
3. Chọn **Multiple startup projects**:
   - Đặt **`CineNow.WebAPI`** là **Start**.
   - Đặt **`CineNow.WebAdmin`** là **Start**.
4. Nhấn **F5** để khởi chạy đồng thời cả hai:
   - **WebAPI Swagger:** `http://localhost:5150/swagger`
   - **WebAdmin:** `http://localhost:5250` *(cấu hình URL API tại `CineNow.WebAdmin/appsettings.json` mục `ApiSettings:BaseUrl`)*

### Bước 4: Chạy ứng dụng Android (`CineNow/`)
1. Mở thư mục `CineNow/` bằng **Android Studio** và chờ Gradle Sync hoàn tất.
2. Đảm bảo `CineNow.WebAPI` đang chạy ở cổng `5150` (Android Emulator tự kết nối qua `http://10.0.2.2:5150/`).
3. Nhấn **Run** để chạy ứng dụng trên Emulator.

---

## Tài khoản mẫu để kiểm thử

Mật khẩu chung cho tất cả tài khoản test: **`CineNow@123`**

| Vai trò | Email đăng nhập | Họ và tên | Ghi chú sử dụng |
| --- | --- | --- | --- |
| `ADMIN` | `admin@cinenow.vn` | Quản trị viên CineNow | Đăng nhập **WebAdmin** (`http://localhost:5250`) |
| `CUSTOMER` | `hai.dev@cinenow.vn` | Trương Công Minh Hải | Đăng nhập **Android App** (đã kết bạn với Nguyên) |
| `CUSTOMER` | `nguyen.dev@cinenow.vn` | Nguyễn Thành Nguyên | Đăng nhập **Android App** (test CineConnect / CineTogether 2 máy) |
| `CUSTOMER` | `chinh.dev@cinenow.vn` | Nguyễn Tấn Chinh | Đăng nhập **Android App** (test kết bạn & lời mời) |

---

## Công nghệ sử dụng

- **Mobile:** Kotlin, Android XML, ViewBinding, Navigation Component, Coroutines, Retrofit 2, Gson.
- **Backend:** ASP.NET Core Web API (.NET 10), Entity Framework Core, SQL Server, JWT Bearer Authentication, Swagger / OpenAPI.
- **Web Admin:** ASP.NET Core MVC (.NET 10), Razor Views, `HttpClient`, Session Auth.
- **Database:** Microsoft SQL Server (`CineMatchDB`).

---

**CineNow – Your Movie, Your Moment.**