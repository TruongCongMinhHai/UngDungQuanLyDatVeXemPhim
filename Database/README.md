# CineNow Database (`CineMatchDB`)

## Cảnh báo an toàn
- File [`dtb_CineNow.sql`](./dtb_CineNow.sql) có lệnh `ALTER DATABASE CineMatchDB SET SINGLE_USER WITH ROLLBACK IMMEDIATE;` và `DROP DATABASE CineMatchDB;` ở phần đầu.
- **Chỉ chạy trên SQL Server môi trường phát triển (dev)** sau khi đã backup nếu database đã tồn tại.

## Thành phần trong script
- **42 bảng** (chuẩn 3NF, bảng `PascalCase`, cột `camelCase`, FK hậu tố `_no`).
- **1 Indexed View:** `V_GheDaDatTheoSuat` (chống đặt trùng ghế theo suất).
- **1 Trigger:** `TR_SoThichTheLoai_Max5` (giới hạn tối đa 5 thể loại yêu thích/user).
- **4 Stored Procedures:** `sp_ChotPhimCineTogether`, `sp_DonDepGiuGheHetHan`, `sp_HuyDonQuaHanThanhToan`, `sp_CapNhatDiemPhim`.
- **Seed dữ liệu danh mục:** `HangThanhVien`, `TheLoai`, `TamTrang`, `QuyMoNhom`, `DinhDangChieu`, `LoaiGhe`, `ComboBapNuoc`.

## Dữ liệu mẫu để test (`seed_dev_data.sql`)
Sau khi chạy xong `dtb_CineNow.sql`, chạy tiếp [`seed_dev_data.sql`](./seed_dev_data.sql) (không chứa `DROP DATABASE`, có thể chạy lại an toàn) để tạo sẵn:
- **Khu vực, 3 rạp chiếu, 2 phòng chiếu, 96 ghế ngồi** (hàng A–F đầy đủ `FRONT`, `CENTER`, `BACK`, `COUPLE`).
- **5 phim** (`DANG_CHIEU` & `SAP_CHIEU`), nghệ sĩ, suất chiếu hôm nay & ngày mai, và 2 voucher (`CINENOW20`, `STARBUCK30K`).
- **4 tài khoản test** (mật khẩu chung: `CineNow@123`):
  - Admin: `admin@cinenow.vn` (`ADMIN`)
  - Customer: `hai.dev@cinenow.vn`, `nguyen.dev@cinenow.vn`, `chinh.dev@cinenow.vn` (`CUSTOMER`)
- Dữ liệu mẫu cho **CineMatch**, **CineConnect**, **CineTogether** (`PIN: CN2026`) và **Thông báo**.
