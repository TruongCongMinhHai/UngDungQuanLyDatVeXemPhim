/* ============================================================================
   HE THONG CO SO DU LIEU: CINEMATCH / CINENOW (BAN CHUAN HOA CHO WEB API + ANDROID)
   HE QUAN TRI: MICROSOFT SQL SERVER (2019 / 2022+)
   CHUAN HOA: 3NF | QUY TAC: BANG PascalCase, COT camelCase, FK HAU TO _no
   ============================================================================ */

SET NOCOUNT ON;
GO

USE master;
GO

-- Kiem tra database CineMatchDB da ton tai chua; neu co thi ngat ket noi va xoa
IF DB_ID(N'CineMatchDB') IS NOT NULL
BEGIN
    ALTER DATABASE CineMatchDB SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE CineMatchDB;
END
GO

CREATE DATABASE CineMatchDB;
GO

USE CineMatchDB;
GO

SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET NUMERIC_ROUNDABORT OFF;
GO

/* ============================================================================
   PHAN 1: TAO BANG DANH MUC & THUC THE GOC (LEVEL 0)
   ============================================================================ */

-- 1. HangThanhVien
CREATE TABLE HangThanhVien (
    maHang           INT           IDENTITY(1,1) NOT NULL,
    tenHang          NVARCHAR(30)  NOT NULL,
    diemToiThieu     INT           NOT NULL CONSTRAINT DF_HangThanhVien_diemToiThieu DEFAULT 0,
    chiTieuToiThieu  DECIMAL(18,0) NOT NULL CONSTRAINT DF_HangThanhVien_chiTieuToiThieu DEFAULT 0,
    tyLeGiamGia      DECIMAL(5,2)  NOT NULL CONSTRAINT DF_HangThanhVien_tyLeGiamGia DEFAULT 0,
    moTaQuyenLoi     NVARCHAR(255) NULL,

    CONSTRAINT PK_HangThanhVien PRIMARY KEY (maHang),
    CONSTRAINT UQ_HangThanhVien_tenHang UNIQUE (tenHang),
    CONSTRAINT CK_HangThanhVien_diemToiThieu CHECK (diemToiThieu >= 0),
    CONSTRAINT CK_HangThanhVien_chiTieuToiThieu CHECK (chiTieuToiThieu >= 0),
    CONSTRAINT CK_HangThanhVien_tyLeGiamGia CHECK (tyLeGiamGia BETWEEN 0 AND 100)
);
GO

-- 2. Phim
CREATE TABLE Phim (
    maPhim           INT           IDENTITY(1,1) NOT NULL,
    tenPhim          NVARCHAR(200) NOT NULL,
    tenGoc           NVARCHAR(200) NULL,
    phanLoaiTuoi     VARCHAR(10)   NOT NULL,
    thoiLuongPhut    INT           NOT NULL,
    ngayKhoiChieu    DATE          NULL,
    ngonNguChinh     NVARCHAR(50)  NOT NULL,
    moTaNoiDung      NVARCHAR(MAX) NULL,
    duongDanPoster   NVARCHAR(500) NULL,
    duongDanBanner   NVARCHAR(500) NULL,
    duongDanTrailer  NVARCHAR(500) NULL,
    diemDanhGiaTB    DECIMAL(3,1)  NOT NULL CONSTRAINT DF_Phim_diemDanhGiaTB DEFAULT 0.0,
    tyLeKhuyenNghi   INT           NOT NULL CONSTRAINT DF_Phim_tyLeKhuyenNghi DEFAULT 0,
    trangThaiChieu   VARCHAR(20)   NOT NULL CONSTRAINT DF_Phim_trangThaiChieu DEFAULT 'DANG_CHIEU',

    CONSTRAINT PK_Phim PRIMARY KEY (maPhim),
    CONSTRAINT CK_Phim_phanLoaiTuoi CHECK (phanLoaiTuoi IN ('P', 'K', 'T13', 'T16', 'T18')),
    CONSTRAINT CK_Phim_thoiLuongPhut CHECK (thoiLuongPhut > 0),
    CONSTRAINT CK_Phim_diemDanhGiaTB CHECK (diemDanhGiaTB BETWEEN 0.0 AND 10.0),
    CONSTRAINT CK_Phim_tyLeKhuyenNghi CHECK (tyLeKhuyenNghi BETWEEN 0 AND 100),
    CONSTRAINT CK_Phim_trangThaiChieu CHECK (trangThaiChieu IN ('DANG_CHIEU', 'SAP_CHIEU', 'NGUNG_CHIEU'))
);
GO

-- 3. TheLoai
CREATE TABLE TheLoai (
    maTheLoai        INT           IDENTITY(1,1) NOT NULL,
    maCodeTheLoai    VARCHAR(30)   NOT NULL,
    tenTheLoai       NVARCHAR(100) NOT NULL,

    CONSTRAINT PK_TheLoai PRIMARY KEY (maTheLoai),
    CONSTRAINT UQ_TheLoai_maCode UNIQUE (maCodeTheLoai),
    CONSTRAINT UQ_TheLoai_ten UNIQUE (tenTheLoai)
);
GO

-- 4. NgheSi
CREATE TABLE NgheSi (
    maNgheSi         INT           IDENTITY(1,1) NOT NULL,
    hoTen            NVARCHAR(100) NOT NULL,
    anhDaiDien       NVARCHAR(500) NULL,

    CONSTRAINT PK_NgheSi PRIMARY KEY (maNgheSi)
);
GO

-- 5. TamTrang (CineMatch)
CREATE TABLE TamTrang (
    maTamTrang       INT           IDENTITY(1,1) NOT NULL,
    maCodeTamTrang   VARCHAR(30)   NOT NULL,
    tenTamTrang      NVARCHAR(100) NOT NULL,
    moTa             NVARCHAR(150) NULL,

    CONSTRAINT PK_TamTrang PRIMARY KEY (maTamTrang),
    CONSTRAINT UQ_TamTrang_maCode UNIQUE (maCodeTamTrang)
);
GO

-- 6. QuyMoNhom (CineMatch)
CREATE TABLE QuyMoNhom (
    maQuyMo          INT           IDENTITY(1,1) NOT NULL,
    maCodeQuyMo      VARCHAR(30)   NOT NULL,
    tenQuyMo         NVARCHAR(100) NOT NULL,
    moTa             NVARCHAR(150) NULL,

    CONSTRAINT PK_QuyMoNhom PRIMARY KEY (maQuyMo),
    CONSTRAINT UQ_QuyMoNhom_maCode UNIQUE (maCodeQuyMo)
);
GO

-- 7. KhuVuc
CREATE TABLE KhuVuc (
    maKhuVuc         INT           IDENTITY(1,1) NOT NULL,
    tenKhuVuc        NVARCHAR(100) NOT NULL,

    CONSTRAINT PK_KhuVuc PRIMARY KEY (maKhuVuc),
    CONSTRAINT UQ_KhuVuc_ten UNIQUE (tenKhuVuc)
);
GO

-- 8. DinhDangChieu
CREATE TABLE DinhDangChieu (
    maDinhDang       INT           IDENTITY(1,1) NOT NULL,
    tenDinhDang      NVARCHAR(50)  NOT NULL,
    phuThuDinhDang   DECIMAL(18,0) NOT NULL CONSTRAINT DF_DinhDangChieu_phuThu DEFAULT 0,

    CONSTRAINT PK_DinhDangChieu PRIMARY KEY (maDinhDang),
    CONSTRAINT UQ_DinhDangChieu_ten UNIQUE (tenDinhDang),
    CONSTRAINT CK_DinhDangChieu_phuThu CHECK (phuThuDinhDang >= 0)
);
GO

-- 9. LoaiGhe
CREATE TABLE LoaiGhe (
    maLoaiGhe        INT           IDENTITY(1,1) NOT NULL,
    tenLoaiGhe       NVARCHAR(50)  NOT NULL,
    phuThuGhe        DECIMAL(18,0) NOT NULL CONSTRAINT DF_LoaiGhe_phuThu DEFAULT 0,

    CONSTRAINT PK_LoaiGhe PRIMARY KEY (maLoaiGhe),
    CONSTRAINT UQ_LoaiGhe_ten UNIQUE (tenLoaiGhe),
    CONSTRAINT CK_LoaiGhe_phuThu CHECK (phuThuGhe >= 0)
);
GO

-- 10. ComboBapNuoc
CREATE TABLE ComboBapNuoc (
    maCombo          INT           IDENTITY(1,1) NOT NULL,
    tenCombo         NVARCHAR(120) NOT NULL,
    moTa             NVARCHAR(255) NULL,
    hinhAnh          NVARCHAR(500) NULL,
    donGia           DECIMAL(18,0) NOT NULL,
    trangThaiBan     BIT           NOT NULL CONSTRAINT DF_ComboBapNuoc_trangThai DEFAULT 1,

    CONSTRAINT PK_ComboBapNuoc PRIMARY KEY (maCombo),
    CONSTRAINT CK_ComboBapNuoc_donGia CHECK (donGia >= 0)
);
GO

/* ============================================================================
   PHAN 2: TAO CAC BANG CAP 1 (THAM CHIEU CAP 0)
   ============================================================================ */

