/* ============================================================================
   CINENOW - DU LIEU MAU MOI TRUONG PHAT TRIEN (DEV SEED DATA)
   Muc dich: Cap du lieu test cho Phim, Rap, Phong, Ghe, SuatChieu, User,
             Voucher, CineMatch, CineConnect, CineTogether va ThongBao.
   Luu y:
   - Chay SAU khi da chay Database/dtb_CineNow.sql.
   - Script KHONG DROP DATABASE va an toan khi chay lai (idempotent).
   - Mat khau tat ca tai khoan test ben duoi la: CineNow@123
   ============================================================================ */

USE CineMatchDB;
GO

SET NOCOUNT ON;
GO

/* ============================================================================
   1. KHU VUC & RAP CHIEU & PHONG CHIEU
   ============================================================================ */
IF NOT EXISTS (SELECT 1 FROM KhuVuc WHERE tenKhuVuc = N'TP. Hồ Chí Minh')
    INSERT INTO KhuVuc (tenKhuVuc) VALUES (N'TP. Hồ Chí Minh');

IF NOT EXISTS (SELECT 1 FROM KhuVuc WHERE tenKhuVuc = N'Hà Nội')
    INSERT INTO KhuVuc (tenKhuVuc) VALUES (N'Hà Nội');

DECLARE @maKhuVucHCM INT = (SELECT TOP 1 maKhuVuc FROM KhuVuc WHERE tenKhuVuc = N'TP. Hồ Chí Minh');
DECLARE @maKhuVucHN  INT = (SELECT TOP 1 maKhuVuc FROM KhuVuc WHERE tenKhuVuc = N'Hà Nội');

IF NOT EXISTS (SELECT 1 FROM RapChieu WHERE tenRap = N'CineNow Quận 1 - Bitexco')
    INSERT INTO RapChieu (maKhuVuc_no, tenRap, tenNgan, nhanBadge, diaChi, trangThai)
    VALUES (@maKhuVucHCM, N'CineNow Quận 1 - Bitexco', N'CineNow Q1', 'HOT', N'2 Hải Triều, Bến Nghé, Quận 1, TP.HCM', 'HOAT_DONG');

IF NOT EXISTS (SELECT 1 FROM RapChieu WHERE tenRap = N'CineNow Thủ Đức - Gigamall')
    INSERT INTO RapChieu (maKhuVuc_no, tenRap, tenNgan, nhanBadge, diaChi, trangThai)
    VALUES (@maKhuVucHCM, N'CineNow Thủ Đức - Gigamall', N'CineNow Thủ Đức', 'IMAX', N'240 Phạm Văn Đồng, TP. Thủ Đức, TP.HCM', 'HOAT_DONG');

IF NOT EXISTS (SELECT 1 FROM RapChieu WHERE tenRap = N'CineNow Hà Nội - Vincom Bà Triệu')
    INSERT INTO RapChieu (maKhuVuc_no, tenRap, tenNgan, nhanBadge, diaChi, trangThai)
    VALUES (@maKhuVucHN, N'CineNow Hà Nội - Vincom Bà Triệu', N'CineNow Bà Triệu', NULL, N'191 Bà Triệu, Hai Bà Trưng, Hà Nội', 'HOAT_DONG');

DECLARE @maRapQ1  INT = (SELECT TOP 1 maRapChieu FROM RapChieu WHERE tenRap = N'CineNow Quận 1 - Bitexco');
DECLARE @maRapTD  INT = (SELECT TOP 1 maRapChieu FROM RapChieu WHERE tenRap = N'CineNow Thủ Đức - Gigamall');

DECLARE @maDinhDang2D   INT = (SELECT TOP 1 maDinhDang FROM DinhDangChieu WHERE tenDinhDang = N'Standard 2D');
DECLARE @maDinhDangIMAX INT = (SELECT TOP 1 maDinhDang FROM DinhDangChieu WHERE tenDinhDang = N'IMAX Laser');

IF NOT EXISTS (SELECT 1 FROM PhongChieu WHERE maRapChieu_no = @maRapQ1 AND tenPhong = N'Phòng 01')
    INSERT INTO PhongChieu (maRapChieu_no, maDinhDang_no, tenPhong, tang, trangThai)
    VALUES (@maRapQ1, @maDinhDang2D, N'Phòng 01', N'Tầng 3', 'HOAT_DONG');

