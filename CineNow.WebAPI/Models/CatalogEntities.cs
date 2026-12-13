using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace CineNow.WebAPI.Models;

[Table("HangThanhVien")]
public class HangThanhVien
{
    [Key]
    [Column("maHang")]
    public int MaHang { get; set; }

    [Required, MaxLength(30)]
    [Column("tenHang")]
    public string TenHang { get; set; } = string.Empty;

    [Column("diemToiThieu")]
    public int DiemToiThieu { get; set; }

    [Column("chiTieuToiThieu", TypeName = "decimal(18,0)")]
    public decimal ChiTieuToiThieu { get; set; }

    [Column("tyLeGiamGia", TypeName = "decimal(5,2)")]
    public decimal TyLeGiamGia { get; set; }

    [MaxLength(255)]
    [Column("moTaQuyenLoi")]
    public string? MoTaQuyenLoi { get; set; }

    public ICollection<NguoiDung> NguoiDungs { get; set; } = new List<NguoiDung>();
    public ICollection<KhuyenMai> KhuyenMais { get; set; } = new List<KhuyenMai>();
}

[Table("Phim")]
public class Phim
{
    [Key]
    [Column("maPhim")]
    public int MaPhim { get; set; }

    [Required, MaxLength(200)]
    [Column("tenPhim")]
    public string TenPhim { get; set; } = string.Empty;

    [MaxLength(200)]
    [Column("tenGoc")]
    public string? TenGoc { get; set; }

    [Required, MaxLength(10)]
    [Column("phanLoaiTuoi")]
    public string PhanLoaiTuoi { get; set; } = string.Empty;

    [Column("thoiLuongPhut")]
    public int ThoiLuongPhut { get; set; }

    [Column("ngayKhoiChieu", TypeName = "date")]
    public DateOnly? NgayKhoiChieu { get; set; }

    [Required, MaxLength(50)]
    [Column("ngonNguChinh")]
    public string NgonNguChinh { get; set; } = string.Empty;

    [Column("moTaNoiDung")]
    public string? MoTaNoiDung { get; set; }

    [MaxLength(500)]
    [Column("duongDanPoster")]
    public string? DuongDanPoster { get; set; }

    [MaxLength(500)]
    [Column("duongDanBanner")]
    public string? DuongDanBanner { get; set; }

    [MaxLength(500)]
    [Column("duongDanTrailer")]
    public string? DuongDanTrailer { get; set; }

    [Column("diemDanhGiaTB", TypeName = "decimal(3,1)")]
    public decimal DiemDanhGiaTB { get; set; }

    [Column("tyLeKhuyenNghi")]
    public int TyLeKhuyenNghi { get; set; }

    [Required, MaxLength(20)]
    [Column("trangThaiChieu")]
    public string TrangThaiChieu { get; set; } = "DANG_CHIEU";

    public ICollection<PhimTheLoai> PhimTheLoais { get; set; } = new List<PhimTheLoai>();
    public ICollection<PhimNgheSi> PhimNgheSis { get; set; } = new List<PhimNgheSi>();
    public ICollection<PhimTamTrang> PhimTamTrangs { get; set; } = new List<PhimTamTrang>();
    public ICollection<PhimQuyMoNhom> PhimQuyMoNhoms { get; set; } = new List<PhimQuyMoNhom>();
    public ICollection<SuatChieu> SuatChieus { get; set; } = new List<SuatChieu>();
    public ICollection<DanhGiaPhim> DanhGiaPhims { get; set; } = new List<DanhGiaPhim>();
    public ICollection<NhacNhoPhim> NhacNhoPhims { get; set; } = new List<NhacNhoPhim>();
    public ICollection<DanhSachXemChung> DanhSachXemChungs { get; set; } = new List<DanhSachXemChung>();
    public ICollection<PhimDeCuPhong> PhimDeCuPhongs { get; set; } = new List<PhimDeCuPhong>();
}

[Table("TheLoai")]
public class TheLoai
{
    [Key]
    [Column("maTheLoai")]
    public int MaTheLoai { get; set; }

    [Required, MaxLength(30)]
    [Column("maCodeTheLoai")]
    public string MaCodeTheLoai { get; set; } = string.Empty;

