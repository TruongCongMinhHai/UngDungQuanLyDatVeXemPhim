namespace CineNow.WebAPI.DTOs.Home;

public class HomeAreaDto
{
    public int MaKhuVuc { get; set; }
    public string TenKhuVuc { get; set; } = string.Empty;
}

public class HomeCineMatchMovieDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string MoTaGoiY { get; set; } = string.Empty;
    public int DiemKhopPhanTram { get; set; }
    public decimal DiemDanhGiaTB { get; set; }
    public int ThoiLuongPhut { get; set; }
    public string DinhDangNoiBat { get; set; } = string.Empty;
    public decimal? GiaThapNhat { get; set; }
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public string? DuongDanPoster { get; set; }
    public bool NoiBat { get; set; }
}

public class HomeHotMovieDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public List<string> TheLoais { get; set; } = new();
    public int ThoiLuongPhut { get; set; }
    public decimal DiemDanhGiaTB { get; set; }
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public string? DuongDanPoster { get; set; }
}

public class HomeUpcomingMovieDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public List<string> TheLoais { get; set; } = new();
    public DateOnly? NgayKhoiChieu { get; set; }
    public string? DuongDanPoster { get; set; }
    public bool DaBatNhacNho { get; set; }
}

public class HomeResponseDto
{
    public int? SelectedKhuVucId { get; set; }
    public string SelectedKhuVucTen { get; set; } = "TP. Hồ Chí Minh";
    public List<HomeAreaDto> Areas { get; set; } = new();
    public int UnreadNotificationCount { get; set; }
    public List<HomeCineMatchMovieDto> CineMatchMovies { get; set; } = new();
    public List<HomeHotMovieDto> HotMovies { get; set; } = new();
    public List<HomeUpcomingMovieDto> UpcomingMovies { get; set; } = new();
}

public class ReminderStatusDto
{
    public int MaPhim { get; set; }
    public bool DaBatNhacNho { get; set; }
}
