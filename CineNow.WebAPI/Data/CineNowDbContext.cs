using CineNow.WebAPI.Models;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Data;

public class CineNowDbContext : DbContext
{
    public CineNowDbContext(DbContextOptions<CineNowDbContext> options)
        : base(options)
    {
    }

    public DbSet<HangThanhVien> HangThanhViens => Set<HangThanhVien>();
    public DbSet<Phim> Phims => Set<Phim>();
    public DbSet<TheLoai> TheLoais => Set<TheLoai>();
    public DbSet<NgheSi> NgheSis => Set<NgheSi>();
    public DbSet<TamTrang> TamTrangs => Set<TamTrang>();
    public DbSet<QuyMoNhom> QuyMoNhoms => Set<QuyMoNhom>();
    public DbSet<KhuVuc> KhuVucs => Set<KhuVuc>();
    public DbSet<DinhDangChieu> DinhDangChieus => Set<DinhDangChieu>();
    public DbSet<LoaiGhe> LoaiGhes => Set<LoaiGhe>();
    public DbSet<ComboBapNuoc> ComboBapNuocs => Set<ComboBapNuoc>();
    public DbSet<NguoiDung> NguoiDungs => Set<NguoiDung>();
    public DbSet<KhuyenMai> KhuyenMais => Set<KhuyenMai>();
    public DbSet<RapChieu> RapChieus => Set<RapChieu>();
    public DbSet<PhimTheLoai> PhimTheLoais => Set<PhimTheLoai>();
    public DbSet<PhimNgheSi> PhimNgheSis => Set<PhimNgheSi>();
    public DbSet<PhimTamTrang> PhimTamTrangs => Set<PhimTamTrang>();
    public DbSet<PhimQuyMoNhom> PhimQuyMoNhoms => Set<PhimQuyMoNhom>();
    public DbSet<MaXacMinhOTP> MaXacMinhOTPs => Set<MaXacMinhOTP>();
    public DbSet<PhienDangNhap> PhienDangNhaps => Set<PhienDangNhap>();
    public DbSet<ThongBao> ThongBaos => Set<ThongBao>();
    public DbSet<HoSoSoThich> HoSoSoThiches => Set<HoSoSoThich>();
    public DbSet<SoThichTheLoai> SoThichTheLoais => Set<SoThichTheLoai>();
    public DbSet<NhacNhoPhim> NhacNhoPhims => Set<NhacNhoPhim>();
    public DbSet<DanhGiaPhim> DanhGiaPhims => Set<DanhGiaPhim>();
    public DbSet<DanhSachXemChung> DanhSachXemChungs => Set<DanhSachXemChung>();
    public DbSet<KetNoiBanBe> KetNoiBanBes => Set<KetNoiBanBe>();
    public DbSet<TinNhan> TinNhans => Set<TinNhan>();
    public DbSet<PhongChieu> PhongChieus => Set<PhongChieu>();
    public DbSet<PhongXemChung> PhongXemChungs => Set<PhongXemChung>();
    public DbSet<GheNgoi> GheNgois => Set<GheNgoi>();
    public DbSet<SuatChieu> SuatChieus => Set<SuatChieu>();
    public DbSet<ThanhVienPhong> ThanhVienPhongs => Set<ThanhVienPhong>();
    public DbSet<PhimDeCuPhong> PhimDeCuPhongs => Set<PhimDeCuPhong>();
    public DbSet<GiuGheTam> GiuGheTams => Set<GiuGheTam>();
    public DbSet<TinNhanPhong> TinNhanPhongs => Set<TinNhanPhong>();
    public DbSet<PhieuBauPhim> PhieuBauPhims => Set<PhieuBauPhim>();
    public DbSet<DonDatVe> DonDatVes => Set<DonDatVe>();
    public DbSet<LichSuDiem> LichSuDiems => Set<LichSuDiem>();
    public DbSet<ChiTietVeGhe> ChiTietVeGhes => Set<ChiTietVeGhe>();
    public DbSet<ChiTietDatCombo> ChiTietDatCombos => Set<ChiTietDatCombo>();
    public DbSet<ThanhToan> ThanhToans => Set<ThanhToan>();
    public DbSet<ChiaTienVeNhom> ChiaTienVeNhoms => Set<ChiaTienVeNhom>();

    public DbSet<GheDaDatTheoSuatView> GheDaDatTheoSuatViews => Set<GheDaDatTheoSuatView>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<GheDaDatTheoSuatView>(entity =>
        {
            entity.HasNoKey();
            entity.ToView("V_GheDaDatTheoSuat");
        });

