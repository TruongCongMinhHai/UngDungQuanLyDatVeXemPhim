/* ============================================================================
   CINENOW - BO SUNG 6 PHIM TU POSTER CO SAN TRONG ANDROID PROJECT
   An toan: KHONG DROP DATABASE, KHONG xoa du lieu cu, co the chay lai nhieu lan.
   Bao gom:
   - 5 phim DANG_CHIEU: Mai, Gia Tai Cua Ngoai, Oppenheimer,
                        Ke Trom Giac Mo (Inception), Vung Dat Linh Hon (Spirited Away)
   - 1 phim SAP_CHIEU : Tham Hiem Vu Tru (Interstellar)
   - Gan day du TheLoai, TamTrang, QuyMoNhom, NgheSi (khop anh cast_*), SuatChieu, DanhGiaPhim.
   ============================================================================ */

USE CineMatchDB;
GO

SET NOCOUNT ON;
GO

DECLARE @today    DATE = CAST(GETDATE() AS DATE);
DECLARE @tomorrow DATE = DATEADD(DAY, 1, @today);

/* 1. THEM 6 PHIM MOI (chi them neu chua ton tai) */
IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Mai')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, duongDanPoster, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Mai', N'Mai', 'T18', 131, DATEADD(DAY, -12, @today), N'Tiếng Việt',
            N'Câu chuyện tình yêu đầy cảm xúc nhưng cũng nhiều trắc trở giữa Mai và Dương giữa lòng Sài Gòn.',
            N'poster_mai.jpg', 8.8, 92, 'DANG_CHIEU');

IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Gia Tài Của Ngoại')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, duongDanPoster, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Gia Tài Của Ngoại', N'How to Make Millions Before Grandma Dies', 'K', 125, DATEADD(DAY, -8, @today), N'Phụ đề Việt',
            N'Hành trình cảm động về tình thân gia đình khi cậu cháu trai M quyết định về chăm sóc bà ngoại.',
            N'poster_gia_tai_cua_ngoai.jpg', 9.0, 95, 'DANG_CHIEU');

IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Oppenheimer')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, duongDanPoster, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Oppenheimer', N'Oppenheimer', 'T18', 180, DATEADD(DAY, -15, @today), N'Phụ đề Việt',
            N'Tác phẩm điện ảnh tiểu sử của đạo diễn Christopher Nolan về nhà vật lý J. Robert Oppenheimer và dự án Manhattan.',
            N'poster_oppenheimer.jpg', 9.3, 96, 'DANG_CHIEU');

IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Kẻ Trộm Giấc Mơ')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, duongDanPoster, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Kẻ Trộm Giấc Mơ', N'Inception', 'T16', 148, DATEADD(DAY, -6, @today), N'Phụ đề Việt',
            N'Dom Cobb là siêu trộm chuyên xâm nhập vào tầng sâu tiềm thức trong giấc mơ để đánh cắp bí mật.',
            N'poster_ke_trom_giac_mo.jpg', 9.2, 95, 'DANG_CHIEU');

IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Vùng Đất Linh Hồn')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, duongDanPoster, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Vùng Đất Linh Hồn', N'Spirited Away', 'P', 125, DATEADD(DAY, -4, @today), N'Phụ đề Việt',
            N'Cô bé Chihiro lạc vào thế giới thần linh kỳ bí của Studio Ghibli và phải tìm cách giải cứu cha mẹ mình.',
            N'poster_vung_dat_linh_hon.jpg', 9.4, 97, 'DANG_CHIEU');

IF NOT EXISTS (SELECT 1 FROM Phim WHERE tenPhim = N'Thám Hiểm Vũ Trụ')
    INSERT INTO Phim (tenPhim, tenGoc, phanLoaiTuoi, thoiLuongPhut, ngayKhoiChieu, ngonNguChinh, moTaNoiDung, duongDanPoster, diemDanhGiaTB, tyLeKhuyenNghi, trangThaiChieu)
    VALUES (N'Thám Hiểm Vũ Trụ', N'Interstellar', 'T13', 169, DATEADD(DAY, 10, @today), N'Phụ đề Việt',
            N'Nhóm phi hành gia du hành qua lỗ sâu vũ trụ để tìm kiếm hành tinh mới cứu lấy nhân loại.',
            N'poster_tham_hiem_vu_tru.jpg', 0.0, 0, 'SAP_CHIEU');