IF NOT EXISTS (SELECT 1 FROM PhongChieu WHERE maRapChieu_no = @maRapTD AND tenPhong = N'Phòng IMAX 01')
    INSERT INTO PhongChieu (maRapChieu_no, maDinhDang_no, tenPhong, tang, trangThai)
    VALUES (@maRapTD, @maDinhDangIMAX, N'Phòng IMAX 01', N'Tầng 5', 'HOAT_DONG');

DECLARE @maPhong1 INT = (SELECT TOP 1 maPhongChieu FROM PhongChieu WHERE maRapChieu_no = @maRapQ1 AND tenPhong = N'Phòng 01');
DECLARE @maPhong2 INT = (SELECT TOP 1 maPhongChieu FROM PhongChieu WHERE maRapChieu_no = @maRapTD AND tenPhong = N'Phòng IMAX 01');

/* ============================================================================
   2. GHE NGOI (48 ghe/phong: Hang A-F, moi hang 8 ghe)
   ============================================================================ */
DECLARE @maLoaiThuong INT = (SELECT TOP 1 maLoaiGhe FROM LoaiGhe WHERE tenLoaiGhe = N'Ghế thường');
DECLARE @maLoaiVIP    INT = (SELECT TOP 1 maLoaiGhe FROM LoaiGhe WHERE tenLoaiGhe = N'Ghế VIP');
DECLARE @maLoaiDoi    INT = (SELECT TOP 1 maLoaiGhe FROM LoaiGhe WHERE tenLoaiGhe = N'Ghế đôi');

DECLARE @PhongTargets TABLE (maPhong INT PRIMARY KEY);
INSERT INTO @PhongTargets (maPhong) VALUES (@maPhong1), (@maPhong2);

DECLARE @HangDefs TABLE (
    toaDoY      INT,
    hangGhe     VARCHAR(2),
    khuVucGhe   VARCHAR(20),
    maLoaiGheNo INT
);
INSERT INTO @HangDefs (toaDoY, hangGhe, khuVucGhe, maLoaiGheNo)
VALUES
    (1, 'A', 'FRONT',  @maLoaiThuong),
    (2, 'B', 'FRONT',  @maLoaiThuong),
    (3, 'C', 'CENTER', @maLoaiVIP),
    (4, 'D', 'CENTER', @maLoaiVIP),
    (5, 'E', 'BACK',   @maLoaiThuong),
    (6, 'F', 'COUPLE', @maLoaiDoi);

;WITH SoCot AS (
    SELECT 1 AS col UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8
)
INSERT INTO GheNgoi (maPhongChieu_no, maLoaiGhe_no, kyHieuGhe, hangGhe, soGhe, toaDoX, toaDoY, khuVucGhe, nhomLienKe, trangThaiVatLy)
SELECT
    p.maPhong,
    h.maLoaiGheNo,
    h.hangGhe + CAST(c.col AS VARCHAR(2)),
    h.hangGhe,
    c.col,
    c.col,
    h.toaDoY,
    h.khuVucGhe,
    CASE WHEN h.khuVucGhe = 'COUPLE' THEN ((c.col - 1) / 2) + 1 ELSE 1 END,
    'KHA_DUNG'
FROM @PhongTargets AS p
CROSS JOIN @HangDefs AS h
CROSS JOIN SoCot AS c
WHERE NOT EXISTS (
    SELECT 1 FROM GheNgoi g
    WHERE g.maPhongChieu_no = p.maPhong
      AND g.kyHieuGhe = h.hangGhe + CAST(c.col AS VARCHAR(2))
);

/* ============================================================================
   3. PHIM, NGHE SI & GAN THE LOAI / TAM TRANG / QUY MO NHOM
   ============================================================================ */
IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Dune: Hành Tinh Cát - Phần Hai')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Dune: Hành Tinh Cát - Phần Hai', N'Dune: Part Two', 'T13', 166, DATEADD(DAY, -10, CAST(GETDATE() AS DATE)), N'Phụ đề Việt', N'Paul Atreides hợp nhất cùng tộc Fremen trên hành trình trả thù và đối mặt vận mệnh vũ trụ.', 9.1, 95, 'DANG_CHIEU');

IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Lật Mặt 8: Vòng Tay Nắng')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Lật Mặt 8: Vòng Tay Nắng', N'Lat Mat 8', 'K', 132, DATEADD(DAY, -5, CAST(GETDATE() AS DATE)), N'Tiếng Việt', N'Câu chuyện gia đình miền Trung giàu cảm xúc và những khúc ngoặt bất ngờ.', 8.4, 88, 'DANG_CHIEU');

IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Deadpool & Wolverine')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Deadpool & Wolverine', N'Deadpool & Wolverine', 'T18', 128, DATEADD(DAY, -7, CAST(GETDATE() AS DATE)), N'Phụ đề Việt', N'Bộ đôi dị biệt khuấy đảo đa vũ trụ với những pha hành động hài hước bùng nổ.', 8.7, 91, 'DANG_CHIEU');

IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Những Mảnh Ghép Cảm Xúc 2')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Những Mảnh Ghép Cảm Xúc 2', N'Inside Out 2', 'P', 96, DATEADD(DAY, -3, CAST(GETDATE() AS DATE)), N'Lồng tiếng Việt', N'Riley bước vào tuổi thiếu niên cùng sự xuất hiện của các cảm xúc mới.', 8.9, 94, 'DANG_CHIEU');

IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Avatar: Lửa Và Tro Tàn')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Avatar: Lửa Và Tro Tàn', N'Avatar: Fire and Ash', 'T13', 180, DATEADD(DAY, 14, CAST(GETDATE() AS DATE)), N'Phụ đề Việt', N'Chương tiếp theo trên hành tinh Pandora khám phá bộ tộc Tro Tàn.', 0.0, 0, 'SAP_CHIEU');

DECLARE @maPhimDune     INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Dune: Hành Tinh Cát - Phần Hai');
DECLARE @maPhimLatMat   INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Lật Mặt 8: Vòng Tay Nắng');
DECLARE @maPhimDeadpool INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Deadpool & Wolverine');
DECLARE @maPhimInside   INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Những Mảnh Ghép Cảm Xúc 2');
DECLARE @maPhimAvatar   INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Avatar: Lửa Và Tro Tàn');

DECLARE @tlScifi     INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'scifi');
DECLARE @tlAction    INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'action');
DECLARE @tlComedy    INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'comedy');
DECLARE @tlFamily    INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'family_drama');
DECLARE @tlAnimation INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'animation');

INSERT INTO PhimTheLoai (maPhim_no, maTheLoai_no)
SELECT v.p, v.t
FROM (VALUES
    (@maPhimDune, @tlScifi), (@maPhimDune, @tlAction),
    (@maPhimLatMat, @tlFamily),
    (@maPhimDeadpool, @tlAction), (@maPhimDeadpool, @tlComedy),
    (@maPhimInside, @tlAnimation), (@maPhimInside, @tlFamily),
    (@maPhimAvatar, @tlScifi), (@maPhimAvatar, @tlAction)
) AS v(p, t)
WHERE NOT EXISTS (SELECT 1 FROM PhimTheLoai pt WHERE pt.maPhim_no = v.p AND pt.maTheLoai_no = v.t);

DECLARE @ttExcited  INT = (SELECT TOP 1 maTamTrang FROM TamTrang WHERE maCodeTamTrang = 'excited');
DECLARE @ttRelaxed  INT = (SELECT TOP 1 maTamTrang FROM TamTrang WHERE maCodeTamTrang = 'relaxed');
DECLARE @ttThrilled INT = (SELECT TOP 1 maTamTrang FROM TamTrang WHERE maCodeTamTrang = 'thrilled');
DECLARE @ttMoved    INT = (SELECT TOP 1 maTamTrang FROM TamTrang WHERE maCodeTamTrang = 'moved');

INSERT INTO PhimTamTrang (maPhim_no, maTamTrang_no)
SELECT v.p, v.m
FROM (VALUES
    (@maPhimDune, @ttExcited), (@maPhimDune, @ttThrilled),
    (@maPhimLatMat, @ttMoved),
    (@maPhimDeadpool, @ttExcited), (@maPhimDeadpool, @ttRelaxed),
    (@maPhimInside, @ttRelaxed), (@maPhimInside, @ttMoved)
) AS v(p, m)
WHERE NOT EXISTS (SELECT 1 FROM PhimTamTrang pm WHERE pm.maPhim_no = v.p AND pm.maTamTrang_no = v.m);

