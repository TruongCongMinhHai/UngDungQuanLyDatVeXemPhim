namespace CineNow.WebAPI.DTOs.Tickets;

public class TicketListItemDto
{
    public int MaDonDatVe { get; set; }
    public string MaVeCode { get; set; } = string.Empty;
    public string TrangThaiVe { get; set; } = string.Empty;
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public string? DuongDanPoster { get; set; }
    public string TenRap { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TenDinhDang { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public List<string> DanhSachGhe { get; set; } = new();
    public decimal TongThanhToan { get; set; }
    public string? PhuongThucThanhToan { get; set; }
    public bool CoHoanTien { get; set; }
    public bool IsGroupTicket { get; set; }
    public string? TenPhongXemChung { get; set; }
    public DateTime NgayDat { get; set; }
    public DateTime? NgayHuy { get; set; }
}

public class TicketSeatDto
{
    public int MaGheNgoi { get; set; }
    public string KyHieuGhe { get; set; } = string.Empty;
    public string TenLoaiGhe { get; set; } = string.Empty;
    public decimal GiaVeApDung { get; set; }
    public string TrangThaiGheVe { get; set; } = string.Empty;
}

public class TicketComboDto
{
    public int MaCombo { get; set; }
    public string TenCombo { get; set; } = string.Empty;
    public int SoLuong { get; set; }
    public decimal DonGiaApDung { get; set; }
}

public class TicketPaymentDto
{
    public int MaThanhToan { get; set; }
    public string PhuongThuc { get; set; } = string.Empty;
    public decimal SoTien { get; set; }
    public string LoaiGiaoDich { get; set; } = string.Empty;
    public string TrangThai { get; set; } = string.Empty;
    public DateTime ThoiGianGiaoDich { get; set; }
}

public class TicketDetailDto
{
    public int MaDonDatVe { get; set; }
    public string MaVeCode { get; set; } = string.Empty;
    public string? MaQR { get; set; }
    public string TrangThaiVe { get; set; } = string.Empty;
    public DateTime NgayDat { get; set; }
    public DateTime? NgayHuy { get; set; }

    // Thông tin phim
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string? TenGoc { get; set; }
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public int ThoiLuongPhut { get; set; }
    public string? DuongDanPoster { get; set; }

    // Thông tin rạp & suất chiếu
    public string TenRap { get; set; } = string.Empty;
    public string DiaChiRap { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string? Tang { get; set; }
    public string TenDinhDang { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public string NgonNguChieu { get; set; } = string.Empty;

    // Chi tiết tiền & ưu đãi
    public decimal TongTienGoc { get; set; }
    public decimal TienGiamHang { get; set; }
    public decimal TienGiamVoucher { get; set; }
    public string? MaVoucher { get; set; }
    public decimal TongThanhToan { get; set; }

    // Vé nhóm CineTogether
    public bool IsGroupTicket { get; set; }
    public int? MaPhongXemChung { get; set; }
    public string? TenPhongXemChung { get; set; }
    public string? MaPinPhong { get; set; }

    public List<TicketSeatDto> DanhSachGhe { get; set; } = new();
    public List<TicketComboDto> DanhSachCombo { get; set; } = new();
    public List<TicketPaymentDto> LichSuThanhToan { get; set; } = new();
}