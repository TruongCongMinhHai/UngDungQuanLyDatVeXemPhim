namespace CineNow.WebAdmin.Models;

public class AdminGenreItemDto
{
    public int MaTheLoai { get; set; }
    public string MaCodeTheLoai { get; set; } = string.Empty;
    public string TenTheLoai { get; set; } = string.Empty;
    public int SoPhim { get; set; }
}

public class AdminMovieItemDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string? TenGoc { get; set; }
    public string PhanLoaiTuoi { get; set; } = "T13";
    public int ThoiLuongPhut { get; set; } = 120;
    public DateOnly? NgayKhoiChieu { get; set; }
    public string NgonNguChinh { get; set; } = "Tiếng Anh - Phụ đề Việt";
    public string? MoTaNoiDung { get; set; }
    public string? DuongDanPoster { get; set; }
    public string? DuongDanBanner { get; set; }
    public string? DuongDanTrailer { get; set; }
    public decimal DiemDanhGiaTB { get; set; } = 8.0m;
    public int TyLeKhuyenNghi { get; set; } = 85;
    public string TrangThaiChieu { get; set; } = "DANG_CHIEU";
    public List<int> TheLoaiIds { get; set; } = new();
    public List<string> TenTheLoais { get; set; } = new();
    public int SoSuatChieu { get; set; }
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
    public string NgonNguChieu { get; set; } = "Phụ đề Việt";
    public decimal GiaVeCoBan { get; set; } = 95000m;
    public string? GhiChu { get; set; }
    public string TrangThai { get; set; } = "MO_BAN";
    public int SoVeDaDat { get; set; }
}

public class AdminMoviesPageViewModel
{
    public List<AdminMovieItemDto> Movies { get; set; } = new();
    public List<AdminGenreItemDto> Genres { get; set; } = new();
    public AdminMovieItemDto? EditingMovie { get; set; }
    public AdminGenreItemDto? EditingGenre { get; set; }
    public string? Search { get; set; }
    public string? Status { get; set; }
    public string? ApiError { get; set; }
}

public class AdminCinemasPageViewModel
{
    public List<AdminAreaDto> Areas { get; set; } = new();
    public List<AdminFormatDto> Formats { get; set; } = new();
    public List<AdminCinemaItemDto> Cinemas { get; set; } = new();
    public List<AdminScreeningRoomItemDto> Rooms { get; set; } = new();
    public List<AdminShowtimeItemDto> Showtimes { get; set; } = new();
    public List<AdminMovieItemDto> Movies { get; set; } = new();

    public AdminCinemaItemDto? EditingCinema { get; set; }
    public AdminScreeningRoomItemDto? EditingRoom { get; set; }
    public AdminShowtimeItemDto? EditingShowtime { get; set; }

    public int? FilterCinemaId { get; set; }
    public int? FilterMovieId { get; set; }
    public string? FilterDate { get; set; }
    public string? ApiError { get; set; }
}