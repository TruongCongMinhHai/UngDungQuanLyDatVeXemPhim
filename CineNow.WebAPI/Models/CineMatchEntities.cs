using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace CineNow.WebAPI.Models;

[Table("HoSoSoThich")]
public class HoSoSoThich
{
    [Key]
    [Column("maHoSoSoThich")]
    public int MaHoSoSoThich { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maTamTrang_no")]
    public int? MaTamTrangNo { get; set; }

    [Column("maQuyMo_no")]
    public int? MaQuyMoNo { get; set; }

    [MaxLength(20)]
    [Column("khuVucGheUuTien")]
    public string? KhuVucGheUuTien { get; set; }

    [MaxLength(20)]
    [Column("loaiGheUuTien")]
    public string? LoaiGheUuTien { get; set; }

    [Column("tranhGoc")]
    public bool TranhGoc { get; set; }

    [Column("tranhHangDau")]
    public bool TranhHangDau { get; set; }

    [Column("ngayCapNhat")]
    public DateTime NgayCapNhat { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;

    [ForeignKey(nameof(MaTamTrangNo))]
    public TamTrang? TamTrang { get; set; }

    [ForeignKey(nameof(MaQuyMoNo))]
    public QuyMoNhom? QuyMoNhom { get; set; }
}

[Table("SoThichTheLoai")]
public class SoThichTheLoai
{
    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maTheLoai_no")]
    public int MaTheLoaiNo { get; set; }

    [Column("ngayChon")]
    public DateTime NgayChon { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;

    [ForeignKey(nameof(MaTheLoaiNo))]
    public TheLoai TheLoai { get; set; } = null!;
}

[Table("NhacNhoPhim")]
public class NhacNhoPhim
{
    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [Column("ngayBatNhacNho")]
    public DateTime NgayBatNhacNho { get; set; }

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;

    [ForeignKey(nameof(MaPhimNo))]
    public Phim Phim { get; set; } = null!;
}

[Table("DanhGiaPhim")]
public class DanhGiaPhim
{
    [Key]
    [Column("maDanhGia")]
    public int MaDanhGia { get; set; }

    [Column("maPhim_no")]
    public int MaPhimNo { get; set; }

    [Column("maNguoiDung_no")]
    public int MaNguoiDungNo { get; set; }

    [Column("maRapChieu_no")]
    public int? MaRapChieuNo { get; set; }

    [Column("diemSo", TypeName = "decimal(3,1)")]
    public decimal DiemSo { get; set; }

    [Column("coKhuyenNghi")]
    public bool CoKhuyenNghi { get; set; } = true;

    [Required, MaxLength(1000)]
    [Column("noiDung")]
    public string NoiDung { get; set; } = string.Empty;

    [Column("trangThaiHienThi")]
    public bool TrangThaiHienThi { get; set; } = true;

    [Column("ngayDanhGia")]
    public DateTime NgayDanhGia { get; set; }

    [ForeignKey(nameof(MaPhimNo))]
    public Phim Phim { get; set; } = null!;

    [ForeignKey(nameof(MaNguoiDungNo))]
    public NguoiDung NguoiDung { get; set; } = null!;

    [ForeignKey(nameof(MaRapChieuNo))]
    public RapChieu? RapChieu { get; set; }
}