/* Cap nhat duongDanPoster cho 5 phim cu neu dang NULL */
UPDATE Phim SET duongDanPoster = N'poster_hanh_tinh_cat_2.jpg'      WHERE tenPhim = N'Dune: Hành Tinh Cát - Phần Hai' AND (duongDanPoster IS NULL OR duongDanPoster = '');
UPDATE Phim SET duongDanPoster = N'poster_lat_mat_8.png'             WHERE tenPhim = N'Lật Mặt 8: Vòng Tay Nắng'       AND (duongDanPoster IS NULL OR duongDanPoster = '');
UPDATE Phim SET duongDanPoster = N'poster_deadpool_wolverine.jpg'    WHERE tenPhim = N'Deadpool & Wolverine'           AND (duongDanPoster IS NULL OR duongDanPoster = '');
UPDATE Phim SET duongDanPoster = N'poster_nhung_manh_ghep_cam_xuc.jpg' WHERE tenPhim = N'Những Mảnh Ghép Cảm Xúc 2'    AND (duongDanPoster IS NULL OR duongDanPoster = '');
UPDATE Phim SET duongDanPoster = N'poster_avatar_lua_va_tro_tan.png' WHERE tenPhim = N'Avatar: Lửa Và Tro Tàn'         AND (duongDanPoster IS NULL OR duongDanPoster = '');

DECLARE @pMai          INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Mai');
DECLARE @pGiaTai       INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Gia Tài Của Ngoại');
DECLARE @pOppenheimer  INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Oppenheimer');
DECLARE @pInception    INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Kẻ Trộm Giấc Mơ');
DECLARE @pSpirited     INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Vùng Đất Linh Hồn');
DECLARE @pInterstellar INT = (SELECT TOP 1 maPhim FROM Phim WHERE tenPhim = N'Thám Hiểm Vũ Trụ');

/* 2. GAN THE LOAI / TAM TRANG / QUY MO NHOM */
DECLARE @tlScifi     INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'scifi');
DECLARE @tlAction    INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'action');
DECLARE @tlComedy    INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'comedy');
DECLARE @tlFamily    INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'family_drama');
DECLARE @tlAnimation INT = (SELECT TOP 1 maTheLoai FROM TheLoai WHERE maCodeTheLoai = 'animation');

INSERT INTO PhimTheLoai (maPhim_no, maTheLoai_no)
SELECT v.p, v.t
FROM (VALUES
    (@pMai,          @tlFamily),
    (@pGiaTai,       @tlFamily), (@pGiaTai, @tlComedy),
    (@pOppenheimer,  @tlFamily), (@pOppenheimer, @tlScifi),
    (@pInception,    @tlScifi),  (@pInception, @tlAction),
    (@pSpirited,     @tlAnimation), (@pSpirited, @tlFamily),
    (@pInterstellar, @tlScifi),  (@pInterstellar, @tlFamily)
) AS v(p, t)
WHERE v.p IS NOT NULL AND v.t IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM PhimTheLoai pt WHERE pt.maPhim_no = v.p AND pt.maTheLoai_no = v.t);

DECLARE @ttExcited  INT = (SELECT TOP 1 maTamTrang FROM TamTrang WHERE maCodeTamTrang = 'excited');
DECLARE @ttRelaxed  INT = (SELECT TOP 1 maTamTrang FROM TamTrang WHERE maCodeTamTrang = 'relaxed');
DECLARE @ttThrilled INT = (SELECT TOP 1 maTamTrang FROM TamTrang WHERE maCodeTamTrang = 'thrilled');
DECLARE @ttMoved    INT = (SELECT TOP 1 maTamTrang FROM TamTrang WHERE maCodeTamTrang = 'moved');

INSERT INTO PhimTamTrang (maPhim_no, maTamTrang_no)
SELECT v.p, v.m
FROM (VALUES
    (@pMai,          @ttMoved),
    (@pGiaTai,       @ttMoved),    (@pGiaTai, @ttRelaxed),
    (@pOppenheimer,  @ttThrilled), (@pOppenheimer, @ttMoved),
    (@pInception,    @ttThrilled), (@pInception, @ttExcited),
    (@pSpirited,     @ttRelaxed),  (@pSpirited, @ttMoved),
    (@pInterstellar, @ttThrilled), (@pInterstellar, @ttMoved)
) AS v(p, m)
WHERE v.p IS NOT NULL AND v.m IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM PhimTamTrang pm WHERE pm.maPhim_no = v.p AND pm.maTamTrang_no = v.m);

DECLARE @qmFriends INT = (SELECT TOP 1 maQuyMo FROM QuyMoNhom WHERE maCodeQuyMo = 'friends');
DECLARE @qmCouple  INT = (SELECT TOP 1 maQuyMo FROM QuyMoNhom WHERE maCodeQuyMo = 'couple');
DECLARE @qmSolo    INT = (SELECT TOP 1 maQuyMo FROM QuyMoNhom WHERE maCodeQuyMo = 'solo');
DECLARE @qmFamily  INT = (SELECT TOP 1 maQuyMo FROM QuyMoNhom WHERE maCodeQuyMo = 'family');