DECLARE @qmFriends INT = (SELECT TOP 1 maQuyMo FROM QuyMoNhom WHERE maCodeQuyMo = 'friends');
DECLARE @qmCouple  INT = (SELECT TOP 1 maQuyMo FROM QuyMoNhom WHERE maCodeQuyMo = 'couple');
DECLARE @qmSolo    INT = (SELECT TOP 1 maQuyMo FROM QuyMoNhom WHERE maCodeQuyMo = 'solo');
DECLARE @qmFamily  INT = (SELECT TOP 1 maQuyMo FROM QuyMoNhom WHERE maCodeQuyMo = 'family');

INSERT INTO PhimQuyMoNhom (maPhim_no, maQuyMo_no)
SELECT v.p, v.q
FROM (VALUES
    (@maPhimDune, @qmFriends), (@maPhimDune, @qmSolo),
    (@maPhimLatMat, @qmFamily), (@maPhimLatMat, @qmCouple),
    (@maPhimDeadpool, @qmFriends), (@maPhimDeadpool, @qmCouple),
    (@maPhimInside, @qmFamily), (@maPhimInside, @qmCouple)
) AS v(p, q)
WHERE NOT EXISTS (SELECT 1 FROM PhimQuyMoNhom pq WHERE pq.maPhim_no = v.p AND pq.maQuyMo_no = v.q);

IF NOT EXISTS (SELECT 1 FROM NgheSi WHERE hoTen = N'Timothée Chalamet')
    INSERT INTO NgheSi (hoTen) VALUES (N'Timothée Chalamet');
IF NOT EXISTS (SELECT 1 FROM NgheSi WHERE hoTen = N'Lý Hải')
    INSERT INTO NgheSi (hoTen) VALUES (N'Lý Hải');

DECLARE @nsTimothee INT = (SELECT TOP 1 maNgheSi FROM NgheSi WHERE hoTen = N'Timothée Chalamet');
DECLARE @nsLyHai    INT = (SELECT TOP 1 maNgheSi FROM NgheSi WHERE hoTen = N'Lý Hải');

IF NOT EXISTS (SELECT 1 FROM PhimNgheSi WHERE maPhim_no = @maPhimDune AND maNgheSi_no = @nsTimothee)
    INSERT INTO PhimNgheSi (maPhim_no, maNgheSi_no, vaiTro) VALUES (@maPhimDune, @nsTimothee, N'Diễn viên chính');
IF NOT EXISTS (SELECT 1 FROM PhimNgheSi WHERE maPhim_no = @maPhimLatMat AND maNgheSi_no = @nsLyHai)
    INSERT INTO PhimNgheSi (maPhim_no, maNgheSi_no, vaiTro) VALUES (@maPhimLatMat, @nsLyHai, N'Đạo diễn');

/* ============================================================================
   4. SUAT CHIEU (Hom nay, ngay mai, ngay kia)
   ============================================================================ */
DECLARE @today DATE = CAST(GETDATE() AS DATE);
DECLARE @tomorrow DATE = DATEADD(DAY, 1, @today);

IF NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong1 AND ngayChieu = @today AND gioBatDau = '18:30:00')
    INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
    VALUES (@maPhimLatMat, @maPhong1, @today, '18:30:00', '20:42:00', N'Tiếng Việt', 85000, N'Suất tối', 'MO_BAN');

IF NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong1 AND ngayChieu = @today AND gioBatDau = '21:00:00')
    INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
    VALUES (@maPhimDeadpool, @maPhong1, @today, '21:00:00', '23:08:00', N'Phụ đề Việt', 90000, N'Suất khuya', 'MO_BAN');

IF NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong2 AND ngayChieu = @today AND gioBatDau = '19:00:00')
    INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
    VALUES (@maPhimDune, @maPhong2, @today, '19:00:00', '21:46:00', N'Phụ đề Việt', 110000, N'IMAX Laser', 'MO_BAN');

IF NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong1 AND ngayChieu = @tomorrow AND gioBatDau = '15:00:00')
    INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
    VALUES (@maPhimInside, @maPhong1, @tomorrow, '15:00:00', '16:36:00', N'Lồng tiếng Việt', 75000, N'Gia đình', 'MO_BAN');

IF NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong2 AND ngayChieu = @tomorrow AND gioBatDau = '19:30:00')
    INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
    VALUES (@maPhimDune, @maPhong2, @tomorrow, '19:30:00', '22:16:00', N'Phụ đề Việt', 110000, N'IMAX Laser', 'MO_BAN');

