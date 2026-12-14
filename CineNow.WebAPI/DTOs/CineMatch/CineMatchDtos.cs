using System.ComponentModel.DataAnnotations;

namespace CineNow.WebAPI.DTOs.CineMatch;

public class CineMatchPreferencesDto
{
    public bool HasSaved { get; set; }
    public List<string> GenreCodes { get; set; } = new();
    public string? MoodCode { get; set; }
    public string? GroupCode { get; set; }
}

public class SaveCineMatchPreferencesRequest
{
    [Required, MinLength(1), MaxLength(3)]
    public List<string> GenreCodes { get; set; } = new();

    [Required]
    public string MoodCode { get; set; } = string.Empty;

    [Required]
    public string GroupCode { get; set; } = string.Empty;
}

public class CineMatchRecommendRequest
{
    public List<string> GenreCodes { get; set; } = new();
    public string? MoodCode { get; set; }
    public string? GroupCode { get; set; }
}

public class CineMatchReasonDto
{
    public string Title { get; set; } = string.Empty;
    public string Detail { get; set; } = string.Empty;
}

public class CineMatchMovieResultDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string? TenGoc { get; set; }
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public int ThoiLuongPhut { get; set; }
    public decimal DiemDanhGiaTB { get; set; }
    public string? DuongDanPoster { get; set; }
    public string TheLoaiHienThi { get; set; } = string.Empty;
    public string Tag { get; set; } = string.Empty;
    public int Percent { get; set; }
    public List<CineMatchReasonDto> Reasons { get; set; } = new();
}

public class CineMatchRecommendResponseDto
{
    public string Summary { get; set; } = string.Empty;
    public string? GenreNotice { get; set; }
    public List<CineMatchMovieResultDto> Results { get; set; } = new();
}