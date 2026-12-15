# CineNow Database (`CineMatchDB`)

## Cảnh báo an toàn
- File [`dtb_CineNow.sql`](./dtb_CineNow.sql) có lệnh `ALTER DATABASE CineMatchDB SET SINGLE_USER WITH ROLLBACK IMMEDIATE;` và `DROP DATABASE CineMatchDB;` ở phần đầu.
- **Chỉ chạy trên SQL Server môi trường cài mới (dev)** sau khi đã sao lưu nếu database đã tồn tại.

## Thứ tự chạy script SQL (trên máy cài mới)
1. [`dtb_CineNow.sql`](./dtb_CineNow.sql) – Tạo cấu trúc database `CineMatchDB`:
   - **42 bảng** (chuẩn 3NF, bảng `PascalCase`, cột `camelCase`, FK hậu tố `_no`).
   - **1 Indexed View:** `V_GheDaDatTheoSuat` (chống đặt trùng ghế theo suất).
   - **1 Trigger:** `TR_SoThichTheLoai_Max5` (giới hạn tối đa 5 thể loại yêu thích/user).
   - **4 Stored Procedures:** `sp_ChotPhimCineTogether`, `sp_DonDepGiuGheHetHan`, `sp_HuyDonQuaHanThanhToan`, `sp_CapNhatDiemPhim`.
   - Seed dữ liệu danh mục: `HangThanhVien`, `TheLoai`, `TamTrang`, `QuyMoNhom`, `DinhDangChieu`, `LoaiGhe`, `ComboBapNuoc`.
2. [`seed_dev_data.sql`](./seed_dev_data.sql) – Dữ liệu mẫu gốc (an toàn chạy lại nhiều lần, không DROP DB):
   - Khu vực, 3 rạp chiếu, 2 phòng chiếu, 96 ghế ngồi (hàng A–F đầy đủ `FRONT`, `CENTER`, `BACK`, `COUPLE`).
   - 5 phim gốc (`DANG_CHIEU` & `SAP_CHIEU`), nghệ sĩ, suất chiếu, 2 voucher (`CINENOW20`, `STARBUCK30K`).
   - 4 tài khoản test (mật khẩu chung `CineNow@123`): `admin@cinenow.vn`, `hai.dev@cinenow.vn`, `nguyen.dev@cinenow.vn`, `chinh.dev@cinenow.vn`.
3. [`seed_extra_movies.sql`](./seed_extra_movies.sql) – Bổ sung thêm 6 phim từ poster sẵn có trong Android (an toàn chạy lại nhiều lần, không DROP DB):
   - 5 phim đang chiếu (*Mai*, *Gia Tài Của Ngoại*, *Oppenheimer*, *Kẻ Trộm Giấc Mơ*, *Vùng Đất Linh Hồn*) + 1 phim sắp chiếu (*Thám Hiểm Vũ Trụ*).
   - Gán đầy đủ thể loại, tâm trạng, quy mô nhóm, nghệ sĩ (khớp ảnh `cast_*`), suất chiếu hôm nay/ngày mai và đánh giá mẫu.