/* ============================================================================
   5. KHUYEN MAI MAU
   ============================================================================ */
IF NOT EXISTS (SELECT 1 FROM KhuyenMai WHERE maVoucher = 'CINENOW20')
    INSERT INTO KhuyenMai (maVoucher, tieuDe, moTa, loaiGiam, giaTriGiam, giamToiDa, donToiThieu, gioiHanMoiUser, ngayBatDau, ngayHetHan, soLuotDaDung, soLuotToiDa, trangThai)
    VALUES ('CINENOW20', N'Giảm 20% đơn vé CineNow', N'Áp dụng cho hóa đơn từ 100.000đ, tối đa 50.000đ', 'PHAN_TRAM', 20.00, 50000, 100000, 2, DATEADD(DAY, -5, @today), DATEADD(DAY, 30, @today), 0, 500, 1);

IF NOT EXISTS (SELECT 1 FROM KhuyenMai WHERE maVoucher = 'STARBUCK30K')
    INSERT INTO KhuyenMai (maVoucher, tieuDe, moTa, loaiGiam, giaTriGiam, giamToiDa, donToiThieu, gioiHanMoiUser, ngayBatDau, ngayHetHan, soLuotDaDung, soLuotToiDa, trangThai)
    VALUES ('STARBUCK30K', N'Giảm 30.000đ nhóm StarBuck', N'Áp dụng đơn từ 150.000đ', 'TIEN_MAT', 30000.00, NULL, 150000, 1, DATEADD(DAY, -5, @today), DATEADD(DAY, 30, @today), 0, 200, 1);

/* ============================================================================
   6. NGUOI DUNG TEST (Mat khau mac dinh: CineNow@123)
   ============================================================================ */
DECLARE @devPassHash VARCHAR(255) = 'AQAAAAEAAYagAAAAEErpfv85+7Cadeh3T3bqAfzxVCVAQUyikBP5Mv0zsYYh0vmjVoJDFS3gkKrUd2oojg==';

DECLARE @hangStandard INT = (SELECT TOP 1 maHang FROM HangThanhVien WHERE tenHang = N'Standard');
DECLARE @hangSilver   INT = (SELECT TOP 1 maHang FROM HangThanhVien WHERE tenHang = N'Silver');
DECLARE @hangGold     INT = (SELECT TOP 1 maHang FROM HangThanhVien WHERE tenHang = N'Gold');
DECLARE @hangDiamond  INT = (SELECT TOP 1 maHang FROM HangThanhVien WHERE tenHang = N'Diamond');

IF NOT EXISTS (SELECT 1 FROM NguoiDung WHERE email = 'admin@cinenow.vn')
    INSERT INTO NguoiDung (maDinhDanh, hoTen, soDienThoai, email, matKhauHash, vaiTro, tenTaiKhoan, diemCinePoint, tongChiTieu, maHang_no, daXacMinhEmail, trangThaiHoatDong)
    VALUES ('CNADMIN001', N'Quản trị viên CineNow', '0900000001', 'admin@cinenow.vn', @devPassHash, 'ADMIN', 'admin', 5000, 5000000, @hangDiamond, 1, 1);

IF NOT EXISTS (SELECT 1 FROM NguoiDung WHERE email = 'hai.dev@cinenow.vn')
    INSERT INTO NguoiDung (maDinhDanh, hoTen, soDienThoai, email, matKhauHash, vaiTro, tenTaiKhoan, mssv, diemCinePoint, tongChiTieu, maHang_no, daXacMinhEmail, trangThaiHoatDong)
    VALUES ('CNUSER001', N'Trương Công Minh Hải', '0900000002', 'hai.dev@cinenow.vn', @devPassHash, 'CUSTOMER', 'haidev', '2415053122315', 750, 1800000, @hangGold, 1, 1);

IF NOT EXISTS (SELECT 1 FROM NguoiDung WHERE email = 'nguyen.dev@cinenow.vn')
    INSERT INTO NguoiDung (maDinhDanh, hoTen, soDienThoai, email, matKhauHash, vaiTro, tenTaiKhoan, mssv, diemCinePoint, tongChiTieu, maHang_no, daXacMinhEmail, trangThaiHoatDong)
    VALUES ('CNUSER002', N'Nguyễn Thành Nguyên', '0900000003', 'nguyen.dev@cinenow.vn', @devPassHash, 'CUSTOMER', 'nguyendev', '2415053122331', 420, 950000, @hangSilver, 1, 1);