    [Required, MaxLength(100)]
    [Column("tenTheLoai")]
    public string TenTheLoai { get; set; } = string.Empty;

    public ICollection<PhimTheLoai> PhimTheLoais { get; set; } = new List<PhimTheLoai>();
    public ICollection<SoThichTheLoai> SoThichTheLoais { get; set; } = new List<SoThichTheLoai>();
}

[Table("NgheSi")]
public class NgheSi
{
    [Key]
    [Column("maNgheSi")]
    public int MaNgheSi { get; set; }

    [Required, MaxLength(100)]
    [Column("hoTen")]
    public string HoTen { get; set; } = string.Empty;

    [MaxLength(500)]
    [Column("anhDaiDien")]
    public string? AnhDaiDien { get; set; }

    public ICollection<PhimNgheSi> PhimNgheSis { get; set; } = new List<PhimNgheSi>();
}

[Table("TamTrang")]
public class TamTrang
{
    [Key]
    [Column("maTamTrang")]
    public int MaTamTrang { get; set; }

    [Required, MaxLength(30)]
    [Column("maCodeTamTrang")]
    public string MaCodeTamTrang { get; set; } = string.Empty;

    [Required, MaxLength(100)]
    [Column("tenTamTrang")]
    public string TenTamTrang { get; set; } = string.Empty;

    [MaxLength(150)]
    [Column("moTa")]
    public string? MoTa { get; set; }

    public ICollection<PhimTamTrang> PhimTamTrangs { get; set; } = new List<PhimTamTrang>();
    public ICollection<HoSoSoThich> HoSoSoThiches { get; set; } = new List<HoSoSoThich>();
}

[Table("QuyMoNhom")]
public class QuyMoNhom
{
    [Key]
    [Column("maQuyMo")]
    public int MaQuyMo { get; set; }

    [Required, MaxLength(30)]
    [Column("maCodeQuyMo")]
    public string MaCodeQuyMo { get; set; } = string.Empty;

    [Required, MaxLength(100)]
    [Column("tenQuyMo")]
    public string TenQuyMo { get; set; } = string.Empty;

    [MaxLength(150)]
    [Column("moTa")]
    public string? MoTa { get; set; }

    public ICollection<PhimQuyMoNhom> PhimQuyMoNhoms { get; set; } = new List<PhimQuyMoNhom>();
    public ICollection<HoSoSoThich> HoSoSoThiches { get; set; } = new List<HoSoSoThich>();
}

[Table("KhuVuc")]
public class KhuVuc
{
    [Key]
    [Column("maKhuVuc")]
    public int MaKhuVuc { get; set; }

    [Required, MaxLength(100)]
    [Column("tenKhuVuc")]
    public string TenKhuVuc { get; set; } = string.Empty;

    public ICollection<RapChieu> RapChieus { get; set; } = new List<RapChieu>();
}

[Table("DinhDangChieu")]
public class DinhDangChieu
{
    [Key]
    [Column("maDinhDang")]
    public int MaDinhDang { get; set; }

    [Required, MaxLength(50)]
    [Column("tenDinhDang")]
    public string TenDinhDang { get; set; } = string.Empty;

    [Column("phuThuDinhDang", TypeName = "decimal(18,0)")]
    public decimal PhuThuDinhDang { get; set; }

    public ICollection<PhongChieu> PhongChieus { get; set; } = new List<PhongChieu>();
}

[Table("LoaiGhe")]
public class LoaiGhe
{
    [Key]
    [Column("maLoaiGhe")]
    public int MaLoaiGhe { get; set; }

    [Required, MaxLength(50)]
    [Column("tenLoaiGhe")]
    public string TenLoaiGhe { get; set; } = string.Empty;

    [Column("phuThuGhe", TypeName = "decimal(18,0)")]
    public decimal PhuThuGhe { get; set; }

    public ICollection<GheNgoi> GheNgois { get; set; } = new List<GheNgoi>();
}

[Table("ComboBapNuoc")]
public class ComboBapNuoc
{
    [Key]
    [Column("maCombo")]
    public int MaCombo { get; set; }

    [Required, MaxLength(120)]
    [Column("tenCombo")]
    public string TenCombo { get; set; } = string.Empty;

