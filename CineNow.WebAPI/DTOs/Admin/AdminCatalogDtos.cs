using System.ComponentModel.DataAnnotations;

namespace CineNow.WebAPI.DTOs.Admin;

public class AdminGenreItemDto
{
    public int MaTheLoai { get; set; }
    public string MaCodeTheLoai { get; set; } = string.Empty;
    public string TenTheLoai { get; set; } = string.Empty;
    public int SoPhim { get; set; }
}

public class AdminGenreUpsertRequest
{
    [Required, MaxLength(30)]
    public string MaCodeTheLoai { get; set; } = string.Empty;

    [Required, MaxLength(100)]
    public string TenTheLoai { get; set; } = string.Empty;
}

public class AdminMovieItemDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string? TenGoc { get; set; }
    public string PhanLoaiTuoi { get; set; } = "P";
    public int ThoiLuongPhut { get; set; }
    public DateOnly? NgayKhoiChieu { get; set; }
    public string NgonNguChinh { get; set; } = string.Empty;
    public string? MoTaNoiDung { get; set; }
    public string? DuongDanPoster { get; set; }
    public string? DuongDanBanner { get; set; }
    public string? DuongDanTrailer { get; set; }
    public decimal DiemDanhGiaTB { get; set; }
    public int TyLeKhuyenNghi { get; set; }
    public string TrangThaiChieu { get; set; } = "DANG_CHIEU";
    public List<int> TheLoaiIds { get; set; } = new();
    public List<string> TenTheLoais { get; set; } = new();
    public int SoSuatChieu { get; set; }
}

public class AdminMovieUpsertRequest
{
    [Required, MaxLength(200)]
    public string TenPhim { get; set; } = string.Empty;

    [MaxLength(200)]
    public string? TenGoc { get; set; }

    [Required, MaxLength(10)]
    public string PhanLoaiTuoi { get; set; } = "T13";

    [Range(1, 600)]
    public int ThoiLuongPhut { get; set; } = 120;

    public DateOnly? NgayKhoiChieu { get; set; }

    [Required, MaxLength(50)]
    public string NgonNguChinh { get; set; } = "Tiếng Anh - Phụ đề Việt";

    public string? MoTaNoiDung { get; set; }

    [MaxLength(500)]
    public string? DuongDanPoster { get; set; }

    [MaxLength(500)]
    public string? DuongDanBanner { get; set; }

    [MaxLength(500)]
    public string? DuongDanTrailer { get; set; }

    [Range(0, 10)]
    public decimal DiemDanhGiaTB { get; set; } = 8.0m;

    [Range(0, 100)]
    public int TyLeKhuyenNghi { get; set; } = 85;

    [Required, MaxLength(20)]
    public string TrangThaiChieu { get; set; } = "DANG_CHIEU";

    public List<int> TheLoaiIds { get; set; } = new();
}

public class AdminAreaDto
{
    public int MaKhuVuc { get; set; }
    public string TenKhuVuc { get; set; } = string.Empty;
}

public class AdminFormatDto
{
    public int MaDinhDang { get; set; }
    public string TenDinhDang { get; set; } = string.Empty;
    public decimal PhuThuDinhDang { get; set; }
}

public class AdminCinemaItemDto
{
    public int MaRapChieu { get; set; }
    public int MaKhuVuc { get; set; }
    public string TenKhuVuc { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public string TenNgan { get; set; } = string.Empty;
    public string? NhanBadge { get; set; }
    public string DiaChi { get; set; } = string.Empty;
    public string TrangThai { get; set; } = "HOAT_DONG";
    public int SoPhongChieu { get; set; }
}

public class AdminCinemaUpsertRequest
{
    [Range(1, int.MaxValue)]
    public int MaKhuVuc { get; set; }

    [Required, MaxLength(150)]
    public string TenRap { get; set; } = string.Empty;

    [Required, MaxLength(80)]
    public string TenNgan { get; set; } = string.Empty;

    [MaxLength(20)]
    public string? NhanBadge { get; set; }

    [Required, MaxLength(255)]
    public string DiaChi { get; set; } = string.Empty;

    [Required, MaxLength(20)]
    public string TrangThai { get; set; } = "HOAT_DONG";
}

public class AdminScreeningRoomItemDto
{
    public int MaPhongChieu { get; set; }
    public int MaRapChieu { get; set; }
    public string TenRap { get; set; } = string.Empty;
    public int MaDinhDang { get; set; }
    public string TenDinhDang { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string? Tang { get; set; }
    public string TrangThai { get; set; } = "HOAT_DONG";
    public int SoGhe { get; set; }
    public int SoSuatChieu { get; set; }
}

public class AdminScreeningRoomUpsertRequest
{
    [Range(1, int.MaxValue)]
    public int MaRapChieu { get; set; }

    [Range(1, int.MaxValue)]
    public int MaDinhDang { get; set; }

    [Required, MaxLength(50)]
    public string TenPhong { get; set; } = string.Empty;

    [MaxLength(30)]
    public string? Tang { get; set; }

    [Required, MaxLength(20)]
    public string TrangThai { get; set; } = "HOAT_DONG";
}

public class AdminShowtimeItemDto
{
    public int MaSuatChieu { get; set; }
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public int MaPhongChieu { get; set; }
    public string TenPhong { get; set; } = string.Empty;
    public int MaRapChieu { get; set; }
    public string TenRap { get; set; } = string.Empty;
    public string TenDinhDang { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public TimeOnly? GioKetThuc { get; set; }
    public string NgonNguChieu { get; set; } = string.Empty;
    public decimal GiaVeCoBan { get; set; }
    public string? GhiChu { get; set; }
    public string TrangThai { get; set; } = "MO_BAN";
    public int SoVeDaDat { get; set; }
}

public class AdminShowtimeUpsertRequest
{
    [Range(1, int.MaxValue)]
    public int MaPhim { get; set; }

    [Range(1, int.MaxValue)]
    public int MaPhongChieu { get; set; }

    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public TimeOnly? GioKetThuc { get; set; }

    [Required, MaxLength(50)]
    public string NgonNguChieu { get; set; } = "Phụ đề Việt";

    [Range(1000, 10000000)]
    public decimal GiaVeCoBan { get; set; } = 95000m;

    [MaxLength(50)]
    public string? GhiChu { get; set; }

    [Required, MaxLength(20)]
    public string TrangThai { get; set; } = "MO_BAN";
}