IF NOT EXISTS (SELECT 1 FROM NguoiDung WHERE email = 'chinh.dev@cinenow.vn')
    INSERT INTO NguoiDung (maDinhDanh, hoTen, soDienThoai, email, matKhauHash, vaiTro, tenTaiKhoan, mssv, diemCinePoint, tongChiTieu, maHang_no, daXacMinhEmail, trangThaiHoatDong)
    VALUES ('CNUSER003', N'Nguyễn Tấn Chinh', '0900000004', 'chinh.dev@cinenow.vn', @devPassHash, 'CUSTOMER', 'chinhdev', '2415053122301', 150, 320000, @hangStandard, 1, 1);

DECLARE @uHai    INT = (SELECT TOP 1 maNguoiDung FROM NguoiDung WHERE email = 'hai.dev@cinenow.vn');
DECLARE @uNguyen INT = (SELECT TOP 1 maNguoiDung FROM NguoiDung WHERE email = 'nguyen.dev@cinenow.vn');
DECLARE @uChinh  INT = (SELECT TOP 1 maNguoiDung FROM NguoiDung WHERE email = 'chinh.dev@cinenow.vn');

/* ============================================================================
   7. DU LIEU TEST CINEMATCH, CINECONNECT, CINETOGETHER & THONG BAO
   ============================================================================ */
IF NOT EXISTS (SELECT 1 FROM HoSoSoThich WHERE maNguoiDung_no = @uHai)
    INSERT INTO HoSoSoThich (maNguoiDung_no, maTamTrang_no, maQuyMo_no, khuVucGheUuTien, loaiGheUuTien, tranhGoc, tranhHangDau)
    VALUES (@uHai, @ttExcited, @qmFriends, 'CENTER', 'VIP', 1, 1);

INSERT INTO SoThichTheLoai (maNguoiDung_no, maTheLoai_no)
SELECT @uHai, t.id
FROM (VALUES (@tlScifi), (@tlAction), (@tlComedy)) AS t(id)
WHERE NOT EXISTS (
    SELECT 1 FROM SoThichTheLoai s WHERE s.maNguoiDung_no = @uHai AND s.maTheLoai_no = t.id
);

IF NOT EXISTS (
    SELECT 1 FROM KetNoiBanBe
    WHERE capNho = CASE WHEN @uHai < @uNguyen THEN @uHai ELSE @uNguyen END
      AND capLon = CASE WHEN @uHai > @uNguyen THEN @uHai ELSE @uNguyen END
)
    INSERT INTO KetNoiBanBe (maNguoiDungGui_no, maNguoiDungNhan_no, trangThai, ngayCapNhat)
    VALUES (@uHai, @uNguyen, 'BAN_BE', SYSDATETIME());

IF NOT EXISTS (SELECT 1 FROM DanhSachXemChung WHERE maNguoiDung_no = @uHai AND maPhim_no = @maPhimDune)
    INSERT INTO DanhSachXemChung (maNguoiDung_no, maPhim_no) VALUES (@uHai, @maPhimDune);

IF NOT EXISTS (SELECT 1 FROM PhongXemChung WHERE maPinPhong = 'CN2026')
    INSERT INTO PhongXemChung (maPinPhong, tenPhong, maNguoiDung_no, maRapChieu_no, thoiGianDuKien, soThanhVienToiDa, tuDongChiaTien, trangThaiPhong)
    VALUES ('CN2026', N'Nhóm StarBuck cuối tuần', @uChinh, @maRapQ1, DATEADD(HOUR, 24, SYSDATETIME()), 5, 1, 'DANG_BINH_CHON');

DECLARE @maPhongChung INT = (SELECT TOP 1 maPhongXemChung FROM PhongXemChung WHERE maPinPhong = 'CN2026');

IF NOT EXISTS (SELECT 1 FROM ThanhVienPhong WHERE maPhongXemChung_no = @maPhongChung AND maNguoiDung_no = @uChinh)
    INSERT INTO ThanhVienPhong (maPhongXemChung_no, maNguoiDung_no, vaiTroTrongPhong, trangThaiThanhVien)
    VALUES (@maPhongChung, @uChinh, 'TRUONG_PHONG', 'DANG_THAM_GIA');