-- 11. NguoiDung
CREATE TABLE NguoiDung (
    maNguoiDung       INT           IDENTITY(1,1) NOT NULL,
    maDinhDanh        VARCHAR(20)   NOT NULL,
    hoTen             NVARCHAR(100) NOT NULL,
    soDienThoai       VARCHAR(15)   NOT NULL,
    email             VARCHAR(150)  NOT NULL,
    matKhauHash       VARCHAR(255)  NOT NULL,
    vaiTro            VARCHAR(20)   NOT NULL CONSTRAINT DF_NguoiDung_vaiTro DEFAULT 'CUSTOMER',
    tenTaiKhoan       VARCHAR(50)   NULL,
    anhDaiDien        NVARCHAR(500) NULL,
    ngaySinh          DATE          NULL,
    mssv              VARCHAR(20)   NULL,
    tieuSu            NVARCHAR(300) NULL,
    diemCinePoint     INT           NOT NULL CONSTRAINT DF_NguoiDung_diem DEFAULT 0,
    tongChiTieu       DECIMAL(18,0) NOT NULL CONSTRAINT DF_NguoiDung_tongChiTieu DEFAULT 0,
    maHang_no         INT           NOT NULL,
    daXacMinhEmail    BIT           NOT NULL CONSTRAINT DF_NguoiDung_daXacMinh DEFAULT 0,
    trangThaiHoatDong BIT           NOT NULL CONSTRAINT DF_NguoiDung_trangThai DEFAULT 1,
    ngayTao           DATETIME2     NOT NULL CONSTRAINT DF_NguoiDung_ngayTao DEFAULT SYSDATETIME(),

    CONSTRAINT PK_NguoiDung PRIMARY KEY (maNguoiDung),
    CONSTRAINT UQ_NguoiDung_maDinhDanh UNIQUE (maDinhDanh),
    CONSTRAINT UQ_NguoiDung_soDienThoai UNIQUE (soDienThoai),
    CONSTRAINT UQ_NguoiDung_email UNIQUE (email),
    CONSTRAINT FK_NguoiDung_HangThanhVien FOREIGN KEY (maHang_no)
        REFERENCES HangThanhVien(maHang) ON DELETE NO ACTION ON UPDATE NO ACTION,
    CONSTRAINT CK_NguoiDung_vaiTro CHECK (vaiTro IN ('CUSTOMER', 'ADMIN')),
    CONSTRAINT CK_NguoiDung_diem CHECK (diemCinePoint >= 0),
    CONSTRAINT CK_NguoiDung_tongChiTieu CHECK (tongChiTieu >= 0)
);
GO

-- Dung Filtered Unique Index cho tenTaiKhoan (cho phep nhieu gia tri NULL)
CREATE UNIQUE NONCLUSTERED INDEX UX_NguoiDung_tenTaiKhoan
    ON NguoiDung(tenTaiKhoan)
    WHERE tenTaiKhoan IS NOT NULL;
GO

-- 12. KhuyenMai
CREATE TABLE KhuyenMai (
    maKhuyenMai      INT           IDENTITY(1,1) NOT NULL,
    maVoucher        VARCHAR(30)   NOT NULL,
    tieuDe           NVARCHAR(150) NOT NULL,
    moTa             NVARCHAR(300) NULL,
    loaiGiam         VARCHAR(20)   NOT NULL,
    giaTriGiam       DECIMAL(18,2) NOT NULL,
    giamToiDa        DECIMAL(18,0) NULL,
    donToiThieu      DECIMAL(18,0) NOT NULL CONSTRAINT DF_KhuyenMai_donToiThieu DEFAULT 0,
    gioiHanMoiUser   INT           NOT NULL CONSTRAINT DF_KhuyenMai_gioiHanMoiUser DEFAULT 1,
    maHang_no        INT           NULL,
    ngayBatDau       DATE          NOT NULL,
    ngayHetHan       DATE          NOT NULL,
    soLuotDaDung     INT           NOT NULL CONSTRAINT DF_KhuyenMai_daDung DEFAULT 0,
    soLuotToiDa      INT           NOT NULL,
    trangThai        BIT           NOT NULL CONSTRAINT DF_KhuyenMai_trangThai DEFAULT 1,

    CONSTRAINT PK_KhuyenMai PRIMARY KEY (maKhuyenMai),
    CONSTRAINT UQ_KhuyenMai_maVoucher UNIQUE (maVoucher),
    CONSTRAINT FK_KhuyenMai_HangThanhVien FOREIGN KEY (maHang_no)
        REFERENCES HangThanhVien(maHang) ON DELETE NO ACTION ON UPDATE NO ACTION,
    CONSTRAINT CK_KhuyenMai_loaiGiam CHECK (loaiGiam IN ('PHAN_TRAM', 'TIEN_MAT', 'QUA_TANG')),
    CONSTRAINT CK_KhuyenMai_giaTriGiam CHECK (giaTriGiam >= 0),
    CONSTRAINT CK_KhuyenMai_phanTram CHECK (loaiGiam <> 'PHAN_TRAM' OR giaTriGiam <= 100),
    CONSTRAINT CK_KhuyenMai_giamToiDa CHECK (giamToiDa IS NULL OR giamToiDa >= 0),
    CONSTRAINT CK_KhuyenMai_donToiThieu CHECK (donToiThieu >= 0),
    CONSTRAINT CK_KhuyenMai_gioiHanUser CHECK (gioiHanMoiUser > 0),
    CONSTRAINT CK_KhuyenMai_ngay CHECK (ngayHetHan >= ngayBatDau),
    CONSTRAINT CK_KhuyenMai_luot CHECK (soLuotDaDung >= 0 AND soLuotToiDa > 0 AND soLuotDaDung <= soLuotToiDa)
);
GO

-- 13. RapChieu
CREATE TABLE RapChieu (
    maRapChieu       INT           IDENTITY(1,1) NOT NULL,
    maKhuVuc_no      INT           NOT NULL,
    tenRap           NVARCHAR(150) NOT NULL,
    tenNgan          NVARCHAR(80)  NOT NULL,
    nhanBadge        VARCHAR(20)   NULL,
    diaChi           NVARCHAR(255) NOT NULL,
    trangThai        VARCHAR(20)   NOT NULL CONSTRAINT DF_RapChieu_trangThai DEFAULT 'HOAT_DONG',

    CONSTRAINT PK_RapChieu PRIMARY KEY (maRapChieu),
    CONSTRAINT FK_RapChieu_KhuVuc FOREIGN KEY (maKhuVuc_no)
        REFERENCES KhuVuc(maKhuVuc) ON DELETE NO ACTION ON UPDATE NO ACTION,
    CONSTRAINT CK_RapChieu_trangThai CHECK (trangThai IN ('HOAT_DONG', 'TAM_DONG'))
);
GO

-- 14. PhimTheLoai
CREATE TABLE PhimTheLoai (
    maPhim_no        INT NOT NULL,
    maTheLoai_no     INT NOT NULL,

    CONSTRAINT PK_PhimTheLoai PRIMARY KEY (maPhim_no, maTheLoai_no),
    CONSTRAINT FK_PhimTheLoai_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE CASCADE,
    CONSTRAINT FK_PhimTheLoai_TheLoai FOREIGN KEY (maTheLoai_no)
        REFERENCES TheLoai(maTheLoai) ON DELETE CASCADE
);
GO

-- 15. PhimNgheSi
CREATE TABLE PhimNgheSi (
    maPhimNgheSi     INT           IDENTITY(1,1) NOT NULL,
    maPhim_no        INT           NOT NULL,
    maNgheSi_no      INT           NOT NULL,
    vaiTro           NVARCHAR(100) NOT NULL,

    CONSTRAINT PK_PhimNgheSi PRIMARY KEY (maPhimNgheSi),
    CONSTRAINT UQ_PhimNgheSi_vaiTro UNIQUE (maPhim_no, maNgheSi_no, vaiTro),
    CONSTRAINT FK_PhimNgheSi_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE CASCADE,
    CONSTRAINT FK_PhimNgheSi_NgheSi FOREIGN KEY (maNgheSi_no)
        REFERENCES NgheSi(maNgheSi) ON DELETE CASCADE
);
GO

-- 16. PhimTamTrang
CREATE TABLE PhimTamTrang (
    maPhim_no        INT NOT NULL,
    maTamTrang_no    INT NOT NULL,

    CONSTRAINT PK_PhimTamTrang PRIMARY KEY (maPhim_no, maTamTrang_no),
    CONSTRAINT FK_PhimTamTrang_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE CASCADE,
    CONSTRAINT FK_PhimTamTrang_TamTrang FOREIGN KEY (maTamTrang_no)
        REFERENCES TamTrang(maTamTrang) ON DELETE CASCADE
);
GO

-- 17. PhimQuyMoNhom
CREATE TABLE PhimQuyMoNhom (
    maPhim_no        INT NOT NULL,
    maQuyMo_no       INT NOT NULL,

    CONSTRAINT PK_PhimQuyMoNhom PRIMARY KEY (maPhim_no, maQuyMo_no),
    CONSTRAINT FK_PhimQuyMoNhom_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE CASCADE,
    CONSTRAINT FK_PhimQuyMoNhom_QuyMoNhom FOREIGN KEY (maQuyMo_no)
        REFERENCES QuyMoNhom(maQuyMo) ON DELETE CASCADE
);
GO

/* ============================================================================
   PHAN 3: TAO CAC BANG CAP 2
   ============================================================================ */

