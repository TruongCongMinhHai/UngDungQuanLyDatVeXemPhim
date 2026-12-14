namespace CineNow.WebAPI.DTOs.Catalog;

public class GenreDto
{
    public int MaTheLoai { get; set; }
    public string MaCodeTheLoai { get; set; } = string.Empty;
    public string TenTheLoai { get; set; } = string.Empty;
}

public class MovieListItemDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string? TenGoc { get; set; }
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public int ThoiLuongPhut { get; set; }
    public DateOnly? NgayKhoiChieu { get; set; }
    public string NgonNguChinh { get; set; } = string.Empty;
    public string? DuongDanPoster { get; set; }
    public decimal DiemDanhGiaTB { get; set; }
    public int TyLeKhuyenNghi { get; set; }
    public string TrangThaiChieu { get; set; } = string.Empty;
    public List<string> TheLoais { get; set; } = new();
    public List<string> DinhDangs { get; set; } = new();
    public bool DaBatNhacNho { get; set; }
}

public class MovieArtistDto
{
    public int MaNgheSi { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string? AnhDaiDien { get; set; }
    public string VaiTro { get; set; } = string.Empty;
}

public class MovieReviewDto
{
    public int MaDanhGia { get; set; }
    public string TenNguoiDung { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public decimal DiemSo { get; set; }
    public bool CoKhuyenNghi { get; set; }
    public string NoiDung { get; set; } = string.Empty;
    public DateTime NgayDanhGia { get; set; }
}

public class MovieDetailDto : MovieListItemDto
{
    public string? MoTaNoiDung { get; set; }
    public string? DuongDanBanner { get; set; }
    public string? DuongDanTrailer { get; set; }
    public decimal? GiaThapNhat { get; set; }
    public int TongLuotDanhGia { get; set; }
    public List<MovieArtistDto> NgheSis { get; set; } = new();
    public List<MovieReviewDto> DanhGias { get; set; } = new();
}

public class CinemaDto
{
    public int MaRapChieu { get; set; }
    public int MaKhuVuc { get; set; }
    public string TenKhuVuc { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public string TenNgan { get; set; } = string.Empty;
    public string? NhanBadge { get; set; }
    public string DiaChi { get; set; } = string.Empty;
    public string TrangThai { get; set; } = string.Empty;
}

public class RoomDto
{
    public int MaPhongChieu { get; set; }
    public int MaRapChieu { get; set; }
    public int MaDinhDang { get; set; }
    public string TenDinhDang { get; set; } = string.Empty;
    public decimal PhuThuDinhDang { get; set; }
    public string TenPhong { get; set; } = string.Empty;
    public string? Tang { get; set; }
    public string TrangThai { get; set; } = string.Empty;
}

public class ShowtimeDto
{
    public int MaSuatChieu { get; set; }
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public int MaRapChieu { get; set; }
    public string TenRap { get; set; } = string.Empty;
    public int MaPhongChieu { get; set; }
    public string TenPhong { get; set; } = string.Empty;
    public string TenDinhDang { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public TimeOnly? GioKetThuc { get; set; }
    public string NgonNguChieu { get; set; } = string.Empty;
    public decimal GiaVeCoBan { get; set; }
    public string? GhiChu { get; set; }
    public string TrangThai { get; set; } = string.Empty;
}