INSERT INTO PhimQuyMoNhom (maPhim_no, maQuyMo_no)
SELECT v.p, v.q
FROM (VALUES
    (@pMai,          @qmCouple),  (@pMai, @qmFriends),
    (@pGiaTai,       @qmFamily),  (@pGiaTai, @qmCouple),
    (@pOppenheimer,  @qmSolo),    (@pOppenheimer, @qmFriends),
    (@pInception,    @qmFriends), (@pInception, @qmSolo),
    (@pSpirited,     @qmFamily),  (@pSpirited, @qmCouple),
    (@pInterstellar, @qmFriends), (@pInterstellar, @qmSolo)
) AS v(p, q)
WHERE v.p IS NOT NULL AND v.q IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM PhimQuyMoNhom pq WHERE pq.maPhim_no = v.p AND pq.maQuyMo_no = v.q);

/* 3. NGHE SI (khop 100% voi anh cast_*.jpg da co trong res/drawable) */
DECLARE @NewArtists TABLE (hoTen NVARCHAR(100));
INSERT INTO @NewArtists (hoTen) VALUES
    (N'Trấn Thành'), (N'Phương Anh Đào'), (N'Tuấn Trần'),
    (N'Christopher Nolan'), (N'Cillian Murphy'), (N'Emily Blunt'), (N'Robert Downey Jr.'),
    (N'Leonardo DiCaprio'), (N'Joseph Gordon-Levitt'), (N'Elliot Page'),
    (N'Hayao Miyazaki'), (N'Rumi Hiiragi'), (N'Miyu Irino'), (N'Mari Natsuki');

INSERT INTO NgheSi (hoTen)
SELECT a.hoTen
FROM @NewArtists a
WHERE NOT EXISTS (SELECT 1 FROM NgheSi n WHERE n.hoTen = a.hoTen);

DECLARE @NewCast TABLE (maPhim INT, hoTen NVARCHAR(100), vaiTro NVARCHAR(100));
INSERT INTO @NewCast (maPhim, hoTen, vaiTro) VALUES
    (@pMai,          N'Trấn Thành',           N'Đạo diễn'),
    (@pMai,          N'Phương Anh Đào',       N'Mai'),
    (@pMai,          N'Tuấn Trần',            N'Dương'),
    (@pOppenheimer,  N'Christopher Nolan',    N'Đạo diễn'),
    (@pOppenheimer,  N'Cillian Murphy',       N'J. Robert Oppenheimer'),
    (@pOppenheimer,  N'Emily Blunt',          N'Kitty Oppenheimer'),
    (@pOppenheimer,  N'Robert Downey Jr.',    N'Lewis Strauss'),
    (@pInception,    N'Christopher Nolan',    N'Đạo diễn'),
    (@pInception,    N'Leonardo DiCaprio',    N'Dom Cobb'),
    (@pInception,    N'Joseph Gordon-Levitt', N'Arthur'),
    (@pInception,    N'Elliot Page',          N'Ariadne'),
    (@pSpirited,     N'Hayao Miyazaki',       N'Đạo diễn'),
    (@pSpirited,     N'Rumi Hiiragi',         N'Chihiro'),
    (@pSpirited,     N'Miyu Irino',           N'Haku'),
    (@pSpirited,     N'Mari Natsuki',         N'Yubaba'),
    (@pInterstellar, N'Christopher Nolan',    N'Đạo diễn');

INSERT INTO PhimNgheSi (maPhim_no, maNgheSi_no, vaiTro)
SELECT c.maPhim, n.maNgheSi, c.vaiTro
FROM @NewCast c
INNER JOIN NgheSi n ON n.hoTen = c.hoTen
WHERE c.maPhim IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM PhimNgheSi pn
      WHERE pn.maPhim_no = c.maPhim AND pn.maNgheSi_no = n.maNgheSi
  );

/* 4. SUAT CHIEU CHO 5 PHIM DANG_CHIEU MOI (khong trung gio voi suat cu) */
DECLARE @maRapQ1  INT = (SELECT TOP 1 maRapChieu FROM RapChieu WHERE tenRap = N'CineNow Quận 1 - Bitexco');
DECLARE @maRapTD  INT = (SELECT TOP 1 maRapChieu FROM RapChieu WHERE tenRap = N'CineNow Thủ Đức - Gigamall');
DECLARE @maPhong1 INT = (SELECT TOP 1 maPhongChieu FROM PhongChieu WHERE maRapChieu_no = @maRapQ1 AND tenPhong = N'Phòng 01');
DECLARE @maPhong2 INT = (SELECT TOP 1 maPhongChieu FROM PhongChieu WHERE maRapChieu_no = @maRapTD AND tenPhong = N'Phòng IMAX 01');