IF NOT EXISTS (SELECT 1 FROM ThanhVienPhong WHERE maPhongXemChung_no = @maPhongChung AND maNguoiDung_no = @uNguyen)
    INSERT INTO ThanhVienPhong (maPhongXemChung_no, maNguoiDung_no, vaiTroTrongPhong, trangThaiThanhVien)
    VALUES (@maPhongChung, @uNguyen, 'THANH_VIEN', 'DANG_THAM_GIA');

INSERT INTO PhimDeCuPhong (maPhongXemChung_no, maPhim_no)
SELECT @maPhongChung, p.id
FROM (VALUES (@maPhimDune), (@maPhimLatMat), (@maPhimDeadpool)) AS p(id)
WHERE NOT EXISTS (
    SELECT 1 FROM PhimDeCuPhong pd WHERE pd.maPhongXemChung_no = @maPhongChung AND pd.maPhim_no = p.id
);

IF NOT EXISTS (SELECT 1 FROM ThongBao WHERE maNguoiDung_no = @uChinh AND tieuDe = N'Chào mừng đến với CineNow')
    INSERT INTO ThongBao (maNguoiDung_no, tieuDe, noiDung, loaiThongBao, daDoc)
    VALUES (@uChinh, N'Chào mừng đến với CineNow', N'Dữ liệu dev đã sẵn sàng để test hệ thống.', 'HE_THONG', 0);

PRINT N'Seed dữ liệu mẫu CineMatchDB thành công!';
GO
/* ============================================================================
   BO SUNG NGHE SI (DIEN VIEN / DAO DIEN) & DANH GIA PHIM MAU CHO 5 PHIM SEED
   ============================================================================ */
DECLARE @pDune     INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Dune: Hành Tinh Cát - Phần Hai');
DECLARE @pLatMat   INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Lật Mặt 8: Vòng Tay Nắng');
DECLARE @pDeadpool INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Deadpool & Wolverine');
DECLARE @pInside   INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Những Mảnh Ghép Cảm Xúc 2');
DECLARE @pAvatar   INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Avatar: Lửa Và Tro Tàn');

-- 1. Them danh sach NgheSi (ten khop 100% voi anh cast_*.jpg / .png trong res/drawable)
DECLARE @Artists TABLE (hoTen NVARCHAR(100));
INSERT INTO @Artists (hoTen) VALUES
    (N'Denis Villeneuve'), (N'Timothée Chalamet'), (N'Zendaya'), (N'Rebecca Ferguson'),
    (N'Shawn Levy'), (N'Ryan Reynolds'), (N'Hugh Jackman'), (N'Emma Corrin'),
    (N'Kelsey Mann'), (N'Amy Poehler'), (N'Maya Hawke'), (N'Phyllis Smith'),
    (N'Lý Hải'),
    (N'James Cameron'), (N'Sam Worthington'), (N'Zoe Saldana');

INSERT INTO NgheSi (hoTen)
SELECT a.hoTen
FROM @Artists a
WHERE NOT EXISTS (SELECT 1 FROM NgheSi n WHERE n.hoTen = a.hoTen);

-- 2. Gan NgheSi vao tung Phim (PhimNgheSi)
DECLARE @CastMap TABLE (maPhim INT, hoTen NVARCHAR(100), vaiTro NVARCHAR(100));
INSERT INTO @CastMap (maPhim, hoTen, vaiTro) VALUES
    -- Dune (4 nguoi - da co du 4 anh)
    (@pDune, N'Denis Villeneuve',  N'Đạo diễn'),
    (@pDune, N'Timothée Chalamet', N'Paul Atreides'),
    (@pDune, N'Zendaya',           N'Chani'),
    (@pDune, N'Rebecca Ferguson',  N'Lady Jessica'),
    -- Deadpool & Wolverine (4 nguoi - da co du 4 anh)
    (@pDeadpool, N'Shawn Levy',    N'Đạo diễn'),
    (@pDeadpool, N'Ryan Reynolds', N'Deadpool'),
    (@pDeadpool, N'Hugh Jackman',  N'Wolverine'),
    (@pDeadpool, N'Emma Corrin',   N'Cassandra Nova'),
    -- Nhung Manh Ghep Cam Xuc 2 (4 nguoi - da co du 4 anh)
    (@pInside, N'Kelsey Mann',     N'Đạo diễn'),
    (@pInside, N'Amy Poehler',     N'Joy'),
    (@pInside, N'Maya Hawke',      N'Anxiety'),
    (@pInside, N'Phyllis Smith',   N'Sadness'),
    -- Lat Mat 8 (da co anh cast_ly_hai.png)
    (@pLatMat, N'Lý Hải',          N'Đạo diễn'),
    -- Avatar 3 (hien chu viet tat, hoac them anh cast_*.png neu muon)
    (@pAvatar, N'James Cameron',   N'Đạo diễn'),
    (@pAvatar, N'Sam Worthington', N'Jake Sully'),
    (@pAvatar, N'Zoe Saldana',     N'Neytiri');

