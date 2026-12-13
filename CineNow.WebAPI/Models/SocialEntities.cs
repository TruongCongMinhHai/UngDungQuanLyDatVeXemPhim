using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace CineNow.WebAPI.Models;

[Table("DanhSachXemChung")]
public class DanhSachXemChung
{
    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [Column("ngayThem")]
    public DateTime NgayThem { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;

    [ForeignKey(nameof(MaPhimNo))]
    public Phim Phim { get; set; } = null!;
}

[Table("KetNoiBanBe")]
public class KetNoiBanBe
{
    [Key]
    [Column("maKetNoi")]
    public int MaKetNoi { get; set; }

    [Column("maNguoiDungGui_no")]
    public int MaNguoiDungGuiNo { get; set; }

    [Column("maNguoiDungNhan_no")]
    public int MaNguoiDungNhanNo { get; set; }

    [Required, MaxLength(20)]
    [Column("trangThai")]
    public string TrangThai { get; set; } = "CHO_XAC_NHAN";

    [Column("ngayTao")]
    public DateTime NgayTao { get; set; }

    [Column("ngayCapNhat")]
    public DateTime? NgayCapNhat { get; set; }

    [Column("capNho")]
    public int CapNho { get; private set; }

    [Column("capLon")]
    public int CapLon { get; private set; }

    [ForeignKey(nameof(MaNguoiDungGuiNo))]
    public NguoiDung NguoiDungGui { get; set; } = null!;

    [ForeignKey(nameof(MaNguoiDungNhanNo))]
    public NguoiDung NguoiDungNhan { get; set; } = null!;
}

[Table("TinNhan")]
public class TinNhan
{
    [Key]
    [Column("maTinNhan")]
    public long MaTinNhan { get; set; }

    [Column("maNguoiDungGui_no")]
    public int MaNguoiDungGuiNo { get; set; }

    [Column("maNguoiDungNhan_no")]
    public int MaNguoiDungNhanNo { get; set; }

    [Required, MaxLength(20)]
    [Column("loaiTinNhan")]
    public string LoaiTinNhan { get; set; } = "VAN_BAN";

    [Required, MaxLength(1000)]
    [Column("noiDung")]
    public string NoiDung { get; set; } = string.Empty;

    [Column("maPhim_no")]
    public int? MaPhimNo { get; set; }

    [Column("thoiGianMoiChieu")]
    public DateTime? ThoiGianMoiChieu { get; set; }

    [MaxLength(20)]
    [Column("trangThaiLoiMoi")]
    public string? TrangThaiLoiMoi { get; set; }

    [Column("daDoc")]
    public bool DaDoc { get; set; }

    [Column("thoiGianDoc")]
    public DateTime? ThoiGianDoc { get; set; }

    [Column("thoiGianGui")]
    public DateTime ThoiGianGui { get; set; }

    [ForeignKey(nameof(MaNguoiDungGuiNo))]
    public NguoiDung NguoiDungGui { get; set; } = null!;

    [ForeignKey(nameof(MaNguoiDungNhanNo))]
    public NguoiDung NguoiDungNhan { get; set; } = null!;

    [ForeignKey(nameof(MaPhimNo))]
    public Phim? Phim { get; set; }
}

