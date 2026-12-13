using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace CineNow.WebAPI.Models;

[Table("RapChieu")]
public class RapChieu
{
    [Key]
    [Column("maRapChieu")]
    public int MaRapChieu { get; set; }

    [Column("maKhuVuc_no")]
    public int MaKhuVucNo { get; set; }

    [Required, MaxLength(150)]
    [Column("tenRap")]
    public string TenRap { get; set; } = string.Empty;

    [Required, MaxLength(80)]
    [Column("tenNgan")]
    public string TenNgan { get; set; } = string.Empty;

    [MaxLength(20)]
    [Column("nhanBadge")]
    public string? NhanBadge { get; set; }

    [Required, MaxLength(255)]
    [Column("diaChi")]
    public string DiaChi { get; set; } = string.Empty;

    [Required, MaxLength(20)]
    [Column("trangThai")]
    public string TrangThai { get; set; } = "HOAT_DONG";

    [ForeignKey(nameof(MaKhuVucNo))]
    public KhuVuc KhuVuc { get; set; } = null!;

    public ICollection<PhongChieu> PhongChieus { get; set; } = new List<PhongChieu>();
    public ICollection<DanhGiaPhim> DanhGiaPhims { get; set; } = new List<DanhGiaPhim>();
    public ICollection<PhongXemChung> PhongXemChungs { get; set; } = new List<PhongXemChung>();
}

[Table("PhongChieu")]
public class PhongChieu
{
    [Key]
    [Column("maPhongChieu")]
    public int MaPhongChieu { get; set; }

    [Column("maRapChieu_no")]
    public int MaRapChieuNo { get; set; }

    [Column("maDinhDang_no")]
    public int MaDinhDangNo { get; set; }

    [Required, MaxLength(50)]
    [Column("tenPhong")]
    public string TenPhong { get; set; } = string.Empty;

    [MaxLength(30)]
    [Column("tang")]
    public string? Tang { get; set; }

    [Required, MaxLength(20)]
    [Column("trangThai")]
    public string TrangThai { get; set; } = "HOAT_DONG";

    [ForeignKey(nameof(MaRapChieuNo))]
    public RapChieu RapChieu { get; set; } = null!;

    [ForeignKey(nameof(MaDinhDangNo))]
    public DinhDangChieu DinhDangChieu { get; set; } = null!;

    public ICollection<GheNgoi> GheNgois { get; set; } = new List<GheNgoi>();
    public ICollection<SuatChieu> SuatChieus { get; set; } = new List<SuatChieu>();
}

[Table("GheNgoi")]
public class GheNgoi
{
    [Key]
    [Column("maGheNgoi")]
    public int MaGheNgoi { get; set; }

    [Column("maPhongChieu_no")]
    public int MaPhongChieuNo { get; set; }

    [Column("maLoaiGhe_no")]
    public int MaLoaiGheNo { get; set; }

    [Required, MaxLength(10)]
    [Column("kyHieuGhe")]
    public string KyHieuGhe { get; set; } = string.Empty;

    [Required, MaxLength(2)]
    [Column("hangGhe")]
    public string HangGhe { get; set; } = string.Empty;

    [Column("soGhe")]
    public int SoGhe { get; set; }

    [Column("toaDoX")]
    public int ToaDoX { get; set; }

    [Column("toaDoY")]
    public int ToaDoY { get; set; }

    [Required, MaxLength(20)]
    [Column("khuVucGhe")]
    public string KhuVucGhe { get; set; } = string.Empty;

    [Column("nhomLienKe")]
    public int NhomLienKe { get; set; } = 1;

    [Required, MaxLength(20)]
    [Column("trangThaiVatLy")]
    public string TrangThaiVatLy { get; set; } = "KHA_DUNG";

    [ForeignKey(nameof(MaPhongChieuNo))]
    public PhongChieu PhongChieu { get; set; } = null!;

    [ForeignKey(nameof(MaLoaiGheNo))]
    public LoaiGhe LoaiGhe { get; set; } = null!;

    public ICollection<GiuGheTam> GiuGheTams { get; set; } = new List<GiuGheTam>();
    public ICollection<ChiTietVeGhe> ChiTietVeGhes { get; set; } = new List<ChiTietVeGhe>();
}

[Table("SuatChieu")]
public class SuatChieu
{
    [Key]
    [Column("maSuatChieu")]
    public int MaSuatChieu { get; set; }

    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [Column("maPhongChieu_no")]
    public int MaPhongChieuNo { get; set; }

    [Column("ngayChieu", TypeName = "date")]
    public DateOnly NgayChieu { get; set; }

    [Column("gioBatDau", TypeName = "time(0)")]
    public TimeOnly GioBatDau { get; set; }

    [Column("gioKetThuc", TypeName = "time(0)")]
    public TimeOnly? GioKetThuc { get; set; }

    [Required, MaxLength(50)]
    [Column("ngonNguChieu")]
    public string NgonNguChieu { get; set; } = string.Empty;

    [Column("giaVeCoBan", TypeName = "decimal(18,0)")]
    public decimal GiaVeCoBan { get; set; }

    [MaxLength(50)]
    [Column("ghiChu")]
    public string? GhiChu { get; set; }

    [Required, MaxLength(20)]
    [Column("trangThai")]
    public string TrangThai { get; set; } = "MO_BAN";

    [ForeignKey(nameof(MaPhimNo))]
    public Phim Phim { get; set; } = null!;

    [ForeignKey(nameof(MaPhongChieuNo))]
    public PhongChieu PhongChieu { get; set; } = null!;

    public ICollection<GiuGheTam> GiuGheTams { get; set; } = new List<GiuGheTam>();
    public ICollection<DonDatVe> DonDatVes { get; set; } = new List<DonDatVe>();
}

public class GheDaDatTheoSuatView
{
    [Column("maSuatChieu_no")]
    public int MaSuatChieuNo { get; set; }

    [Column("maGheNgoi_no")]
    public int MaGheNgoiNo { get; set; }

    [Column("maChiTietVeGhe")]
    public int MaChiTietVeGhe { get; set; }
}