IF @maPhong1 IS NOT NULL AND @maPhong2 IS NOT NULL
BEGIN
    -- Vung Dat Linh Hon
    IF @pSpirited IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong1 AND ngayChieu = @today AND gioBatDau = '10:00:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pSpirited, @maPhong1, @today, '10:00:00', '12:05:00', N'Phụ đề Việt', 75000, N'Suất sáng', 'MO_BAN');

    IF @pSpirited IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong1 AND ngayChieu = @tomorrow AND gioBatDau = '10:00:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pSpirited, @maPhong1, @tomorrow, '10:00:00', '12:05:00', N'Phụ đề Việt', 75000, N'Suất sáng', 'MO_BAN');

    -- Gia Tai Cua Ngoai
    IF @pGiaTai IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong1 AND ngayChieu = @today AND gioBatDau = '13:00:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pGiaTai, @maPhong1, @today, '13:00:00', '15:05:00', N'Phụ đề Việt', 80000, N'Suất chiều', 'MO_BAN');

    IF @pGiaTai IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong1 AND ngayChieu = @tomorrow AND gioBatDau = '20:30:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pGiaTai, @maPhong1, @tomorrow, '20:30:00', '22:35:00', N'Phụ đề Việt', 85000, N'Suất tối', 'MO_BAN');

    -- Mai
    IF @pMai IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong1 AND ngayChieu = @today AND gioBatDau = '15:30:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pMai, @maPhong1, @today, '15:30:00', '17:41:00', N'Tiếng Việt', 85000, N'Suất chiều', 'MO_BAN');

    IF @pMai IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong1 AND ngayChieu = @tomorrow AND gioBatDau = '18:00:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pMai, @maPhong1, @tomorrow, '18:00:00', '20:11:00', N'Tiếng Việt', 85000, N'Suất tối', 'MO_BAN');

    -- Ke Trom Giac Mo (Inception - IMAX)
    IF @pInception IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong2 AND ngayChieu = @today AND gioBatDau = '12:00:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pInception, @maPhong2, @today, '12:00:00', '14:28:00', N'Phụ đề Việt', 110000, N'IMAX Laser', 'MO_BAN');

    IF @pInception IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong2 AND ngayChieu = @tomorrow AND gioBatDau = '12:00:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pInception, @maPhong2, @tomorrow, '12:00:00', '14:28:00', N'Phụ đề Việt', 110000, N'IMAX Laser', 'MO_BAN');

    -- Oppenheimer (IMAX)
    IF @pOppenheimer IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong2 AND ngayChieu = @today AND gioBatDau = '15:00:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pOppenheimer, @maPhong2, @today, '15:00:00', '18:00:00', N'Phụ đề Việt', 115000, N'IMAX Laser', 'MO_BAN');

    IF @pOppenheimer IS NOT NULL AND NOT EXISTS (SELECT 1 FROM SuatChieu WHERE maPhongChieu_no = @maPhong2 AND ngayChieu = @tomorrow AND gioBatDau = '15:30:00')
        INSERT INTO SuatChieu (maPhim_no, maPhongChieu_no, ngayChieu, gioBatDau, gioKetThuc, ngonNguChieu, giaVeCoBan, ghiChu, trangThai)
        VALUES (@pOppenheimer, @maPhong2, @tomorrow, '15:30:00', '18:30:00', N'Phụ đề Việt', 115000, N'IMAX Laser', 'MO_BAN');
END

/* 5. DANH GIA MAU */
DECLARE @uHai    INT = (SELECT TOP 1 maNguoiDung FROM NguoiDung WHERE email = 'hai.dev@cinenow.vn');
DECLARE @uNguyen INT = (SELECT TOP 1 maNguoiDung FROM NguoiDung WHERE email = 'nguyen.dev@cinenow.vn');

IF @pOppenheimer IS NOT NULL AND @uHai IS NOT NULL AND NOT EXISTS (SELECT 1 FROM DanhGiaPhim WHERE maPhim_no = @pOppenheimer AND maNguoiDung_no = @uHai)
    INSERT INTO DanhGiaPhim (maPhim_no, maNguoiDung_no, maRapChieu_no, diemSo, coKhuyenNghi, noiDung)
    VALUES (@pOppenheimer, @uHai, @maRapTD, 9.5, 1, N'Kiệt tác của Christopher Nolan, âm thanh IMAX cực kỳ ấn tượng!');

IF @pMai IS NOT NULL AND @uNguyen IS NOT NULL AND NOT EXISTS (SELECT 1 FROM DanhGiaPhim WHERE maPhim_no = @pMai AND maNguoiDung_no = @uNguyen)
    INSERT INTO DanhGiaPhim (maPhim_no, maNguoiDung_no, maRapChieu_no, diemSo, coKhuyenNghi, noiDung)
    VALUES (@pMai, @uNguyen, @maRapQ1, 8.8, 1, N'Diễn xuất tự nhiên, nhiều đoạn rất cảm động.');

PRINT N'Đã bổ sung 6 phim mới + nghệ sĩ + suất chiếu thành công!';
GO