INSERT INTO PhimNgheSi (maPhim_no, maNgheSi_no, vaiTro)
SELECT c.maPhim, n.maNgheSi, c.vaiTro
FROM @CastMap c
INNER JOIN NgheSi n ON n.hoTen = c.hoTen
WHERE c.maPhim IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM PhimNgheSi pn
      WHERE pn.maPhim_no = c.maPhim AND pn.maNgheSi_no = n.maNgheSi
  );

-- 3. Them danh gia mau (DanhGiaPhim) de man Chi tiet phim hien binh luan that tu SQL
DECLARE @uHai    INT = (SELECT TOP 1 maNguoiDung FROM NguoiDung WHERE email = 'hai.dev@cinenow.vn');
DECLARE @uNguyen INT = (SELECT TOP 1 maNguoiDung FROM NguoiDung WHERE email = 'nguyen.dev@cinenow.vn');
DECLARE @uChinh  INT = (SELECT TOP 1 maNguoiDung FROM NguoiDung WHERE email = 'chinh.dev@cinenow.vn');
DECLARE @rapQ1   INT = (SELECT TOP 1 maRapChieu FROM RapChieu WHERE tenRap = N'CineNow Quận 1 - Bitexco');
DECLARE @rapTD   INT = (SELECT TOP 1 maRapChieu FROM RapChieu WHERE tenRap = N'CineNow Thủ Đức - Gigamall');

IF @pDune IS NOT NULL AND @uHai IS NOT NULL AND NOT EXISTS (SELECT 1 FROM DanhGiaPhim WHERE maPhim_no = @pDune AND maNguoiDung_no = @uHai)
    INSERT INTO DanhGiaPhim (maPhim_no, maNguoiDung_no, maRapChieu_no, diemSo, coKhuyenNghi, noiDung)
    VALUES (@pDune, @uHai, @rapTD, 9.5, 1, N'Âm thanh và hình ảnh IMAX cực kỳ mãn nhãn, rất đáng xem tại rạp!');

IF @pDune IS NOT NULL AND @uNguyen IS NOT NULL AND NOT EXISTS (SELECT 1 FROM DanhGiaPhim WHERE maPhim_no = @pDune AND maNguoiDung_no = @uNguyen)
    INSERT INTO DanhGiaPhim (maPhim_no, maNguoiDung_no, maRapChieu_no, diemSo, coKhuyenNghi, noiDung)
    VALUES (@pDune, @uNguyen, @rapQ1, 9.0, 1, N'Nhịp phim nửa sau cuốn hút, diễn xuất của dàn cast rất tốt.');

IF @pDeadpool IS NOT NULL AND @uChinh IS NOT NULL AND NOT EXISTS (SELECT 1 FROM DanhGiaPhim WHERE maPhim_no = @pDeadpool AND maNguoiDung_no = @uChinh)
    INSERT INTO DanhGiaPhim (maPhim_no, maNguoiDung_no, maRapChieu_no, diemSo, coKhuyenNghi, noiDung)
    VALUES (@pDeadpool, @uChinh, @rapQ1, 8.8, 1, N'Hành động mãn nhãn và cực kỳ hài hước, đi xem cùng nhóm bạn rất vui.');

IF @pLatMat IS NOT NULL AND @uHai IS NOT NULL AND NOT EXISTS (SELECT 1 FROM DanhGiaPhim WHERE maPhim_no = @pLatMat AND maNguoiDung_no = @uHai)
    INSERT INTO DanhGiaPhim (maPhim_no, maNguoiDung_no, maRapChieu_no, diemSo, coKhuyenNghi, noiDung)
    VALUES (@pLatMat, @uHai, @rapQ1, 8.5, 1, N'Câu chuyện gia đình nhiều cảm xúc, phù hợp xem cùng người thân.');

PRINT N'Đã bổ sung đầy đủ nghệ sĩ và đánh giá phim mẫu!';
GO