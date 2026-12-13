using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace CineNow.WebAPI.Models;

[Table("GiuGheTam")]
public class GiuGheTam
{
    [Key]
    [Column("maGiuGhe")]
    public long MaGiuGhe { get; set; }

    [Column("maSuatChieu_no")]
    public int MaSuatChieuNo { get; set; }

    [Column("maGheNgoi_no")]
    public int MaGheNgoiNo { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maPhienGiu")]
    public Guid MaPhienGiu { get; set; }

    [Column("thoiGianTao", TypeName = "datetime2(0)")]
    public DateTime ThoiGianTao { get; set; }

    [Column("thoiGianHetHan", TypeName = "datetime2(0)")]
    public DateTime ThoiGianHetHan { get; set; }

    [ForeignKey(nameof(MaSuatChieuNo))]
    public SuatChieu SuatChieu { get; set; } = null!;

    [ForeignKey(nameof(MaGheNgoiNo))]
    public GheNgoi GheNgoi { get; set; } = null!;

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;
}

[Table("DonDatVe")]
public class DonDatVe
{
    [Key]
    [Column("maDonDatVe")]
    public int MaDonDatVe { get; set; }

    [Required, MaxLength(30)]
    [Column("maVeCode")]
    public string MaVeCode { get; set; } = string.Empty;

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maSuatChieu_no")]
    public int MaSuatChieuNo { get; set; }

    [Column("maPhongXemChung_no")]
    public int? MaPhongXemChungNo { get; set; }

    [Column("maKhuyenMai_no")]
    public int? MaKhuyenMaiNo { get; set; }

    [Column("tongTienGoc", TypeName = "decimal(18,0)")]
    public decimal TongTienGoc { get; set; }

    [Column("tienGiamHang", TypeName = "decimal(18,0)")]
    public decimal TienGiamHang { get; set; }

    [Column("tienGiamVoucher", TypeName = "decimal(18,0)")]
    public decimal TienGiamVoucher { get; set; }

    [Column("tongThanhToan", TypeName = "decimal(18,0)")]
    public decimal TongThanhToan { get; set; }

    [MaxLength(255)]
    [Column("maQR")]
    public string? MaQR { get; set; }

    [Required, MaxLength(20)]
    [Column("trangThaiVe")]
    public string TrangThaiVe { get; set; } = "CHO_THANH_TOAN";

    [Column("ngayDat")]
    public DateTime NgayDat { get; set; }

    [Column("thoiGianHetHan")]
    public DateTime? ThoiGianHetHan { get; set; }

    [Column("ngayHuy")]
    public DateTime? NgayHuy { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;

    [ForeignKey(nameof(MaSuatChieuNo))]
    public SuatChieu SuatChieu { get; set; } = null!;

    [ForeignKey(nameof(MaPhongXemChungNo))]
    public PhongXemChung? PhongXemChung { get; set; }

    [ForeignKey(nameof(MaKhuyenMaiNo))]
    public KhuyenMai? KhuyenMai { get; set; }

    public ICollection<ChiTietVeGhe> ChiTietVeGhes { get; set; } = new List<ChiTietVeGhe>();
    public ICollection<ChiTietDatCombo> ChiTietDatCombos { get; set; } = new List<ChiTietDatCombo>();
    public ICollection<ThanhToan> ThanhToans { get; set; } = new List<ThanhToan>();
    public ICollection<ChiaTienVeNhom> ChiaTienVeNhoms { get; set; } = new List<ChiaTienVeNhom>();
    public ICollection<LichSuDiem> LichSuDiems { get; set; } = new List<LichSuDiem>();
}

[Table("ChiTietVeGhe")]
public class ChiTietVeGhe
{
    [Key]
    [Column("maChiTietVeGhe")]
    public int MaChiTietVeGhe { get; set; }

    [Column("maDonDatVe_no")]
    public int MaDonDatVeNo { get; set; }

    [Column("maGheNgoi_no")]
    public int MaGheNgoiNo { get; set; }

    [Column("giaVeApDung", TypeName = "decimal(18,0)")]
    public decimal GiaVeApDung { get; set; }

    [Required, MaxLength(20)]
    [Column("trangThaiGheVe")]
    public string TrangThaiGheVe { get; set; } = "DA_DAT";

    [ForeignKey(nameof(MaDonDatVeNo))]
    public DonDatVe DonDatVe { get; set; } = null!;

    [ForeignKey(nameof(MaGheNgoiNo))]
    public GheNgoi GheNgoi { get; set; } = null!;
}

[Table("ChiTietDatCombo")]
public class ChiTietDatCombo
{
    [Key]
    [Column("maChiTietCombo")]
    public int MaChiTietCombo { get; set; }

    [Column("maDonDatVe_no")]
    public int MaDonDatVeNo { get; set; }

    [Column("maCombo_no")]
    public int MaComboNo { get; set; }

    [Column("soLuong")]
    public int SoLuong { get; set; }

    [Column("donGiaApDung", TypeName = "decimal(18,0)")]
    public decimal DonGiaApDung { get; set; }

    [ForeignKey(nameof(MaDonDatVeNo))]
    public DonDatVe DonDatVe { get; set; } = null!;

    [ForeignKey(nameof(MaComboNo))]
    public ComboBapNuoc ComboBapNuoc { get; set; } = null!;
}

[Table("ThanhToan")]
public class ThanhToan
{
    [Key]
    [Column("maThanhToan")]
    public int MaThanhToan { get; set; }

    [Column("maDonDatVe_no")]
    public int MaDonDatVeNo { get; set; }

    [Required, MaxLength(30)]
    [Column("phuongThuc")]
    public string PhuongThuc { get; set; } = string.Empty;

    [Column("soTien", TypeName = "decimal(18,0)")]
    public decimal SoTien { get; set; }

    [MaxLength(100)]
    [Column("maGiaoDichDoiTac")]
    public string? MaGiaoDichDoiTac { get; set; }

    [Required, MaxLength(20)]
    [Column("loaiGiaoDich")]
    public string LoaiGiaoDich { get; set; } = "THANH_TOAN";

    [Required, MaxLength(20)]
    [Column("trangThai")]
    public string TrangThai { get; set; } = string.Empty;

    [Column("thoiGianGiaoDich")]
    public DateTime ThoiGianGiaoDich { get; set; }

    [ForeignKey(nameof(MaDonDatVeNo))]
    public DonDatVe DonDatVe { get; set; } = null!;
}

[Table("ChiaTienVeNhom")]
public class ChiaTienVeNhom
{
    [Key]
    [Column("maChiaTien")]
    public int MaChiaTien { get; set; }

    [Column("maDonDatVe_no")]
    public int MaDonDatVeNo { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("soTienPhaiTra", TypeName = "decimal(18,0)")]
    public decimal SoTienPhaiTra { get; set; }

    [MaxLength(30)]
    [Column("phuongThucVi")]
    public string? PhuongThucVi { get; set; }

    [MaxLength(100)]
    [Column("maGiaoDichDoiTac")]
    public string? MaGiaoDichDoiTac { get; set; }

    [Required, MaxLength(20)]
    [Column("trangThaiTra")]
    public string TrangThaiTra { get; set; } = "CHO_THANH_TOAN";

    [Column("thoiGianThanhToan")]
    public DateTime? ThoiGianThanhToan { get; set; }

    [ForeignKey(nameof(MaDonDatVeNo))]
    public DonDatVe DonDatVe { get; set; } = null!;

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;
}