-- 18. MaXacMinhOTP
CREATE TABLE MaXacMinhOTP (
    maOTP            BIGINT      IDENTITY(1,1) NOT NULL,
    maNguoiDung_no   INT         NOT NULL,
    maCode           CHAR(6)     NOT NULL,
    mucDich          VARCHAR(30) NOT NULL,
    soLanThuSai      INT         NOT NULL CONSTRAINT DF_MaXacMinhOTP_thuSai DEFAULT 0,
    thoiGianHetHan   DATETIME2   NOT NULL,
    daSuDung         BIT         NOT NULL CONSTRAINT DF_MaXacMinhOTP_daSuDung DEFAULT 0,
    ngayTao          DATETIME2   NOT NULL CONSTRAINT DF_MaXacMinhOTP_ngayTao DEFAULT SYSDATETIME(),

    CONSTRAINT PK_MaXacMinhOTP PRIMARY KEY (maOTP),
    CONSTRAINT FK_MaXacMinhOTP_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE CASCADE,
    CONSTRAINT CK_MaXacMinhOTP_maCode CHECK (LEN(maCode) = 6 AND maCode NOT LIKE '%[^0-9]%'),
    CONSTRAINT CK_MaXacMinhOTP_mucDich CHECK (mucDich IN ('VERIFY_ACCOUNT', 'RESET_PASSWORD')),
    CONSTRAINT CK_MaXacMinhOTP_thuSai CHECK (soLanThuSai >= 0)
);
GO

-- 19. PhienDangNhap (Quan ly Refresh Token JWT & FCM Token cho Android Push Notification)
CREATE TABLE PhienDangNhap (
    maPhien          BIGINT        IDENTITY(1,1) NOT NULL,
    maNguoiDung_no   INT           NOT NULL,
    refreshTokenHash VARCHAR(255)  NOT NULL,
    fcmToken         NVARCHAR(500) NULL,
    tenThietBi       NVARCHAR(100) NULL,
    thoiGianHetHan   DATETIME2     NOT NULL,
    daThuHoi         BIT           NOT NULL CONSTRAINT DF_PhienDangNhap_thuHoi DEFAULT 0,
    ngayTao          DATETIME2     NOT NULL CONSTRAINT DF_PhienDangNhap_ngayTao DEFAULT SYSDATETIME(),

    CONSTRAINT PK_PhienDangNhap PRIMARY KEY (maPhien),
    CONSTRAINT UQ_PhienDangNhap_Token UNIQUE (refreshTokenHash),
    CONSTRAINT FK_PhienDangNhap_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE CASCADE,
    CONSTRAINT CK_PhienDangNhap_hetHan CHECK (thoiGianHetHan > ngayTao)
);
GO

-- 20. ThongBao (Luu thong bao in-app cho Android)
CREATE TABLE ThongBao (
    maThongBao       BIGINT        IDENTITY(1,1) NOT NULL,
    maNguoiDung_no   INT           NOT NULL,
    tieuDe           NVARCHAR(150) NOT NULL,
    noiDung          NVARCHAR(500) NOT NULL,
    loaiThongBao     VARCHAR(30)   NOT NULL,
    duLieuLienKet    NVARCHAR(255) NULL,
    daDoc            BIT           NOT NULL CONSTRAINT DF_ThongBao_daDoc DEFAULT 0,
    ngayTao          DATETIME2     NOT NULL CONSTRAINT DF_ThongBao_ngayTao DEFAULT SYSDATETIME(),

    CONSTRAINT PK_ThongBao PRIMARY KEY (maThongBao),
    CONSTRAINT FK_ThongBao_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE CASCADE,
    CONSTRAINT CK_ThongBao_loai CHECK (loaiThongBao IN (
        'VE_PHIM', 'PHIM_SAP_CHIEU', 'KET_BAN', 'TIN_NHAN', 'CINE_TOGETHER', 'KHUYEN_MAI', 'HE_THONG'
    ))
);
GO

-- 21. HoSoSoThich (Quan he 1-1 voi NguoiDung)
CREATE TABLE HoSoSoThich (
    maHoSoSoThich    INT         IDENTITY(1,1) NOT NULL,
    maNguoiDung_no   INT         NOT NULL,
    maTamTrang_no    INT         NULL,
    maQuyMo_no       INT         NULL,
    khuVucGheUuTien  VARCHAR(20) NULL,
    loaiGheUuTien    VARCHAR(20) NULL,
    tranhGoc         BIT         NOT NULL CONSTRAINT DF_HoSoSoThich_tranhGoc DEFAULT 0,
    tranhHangDau     BIT         NOT NULL CONSTRAINT DF_HoSoSoThich_tranhHangDau DEFAULT 0,
    ngayCapNhat      DATETIME2   NOT NULL CONSTRAINT DF_HoSoSoThich_ngayCapNhat DEFAULT SYSDATETIME(),

    CONSTRAINT PK_HoSoSoThich PRIMARY KEY (maHoSoSoThich),
    CONSTRAINT UQ_HoSoSoThich_maNguoiDung UNIQUE (maNguoiDung_no),
    CONSTRAINT FK_HoSoSoThich_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE CASCADE,
    CONSTRAINT FK_HoSoSoThich_TamTrang FOREIGN KEY (maTamTrang_no)
        REFERENCES TamTrang(maTamTrang) ON DELETE NO ACTION,
    CONSTRAINT FK_HoSoSoThich_QuyMoNhom FOREIGN KEY (maQuyMo_no)
        REFERENCES QuyMoNhom(maQuyMo) ON DELETE NO ACTION,
    CONSTRAINT CK_HoSoSoThich_khuVuc CHECK (khuVucGheUuTien IS NULL OR khuVucGheUuTien IN ('CENTER', 'FRONT', 'BACK', 'COUPLE', 'ALL')),
    CONSTRAINT CK_HoSoSoThich_loaiGhe CHECK (loaiGheUuTien IS NULL OR loaiGheUuTien IN ('ANY', 'STANDARD', 'VIP'))
);
GO

-- 22. SoThichTheLoai
CREATE TABLE SoThichTheLoai (
    maNguoiDung_no   INT       NOT NULL,
    maTheLoai_no     INT       NOT NULL,
    ngayChon         DATETIME2 NOT NULL CONSTRAINT DF_SoThichTheLoai_ngayChon DEFAULT SYSDATETIME(),

    CONSTRAINT PK_SoThichTheLoai PRIMARY KEY (maNguoiDung_no, maTheLoai_no),
    CONSTRAINT FK_SoThichTheLoai_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE CASCADE,
    CONSTRAINT FK_SoThichTheLoai_TheLoai FOREIGN KEY (maTheLoai_no)
        REFERENCES TheLoai(maTheLoai) ON DELETE CASCADE
);
GO

-- 23. NhacNhoPhim
CREATE TABLE NhacNhoPhim (
    maNguoiDung_no   INT       NOT NULL,
    maPhim_no        INT       NOT NULL,
    ngayBatNhacNho   DATETIME2 NOT NULL CONSTRAINT DF_NhacNhoPhim_ngayBat DEFAULT SYSDATETIME(),

    CONSTRAINT PK_NhacNhoPhim PRIMARY KEY (maNguoiDung_no, maPhim_no),
    CONSTRAINT FK_NhacNhoPhim_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE CASCADE,
    CONSTRAINT FK_NhacNhoPhim_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE CASCADE
);
GO

-- 24. DanhGiaPhim
CREATE TABLE DanhGiaPhim (
    maDanhGia        INT            IDENTITY(1,1) NOT NULL,
    maPhim_no        INT            NOT NULL,
    maNguoiDung_no   INT            NOT NULL,
    maRapChieu_no    INT            NULL,
    diemSo           DECIMAL(3,1)   NOT NULL,
    coKhuyenNghi     BIT            NOT NULL CONSTRAINT DF_DanhGiaPhim_coKhuyenNghi DEFAULT 1,
    noiDung          NVARCHAR(1000) NOT NULL,
    trangThaiHienThi BIT            NOT NULL CONSTRAINT DF_DanhGiaPhim_hienThi DEFAULT 1,
    ngayDanhGia      DATETIME2      NOT NULL CONSTRAINT DF_DanhGiaPhim_ngay DEFAULT SYSDATETIME(),

    CONSTRAINT PK_DanhGiaPhim PRIMARY KEY (maDanhGia),
    CONSTRAINT UQ_DanhGiaPhim_Phim_NguoiDung UNIQUE (maPhim_no, maNguoiDung_no),
    CONSTRAINT FK_DanhGiaPhim_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE NO ACTION,
    CONSTRAINT FK_DanhGiaPhim_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT FK_DanhGiaPhim_RapChieu FOREIGN KEY (maRapChieu_no)
        REFERENCES RapChieu(maRapChieu) ON DELETE NO ACTION,
    CONSTRAINT CK_DanhGiaPhim_diemSo CHECK (diemSo BETWEEN 1.0 AND 10.0)
);
GO

-- 25. DanhSachXemChung (Watchlist CineConnect)
CREATE TABLE DanhSachXemChung (
    maNguoiDung_no   INT       NOT NULL,
    maPhim_no        INT       NOT NULL,
    ngayThem         DATETIME2 NOT NULL CONSTRAINT DF_DanhSachXemChung_ngayThem DEFAULT SYSDATETIME(),

    CONSTRAINT PK_DanhSachXemChung PRIMARY KEY (maNguoiDung_no, maPhim_no),
    CONSTRAINT FK_DanhSachXemChung_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE CASCADE,
    CONSTRAINT FK_DanhSachXemChung_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE CASCADE
);
GO

