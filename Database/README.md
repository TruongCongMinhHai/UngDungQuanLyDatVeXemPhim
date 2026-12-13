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