        modelBuilder.Entity<PhimTheLoai>(entity =>
        {
            entity.HasKey(e => new { e.MaPhimNo, e.MaTheLoaiNo });
            entity.HasOne(e => e.Phim).WithMany(p => p.PhimTheLoais).HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.TheLoai).WithMany(t => t.PhimTheLoais).HasForeignKey(e => e.MaTheLoaiNo).OnDelete(DeleteBehavior.Cascade);
        });

        modelBuilder.Entity<PhimNgheSi>(entity =>
        {
            entity.HasIndex(e => new { e.MaPhimNo, e.MaNgheSiNo, e.VaiTro }).IsUnique();
            entity.HasOne(e => e.Phim).WithMany(p => p.PhimNgheSis).HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.NgheSi).WithMany(n => n.PhimNgheSis).HasForeignKey(e => e.MaNgheSiNo).OnDelete(DeleteBehavior.Cascade);
        });

        modelBuilder.Entity<PhimTamTrang>(entity =>
        {
            entity.HasKey(e => new { e.MaPhimNo, e.MaTamTrangNo });
            entity.HasOne(e => e.Phim).WithMany(p => p.PhimTamTrangs).HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.TamTrang).WithMany(t => t.PhimTamTrangs).HasForeignKey(e => e.MaTamTrangNo).OnDelete(DeleteBehavior.Cascade);
        });

        modelBuilder.Entity<PhimQuyMoNhom>(entity =>
        {
            entity.HasKey(e => new { e.MaPhimNo, e.MaQuyMoNo });
            entity.HasOne(e => e.Phim).WithMany(p => p.PhimQuyMoNhoms).HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.QuyMoNhom).WithMany(q => q.PhimQuyMoNhoms).HasForeignKey(e => e.MaQuyMoNo).OnDelete(DeleteBehavior.Cascade);
        });

        modelBuilder.Entity<NguoiDung>(entity =>
        {
            entity.HasIndex(e => e.MaDinhDanh).IsUnique();
            entity.HasIndex(e => e.SoDienThoai).IsUnique();
            entity.HasIndex(e => e.Email).IsUnique();
            entity.HasIndex(e => e.TenTaiKhoan).IsUnique().HasFilter("[tenTaiKhoan] IS NOT NULL");
            entity.Property(e => e.NgayTao).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.HangThanhVien)
                .WithMany(h => h.NguoiDungs)
                .HasForeignKey(e => e.MaHangNo)
                .OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<KhuyenMai>(entity =>
        {
            entity.HasIndex(e => e.MaVoucher).IsUnique();
            entity.HasOne(e => e.HangThanhVien)
                .WithMany(h => h.KhuyenMais)
                .HasForeignKey(e => e.MaHangNo)
                .OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<RapChieu>(entity =>
        {
            entity.HasOne(e => e.KhuVuc)
                .WithMany(k => k.RapChieus)
                .HasForeignKey(e => e.MaKhuVucNo)
                .OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<HoSoSoThich>(entity =>
        {
            entity.HasIndex(e => e.MaNguoiDungNo).IsUnique();
            entity.Property(e => e.NgayCapNhat).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.NguoiDung).WithOne(u => u.HoSoSoThich).HasForeignKey<HoSoSoThich>(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.TamTrang).WithMany(t => t.HoSoSoThiches).HasForeignKey(e => e.MaTamTrangNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.QuyMoNhom).WithMany(q => q.HoSoSoThiches).HasForeignKey(e => e.MaQuyMoNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<SoThichTheLoai>(entity =>
        {
            entity.ToTable("SoThichTheLoai", tb => tb.HasTrigger("TR_SoThichTheLoai_Max5"));
            entity.HasKey(e => new { e.MaNguoiDungNo, e.MaTheLoaiNo });
            entity.Property(e => e.NgayChon).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.NguoiDung).WithMany(u => u.SoThichTheLoais).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.TheLoai).WithMany(t => t.SoThichTheLoais).HasForeignKey(e => e.MaTheLoaiNo).OnDelete(DeleteBehavior.Cascade);
        });

        modelBuilder.Entity<NhacNhoPhim>(entity =>
        {
            entity.HasKey(e => new { e.MaNguoiDungNo, e.MaPhimNo });
            entity.Property(e => e.NgayBatNhacNho).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.NguoiDung).WithMany(u => u.NhacNhoPhims).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.Phim).WithMany(p => p.NhacNhoPhims).HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.Cascade);
        });

        modelBuilder.Entity<DanhGiaPhim>(entity =>
        {
            entity.HasIndex(e => new { e.MaPhimNo, e.MaNguoiDungNo }).IsUnique();
            entity.Property(e => e.NgayDanhGia).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.Phim).WithMany(p => p.DanhGiaPhims).HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.NguoiDung).WithMany(u => u.DanhGiaPhims).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.RapChieu).WithMany(r => r.DanhGiaPhims).HasForeignKey(e => e.MaRapChieuNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<DanhSachXemChung>(entity =>
        {
            entity.HasKey(e => new { e.MaNguoiDungNo, e.MaPhimNo });
            entity.Property(e => e.NgayThem).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.NguoiDung).WithMany(u => u.DanhSachXemChungs).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.Phim).WithMany(p => p.DanhSachXemChungs).HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.Cascade);
        });

        modelBuilder.Entity<KetNoiBanBe>(entity =>
        {
            entity.Property(e => e.NgayTao).HasDefaultValueSql("SYSDATETIME()");
            entity.Property(e => e.CapNho)
                .HasComputedColumnSql("CASE WHEN [maNguoiDungGui_no] < [maNguoiDungNhan_no] THEN [maNguoiDungGui_no] ELSE [maNguoiDungNhan_no] END", stored: true);
            entity.Property(e => e.CapLon)
                .HasComputedColumnSql("CASE WHEN [maNguoiDungGui_no] > [maNguoiDungNhan_no] THEN [maNguoiDungGui_no] ELSE [maNguoiDungNhan_no] END", stored: true);
            entity.HasIndex(e => new { e.CapNho, e.CapLon }).IsUnique();
            entity.HasOne(e => e.NguoiDungGui).WithMany().HasForeignKey(e => e.MaNguoiDungGuiNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.NguoiDungNhan).WithMany().HasForeignKey(e => e.MaNguoiDungNhanNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<TinNhan>(entity =>
        {
            entity.Property(e => e.ThoiGianGui).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.NguoiDungGui).WithMany().HasForeignKey(e => e.MaNguoiDungGuiNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.NguoiDungNhan).WithMany().HasForeignKey(e => e.MaNguoiDungNhanNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.Phim).WithMany().HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<PhongChieu>(entity =>
        {
            entity.HasIndex(e => new { e.MaRapChieuNo, e.TenPhong }).IsUnique();
            entity.HasOne(e => e.RapChieu).WithMany(r => r.PhongChieus).HasForeignKey(e => e.MaRapChieuNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.DinhDangChieu).WithMany(d => d.PhongChieus).HasForeignKey(e => e.MaDinhDangNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<PhongXemChung>(entity =>
        {
            entity.HasIndex(e => e.MaPinPhong).IsUnique();
            entity.Property(e => e.NgayTao).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.TruongPhong).WithMany(u => u.PhongXemChungsLamTruongPhong).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.RapChieu).WithMany(r => r.PhongXemChungs).HasForeignKey(e => e.MaRapChieuNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.PhimChot).WithMany().HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<GheNgoi>(entity =>
        {
            entity.HasIndex(e => new { e.MaPhongChieuNo, e.KyHieuGhe }).IsUnique();
            entity.HasIndex(e => new { e.MaPhongChieuNo, e.ToaDoX, e.ToaDoY }).IsUnique();
            entity.HasOne(e => e.PhongChieu).WithMany(p => p.GheNgois).HasForeignKey(e => e.MaPhongChieuNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.LoaiGhe).WithMany(l => l.GheNgois).HasForeignKey(e => e.MaLoaiGheNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<SuatChieu>(entity =>
        {
            entity.HasIndex(e => new { e.MaPhongChieuNo, e.NgayChieu, e.GioBatDau }).IsUnique();
            entity.HasOne(e => e.Phim).WithMany(p => p.SuatChieus).HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.PhongChieu).WithMany(p => p.SuatChieus).HasForeignKey(e => e.MaPhongChieuNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<ThanhVienPhong>(entity =>
        {
            entity.HasKey(e => new { e.MaPhongXemChungNo, e.MaNguoiDungNo });
            entity.Property(e => e.ThoiGianThamGia).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.PhongXemChung).WithMany(p => p.ThanhVienPhongs).HasForeignKey(e => e.MaPhongXemChungNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.NguoiDung).WithMany(u => u.ThanhVienPhongs).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<PhimDeCuPhong>(entity =>
        {
            entity.HasKey(e => new { e.MaPhongXemChungNo, e.MaPhimNo });
            entity.HasOne(e => e.PhongXemChung).WithMany(p => p.PhimDeCuPhongs).HasForeignKey(e => e.MaPhongXemChungNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.Phim).WithMany(p => p.PhimDeCuPhongs).HasForeignKey(e => e.MaPhimNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<GiuGheTam>(entity =>
        {
            entity.HasIndex(e => new { e.MaSuatChieuNo, e.MaGheNgoiNo }).IsUnique();
            entity.Property(e => e.ThoiGianTao).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.SuatChieu).WithMany(s => s.GiuGheTams).HasForeignKey(e => e.MaSuatChieuNo).OnDelete(DeleteBehavior.Cascade);
            entity.HasOne(e => e.GheNgoi).WithMany(g => g.GiuGheTams).HasForeignKey(e => e.MaGheNgoiNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.NguoiDung).WithMany(u => u.GiuGheTams).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<TinNhanPhong>(entity =>
        {
            entity.Property(e => e.ThoiGianGui).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.ThanhVienPhong)
                .WithMany(t => t.TinNhanPhongs)
                .HasForeignKey(e => new { e.MaPhongXemChungNo, e.MaNguoiDungNo })
                .OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<PhieuBauPhim>(entity =>
        {
            entity.HasIndex(e => new { e.MaPhongXemChungNo, e.MaNguoiDungNo }).IsUnique();
            entity.Property(e => e.ThoiGianBau).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.ThanhVienPhong)
                .WithMany(t => t.PhieuBauPhims)
                .HasForeignKey(e => new { e.MaPhongXemChungNo, e.MaNguoiDungNo })
                .OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.PhimDeCuPhong)
                .WithMany(p => p.PhieuBauPhims)
                .HasForeignKey(e => new { e.MaPhongXemChungNo, e.MaPhimNo })
                .OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<DonDatVe>(entity =>
        {
            entity.HasIndex(e => e.MaVeCode).IsUnique();
            entity.HasIndex(e => e.MaPhongXemChungNo)
                .IsUnique()
                .HasFilter("[maPhongXemChung_no] IS NOT NULL AND [trangThaiVe] <> 'DA_HUY'");
            entity.Property(e => e.NgayDat).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.NguoiDung).WithMany(u => u.DonDatVes).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.SuatChieu).WithMany(s => s.DonDatVes).HasForeignKey(e => e.MaSuatChieuNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.PhongXemChung).WithMany(p => p.DonDatVes).HasForeignKey(e => e.MaPhongXemChungNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.KhuyenMai).WithMany(k => k.DonDatVes).HasForeignKey(e => e.MaKhuyenMaiNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<LichSuDiem>(entity =>
        {
            entity.Property(e => e.NgayGiaoDich).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.NguoiDung).WithMany(u => u.LichSuDiems).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.DonDatVe).WithMany(d => d.LichSuDiems).HasForeignKey(e => e.MaDonDatVeNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<ChiTietVeGhe>(entity =>
        {
            entity.HasIndex(e => new { e.MaDonDatVeNo, e.MaGheNgoiNo }).IsUnique();
            entity.HasOne(e => e.DonDatVe).WithMany(d => d.ChiTietVeGhes).HasForeignKey(e => e.MaDonDatVeNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.GheNgoi).WithMany(g => g.ChiTietVeGhes).HasForeignKey(e => e.MaGheNgoiNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<ChiTietDatCombo>(entity =>
        {
            entity.HasIndex(e => new { e.MaDonDatVeNo, e.MaComboNo }).IsUnique();
            entity.HasOne(e => e.DonDatVe).WithMany(d => d.ChiTietDatCombos).HasForeignKey(e => e.MaDonDatVeNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.ComboBapNuoc).WithMany(c => c.ChiTietDatCombos).HasForeignKey(e => e.MaComboNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<ThanhToan>(entity =>
        {
            entity.HasIndex(e => new { e.PhuongThuc, e.LoaiGiaoDich, e.MaGiaoDichDoiTac })
                .IsUnique()
                .HasFilter("[maGiaoDichDoiTac] IS NOT NULL");
            entity.Property(e => e.ThoiGianGiaoDich).HasDefaultValueSql("SYSDATETIME()");
            entity.HasOne(e => e.DonDatVe).WithMany(d => d.ThanhToans).HasForeignKey(e => e.MaDonDatVeNo).OnDelete(DeleteBehavior.NoAction);
        });

        modelBuilder.Entity<ChiaTienVeNhom>(entity =>
        {
            entity.HasIndex(e => new { e.MaDonDatVeNo, e.MaNguoiDungNo }).IsUnique();
            entity.HasIndex(e => new { e.PhuongThucVi, e.MaGiaoDichDoiTac })
                .IsUnique()
                .HasFilter("[maGiaoDichDoiTac] IS NOT NULL");
            entity.HasOne(e => e.DonDatVe).WithMany(d => d.ChiaTienVeNhoms).HasForeignKey(e => e.MaDonDatVeNo).OnDelete(DeleteBehavior.NoAction);
            entity.HasOne(e => e.NguoiDung).WithMany(u => u.ChiaTienVeNhoms).HasForeignKey(e => e.MaNguoiDungNo).OnDelete(DeleteBehavior.NoAction);
        });
    }
}

