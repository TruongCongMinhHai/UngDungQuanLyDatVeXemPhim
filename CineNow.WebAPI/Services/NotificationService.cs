using CineNow.WebAPI.Data;
using CineNow.WebAPI.Models;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Services;

public class NotificationService
{
    public static readonly string[] AllowedTypes =
    [
        "KET_BAN",
        "CINE_TOGETHER",
        "VE_PHIM",
        "PHIM_SAP_CHIEU"
    ];

    private const string BookingReminderPrefix = "REMINDER_BOOKING|";
    private readonly CineNowDbContext _db;

    public NotificationService(CineNowDbContext db)
    {
        _db = db;
    }

    /// <summary>
    /// Tự động tạo thông báo nhắc lịch cho các vé sắp xem có suất chiếu bắt đầu trong 24 giờ tới.
    /// Chống tạo trùng tuyệt đối theo khóa REMINDER_BOOKING|{maDonDatVe}.
    /// </summary>
    public async Task EnsureUpcomingShowtimeRemindersAsync(int userId, CancellationToken cancellationToken)
    {
        var now = DateTime.Now;
        var windowEnd = now.AddHours(24);
        var today = DateOnly.FromDateTime(now);
        var tomorrow = DateOnly.FromDateTime(windowEnd);

        var upcomingTickets = await _db.DonDatVes
            .AsNoTracking()
            .Where(d => d.MaNguoiDungNo == userId
                && d.TrangThaiVe == "SAP_XEM"
                && d.SuatChieu.NgayChieu >= today
                && d.SuatChieu.NgayChieu <= tomorrow)
            .Select(d => new
            {
                d.MaDonDatVe,
                d.MaVeCode,
                TenPhim = d.SuatChieu.Phim.TenPhim,
                TenRap = d.SuatChieu.PhongChieu.RapChieu.TenRap,
                d.SuatChieu.NgayChieu,
                d.SuatChieu.GioBatDau
            })
            .ToListAsync(cancellationToken);

        var dueTickets = upcomingTickets
            .Where(t =>
            {
                var startAt = t.NgayChieu.ToDateTime(t.GioBatDau);
                return startAt > now && startAt <= windowEnd;
            })
            .ToList();

        if (dueTickets.Count == 0)
            return;

        var existingKeys = (await _db.ThongBaos
            .AsNoTracking()
            .Where(tb => tb.MaNguoiDungNo == userId
                && tb.LoaiThongBao == "PHIM_SAP_CHIEU"
                && tb.DuLieuLienKet != null
                && tb.DuLieuLienKet.StartsWith(BookingReminderPrefix))
            .Select(tb => tb.DuLieuLienKet!)
            .ToListAsync(cancellationToken)).ToHashSet(StringComparer.Ordinal);

        var addedAny = false;
        foreach (var ticket in dueTickets)
        {
            var key = $"{BookingReminderPrefix}{ticket.MaDonDatVe}";
            if (existingKeys.Contains(key))
                continue;

            _db.ThongBaos.Add(new ThongBao
            {
                MaNguoiDungNo = userId,
                TieuDe = "Nhắc lịch xem phim sắp chiếu",
                NoiDung = $"Suất chiếu \"{ticket.TenPhim}\" lúc {ticket.GioBatDau:HH:mm} ngày {ticket.NgayChieu:dd/MM/yyyy} tại {ticket.TenRap} sắp bắt đầu.",
                LoaiThongBao = "PHIM_SAP_CHIEU",
                DuLieuLienKet = key,
                DaDoc = false,
                NgayTao = now
            });
            existingKeys.Add(key);
            addedAny = true;
        }

        if (addedAny)
        {
            await _db.SaveChangesAsync(cancellationToken);
        }
    }

    public async Task<int> CountUnreadAsync(int userId, CancellationToken cancellationToken)
    {
        await EnsureUpcomingShowtimeRemindersAsync(userId, cancellationToken);
        return await _db.ThongBaos
            .AsNoTracking()
            .CountAsync(t => t.MaNguoiDungNo == userId
                && !t.DaDoc
                && AllowedTypes.Contains(t.LoaiThongBao), cancellationToken);
    }
}