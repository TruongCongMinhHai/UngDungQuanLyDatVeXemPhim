using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace CineNow.WebAPI.Models;

[Table("NguoiDung")]
public class NguoiDung
{
    [Key]
    [Column("maNguoiDung")]
    public int MaNguoiDung { get; set; }

    [Required, MaxLength(20)]
    [Column("maDinhDanh")]
    public string MaDinhDanh { get; set; } = string.Empty;

    [Required, MaxLength(100)]
    [Column("hoTen")]
    public string HoTen { get; set; } = string.Empty;

    [Required, MaxLength(15)]
    [Column("soDienThoai")]
    public string SoDienThoai { get; set; } = string.Empty;

    [Required, MaxLength(150)]
    [Column("email")]
    public string Email { get; set; } = string.Empty;

    [Required, MaxLength(255)]
    [Column("matKhauHash")]
    public string MatKhauHash { get; set; } = string.Empty;

    [Required, MaxLength(20)]
    [Column("vaiTro")]
    public string VaiTro { get; set; } = "CUSTOMER";

    [MaxLength(50)]
    [Column("tenTaiKhoan")]
    public string? TenTaiKhoan { get; set; }

    [MaxLength(500)]
    [Column("anhDaiDien")]
    public string? AnhDaiDien { get; set; }

    [Column("ngaySinh", TypeName = "date")]
    public DateOnly? NgaySinh { get; set; }

    [MaxLength(20)]
    [Column("mssv")]
    public string? Mssv { get; set; }

    [MaxLength(300)]
    [Column("tieuSu")]
    public string? TieuSu { get; set; }

    [Column("diemCinePoint")]
    public int DiemCinePoint { get; set; }

    [Column("tongChiTieu", TypeName = "decimal(18,0)")]
    public decimal TongChiTieu { get; set; }

    [Column("maHang_no")]
    public int MaHangNo { get; set; }

    [Column("daXacMinhEmail")]
    public bool DaXacMinhEmail { get; set; }

    [Column("trangThaiHoatDong")]
    public bool TrangThaiHoatDong { get; set; } = true;

    [Column("ngayTao")]
    public DateTime NgayTao { get; set; }

    [ForeignKey(nameof(MaHangNo))]
    public HangThanhVien HangThanhVien { get; set; } = null!;

    public HoSoSoThich? HoSoSoThich { get; set; }
    public ICollection<MaXacMinhOTP> MaXacMinhOTPs { get; set; } = new List<MaXacMinhOTP>();
    public ICollection<PhienDangNhap> PhienDangNhaps { get; set; } = new List<PhienDangNhap>();
    public ICollection<ThongBao> ThongBaos { get; set; } = new List<ThongBao>();
    public ICollection<SoThichTheLoai> SoThichTheLoais { get; set; } = new List<SoThichTheLoai>();
    public ICollection<NhacNhoPhim> NhacNhoPhims { get; set; } = new List<NhacNhoPhim>();
    public ICollection<DanhGiaPhim> DanhGiaPhims { get; set; } = new List<DanhGiaPhim>();
    public ICollection<DanhSachXemChung> DanhSachXemChungs { get; set; } = new List<DanhSachXemChung>();
    public ICollection<GiuGheTam> GiuGheTams { get; set; } = new List<GiuGheTam>();
    public ICollection<DonDatVe> DonDatVes { get; set; } = new List<DonDatVe>();
    public ICollection<LichSuDiem> LichSuDiems { get; set; } = new List<LichSuDiem>();
    public ICollection<ChiaTienVeNhom> ChiaTienVeNhoms { get; set; } = new List<ChiaTienVeNhom>();
    public ICollection<PhongXemChung> PhongXemChungsLamTruongPhong { get; set; } = new List<PhongXemChung>();
    public ICollection<ThanhVienPhong> ThanhVienPhongs { get; set; } = new List<ThanhVienPhong>();
}

[Table("MaXacMinhOTP")]
public class MaXacMinhOTP
{
    [Key]
    [Column("maOTP")]
    public long MaOTP { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Required, MaxLength(6)]
    [Column("maCode", TypeName = "char(6)")]
    public string MaCode { get; set; } = string.Empty;

    [Required, MaxLength(30)]
    [Column("mucDich")]
    public string MucDich { get; set; } = string.Empty;

    [Column("soLanThuSai")]
    public int SoLanThuSai { get; set; }

    [Column("thoiGianHetHan")]
    public DateTime ThoiGianHetHan { get; set; }

    [Column("daSuDung")]
    public bool DaSuDung { get; set; }

    [Column("ngayTao")]
    public DateTime NgayTao { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;
}

[Table("PhienDangNhap")]
public class PhienDangNhap
{
    [Key]
    [Column("maPhien")]
    public long MaPhien { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Required, MaxLength(255)]
    [Column("refreshTokenHash")]
    public string RefreshTokenHash { get; set; } = string.Empty;

    [MaxLength(500)]
    [Column("fcmToken")]
    public string? FcmToken { get; set; }

    [MaxLength(100)]
    [Column("tenThietBi")]
    public string? TenThietBi { get; set; }

    [Column("thoiGianHetHan")]
    public DateTime ThoiGianHetHan { get; set; }

    [Column("daThuHoi")]
    public bool DaThuHoi { get; set; }

    [Column("ngayTao")]
    public DateTime NgayTao { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;
}

[Table("ThongBao")]
public class ThongBao
{
    [Key]
    [Column("maThongBao")]
    public long MaThongBao { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Required, MaxLength(150)]
    [Column("tieuDe")]
    public string TieuDe { get; set; } = string.Empty;

    [Required, MaxLength(500)]
    [Column("noiDung")]
    public string NoiDung { get; set; } = string.Empty;

    [Required, MaxLength(30)]
    [Column("loaiThongBao")]
    public string LoaiThongBao { get; set; } = string.Empty;

    [MaxLength(255)]
    [Column("duLieuLienKet")]
    public string? DuLieuLienKet { get; set; }

    [Column("daDoc")]
    public bool DaDoc { get; set; }

    [Column("ngayTao")]
    public DateTime NgayTao { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;
}

[Table("LichSuDiem")]
public class LichSuDiem
{
    [Key]
    [Column("maLichSuDiem")]
    public long MaLichSuDiem { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maDonDatVe_no")]
    public int? MaDonDatVeNo { get; set; }

    [Column("soDiemThayDoi")]
    public int SoDiemThayDoi { get; set; }

    [Required, MaxLength(200)]
    [Column("lyDo")]
    public string LyDo { get; set; } = string.Empty;

    [Column("ngayGiaoDich")]
    public DateTime NgayGiaoDich { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;

    [ForeignKey(nameof(MaDonDatVeNo))]
    public DonDatVe? DonDatVe { get; set; }
}

