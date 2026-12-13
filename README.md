
# CineNow

**CineNow – Ứng dụng đặt vé xem phim trực tuyến**

Ứng dụng di động hỗ trợ người dùng khám phá phim, xem thông tin phim, lựa chọn rạp chiếu, đặt vé và chọn ghế trực tuyến. Ngoài ra, ứng dụng tích hợp các tính năng nổi bật như SmartSeat, CineMatch, CineTogether và CineConnect nhằm nâng cao trải nghiệm xem phim cá nhân và theo nhóm.

## 👥 Thành viên

| STT | Họ và tên | MSSV |
| --- | --- | --- |
| 1 | Trương Công Minh Hải | 2415053122315 |
| 2 | Nguyễn Thành Nguyên | 2415053122331 |
| 3 | Nguyễn Tấn Chinh | 2415053122301 |

**Lớp học phần:** 126TLTTD06

## 🎬 Chức năng chính

### A. Tài khoản và xác thực
- Đăng nhập, đăng ký.
- Khôi phục và đặt lại mật khẩu.
- Xác minh tài khoản.

### B. Trang chủ và khám phá phim
- Hiển thị danh sách phim.
- Khám phá và tìm kiếm phim.
- Xem thông tin chi tiết phim.

### C. Đặt vé và chọn ghế
- Chọn rạp và suất chiếu.
- SmartSeat – Hỗ trợ gợi ý cụm ghế phù hợp.
- Xem sơ đồ và lựa chọn ghế.
- Kiểm tra thông tin đặt vé.
- Lựa chọn ưu đãi.
- Xác nhận đặt vé và xem mã QR.

### D. CineMatch
- Lựa chọn sở thích xem phim.
- Gợi ý phim phù hợp dựa trên sở thích.
- Hiển thị kết quả và lý do đề xuất.

### E. CineTogether
- Tạo phòng xem phim nhóm.
- Tham gia phòng bằng mã.
- Bình chọn phim trực tiếp.
- Xem danh sách thành viên.
- Xác nhận và hiển thị kết quả bình chọn.

### F. Vé của tôi
- Quản lý vé sắp xem.
- Xem lịch sử đặt vé.
- Xem thông tin chi tiết vé.

### G. Cá nhân
- Xem và chỉnh sửa thông tin cá nhân.
- Đổi mật khẩu.

### H. CineConnect
- Khám phá và kết nối với người dùng khác.
- Gửi lời mời kết bạn.
- Quản lý danh sách bạn bè.
- Trò chuyện.
- Mời bạn bè cùng xem phim.

## 🛠️ Công nghệ sử dụng

### Mobile
- Kotlin
- Android
- XML Layout
- ViewBinding
- Android Studio

### Backend & Web Admin (.NET 10 — `CineNow.sln`)
- `CineNow.WebAPI/`: ASP.NET Core Web API (.NET 10), Entity Framework Core ánh xạ 42 bảng + View `V_GheDaDatTheoSuat`, JWT Auth, Swagger và API danh mục nền tảng.
- `CineNow.WebAdmin/`: ASP.NET Core MVC (.NET 10) chạy độc lập, gọi `CineNow.WebAPI` qua `HttpClient` cấu hình trong `appsettings.json` (`ApiSettings:BaseUrl`).
- Chạy đồng thời trong Visual Studio: mở `CineNow.sln` → Chuột phải Solution → **Properties** → **Multiple startup projects** → đặt cả `CineNow.WebAPI` và `CineNow.WebAdmin` là **Start** → nhấn **F5**.

### Database
- Microsoft SQL Server (`CineMatchDB`) tại `Database/dtb_CineNow.sql` (script chuẩn 42 bảng, view `V_GheDaDatTheoSuat`, trigger và 4 stored procedures; xem `Database/README.md` trước khi chạy).

## 🔧 Công cụ phát triển
- Git / GitHub: Quản lý mã nguồn và làm việc nhóm.
- Android Studio: Phát triển ứng dụng Android.
- Figma / Stitch: Thiết kế giao diện.
- Postman: Kiểm thử API (khi triển khai Backend).

---

**CineNow – Your Movie, Your Moment.**