-- 26. KetNoiBanBe (Chan trung cap nguoc chieu (A,B) va (B,A) bang 2 cot PERSISTED)
CREATE TABLE KetNoiBanBe (
    maKetNoi           INT         IDENTITY(1,1) NOT NULL,
    maNguoiDungGui_no  INT         NOT NULL,
    maNguoiDungNhan_no INT         NOT NULL,
    trangThai          VARCHAR(20) NOT NULL CONSTRAINT DF_KetNoiBanBe_trangThai DEFAULT 'CHO_XAC_NHAN',
    ngayTao            DATETIME2   NOT NULL CONSTRAINT DF_KetNoiBanBe_ngayTao DEFAULT SYSDATETIME(),
    ngayCapNhat        DATETIME2   NULL,
    capNho             AS (CASE WHEN maNguoiDungGui_no < maNguoiDungNhan_no THEN maNguoiDungGui_no ELSE maNguoiDungNhan_no END) PERSISTED,
    capLon             AS (CASE WHEN maNguoiDungGui_no > maNguoiDungNhan_no THEN maNguoiDungGui_no ELSE maNguoiDungNhan_no END) PERSISTED,

    CONSTRAINT PK_KetNoiBanBe PRIMARY KEY (maKetNoi),
    CONSTRAINT UQ_KetNoiBanBe_CapKhongHuong UNIQUE (capNho, capLon),
    CONSTRAINT FK_KetNoiBanBe_NguoiGui FOREIGN KEY (maNguoiDungGui_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT FK_KetNoiBanBe_NguoiNhan FOREIGN KEY (maNguoiDungNhan_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT CK_KetNoiBanBe_khacNhau CHECK (maNguoiDungGui_no <> maNguoiDungNhan_no),
    CONSTRAINT CK_KetNoiBanBe_trangThai CHECK (trangThai IN ('CHO_XAC_NHAN', 'BAN_BE', 'TU_CHOI'))
);
GO

-- 27. TinNhan (Chat 1-1)
CREATE TABLE TinNhan (
    maTinNhan          BIGINT         IDENTITY(1,1) NOT NULL,
    maNguoiDungGui_no  INT            NOT NULL,
    maNguoiDungNhan_no INT            NOT NULL,
    loaiTinNhan        VARCHAR(20)    NOT NULL CONSTRAINT DF_TinNhan_loai DEFAULT 'VAN_BAN',
    noiDung            NVARCHAR(1000) NOT NULL,
    maPhim_no          INT            NULL,
    thoiGianMoiChieu   DATETIME2      NULL,
    trangThaiLoiMoi    VARCHAR(20)    NULL,
    daDoc              BIT            NOT NULL CONSTRAINT DF_TinNhan_daDoc DEFAULT 0,
    thoiGianDoc        DATETIME2      NULL,
    thoiGianGui        DATETIME2      NOT NULL CONSTRAINT DF_TinNhan_thoiGianGui DEFAULT SYSDATETIME(),

    CONSTRAINT PK_TinNhan PRIMARY KEY (maTinNhan),
    CONSTRAINT FK_TinNhan_NguoiGui FOREIGN KEY (maNguoiDungGui_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT FK_TinNhan_NguoiNhan FOREIGN KEY (maNguoiDungNhan_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT FK_TinNhan_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE NO ACTION,
    CONSTRAINT CK_TinNhan_khacNhau CHECK (maNguoiDungGui_no <> maNguoiDungNhan_no),
    CONSTRAINT CK_TinNhan_loai CHECK (loaiTinNhan IN ('VAN_BAN', 'MOI_XEM_PHIM')),
    CONSTRAINT CK_TinNhan_trangThaiLoiMoi CHECK (trangThaiLoiMoi IS NULL OR trangThaiLoiMoi IN ('CHO_PHAN_HOI', 'DA_CHAP_NHAN', 'DA_TU_CHOI'))
);
GO

-- 28. PhongChieu
CREATE TABLE PhongChieu (
    maPhongChieu     INT          IDENTITY(1,1) NOT NULL,
    maRapChieu_no    INT          NOT NULL,
    maDinhDang_no    INT          NOT NULL,
    tenPhong         NVARCHAR(50) NOT NULL,
    tang             NVARCHAR(30) NULL,
    trangThai        VARCHAR(20)  NOT NULL CONSTRAINT DF_PhongChieu_trangThai DEFAULT 'HOAT_DONG',

    CONSTRAINT PK_PhongChieu PRIMARY KEY (maPhongChieu),
    CONSTRAINT UQ_PhongChieu_Rap_Ten UNIQUE (maRapChieu_no, tenPhong),
    CONSTRAINT FK_PhongChieu_RapChieu FOREIGN KEY (maRapChieu_no)
        REFERENCES RapChieu(maRapChieu) ON DELETE NO ACTION,
    CONSTRAINT FK_PhongChieu_DinhDang FOREIGN KEY (maDinhDang_no)
        REFERENCES DinhDangChieu(maDinhDang) ON DELETE NO ACTION,
    CONSTRAINT CK_PhongChieu_trangThai CHECK (trangThai IN ('HOAT_DONG', 'BAO_TRI'))
);
GO

-- 29. PhongXemChung (CineTogether)
CREATE TABLE PhongXemChung (
    maPhongXemChung  INT           IDENTITY(1,1) NOT NULL,
    maPinPhong       VARCHAR(15)   NOT NULL,
    tenPhong         NVARCHAR(120) NOT NULL,
    maNguoiDung_no   INT           NOT NULL,
    maRapChieu_no    INT           NULL,
    thoiGianDuKien   DATETIME2(0)  NOT NULL,
    soThanhVienToiDa INT           NOT NULL,
    tuDongChiaTien   BIT           NOT NULL CONSTRAINT DF_PhongXemChung_chiaTien DEFAULT 1,
    maPhim_no        INT           NULL,
    trangThaiPhong   VARCHAR(20)   NOT NULL CONSTRAINT DF_PhongXemChung_trangThai DEFAULT 'DANG_BINH_CHON',
    ngayTao          DATETIME2     NOT NULL CONSTRAINT DF_PhongXemChung_ngayTao DEFAULT SYSDATETIME(),

    CONSTRAINT PK_PhongXemChung PRIMARY KEY (maPhongXemChung),
    CONSTRAINT UQ_PhongXemChung_maPin UNIQUE (maPinPhong),
    CONSTRAINT FK_PhongXemChung_TruongPhong FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT FK_PhongXemChung_RapChieu FOREIGN KEY (maRapChieu_no)
        REFERENCES RapChieu(maRapChieu) ON DELETE NO ACTION,
    CONSTRAINT FK_PhongXemChung_PhimChot FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE NO ACTION,
    CONSTRAINT CK_PhongXemChung_soTV CHECK (soThanhVienToiDa >= 2),
    CONSTRAINT CK_PhongXemChung_trangThai CHECK (trangThaiPhong IN ('DANG_BINH_CHON', 'DA_CHOT_PHIM', 'DA_DAT_VE', 'DA_HUY'))
);
GO

/* ============================================================================
   PHAN 4: TAO CAC BANG CAP 3
   ============================================================================ */

-- 30. GheNgoi
CREATE TABLE GheNgoi (
    maGheNgoi        INT         IDENTITY(1,1) NOT NULL,
    maPhongChieu_no  INT         NOT NULL,
    maLoaiGhe_no     INT         NOT NULL,
    kyHieuGhe        VARCHAR(10) NOT NULL,
    hangGhe          VARCHAR(2)  NOT NULL,
    soGhe            INT         NOT NULL,
    toaDoX           INT         NOT NULL,
    toaDoY           INT         NOT NULL,
    khuVucGhe        VARCHAR(20) NOT NULL,
    nhomLienKe       INT         NOT NULL CONSTRAINT DF_GheNgoi_nhomLienKe DEFAULT 1,
    trangThaiVatLy   VARCHAR(20) NOT NULL CONSTRAINT DF_GheNgoi_trangThai DEFAULT 'KHA_DUNG',

    CONSTRAINT PK_GheNgoi PRIMARY KEY (maGheNgoi),
    CONSTRAINT UQ_GheNgoi_Phong_KyHieu UNIQUE (maPhongChieu_no, kyHieuGhe),
    CONSTRAINT UQ_GheNgoi_Phong_ToaDo UNIQUE (maPhongChieu_no, toaDoX, toaDoY),
    CONSTRAINT FK_GheNgoi_PhongChieu FOREIGN KEY (maPhongChieu_no)
        REFERENCES PhongChieu(maPhongChieu) ON DELETE CASCADE,
    CONSTRAINT FK_GheNgoi_LoaiGhe FOREIGN KEY (maLoaiGhe_no)
        REFERENCES LoaiGhe(maLoaiGhe) ON DELETE NO ACTION,
    CONSTRAINT CK_GheNgoi_soGhe CHECK (soGhe > 0),
    CONSTRAINT CK_GheNgoi_toaDo CHECK (toaDoX > 0 AND toaDoY > 0),
    CONSTRAINT CK_GheNgoi_khuVuc CHECK (khuVucGhe IN ('FRONT', 'CENTER', 'BACK', 'COUPLE')),
    CONSTRAINT CK_GheNgoi_trangThai CHECK (trangThaiVatLy IN ('KHA_DUNG', 'BAO_TRI'))
);
GO

-- 31. SuatChieu
CREATE TABLE SuatChieu (
    maSuatChieu      INT           IDENTITY(1,1) NOT NULL,
    maPhim_no        INT           NOT NULL,
    maPhongChieu_no  INT           NOT NULL,
    ngayChieu        DATE          NOT NULL,
    gioBatDau        TIME(0)       NOT NULL,
    gioKetThuc       TIME(0)       NULL,
    ngonNguChieu     NVARCHAR(50)  NOT NULL,
    giaVeCoBan       DECIMAL(18,0) NOT NULL,
    ghiChu           NVARCHAR(50)  NULL,
    trangThai        VARCHAR(20)   NOT NULL CONSTRAINT DF_SuatChieu_trangThai DEFAULT 'MO_BAN',

    CONSTRAINT PK_SuatChieu PRIMARY KEY (maSuatChieu),
    CONSTRAINT UQ_SuatChieu_Phong_Gio UNIQUE (maPhongChieu_no, ngayChieu, gioBatDau),
    CONSTRAINT FK_SuatChieu_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE NO ACTION,
    CONSTRAINT FK_SuatChieu_PhongChieu FOREIGN KEY (maPhongChieu_no)
        REFERENCES PhongChieu(maPhongChieu) ON DELETE NO ACTION,
    CONSTRAINT CK_SuatChieu_giaVe CHECK (giaVeCoBan > 0),
    CONSTRAINT CK_SuatChieu_trangThai CHECK (trangThai IN ('MO_BAN', 'DA_CHIEU', 'HUY'))
);
GO

-- 32. ThanhVienPhong
CREATE TABLE ThanhVienPhong (
    maPhongXemChung_no INT         NOT NULL,
    maNguoiDung_no     INT         NOT NULL,
    vaiTroTrongPhong   VARCHAR(20) NOT NULL,
    trangThaiThanhVien VARCHAR(20) NOT NULL CONSTRAINT DF_ThanhVienPhong_trangThai DEFAULT 'DANG_THAM_GIA',
    thoiGianThamGia    DATETIME2   NOT NULL CONSTRAINT DF_ThanhVienPhong_thoiGian DEFAULT SYSDATETIME(),

    CONSTRAINT PK_ThanhVienPhong PRIMARY KEY (maPhongXemChung_no, maNguoiDung_no),
    CONSTRAINT FK_ThanhVienPhong_Phong FOREIGN KEY (maPhongXemChung_no)
        REFERENCES PhongXemChung(maPhongXemChung) ON DELETE NO ACTION,
    CONSTRAINT FK_ThanhVienPhong_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT CK_ThanhVienPhong_vaiTro CHECK (vaiTroTrongPhong IN ('TRUONG_PHONG', 'THANH_VIEN')),
    CONSTRAINT CK_ThanhVienPhong_trangThai CHECK (trangThaiThanhVien IN ('DANG_THAM_GIA', 'DA_ROI_PHONG'))
);
GO

-- 33. PhimDeCuPhong
CREATE TABLE PhimDeCuPhong (
    maPhongXemChung_no INT NOT NULL,
    maPhim_no          INT NOT NULL,

    CONSTRAINT PK_PhimDeCuPhong PRIMARY KEY (maPhongXemChung_no, maPhim_no),
    CONSTRAINT FK_PhimDeCuPhong_Phong FOREIGN KEY (maPhongXemChung_no)
        REFERENCES PhongXemChung(maPhongXemChung) ON DELETE NO ACTION,
    CONSTRAINT FK_PhimDeCuPhong_Phim FOREIGN KEY (maPhim_no)
        REFERENCES Phim(maPhim) ON DELETE NO ACTION
);
GO

-- 34. GiuGheTam: giu ghe co thoi han trong qua trinh chon ghe / truoc khi tao don.
-- Mot maPhienGiu co the giu nhieu ghe trong cung mot phien dat ve.
CREATE TABLE GiuGheTam (
    maGiuGhe          BIGINT           IDENTITY(1,1) NOT NULL,
    maSuatChieu_no    INT              NOT NULL,
    maGheNgoi_no      INT              NOT NULL,
    maNguoiDung_no    INT              NOT NULL,
    maPhienGiu        UNIQUEIDENTIFIER NOT NULL,
    thoiGianTao       DATETIME2(0)     NOT NULL CONSTRAINT DF_GiuGheTam_Tao DEFAULT SYSDATETIME(),
    thoiGianHetHan    DATETIME2(0)     NOT NULL,

    CONSTRAINT PK_GiuGheTam PRIMARY KEY (maGiuGhe),
    CONSTRAINT FK_GiuGheTam_Suat FOREIGN KEY (maSuatChieu_no)
        REFERENCES SuatChieu(maSuatChieu) ON DELETE CASCADE,
    CONSTRAINT FK_GiuGheTam_Ghe FOREIGN KEY (maGheNgoi_no)
        REFERENCES GheNgoi(maGheNgoi) ON DELETE NO ACTION,
    CONSTRAINT FK_GiuGheTam_User FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT CK_GiuGheTam_ThoiHan CHECK (thoiGianHetHan > thoiGianTao)
);
GO

-- Mot ghe chi co mot ban ghi hold tai mot suat; hold het han phai duoc don boi API/job.
CREATE UNIQUE NONCLUSTERED INDEX UX_GiuGheTam_Suat_Ghe
    ON GiuGheTam(maSuatChieu_no, maGheNgoi_no);
GO

CREATE NONCLUSTERED INDEX IX_GiuGheTam_Phien
    ON GiuGheTam(maPhienGiu);
GO

CREATE NONCLUSTERED INDEX IX_GiuGheTam_HetHan
    ON GiuGheTam(thoiGianHetHan);
GO

-- 35. TinNhanPhong: chat nhom trong CineTogether (tach khoi chat 1-1 TinNhan).
CREATE TABLE TinNhanPhong (
    maTinNhanPhong     BIGINT         IDENTITY(1,1) NOT NULL,
    maPhongXemChung_no INT            NOT NULL,
    maNguoiDung_no     INT            NOT NULL,
    noiDung            NVARCHAR(1000) NOT NULL,
    thoiGianGui        DATETIME2      NOT NULL CONSTRAINT DF_TinNhanPhong_ThoiGian DEFAULT SYSDATETIME(),

    CONSTRAINT PK_TinNhanPhong PRIMARY KEY (maTinNhanPhong),
    CONSTRAINT FK_TinNhanPhong_ThanhVien FOREIGN KEY (maPhongXemChung_no, maNguoiDung_no)
        REFERENCES ThanhVienPhong(maPhongXemChung_no, maNguoiDung_no) ON DELETE NO ACTION
);
GO

CREATE NONCLUSTERED INDEX IX_TinNhanPhong_Phong_ThoiGian
    ON TinNhanPhong(maPhongXemChung_no, thoiGianGui DESC)
    INCLUDE (maNguoiDung_no);
GO

/* ============================================================================
   PHAN 5: TAO CAC BANG CAP 4 & CAP 5 (GIAO DICH & CHI TIET)
   ============================================================================ */

-- 36. PhieuBauPhim
CREATE TABLE PhieuBauPhim (
    maPhieuBau         INT       IDENTITY(1,1) NOT NULL,
    maPhongXemChung_no INT       NOT NULL,
    maNguoiDung_no     INT       NOT NULL,
    maPhim_no          INT       NOT NULL,
    thoiGianBau        DATETIME2 NOT NULL CONSTRAINT DF_PhieuBauPhim_thoiGian DEFAULT SYSDATETIME(),

    CONSTRAINT PK_PhieuBauPhim PRIMARY KEY (maPhieuBau),
    CONSTRAINT UQ_PhieuBauPhim_MoiNguoiMotPhieu UNIQUE (maPhongXemChung_no, maNguoiDung_no),
    CONSTRAINT FK_PhieuBauPhim_ThanhVien FOREIGN KEY (maPhongXemChung_no, maNguoiDung_no)
        REFERENCES ThanhVienPhong(maPhongXemChung_no, maNguoiDung_no) ON DELETE NO ACTION,
    CONSTRAINT FK_PhieuBauPhim_PhimDeCu FOREIGN KEY (maPhongXemChung_no, maPhim_no)
        REFERENCES PhimDeCuPhong(maPhongXemChung_no, maPhim_no) ON DELETE NO ACTION
);
GO

-- 37. DonDatVe
CREATE TABLE DonDatVe (
    maDonDatVe         INT           IDENTITY(1,1) NOT NULL,
    maVeCode           VARCHAR(30)   NOT NULL,
    maNguoiDung_no     INT           NOT NULL,
    maSuatChieu_no     INT           NOT NULL,
    maPhongXemChung_no INT           NULL,
    maKhuyenMai_no     INT           NULL,
    tongTienGoc        DECIMAL(18,0) NOT NULL,
    tienGiamHang       DECIMAL(18,0) NOT NULL CONSTRAINT DF_DonDatVe_giamHang DEFAULT 0,
    tienGiamVoucher    DECIMAL(18,0) NOT NULL CONSTRAINT DF_DonDatVe_giamVoucher DEFAULT 0,
    tongThanhToan      DECIMAL(18,0) NOT NULL,
    maQR               NVARCHAR(255) NULL,
    trangThaiVe        VARCHAR(20)   NOT NULL CONSTRAINT DF_DonDatVe_trangThai DEFAULT 'CHO_THANH_TOAN',
    ngayDat            DATETIME2     NOT NULL CONSTRAINT DF_DonDatVe_ngayDat DEFAULT SYSDATETIME(),
    thoiGianHetHan     DATETIME2     NULL,
    ngayHuy            DATETIME2     NULL,

    CONSTRAINT PK_DonDatVe PRIMARY KEY (maDonDatVe),
    CONSTRAINT UQ_DonDatVe_maVeCode UNIQUE (maVeCode),
    CONSTRAINT FK_DonDatVe_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT FK_DonDatVe_SuatChieu FOREIGN KEY (maSuatChieu_no)
        REFERENCES SuatChieu(maSuatChieu) ON DELETE NO ACTION,
    CONSTRAINT FK_DonDatVe_PhongXemChung FOREIGN KEY (maPhongXemChung_no)
        REFERENCES PhongXemChung(maPhongXemChung) ON DELETE NO ACTION,
    CONSTRAINT FK_DonDatVe_KhuyenMai FOREIGN KEY (maKhuyenMai_no)
        REFERENCES KhuyenMai(maKhuyenMai) ON DELETE NO ACTION,
    CONSTRAINT CK_DonDatVe_tien CHECK (tongTienGoc >= 0 AND tienGiamHang >= 0 AND tienGiamVoucher >= 0 AND tongThanhToan >= 0),
    CONSTRAINT CK_DonDatVe_trangThai CHECK (trangThaiVe IN ('CHO_THANH_TOAN', 'SAP_XEM', 'DA_SU_DUNG', 'DA_HUY')),
    CONSTRAINT CK_DonDatVe_ngayHuy CHECK (ngayHuy IS NULL OR ngayHuy >= ngayDat)
);
GO

-- Moi PhongXemChung chi co toi da 1 DonDatVe dang hoat dong (chua bi huy)
CREATE UNIQUE NONCLUSTERED INDEX UX_DonDatVe_PhongXemChung_Active
    ON DonDatVe(maPhongXemChung_no)
    WHERE maPhongXemChung_no IS NOT NULL AND trangThaiVe <> 'DA_HUY';
GO

-- 38. LichSuDiem
CREATE TABLE LichSuDiem (
    maLichSuDiem       BIGINT        IDENTITY(1,1) NOT NULL,
    maNguoiDung_no     INT           NOT NULL,
    maDonDatVe_no      INT           NULL,
    soDiemThayDoi      INT           NOT NULL,
    lyDo               NVARCHAR(200) NOT NULL,
    ngayGiaoDich       DATETIME2     NOT NULL CONSTRAINT DF_LichSuDiem_ngay DEFAULT SYSDATETIME(),

    CONSTRAINT PK_LichSuDiem PRIMARY KEY (maLichSuDiem),
    CONSTRAINT FK_LichSuDiem_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT FK_LichSuDiem_DonDatVe FOREIGN KEY (maDonDatVe_no)
        REFERENCES DonDatVe(maDonDatVe) ON DELETE NO ACTION,
    CONSTRAINT CK_LichSuDiem_soDiem CHECK (soDiemThayDoi <> 0)
);
GO

-- 39. ChiTietVeGhe
CREATE TABLE ChiTietVeGhe (
    maChiTietVeGhe     INT           IDENTITY(1,1) NOT NULL,
    maDonDatVe_no      INT           NOT NULL,
    maGheNgoi_no       INT           NOT NULL,
    giaVeApDung        DECIMAL(18,0) NOT NULL,
    trangThaiGheVe     VARCHAR(20)   NOT NULL CONSTRAINT DF_ChiTietVeGhe_trangThai DEFAULT 'DA_DAT',

    CONSTRAINT PK_ChiTietVeGhe PRIMARY KEY (maChiTietVeGhe),
    CONSTRAINT UQ_ChiTietVeGhe_Don_Ghe UNIQUE (maDonDatVe_no, maGheNgoi_no),
    CONSTRAINT FK_ChiTietVeGhe_DonDatVe FOREIGN KEY (maDonDatVe_no)
        REFERENCES DonDatVe(maDonDatVe) ON DELETE NO ACTION,
    CONSTRAINT FK_ChiTietVeGhe_GheNgoi FOREIGN KEY (maGheNgoi_no)
        REFERENCES GheNgoi(maGheNgoi) ON DELETE NO ACTION,
    CONSTRAINT CK_ChiTietVeGhe_gia CHECK (giaVeApDung >= 0),
    CONSTRAINT CK_ChiTietVeGhe_trangThai CHECK (trangThaiGheVe IN ('DA_DAT', 'DA_HUY'))
);
GO

-- 40. ChiTietDatCombo
CREATE TABLE ChiTietDatCombo (
    maChiTietCombo     INT           IDENTITY(1,1) NOT NULL,
    maDonDatVe_no      INT           NOT NULL,
    maCombo_no         INT           NOT NULL,
    soLuong            INT           NOT NULL,
    donGiaApDung       DECIMAL(18,0) NOT NULL,

    CONSTRAINT PK_ChiTietDatCombo PRIMARY KEY (maChiTietCombo),
    CONSTRAINT UQ_ChiTietDatCombo_Don_Combo UNIQUE (maDonDatVe_no, maCombo_no),
    CONSTRAINT FK_ChiTietDatCombo_DonDatVe FOREIGN KEY (maDonDatVe_no)
        REFERENCES DonDatVe(maDonDatVe) ON DELETE NO ACTION,
    CONSTRAINT FK_ChiTietDatCombo_Combo FOREIGN KEY (maCombo_no)
        REFERENCES ComboBapNuoc(maCombo) ON DELETE NO ACTION,
    CONSTRAINT CK_ChiTietDatCombo_soLuong CHECK (soLuong > 0),
    CONSTRAINT CK_ChiTietDatCombo_donGia CHECK (donGiaApDung >= 0)
);
GO

-- 41. ThanhToan
CREATE TABLE ThanhToan (
    maThanhToan        INT           IDENTITY(1,1) NOT NULL,
    maDonDatVe_no      INT           NOT NULL,
    phuongThuc         VARCHAR(30)   NOT NULL,
    soTien             DECIMAL(18,0) NOT NULL,
    maGiaoDichDoiTac   VARCHAR(100)  NULL,
    loaiGiaoDich       VARCHAR(20)   NOT NULL CONSTRAINT DF_ThanhToan_loai DEFAULT 'THANH_TOAN',
    trangThai          VARCHAR(20)   NOT NULL,
    thoiGianGiaoDich   DATETIME2     NOT NULL CONSTRAINT DF_ThanhToan_thoiGian DEFAULT SYSDATETIME(),

    CONSTRAINT PK_ThanhToan PRIMARY KEY (maThanhToan),
    CONSTRAINT FK_ThanhToan_DonDatVe FOREIGN KEY (maDonDatVe_no)
        REFERENCES DonDatVe(maDonDatVe) ON DELETE NO ACTION,
    CONSTRAINT CK_ThanhToan_phuongThuc CHECK (phuongThuc IN ('MOMO', 'ZALOPAY', 'THE_NGAN_HANG')),
    CONSTRAINT CK_ThanhToan_soTien CHECK (soTien > 0),
    CONSTRAINT CK_ThanhToan_loai CHECK (loaiGiaoDich IN ('THANH_TOAN', 'HOAN_TIEN')),
    CONSTRAINT CK_ThanhToan_trangThai CHECK (trangThai IN ('CHO_XU_LY', 'THANH_CONG', 'THAT_BAI'))
);
GO

-- Moi ma giao dich doi tac theo cong & loai giao dich chi duoc ghi nhan mot lan (tranh webhook lap).
CREATE UNIQUE NONCLUSTERED INDEX UX_ThanhToan_MaGiaoDichDoiTac
    ON ThanhToan(phuongThuc, loaiGiaoDich, maGiaoDichDoiTac)
    WHERE maGiaoDichDoiTac IS NOT NULL;
GO

-- 42. ChiaTienVeNhom
CREATE TABLE ChiaTienVeNhom (
    maChiaTien         INT           IDENTITY(1,1) NOT NULL,
    maDonDatVe_no      INT           NOT NULL,
    maNguoiDung_no     INT           NOT NULL,
    soTienPhaiTra      DECIMAL(18,0) NOT NULL,
    phuongThucVi       VARCHAR(30)   NULL,
    maGiaoDichDoiTac   VARCHAR(100)  NULL,
    trangThaiTra       VARCHAR(20)   NOT NULL CONSTRAINT DF_ChiaTienVeNhom_trangThai DEFAULT 'CHO_THANH_TOAN',
    thoiGianThanhToan  DATETIME2     NULL,

    CONSTRAINT PK_ChiaTienVeNhom PRIMARY KEY (maChiaTien),
    CONSTRAINT UQ_ChiaTienVeNhom_Don_TV UNIQUE (maDonDatVe_no, maNguoiDung_no),
    CONSTRAINT FK_ChiaTienVeNhom_DonDatVe FOREIGN KEY (maDonDatVe_no)
        REFERENCES DonDatVe(maDonDatVe) ON DELETE NO ACTION,
    CONSTRAINT FK_ChiaTienVeNhom_NguoiDung FOREIGN KEY (maNguoiDung_no)
        REFERENCES NguoiDung(maNguoiDung) ON DELETE NO ACTION,
    CONSTRAINT CK_ChiaTienVeNhom_soTien CHECK (soTienPhaiTra >= 0),
    CONSTRAINT CK_ChiaTienVeNhom_vi CHECK (phuongThucVi IS NULL OR phuongThucVi IN ('MOMO', 'ZALOPAY', 'CHUYEN_KHOAN')),
    CONSTRAINT CK_ChiaTienVeNhom_trangThai CHECK (trangThaiTra IN ('CHO_THANH_TOAN', 'DA_THANH_TOAN')),
    CONSTRAINT CK_ChiaTienVeNhom_viKhiTra CHECK (trangThaiTra = 'CHO_THANH_TOAN' OR phuongThucVi IS NOT NULL)
);
GO

CREATE UNIQUE NONCLUSTERED INDEX UX_ChiaTienVeNhom_MaGiaoDich
    ON ChiaTienVeNhom(phuongThucVi, maGiaoDichDoiTac)
    WHERE maGiaoDichDoiTac IS NOT NULL;
GO

/* ============================================================================
   PHAN 6: INDEXED VIEW CHONG DAT TRUNG GHE (BAO TOAN 3NF) & PERFORMANCE INDEX
   ============================================================================ */

-- Indexed View chi khoa ghe cua don chua bi huy; don DA_HUY khong giu ghe.
-- Luu y: SQL Server bat buoc ten 2 phan (dbo.TenBang) ben trong dinh nghia WITH SCHEMABINDING.
CREATE VIEW V_GheDaDatTheoSuat
WITH SCHEMABINDING
AS
    SELECT
        d.maSuatChieu_no,
        c.maGheNgoi_no,
        c.maChiTietVeGhe
    FROM dbo.ChiTietVeGhe AS c
    INNER JOIN dbo.DonDatVe AS d
        ON c.maDonDatVe_no = d.maDonDatVe
    WHERE c.trangThaiGheVe = 'DA_DAT'
      AND d.trangThaiVe <> 'DA_HUY';
GO

CREATE UNIQUE CLUSTERED INDEX UX_V_GheDaDatTheoSuat_Suat_Ghe
    ON V_GheDaDatTheoSuat (maSuatChieu_no, maGheNgoi_no);
GO

-- Cac Non-Clustered Index toi uu truy van Mobile & Admin Dashboard
CREATE NONCLUSTERED INDEX IX_SuatChieu_Phim_Ngay
    ON SuatChieu (maPhim_no, ngayChieu, gioBatDau)
    INCLUDE (maPhongChieu_no, giaVeCoBan, trangThai);
GO

CREATE NONCLUSTERED INDEX IX_DonDatVe_NguoiDung_TrangThai
    ON DonDatVe (maNguoiDung_no, trangThaiVe, ngayDat DESC)
    INCLUDE (maVeCode, maSuatChieu_no, tongThanhToan);
GO

CREATE NONCLUSTERED INDEX IX_DonDatVe_SuatChieu_Active
    ON DonDatVe (maSuatChieu_no)
    WHERE trangThaiVe <> 'DA_HUY';
GO

CREATE NONCLUSTERED INDEX IX_DonDatVe_ChoThanhToan_HetHan
    ON DonDatVe (thoiGianHetHan)
    WHERE trangThaiVe = 'CHO_THANH_TOAN' AND thoiGianHetHan IS NOT NULL;
GO

CREATE NONCLUSTERED INDEX IX_KetNoiBanBe_NguoiNhan_TrangThai
    ON KetNoiBanBe (maNguoiDungNhan_no, trangThai);
GO

CREATE NONCLUSTERED INDEX IX_TinNhan_HoiThoai
    ON TinNhan (maNguoiDungGui_no, maNguoiDungNhan_no, thoiGianGui DESC);
GO

CREATE NONCLUSTERED INDEX IX_TinNhan_NguoiNhan_ThoiGian
    ON TinNhan (maNguoiDungNhan_no, thoiGianGui DESC);
GO

CREATE NONCLUSTERED INDEX IX_TinNhan_NguoiNhan_ChuaDoc
    ON TinNhan (maNguoiDungNhan_no, maNguoiDungGui_no)
    WHERE daDoc = 0;
GO

CREATE NONCLUSTERED INDEX IX_KhuyenMai_Active
    ON KhuyenMai (maVoucher)
    WHERE trangThai = 1;
GO

CREATE NONCLUSTERED INDEX IX_MaXacMinhOTP_User_Purpose_Expiry
    ON MaXacMinhOTP (maNguoiDung_no, mucDich, thoiGianHetHan DESC)
    INCLUDE (daSuDung, soLanThuSai, ngayTao);
GO

CREATE NONCLUSTERED INDEX IX_PhienDangNhap_User_Active
    ON PhienDangNhap (maNguoiDung_no, daThuHoi, thoiGianHetHan)
    INCLUDE (fcmToken);
GO

CREATE NONCLUSTERED INDEX IX_ThongBao_User_DaDoc_NgayTao
    ON ThongBao (maNguoiDung_no, daDoc, ngayTao DESC);
GO

CREATE NONCLUSTERED INDEX IX_ChiTietVeGhe_Ghe
    ON ChiTietVeGhe (maGheNgoi_no, maDonDatVe_no)
    INCLUDE (trangThaiGheVe, giaVeApDung);
GO

/* ============================================================================
   PHAN 7: TRIGGER & STORED PROCEDURE THUC THI QUY TAC NGHIEP VU
   ============================================================================ */

-- 7.1. Trigger gioi han toi da 5 the loai phim yeu thich (EditProfileFragment)
CREATE TRIGGER TR_SoThichTheLoai_Max5
ON SoThichTheLoai
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (
        SELECT 1
        FROM SoThichTheLoai AS s
        WHERE s.maNguoiDung_no IN (SELECT DISTINCT maNguoiDung_no FROM inserted)
        GROUP BY s.maNguoiDung_no
        HAVING COUNT(*) > 5
    )
    BEGIN
        RAISERROR(N'Mỗi người dùng chỉ được chọn tối đa 5 thể loại phim yêu thích.', 16, 1);
        ROLLBACK TRANSACTION;
        RETURN;
    END
END;
GO

-- 7.2. Stored Procedure chot phim phong CineTogether (Nhieu phieu hon thang; hoa -> Truong phong quyet dinh)
CREATE PROCEDURE sp_ChotPhimCineTogether
    @maPhongXemChung INT,
    @maNguoiThucHien INT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    BEGIN TRANSACTION;

    DECLARE @maTruongPhong INT, @trangThaiPhong VARCHAR(20), @maPhimTruongPhong INT, @maPhimThang INT;

    SELECT
        @maTruongPhong = maNguoiDung_no,
        @trangThaiPhong = trangThaiPhong
    FROM PhongXemChung WITH (UPDLOCK, HOLDLOCK)
    WHERE maPhongXemChung = @maPhongXemChung;

    IF @maTruongPhong IS NULL
    BEGIN
        ROLLBACK TRANSACTION;
        RAISERROR(N'Không tìm thấy phòng xem chung.', 16, 1);
        RETURN;
    END

    IF @maTruongPhong <> @maNguoiThucHien
    BEGIN
        ROLLBACK TRANSACTION;
        RAISERROR(N'Chỉ trưởng phòng mới có quyền chốt phim.', 16, 1);
        RETURN;
    END

    IF @trangThaiPhong <> 'DANG_BINH_CHON'
    BEGIN
        ROLLBACK TRANSACTION;
        RAISERROR(N'Phòng không ở trạng thái đang bình chọn.', 16, 1);
        RETURN;
    END

    -- Lay phieu bau cua truong phong (chi tinh neu dang tham gia; uu tien neu hoa phieu)
    SELECT @maPhimTruongPhong = pb.maPhim_no
    FROM PhieuBauPhim AS pb
    INNER JOIN ThanhVienPhong AS tv
        ON pb.maPhongXemChung_no = tv.maPhongXemChung_no
       AND pb.maNguoiDung_no = tv.maNguoiDung_no
    WHERE pb.maPhongXemChung_no = @maPhongXemChung
      AND pb.maNguoiDung_no = @maTruongPhong
      AND tv.trangThaiThanhVien = 'DANG_THAM_GIA';

    -- Xac dinh phim thang cuoc: so phieu cao nhat (thanh vien dang tham gia) -> hoa thi chon phieu truong phong
    SELECT TOP (1)
        @maPhimThang = pdc.maPhim_no
    FROM PhimDeCuPhong AS pdc
    LEFT JOIN (
        SELECT pb.maPhongXemChung_no, pb.maPhim_no, pb.maPhieuBau
        FROM PhieuBauPhim AS pb
        INNER JOIN ThanhVienPhong AS tv
            ON pb.maPhongXemChung_no = tv.maPhongXemChung_no
           AND pb.maNguoiDung_no = tv.maNguoiDung_no
        WHERE tv.trangThaiThanhVien = 'DANG_THAM_GIA'
    ) AS pbHopLe
        ON pdc.maPhongXemChung_no = pbHopLe.maPhongXemChung_no
       AND pdc.maPhim_no = pbHopLe.maPhim_no
    WHERE pdc.maPhongXemChung_no = @maPhongXemChung
    GROUP BY pdc.maPhim_no
    ORDER BY
        COUNT(pbHopLe.maPhieuBau) DESC,
        CASE WHEN pdc.maPhim_no = @maPhimTruongPhong THEN 1 ELSE 0 END DESC,
        pdc.maPhim_no ASC;

    IF @maPhimThang IS NULL
    BEGIN
        ROLLBACK TRANSACTION;
        RAISERROR(N'Phòng chưa có phim đề cử nào để chốt.', 16, 1);
        RETURN;
    END

    UPDATE PhongXemChung
    SET maPhim_no = @maPhimThang,
        trangThaiPhong = 'DA_CHOT_PHIM'
    WHERE maPhongXemChung = @maPhongXemChung;

    COMMIT TRANSACTION;

    SELECT @maPhongXemChung AS maPhongXemChung, @maPhimThang AS maPhimChot;
END;
GO

-- 7.3. Don dep hold giu ghe tam het han. Goi dinh ky tu HostedService/Background Job.
CREATE PROCEDURE sp_DonDepGiuGheHetHan
AS
BEGIN
    SET NOCOUNT ON;
    DELETE FROM GiuGheTam
    WHERE thoiGianHetHan <= SYSDATETIME();
    SELECT @@ROWCOUNT AS soHoldDaXoa;
END;
GO

-- 7.4. Tu dong huy don CHO_THANH_TOAN qua han de nha ghe va hoan luot voucher.
CREATE PROCEDURE sp_HuyDonQuaHanThanhToan
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    DECLARE @DonHetHan TABLE (
        maDonDatVe     INT NOT NULL PRIMARY KEY,
        maKhuyenMai_no INT NULL
    );

    BEGIN TRANSACTION;

    UPDATE d
    SET d.trangThaiVe = 'DA_HUY',
        d.ngayHuy = CASE WHEN SYSDATETIME() >= d.ngayDat THEN SYSDATETIME() ELSE d.ngayDat END
    OUTPUT inserted.maDonDatVe, inserted.maKhuyenMai_no
    INTO @DonHetHan (maDonDatVe, maKhuyenMai_no)
    FROM DonDatVe AS d WITH (UPDLOCK, READPAST)
    WHERE d.trangThaiVe = 'CHO_THANH_TOAN'
      AND d.thoiGianHetHan IS NOT NULL
      AND d.thoiGianHetHan <= SYSDATETIME();

    IF EXISTS (SELECT 1 FROM @DonHetHan)
    BEGIN
        UPDATE c
        SET c.trangThaiGheVe = 'DA_HUY'
        FROM ChiTietVeGhe AS c
        INNER JOIN @DonHetHan AS h
            ON c.maDonDatVe_no = h.maDonDatVe
        WHERE c.trangThaiGheVe = 'DA_DAT';

        UPDATE tt
        SET tt.trangThai = 'THAT_BAI'
        FROM ThanhToan AS tt
        INNER JOIN @DonHetHan AS h
            ON tt.maDonDatVe_no = h.maDonDatVe
        WHERE tt.trangThai = 'CHO_XU_LY';

        ;WITH VoucherHoan AS (
            SELECT maKhuyenMai_no, COUNT(*) AS soLuotHoan
            FROM @DonHetHan
            WHERE maKhuyenMai_no IS NOT NULL
            GROUP BY maKhuyenMai_no
        )
        UPDATE km
        SET km.soLuotDaDung = CASE
                WHEN km.soLuotDaDung >= vh.soLuotHoan THEN km.soLuotDaDung - vh.soLuotHoan
                ELSE 0
            END
        FROM KhuyenMai AS km
        INNER JOIN VoucherHoan AS vh
            ON km.maKhuyenMai = vh.maKhuyenMai_no;
    END

    COMMIT TRANSACTION;

    SELECT COUNT(*) AS soDonDaHuy FROM @DonHetHan;
END;
GO

-- 7.5. Cap nhat lai diemDanhGiaTB va tyLeKhuyenNghi cua Phim sau khi them/sua/an review.
CREATE PROCEDURE sp_CapNhatDiemPhim
    @maPhim INT
AS
BEGIN
    SET NOCOUNT ON;

    UPDATE Phim
    SET
        diemDanhGiaTB = ISNULL((
            SELECT CAST(ROUND(AVG(CAST(diemSo AS DECIMAL(10,2))), 1) AS DECIMAL(3,1))
            FROM DanhGiaPhim
            WHERE maPhim_no = @maPhim AND trangThaiHienThi = 1
        ), 0.0),
        tyLeKhuyenNghi = ISNULL((
            SELECT CAST(ROUND(100.0 * SUM(CASE WHEN coKhuyenNghi = 1 THEN 1 ELSE 0 END) / NULLIF(COUNT(*), 0), 0) AS INT)
            FROM DanhGiaPhim
            WHERE maPhim_no = @maPhim AND trangThaiHienThi = 1
        ), 0)
    WHERE maPhim = @maPhim;
END;
GO

/* ============================================================================
   PHAN 8: DU LIEU KHOI TAO DANH MUC (SEED DATA CHUAN APP & ADMIN)
   ============================================================================ */

INSERT INTO HangThanhVien (tenHang, diemToiThieu, chiTieuToiThieu, tyLeGiamGia, moTaQuyenLoi)
VALUES
    (N'Standard', 0,    0,       0.00,  N'Thành viên cơ bản tích 1 CinePoint / 1.000đ'),
    (N'Silver',   300,  800000,  5.00,  N'Giảm 5% combo bắp nước & ưu đãi sinh nhật'),
    (N'Gold',     600,  1500000, 10.00, N'Giảm 10% giá vé cuối tuần'),
    (N'Diamond',  2000, 3000000, 15.00, N'Giảm 15% mọi suất chiếu & tặng combo Diamond');

INSERT INTO TheLoai (maCodeTheLoai, tenTheLoai)
VALUES
    ('scifi',        N'Khoa học viễn tưởng'),
    ('action',       N'Hành động kịch tính'),
    ('comedy',       N'Hài hước vui nhộn'),
    ('horror',       N'Kinh dị rùng rợn'),
    ('family_drama', N'Tâm lý gia đình'),
    ('animation',    N'Hoạt hình phiêu lưu');

INSERT INTO TamTrang (maCodeTamTrang, tenTamTrang, moTa)
VALUES
    ('excited',  N'Hào hứng, bùng nổ',  N'Hành động, kỹ xảo'),
    ('relaxed',  N'Nhẹ nhàng, thư giãn', N'Hài hước, tình cảm'),
    ('thrilled', N'Bất ngờ, lôi cuốn',  N'Hồi hộp, plot twist'),
    ('moved',    N'Cảm động, sâu lắng', N'Gia đình, tâm lý');

INSERT INTO QuyMoNhom (maCodeQuyMo, tenQuyMo, moTa)
VALUES
    ('friends', N'Nhóm bạn',    N'Từ 3 người trở lên'),
    ('couple',  N'Cặp đôi',     N'2 người lãng mạn'),
    ('solo',    N'Đi một mình', N'Solo chill trọn vẹn'),
    ('family',  N'Gia đình',    N'Mọi lứa tuổi (P)');

INSERT INTO DinhDangChieu (tenDinhDang, phuThuDinhDang)
VALUES
    (N'Standard 2D', 0),
    (N'IMAX Laser',  50000),
    (N'4DX',         60000),
    (N'ScreenX',     40000);

INSERT INTO LoaiGhe (tenLoaiGhe, phuThuGhe)
VALUES
    (N'Ghế thường', 0),
    (N'Ghế VIP',    45000),
    (N'Ghế đôi',    90000);

INSERT INTO ComboBapNuoc (tenCombo, moTa, hinhAnh, donGia, trangThaiBan)
VALUES
    (N'Combo Bắp Nước CineCouple', N'1 Bắp rang lớn + 2 Nước ngọt 32oz', NULL, 119000, 1),
    (N'Bắp rang phô mai cỡ lớn',   N'Bắp rang bơ vị phô mai cỡ L',        NULL, 55000,  1),
    (N'Nước ngọt Coca 32oz',       N'Ly Coca-Cola size lớn 32oz',         NULL, 35000,  1);
GO

/* ============================================================================
   PHAN 9: HUONG DAN VAN HANH / CAC RANG BUOC BACKEND CAN TUAN THU
   ============================================================================
   1. Script nay se XOA VA TAO LAI database CineMatchDB neu da ton tai.
      Khong chay truc tiep tren moi truong production da co du lieu that.
   2. GiuGheTam: UX_GiuGheTam_Suat_Ghe ngan hai hold dong thoi tren cung
      cap suat/ghe. API phai kiem tra GheNgoi.maPhongChieu_no = SuatChieu.maPhongChieu_no,
      kiem tra hold het han, va thao tac trong transaction. Khi chuyen sang
      DonDatVe (CHO_THANH_TOAN), nen xoa GiuGheTam cua phien do trong cung transaction.
   3. DonDatVe & ThanhToan:
      - Khi tao DonDatVe (CHO_THANH_TOAN): gan thoiGianHetHan (VD +15 phut),
        giu cho soLuotDaDung cua KhuyenMai (neu co, voi UPDLOCK) va kiem tra gioiHanMoiUser.
      - Khi thanh toan thanh cong (webhook): khoa DonDatVe (UPDLOCK), kiem tra
        trangThaiVe = 'CHO_THANH_TOAN', cap nhat 'SAP_XEM', gan maQR, cong diemCinePoint,
        cong tongChiTieu va xet nang HangThanhVien.
      - Neu tongThanhToan = 0 (giam 100%): xac nhan thang DonDatVe sang 'SAP_XEM',
        khong can ghi ban ghi ThanhToan (vi CK_ThanhToan_soTien > 0).
      - Job nen goi dinh ky sp_DonDepGiuGheHetHan va sp_HuyDonQuaHanThanhToan.
   4. Bat ma loi SQL 2601 / 2627 khi trung ghe (GiuGheTam hoac V_GheDaDatTheoSuat)
      de tra HTTP 409 Conflict ve cho Android app.
   5. Khi tao PhongXemChung, backend phai insert luon truong phong vao bang
      ThanhVienPhong trong cung transaction de co the chat va bau phim.
      Khi thanh vien roi phong, cap nhat trangThaiThanhVien = 'DA_ROI_PHONG'.
   6. Neu dung EF Core 7/8+, nho khai bao .HasTrigger("TR_SoThichTheLoai_Max5")
      cho entity SoThichTheLoai de tranh loi menh de OUTPUT.
   7. Mui gio: Neu SQL Server dat tren Docker/Cloud (gio UTC), can dong bo
      gio he thong ve UTC+7 hoac dung SYSUTCDATETIME() nhat quan voi API.
   ============================================================================
*/