    [MaxLength(255)]
    [Column("moTa")]
    public string? MoTa { get; set; }

    [MaxLength(500)]
    [Column("hinhAnh")]
    public string? HinhAnh { get; set; }

    [Column("donGia", TypeName = "decimal(18,0)")]
    public decimal DonGia { get; set; }

    [Column("trangThaiBan")]
    public bool TrangThaiBan { get; set; } = true;

    public ICollection<ChiTietDatCombo> ChiTietDatCombos { get; set; } = new List<ChiTietDatCombo>();
}

[Table("KhuyenMai")]
public class KhuyenMai
{
    [Key]
    [Column("maKhuyenMai")]
    public int MaKhuyenMai { get; set; }

    [Required, MaxLength(30)]
    [Column("maVoucher")]
    public string MaVoucher { get; set; } = string.Empty;

    [Required, MaxLength(150)]
    [Column("tieuDe")]
    public string TieuDe { get; set; } = string.Empty;

    [MaxLength(300)]
    [Column("moTa")]
    public string? MoTa { get; set; }

    [Required, MaxLength(20)]
    [Column("loaiGiam")]
    public string LoaiGiam { get; set; } = string.Empty;

    [Column("giaTriGiam", TypeName = "decimal(18,2)")]
    public decimal GiaTriGiam { get; set; }

    [Column("giamToiDa", TypeName = "decimal(18,0)")]
    public decimal? GiamToiDa { get; set; }

    [Column("donToiThieu", TypeName = "decimal(18,0)")]
    public decimal DonToiThieu { get; set; }

    [Column("gioiHanMoiUser")]
    public int GioiHanMoiUser { get; set; } = 1;

    [Column("maHang_no")]
    public int? MaHangNo { get; set; }

    [Column("ngayBatDau", TypeName = "date")]
    public DateOnly NgayBatDau { get; set; }

    [Column("ngayHetHan", TypeName = "date")]
    public DateOnly NgayHetHan { get; set; }

    [Column("soLuotDaDung")]
    public int SoLuotDaDung { get; set; }

    [Column("soLuotToiDa")]
    public int SoLuotToiDa { get; set; }

    [Column("trangThai")]
    public bool TrangThai { get; set; } = true;

    [ForeignKey(nameof(MaHangNo))]
    public HangThanhVien? HangThanhVien { get; set; }

    public ICollection<DonDatVe> DonDatVes { get; set; } = new List<DonDatVe>();
}

[Table("PhimTheLoai")]
public class PhimTheLoai
{
    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [Column("maTheLoai_no")]
    public int MaTheLoaiNo { get; set; }

    [ForeignKey(nameof(MaPhimNo))]
    public Phim Phim { get; set; } = null!;

    [ForeignKey(nameof(MaTheLoaiNo))]
    public TheLoai TheLoai { get; set; } = null!;
}

[Table("PhimNgheSi")]
public class PhimNgheSi
{
    [Key]
    [Column("maPhimNgheSi")]
    public int MaPhimNgheSi { get; set; }

    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [Column("maNgheSi_no")]
    public int MaNgheSiNo { get; set; }

    [Required, MaxLength(100)]
    [Column("vaiTro")]
    public string VaiTro { get; set; } = string.Empty;

    [ForeignKey(nameof(MaPhimNo))]
    public Phim Phim { get; set; } = null!;

    [ForeignKey(nameof(MaNgheSiNo))]
    public NgheSi NgheSi { get; set; } = null!;
}

[Table("PhimTamTrang")]
public class PhimTamTrang
{
    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [Column("maTamTrang_no")]
    public int MaTamTrangNo { get; set; }

    [ForeignKey(nameof(MaPhimNo))]
    public Phim Phim { get; set; } = null!;

    [ForeignKey(nameof(MaTamTrangNo))]
    public TamTrang TamTrang { get; set; } = null!;
}

[Table("PhimQuyMoNhom")]
public class PhimQuyMoNhom
{
    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [Column("maQuyMo_no")]
    public int MaQuyMoNo { get; set; }

    [ForeignKey(nameof(MaPhimNo))]
    public Phim Phim { get; set; } = null!;

    [ForeignKey(nameof(MaQuyMoNo))]
    public QuyMoNhom QuyMoNhom { get; set; } = null!;
}

