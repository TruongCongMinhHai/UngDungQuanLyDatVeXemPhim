# CineNow Backend (`ASP.NET Core Web API` - .NET 10)

## 1. Cấu trúc thư mục
- `Backend/CineNow.sln` – Solution Visual Studio / .NET.
- `Backend/CineNow.Api/Entities/` – Toàn bộ **42 bảng + View `V_GheDaDatTheoSuat`** ánh xạ khớp với `Database/dtb_CineNow.sql`.
- `Backend/CineNow.Api/Data/CineNowDbContext.cs` – `DbContext` đã cấu hình khóa ghép, trigger `TR_SoThichTheLoai_Max5`, computed columns và filtered unique indexes.
- `Backend/CineNow.Api/Common/` – `ApiResponse<T>` chuẩn response và `GlobalExceptionMiddleware` (bắt mã lỗi SQL `2601`/`2627` trả `409 Conflict`).
- `Backend/CineNow.Api/Services/` – `JwtTokenService`, `PasswordHasherService`.
- `Backend/CineNow.Api/Controllers/` – Đã có sẵn `Health`, `Auth`, `Movies`, `Genres`, `Cinemas`, `Showtimes`.

## 2. Cấu hình môi trường local (không commit lên Git)
Copy `appsettings.Development.json.example` thành `appsettings.Development.json` (đã được ignore trong `.gitignore`) hoặc dùng `dotnet user-secrets` và điền connection string SQL Server + `Jwt:SecretKey` (>= 32 ký tự).

## 3. Chạy API & Swagger
```powershell
cd Backend\CineNow.Api
dotnet run
```
Mở Swagger UI tại `http://localhost:5150/swagger` (hoặc `https://localhost:7150/swagger`) và gọi `GET /api/health` để kiểm tra kết nối SQL Server.

## 4. Phân công tiếp theo cho nhóm
- **Hải:** Hoàn thiện kiểm tra Auth/JWT/Role `ADMIN` + API Admin danh mục (`Movies`, `Genres`, `Cinemas`, `Showtimes`) + CineMatch.
- **Nguyên:** Thêm controller/DTO cho `SeatsController` (`GET /api/showtimes/{id}/seats`), `SeatHoldsController` (`POST/DELETE /api/seat-holds`), `BookingsController` (`POST/GET /api/bookings`, `POST /api/bookings/{id}/payments/mock`), `CineConnectController`.
- **Chinh:** Thêm controller/DTO cho `TicketsController` (`GET /api/me/tickets`, `GET /api/tickets/{id}`), `ProfileController` (`GET/PUT /api/me`), `NotificationsController`, `CineTogetherController`.

## 5. Quy ước bắt buộc
- Dùng chung `ApiResponse<T>.Ok(...)` / `ApiResponse<T>.Fail(...)`.
- Lấy `userId` từ JWT (`ClaimTypes.NameIdentifier`), không tin `userId` gửi từ client.
- Thao tác giữ ghế / đặt vé / thanh toán phải dùng `BeginTransactionAsync` và không tự ý sửa schema trong `CineNowDbContext` khi chưa thống nhất với Hải.
