using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace CineNow.WebAPI.Models;

[Table("PhongXemChung")]
public class PhongXemChung
{
    [Key]
    [Column("maPhongXemChung")]
    public int MaPhongXemChung { get; set; }

    [Required, MaxLength(15)]
    [Column("maPinPhong")]
    public string MaPinPhong { get; set; } = string.Empty;

    [Required, MaxLength(120)]
    [Column("tenPhong")]
    public string TenPhong { get; set; } = string.Empty;

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maRapChieu_no")]
    public int? MaRapChieuNo { get; set; }

    [Column("thoiGianDuKien", TypeName = "datetime2(0)")]
    public DateTime ThoiGianDuKien { get; set; }

    [Column("soThanhVienToiDa")]
    public int SoThanhVienToiDa { get; set; }

    [Column("tuDongChiaTien")]
    public bool TuDongChiaTien { get; set; } = true;

    [Column("maPhim_no")]
    public int? MaPhimNo { get; set; }

    [Required, MaxLength(20)]
    [Column("trangThaiPhong")]
    public string TrangThaiPhong { get; set; } = "DANG_BINH_CHON";

    [Column("ngayTao")]
    public DateTime NgayTao { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung TruongPhong { get; set; } = null!;

    [ForeignKey(nameof(MaRapChieuNo))]
    public RapChieu? RapChieu { get; set; }

    [ForeignKey(nameof(MaPhimNo))]
    public Phim? PhimChot { get; set; }

    public ICollection<ThanhVienPhong> ThanhVienPhongs { get; set; } = new List<ThanhVienPhong>();
    public ICollection<PhimDeCuPhong> PhimDeCuPhongs { get; set; } = new List<PhimDeCuPhong>();
    public ICollection<DonDatVe> DonDatVes { get; set; } = new List<DonDatVe>();
}

[Table("ThanhVienPhong")]
public class ThanhVienPhong
{
    [Column("maPhongXemChung_no")]
    public int MaPhongXemChungNo { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Required, MaxLength(20)]
    [Column("vaiTroTrongPhong")]
    public string VaiTroTrongPhong { get; set; } = string.Empty;

    [Required, MaxLength(20)]
    [Column("trangThaiThanhVien")]
    public string TrangThaiThanhVien { get; set; } = "DANG_THAM_GIA";

    [Column("thoiGianThamGia")]
    public DateTime ThoiGianThamGia { get; set; }

    [ForeignKey(nameof(MaPhongXemChungNo))]
    public PhongXemChung PhongXemChung { get; set; } = null!;

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;

    public ICollection<TinNhanPhong> TinNhanPhongs { get; set; } = new List<TinNhanPhong>();
    public ICollection<PhieuBauPhim> PhieuBauPhims { get; set; } = new List<PhieuBauPhim>();
}

[Table("PhimDeCuPhong")]
public class PhimDeCuPhong
{
    [Column("maPhongXemChung_no")]
    public int MaPhongXemChungNo { get; set; }

    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [ForeignKey(nameof(MaPhongXemChungNo))]
    public PhongXemChung PhongXemChung { get; set; } = null!;

    [ForeignKey(nameof(MaPhimNo))]
    public Phim Phim { get; set; } = null!;

    public ICollection<PhieuBauPhim> PhieuBauPhims { get; set; } = new List<PhieuBauPhim>();
}

[Table("TinNhanPhong")]
public class TinNhanPhong
{
    [Key]
    [Column("maTinNhanPhong")]
    public long MaTinNhanPhong { get; set; }

    [Column("maPhongXemChung_no")]
    public int MaPhongXemChungNo { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Required, MaxLength(1000)]
    [Column("noiDung")]
    public string NoiDung { get; set; } = string.Empty;

    [Column("thoiGianGui")]
    public DateTime ThoiGianGui { get; set; }

    public ThanhVienPhong ThanhVienPhong { get; set; } = null!;
}

[Table("PhieuBauPhim")]
public class PhieuBauPhim
{
    [Key]
    [Column("maPhieuBau")]
    public int MaPhieuBau { get; set; }

    [Column("maPhongXemChung_no")]
    public int MaPhongXemChungNo { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [Column("thoiGianBau")]
    public DateTime ThoiGianBau { get; set; }

    public ThanhVienPhong ThanhVienPhong { get; set; } = null!;
    public PhimDeCuPhong PhimDeCuPhong { get; set; } = null!;
}

