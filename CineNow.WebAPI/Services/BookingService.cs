using System.Data;
using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.Booking;
using CineNow.WebAPI.Models;
using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Services;

public class ServiceResult<T>
{
    public int StatusCode { get; init; }
    public bool IsSuccess => StatusCode is >= 200 and < 300;
    public string Message { get; init; } = string.Empty;
    public T? Data { get; init; }
    public object? Errors { get; init; }

    public static ServiceResult<T> Ok(T data, string message = "Thành công") => new()
    {
        StatusCode = StatusCodes.Status200OK,
        Message = message,
        Data = data
    };

    public static ServiceResult<T> Created(T data, string message = "Tạo thành công") => new()
    {
        StatusCode = StatusCodes.Status201Created,
        Message = message,
        Data = data
    };

    public static ServiceResult<T> BadRequest(string message, object? errors = null) => new()
    {
        StatusCode = StatusCodes.Status400BadRequest,
        Message = message,
        Errors = errors
    };

    public static ServiceResult<T> Forbidden(string message) => new()
    {
        StatusCode = StatusCodes.Status403Forbidden,
        Message = message
    };

    public static ServiceResult<T> NotFound(string message) => new()
    {
        StatusCode = StatusCodes.Status404NotFound,
        Message = message
    };

    public static ServiceResult<T> Conflict(string message, object? errors = null) => new()
    {
        StatusCode = StatusCodes.Status409Conflict,
        Message = message,
        Errors = errors
    };
}

public class BookingService
{
    private const int DefaultHoldMinutes = 10;
    private const int BookingPaymentTimeoutMinutes = 15;
    private const int MaxSeatsPerBooking = 8;

    private static readonly HashSet<string> AllowedPaymentMethods = new(StringComparer.OrdinalIgnoreCase)
    {
        "MOMO",
        "ZALOPAY",
        "THE_NGAN_HANG"
    };

    private readonly CineNowDbContext _db;
    private readonly ILogger<BookingService> _logger;

    public BookingService(CineNowDbContext db, ILogger<BookingService> logger)
    {
        _db = db;
        _logger = logger;
    }

    /// <summary>
    /// Gọi 2 stored procedure chuẩn trong CineMatchDB để dọn giữ ghế tạm hết hạn và hủy đơn quá hạn thanh toán.
    /// Luôn gọi ngoài transaction đang mở để tránh lồng transaction.
    /// </summary>
    public async Task CleanupExpiredAsync(CancellationToken cancellationToken)
    {
        await _db.Database.ExecuteSqlRawAsync("EXEC dbo.sp_DonDepGiuGheHetHan", cancellationToken);
        await _db.Database.ExecuteSqlRawAsync("EXEC dbo.sp_HuyDonQuaHanThanhToan", cancellationToken);
    }

    // ========================================================================
    // 1. GET /api/showtimes/{id}/seats
    // ========================================================================
    public async Task<ServiceResult<ShowtimeSeatMapDto>> GetShowtimeSeatsAsync(
        int showtimeId,
        int? currentUserId,
        bool isAdmin,
        CancellationToken cancellationToken)
    {
        await CleanupExpiredAsync(cancellationToken);

        var showtime = await _db.SuatChieus
            .AsNoTracking()
            .Include(s => s.Phim)
            .Include(s => s.PhongChieu)
                .ThenInclude(p => p.RapChieu)
            .Include(s => s.PhongChieu)
                .ThenInclude(p => p.DinhDangChieu)
            .FirstOrDefaultAsync(s => s.MaSuatChieu == showtimeId, cancellationToken);

        if (showtime is null)
        {
            return ServiceResult<ShowtimeSeatMapDto>.NotFound("Không tìm thấy suất chiếu.");
        }

        var roomSeats = await _db.GheNgois
            .AsNoTracking()
            .Include(g => g.LoaiGhe)
            .Where(g => g.MaPhongChieuNo == showtime.MaPhongChieuNo)
            .OrderBy(g => g.ToaDoY)
            .ThenBy(g => g.ToaDoX)
            .ToListAsync(cancellationToken);

        var bookedSeatIds = await _db.ChiTietVeGhes
            .AsNoTracking()
            .Where(c => c.TrangThaiGheVe == "DA_DAT"
                && c.DonDatVe.MaSuatChieuNo == showtimeId
                && c.DonDatVe.TrangThaiVe != "DA_HUY")
            .Select(c => c.MaGheNgoiNo)
            .ToListAsync(cancellationToken);
        var bookedSeatSet = bookedSeatIds.ToHashSet();

        var now = DateTime.Now;
        var activeHolds = await _db.GiuGheTams
            .AsNoTracking()
            .Where(h => h.MaSuatChieuNo == showtimeId && h.ThoiGianHetHan > now)
            .ToListAsync(cancellationToken);
        var holdBySeatId = activeHolds.ToDictionary(h => h.MaGheNgoiNo);

        var formatSurcharge = showtime.PhongChieu.DinhDangChieu.PhuThuDinhDang;
        var seatItems = new List<ShowtimeSeatItemDto>(roomSeats.Count);

        int availableCount = 0;
        int heldCount = 0;
        int bookedCount = 0;
        int blockedCount = 0;

        foreach (var seat in roomSeats)
        {
            string status;
            bool heldByCurrentUser = false;
            DateTime? holdExpiresAt = null;
            Guid? holdSessionId = null;

            if (!string.Equals(seat.TrangThaiVatLy, "KHA_DUNG", StringComparison.OrdinalIgnoreCase))
            {
                status = "BLOCKED";
                blockedCount++;
            }
            else if (bookedSeatSet.Contains(seat.MaGheNgoi))
            {
                status = "BOOKED";
                bookedCount++;
            }
            else if (holdBySeatId.TryGetValue(seat.MaGheNgoi, out var hold))
            {
                status = "HELD";
                heldCount++;
                heldByCurrentUser = currentUserId.HasValue && hold.MaNguoiDungNo == currentUserId.Value;
                holdExpiresAt = hold.ThoiGianHetHan;
                if (heldByCurrentUser || isAdmin)
                {
                    holdSessionId = hold.MaPhienGiu;
                }
            }
            else
            {
                status = "AVAILABLE";
                availableCount++;
            }

            seatItems.Add(new ShowtimeSeatItemDto
            {
                MaGheNgoi = seat.MaGheNgoi,
                KyHieuGhe = seat.KyHieuGhe,
                HangGhe = seat.HangGhe,
                SoGhe = seat.SoGhe,
                ToaDoX = seat.ToaDoX,
                ToaDoY = seat.ToaDoY,
                KhuVucGhe = seat.KhuVucGhe,
                NhomLienKe = seat.NhomLienKe,
                MaLoaiGhe = seat.MaLoaiGheNo,
                TenLoaiGhe = seat.LoaiGhe.TenLoaiGhe,
                PhuThuGhe = seat.LoaiGhe.PhuThuGhe,
                GiaGhe = showtime.GiaVeCoBan + formatSurcharge + seat.LoaiGhe.PhuThuGhe,
                TrangThaiVatLy = seat.TrangThaiVatLy,
                TrangThai = status,
                HeldByCurrentUser = heldByCurrentUser,
                HoldExpiresAt = holdExpiresAt,
                MaPhienGiu = holdSessionId
            });
        }

        var dto = new ShowtimeSeatMapDto
        {
            MaSuatChieu = showtime.MaSuatChieu,
            MaPhim = showtime.MaPhimNo,
            TenPhim = showtime.Phim.TenPhim,
            MaRapChieu = showtime.PhongChieu.MaRapChieuNo,
            TenRap = showtime.PhongChieu.RapChieu.TenRap,
            TenNgan = showtime.PhongChieu.RapChieu.TenNgan,
            MaPhongChieu = showtime.MaPhongChieuNo,
            TenPhong = showtime.PhongChieu.TenPhong,
            Tang = showtime.PhongChieu.Tang,
            TenDinhDang = showtime.PhongChieu.DinhDangChieu.TenDinhDang,
            NgayChieu = showtime.NgayChieu,
            GioBatDau = showtime.GioBatDau,
            GioKetThuc = showtime.GioKetThuc,
            NgonNguChieu = showtime.NgonNguChieu,
            GiaVeCoBan = showtime.GiaVeCoBan,
            PhuThuDinhDang = formatSurcharge,
            TrangThaiSuat = showtime.TrangThai,
            TongSoGhe = roomSeats.Count,
            SoGheTrong = availableCount,
            SoGheDangGiu = heldCount,
            SoGheDaDat = bookedCount,
            SoGheBaoTri = blockedCount,
            Seats = seatItems
        };

        return ServiceResult<ShowtimeSeatMapDto>.Ok(dto);
    }

    // ========================================================================
    // 2. POST /api/seat-holds
    // ========================================================================
    public async Task<ServiceResult<SeatHoldResponseDto>> CreateSeatHoldAsync(
        int userId,
        CreateSeatHoldRequest request,
        CancellationToken cancellationToken)
    {
        var distinctSeatIds = request.MaGheNgois
            .Where(id => id > 0)
            .Distinct()
            .ToList();

        if (distinctSeatIds.Count == 0)
        {
            return ServiceResult<SeatHoldResponseDto>.BadRequest("Danh sách ghế không hợp lệ.");
        }

        if (distinctSeatIds.Count > MaxSeatsPerBooking)
        {
            return ServiceResult<SeatHoldResponseDto>.BadRequest($"Chỉ được giữ tối đa {MaxSeatsPerBooking} ghế mỗi phiên.");
        }

        await CleanupExpiredAsync(cancellationToken);

        await using var transaction = await _db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted, cancellationToken);
        try
        {
            // Khóa dòng SuatChieu để tuần tự hóa các yêu cầu giữ/đặt ghế đồng thời trên cùng suất, tránh deadlock.
            var showtime = await _db.SuatChieus
                .FromSqlRaw("SELECT * FROM dbo.SuatChieu WITH (UPDLOCK, ROWLOCK) WHERE maSuatChieu = {0}", request.MaSuatChieu)
                .FirstOrDefaultAsync(cancellationToken);

            if (showtime is null)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<SeatHoldResponseDto>.NotFound("Không tìm thấy suất chiếu.");
            }

            if (!string.Equals(showtime.TrangThai, "MO_BAN", StringComparison.OrdinalIgnoreCase))
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<SeatHoldResponseDto>.BadRequest("Suất chiếu hiện không ở trạng thái mở bán.");
            }

            var room = await _db.PhongChieus
                .AsNoTracking()
                .Include(p => p.DinhDangChieu)
                .FirstAsync(p => p.MaPhongChieu == showtime.MaPhongChieuNo, cancellationToken);

            var now = TruncateToSeconds(DateTime.Now);

            // Dọn thêm hold hết hạn của suất chiếu ngay trong transaction.
            await _db.GiuGheTams
                .Where(h => h.MaSuatChieuNo == showtime.MaSuatChieu && h.ThoiGianHetHan <= now)
                .ExecuteDeleteAsync(cancellationToken);

            var seats = await _db.GheNgois
                .AsNoTracking()
                .Include(g => g.LoaiGhe)
                .Where(g => distinctSeatIds.Contains(g.MaGheNgoi))
                .OrderBy(g => g.ToaDoY)
                .ThenBy(g => g.ToaDoX)
                .ToListAsync(cancellationToken);

            if (seats.Count != distinctSeatIds.Count)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<SeatHoldResponseDto>.BadRequest("Có mã ghế không tồn tại trong hệ thống.");
            }

            var wrongRoomSeats = seats
                .Where(g => g.MaPhongChieuNo != showtime.MaPhongChieuNo)
                .Select(g => g.KyHieuGhe)
                .ToList();
            if (wrongRoomSeats.Count > 0)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<SeatHoldResponseDto>.BadRequest(
                    $"Ghế không thuộc phòng chiếu của suất chiếu: {string.Join(", ", wrongRoomSeats)}.");
            }

            var blockedSeats = seats
                .Where(g => !string.Equals(g.TrangThaiVatLy, "KHA_DUNG", StringComparison.OrdinalIgnoreCase))
                .Select(g => g.KyHieuGhe)
                .ToList();
            if (blockedSeats.Count > 0)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<SeatHoldResponseDto>.BadRequest(
                    $"Ghế đang bảo trì, không thể giữ: {string.Join(", ", blockedSeats)}.");
            }

            var seatById = seats.ToDictionary(g => g.MaGheNgoi);

            var bookedSeatIds = await _db.ChiTietVeGhes
                .AsNoTracking()
                .Where(c => c.TrangThaiGheVe == "DA_DAT"
                    && c.DonDatVe.MaSuatChieuNo == showtime.MaSuatChieu
                    && c.DonDatVe.TrangThaiVe != "DA_HUY"
                    && distinctSeatIds.Contains(c.MaGheNgoiNo))
                .Select(c => c.MaGheNgoiNo)
                .Distinct()
                .ToListAsync(cancellationToken);

            if (bookedSeatIds.Count > 0)
            {
                await transaction.RollbackAsync(cancellationToken);
                var conflictCodes = bookedSeatIds.Select(id => seatById[id].KyHieuGhe).ToList();
                return ServiceResult<SeatHoldResponseDto>.Conflict(
                    $"Ghế đã được đặt trước: {string.Join(", ", conflictCodes)}. Vui lòng tải lại sơ đồ ghế.",
                    new { conflictingSeats = conflictCodes });
            }

            var existingHolds = await _db.GiuGheTams
                .Where(h => h.MaSuatChieuNo == showtime.MaSuatChieu
                    && h.ThoiGianHetHan > now
                    && distinctSeatIds.Contains(h.MaGheNgoiNo))
                .ToListAsync(cancellationToken);

            var heldByOthers = existingHolds
                .Where(h => h.MaNguoiDungNo != userId)
                .Select(h => seatById[h.MaGheNgoiNo].KyHieuGhe)
                .Distinct()
                .ToList();

            if (heldByOthers.Count > 0)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<SeatHoldResponseDto>.Conflict(
                    $"Ghế đang được người khác giữ tạm: {string.Join(", ", heldByOthers)}. Vui lòng chọn ghế khác.",
                    new { conflictingSeats = heldByOthers });
            }

            // Nếu chính user này đang giữ một số ghế trên suất này, xóa hold cũ để tạo phiên giữ mới nhất quán.
            var ownExistingHolds = existingHolds.Where(h => h.MaNguoiDungNo == userId).ToList();
            if (ownExistingHolds.Count > 0)
            {
                _db.GiuGheTams.RemoveRange(ownExistingHolds);
                await _db.SaveChangesAsync(cancellationToken);
            }

            var holdMinutes = request.HoldMinutes ?? DefaultHoldMinutes;
            var expiresAt = now.AddMinutes(holdMinutes);
            var holdSessionId = Guid.NewGuid();

            var newHolds = seats.Select(seat => new GiuGheTam
            {
                MaSuatChieuNo = showtime.MaSuatChieu,
                MaGheNgoiNo = seat.MaGheNgoi,
                MaNguoiDungNo = userId,
                MaPhienGiu = holdSessionId,
                ThoiGianTao = now,
                ThoiGianHetHan = expiresAt
            }).ToList();

            _db.GiuGheTams.AddRange(newHolds);
            await _db.SaveChangesAsync(cancellationToken);
            await transaction.CommitAsync(cancellationToken);

            var formatSurcharge = room.DinhDangChieu.PhuThuDinhDang;
            var heldSeatDtos = seats.Select(seat => new HeldSeatItemDto
            {
                MaGheNgoi = seat.MaGheNgoi,
                KyHieuGhe = seat.KyHieuGhe,
                TenLoaiGhe = seat.LoaiGhe.TenLoaiGhe,
                GiaGhe = showtime.GiaVeCoBan + formatSurcharge + seat.LoaiGhe.PhuThuGhe
            }).ToList();

            var response = new SeatHoldResponseDto
            {
                MaPhienGiu = holdSessionId,
                MaSuatChieu = showtime.MaSuatChieu,
                MaNguoiDung = userId,
                ThoiGianTao = now,
                ThoiGianHetHan = expiresAt,
                TongTienGheDuKien = heldSeatDtos.Sum(s => s.GiaGhe),
                Seats = heldSeatDtos
            };

            return ServiceResult<SeatHoldResponseDto>.Created(response, "Giữ ghế tạm thời thành công.");
        }
        catch (DbUpdateException ex) when (IsSqlUniqueViolation(ex))
        {
            await transaction.RollbackAsync(cancellationToken);
            _logger.LogWarning(ex, "Trùng ghế khi giữ ghế tạm cho suất {ShowtimeId}.", request.MaSuatChieu);
            return ServiceResult<SeatHoldResponseDto>.Conflict(
                "Ghế vừa có người khác giữ hoặc đặt trước. Vui lòng tải lại sơ đồ ghế.");
        }
    }

    // ========================================================================
    // 3. DELETE /api/seat-holds/{id}
    // ========================================================================
    public async Task<ServiceResult<ReleaseSeatHoldResponseDto>> ReleaseSeatHoldAsync(
        int userId,
        bool isAdmin,
        Guid holdSessionId,
        CancellationToken cancellationToken)
    {
        var holds = await _db.GiuGheTams
            .Where(h => h.MaPhienGiu == holdSessionId)
            .ToListAsync(cancellationToken);

        if (holds.Count == 0)
        {
            return ServiceResult<ReleaseSeatHoldResponseDto>.NotFound("Không tìm thấy phiên giữ ghế hoặc phiên đã hết hạn.");
        }

        if (!isAdmin && holds.Any(h => h.MaNguoiDungNo != userId))
        {
            return ServiceResult<ReleaseSeatHoldResponseDto>.Forbidden("Bạn không có quyền giải phóng phiên giữ ghế này.");
        }

        _db.GiuGheTams.RemoveRange(holds);
        await _db.SaveChangesAsync(cancellationToken);

        return ServiceResult<ReleaseSeatHoldResponseDto>.Ok(
            new ReleaseSeatHoldResponseDto
            {
                MaPhienGiu = holdSessionId,
                ReleasedCount = holds.Count
            },
            "Đã giải phóng ghế giữ tạm.");
    }

    // ========================================================================
    // 4. POST /api/bookings
    // ========================================================================
    public async Task<ServiceResult<BookingDetailDto>> CreateBookingAsync(
        int userId,
        CreateBookingRequest request,
        CancellationToken cancellationToken)
    {
        await CleanupExpiredAsync(cancellationToken);

        int createdBookingId;

        await using var transaction = await _db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted, cancellationToken);
        try
        {
            var showtime = await _db.SuatChieus
                .FromSqlRaw("SELECT * FROM dbo.SuatChieu WITH (UPDLOCK, ROWLOCK) WHERE maSuatChieu = {0}", request.MaSuatChieu)
                .FirstOrDefaultAsync(cancellationToken);

            if (showtime is null)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<BookingDetailDto>.NotFound("Không tìm thấy suất chiếu.");
            }

            if (!string.Equals(showtime.TrangThai, "MO_BAN", StringComparison.OrdinalIgnoreCase))
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<BookingDetailDto>.BadRequest("Suất chiếu hiện không ở trạng thái mở bán.");
            }

            var now = DateTime.Now;

            await _db.GiuGheTams
                .Where(h => h.MaSuatChieuNo == showtime.MaSuatChieu && h.ThoiGianHetHan <= now)
                .ExecuteDeleteAsync(cancellationToken);

            // Xác định danh sách ghế từ MaPhienGiu và/hoặc MaGheNgois.
            List<GiuGheTam> sessionHolds = new();
            List<int> targetSeatIds;

            if (request.MaPhienGiu.HasValue)
            {
                sessionHolds = await _db.GiuGheTams
                    .Where(h => h.MaPhienGiu == request.MaPhienGiu.Value && h.MaSuatChieuNo == showtime.MaSuatChieu)
                    .ToListAsync(cancellationToken);

                if (sessionHolds.Count == 0
                    || sessionHolds.Any(h => h.MaNguoiDungNo != userId)
                    || sessionHolds.Any(h => h.ThoiGianHetHan <= now))
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.Conflict(
                        "Phiên giữ ghế đã hết hạn hoặc không hợp lệ. Vui lòng chọn lại ghế.");
                }

                var heldIds = sessionHolds.Select(h => h.MaGheNgoiNo).Distinct().ToList();
                var requestedIds = request.MaGheNgois?.Where(id => id > 0).Distinct().ToList();

                if (requestedIds is { Count: > 0 })
                {
                    if (!requestedIds.All(id => heldIds.Contains(id)))
                    {
                        await transaction.RollbackAsync(cancellationToken);
                        return ServiceResult<BookingDetailDto>.Conflict(
                            "Danh sách ghế yêu cầu không khớp với phiên giữ ghế hiện tại.");
                    }
                    targetSeatIds = requestedIds;
                }
                else
                {
                    targetSeatIds = heldIds;
                }
            }
            else
            {
                targetSeatIds = request.MaGheNgois?.Where(id => id > 0).Distinct().ToList() ?? new List<int>();
                if (targetSeatIds.Count == 0)
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.BadRequest("Vui lòng cung cấp danh sách ghế hoặc mã phiên giữ ghế.");
                }
            }

            if (targetSeatIds.Count > MaxSeatsPerBooking)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<BookingDetailDto>.BadRequest($"Mỗi đơn chỉ được đặt tối đa {MaxSeatsPerBooking} ghế.");
            }

            var seats = await _db.GheNgois
                .AsNoTracking()
                .Include(g => g.LoaiGhe)
                .Where(g => targetSeatIds.Contains(g.MaGheNgoi))
                .OrderBy(g => g.ToaDoY)
                .ThenBy(g => g.ToaDoX)
                .ToListAsync(cancellationToken);

            if (seats.Count != targetSeatIds.Count)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<BookingDetailDto>.BadRequest("Có mã ghế không tồn tại trong hệ thống.");
            }

            var wrongRoomSeats = seats
                .Where(g => g.MaPhongChieuNo != showtime.MaPhongChieuNo)
                .Select(g => g.KyHieuGhe)
                .ToList();
            if (wrongRoomSeats.Count > 0)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<BookingDetailDto>.BadRequest(
                    $"Ghế không thuộc phòng chiếu của suất chiếu: {string.Join(", ", wrongRoomSeats)}.");
            }

            var blockedSeats = seats
                .Where(g => !string.Equals(g.TrangThaiVatLy, "KHA_DUNG", StringComparison.OrdinalIgnoreCase))
                .Select(g => g.KyHieuGhe)
                .ToList();
            if (blockedSeats.Count > 0)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<BookingDetailDto>.BadRequest(
                    $"Ghế đang bảo trì, không thể đặt: {string.Join(", ", blockedSeats)}.");
            }

            var seatById = seats.ToDictionary(g => g.MaGheNgoi);

            // Kiểm tra ghế đang bị người khác giữ tạm.
            var heldByOtherSeatIds = await _db.GiuGheTams
                .AsNoTracking()
                .Where(h => h.MaSuatChieuNo == showtime.MaSuatChieu
                    && h.ThoiGianHetHan > now
                    && h.MaNguoiDungNo != userId
                    && targetSeatIds.Contains(h.MaGheNgoiNo))
                .Select(h => h.MaGheNgoiNo)
                .Distinct()
                .ToListAsync(cancellationToken);

            if (heldByOtherSeatIds.Count > 0)
            {
                await transaction.RollbackAsync(cancellationToken);
                var conflictCodes = heldByOtherSeatIds.Select(id => seatById[id].KyHieuGhe).ToList();
                return ServiceResult<BookingDetailDto>.Conflict(
                    $"Ghế đang được người khác giữ tạm: {string.Join(", ", conflictCodes)}.",
                    new { conflictingSeats = conflictCodes });
            }

            // Kiểm tra ghế đã được đặt (cùng điều kiện Indexed View V_GheDaDatTheoSuat).
            var bookedSeatIds = await _db.ChiTietVeGhes
                .AsNoTracking()
                .Where(c => c.TrangThaiGheVe == "DA_DAT"
                    && c.DonDatVe.MaSuatChieuNo == showtime.MaSuatChieu
                    && c.DonDatVe.TrangThaiVe != "DA_HUY"
                    && targetSeatIds.Contains(c.MaGheNgoiNo))
                .Select(c => c.MaGheNgoiNo)
                .Distinct()
                .ToListAsync(cancellationToken);

            if (bookedSeatIds.Count > 0)
            {
                await transaction.RollbackAsync(cancellationToken);
                var conflictCodes = bookedSeatIds.Select(id => seatById[id].KyHieuGhe).ToList();
                return ServiceResult<BookingDetailDto>.Conflict(
                    $"Ghế đã có người đặt trước: {string.Join(", ", conflictCodes)}. Vui lòng tải lại sơ đồ ghế.",
                    new { conflictingSeats = conflictCodes });
            }

            var user = await _db.NguoiDungs
                .Include(u => u.HangThanhVien)
                .FirstOrDefaultAsync(u => u.MaNguoiDung == userId, cancellationToken);

            if (user is null || !user.TrangThaiHoatDong)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<BookingDetailDto>.Forbidden("Tài khoản không tồn tại hoặc đã bị khóa.");
            }

            var room = await _db.PhongChieus
                .AsNoTracking()
                .Include(p => p.DinhDangChieu)
                .FirstAsync(p => p.MaPhongChieu == showtime.MaPhongChieuNo, cancellationToken);

            // Kiểm tra phòng CineTogether nếu đặt vé nhóm.
            if (request.MaPhongXemChung.HasValue)
            {
                var roomId = request.MaPhongXemChung.Value;
                var isMember = await _db.ThanhVienPhongs
                    .AsNoTracking()
                    .AnyAsync(tv => tv.MaPhongXemChungNo == roomId
                        && tv.MaNguoiDungNo == userId
                        && tv.TrangThaiThanhVien == "DANG_THAM_GIA", cancellationToken);

                if (!isMember)
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.Forbidden("Bạn không phải thành viên đang tham gia phòng xem chung này.");
                }

                var hasActiveRoomBooking = await _db.DonDatVes
                    .AsNoTracking()
                    .AnyAsync(d => d.MaPhongXemChungNo == roomId && d.TrangThaiVe != "DA_HUY", cancellationToken);

                if (hasActiveRoomBooking)
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.Conflict("Phòng xem chung này đã có đơn đặt vé đang hoạt động.");
                }
            }

            // Tính tiền ghế.
            var formatSurcharge = room.DinhDangChieu.PhuThuDinhDang;
            var seatPriceMap = seats.ToDictionary(
                g => g.MaGheNgoi,
                g => showtime.GiaVeCoBan + formatSurcharge + g.LoaiGhe.PhuThuGhe);
            var seatSubtotal = seatPriceMap.Values.Sum();

            // Kiểm tra và tính tiền combo bắp nước (nếu có).
            var comboEntities = new List<ChiTietDatCombo>();
            decimal comboSubtotal = 0m;

            if (request.Combos is { Count: > 0 })
            {
                var groupedCombos = request.Combos
                    .GroupBy(c => c.MaCombo)
                    .Select(g => new { MaCombo = g.Key, SoLuong = g.Sum(x => x.SoLuong) })
                    .ToList();

                var comboIds = groupedCombos.Select(c => c.MaCombo).ToList();
                var dbCombos = await _db.ComboBapNuocs
                    .AsNoTracking()
                    .Where(c => comboIds.Contains(c.MaCombo) && c.TrangThaiBan)
                    .ToDictionaryAsync(c => c.MaCombo, cancellationToken);

                if (dbCombos.Count != comboIds.Count)
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.BadRequest("Có combo bắp nước không tồn tại hoặc đã ngừng bán.");
                }

                foreach (var item in groupedCombos)
                {
                    var combo = dbCombos[item.MaCombo];
                    comboSubtotal += combo.DonGia * item.SoLuong;
                    comboEntities.Add(new ChiTietDatCombo
                    {
                        MaComboNo = combo.MaCombo,
                        SoLuong = item.SoLuong,
                        DonGiaApDung = combo.DonGia
                    });
                }
            }

            var tongTienGoc = seatSubtotal + comboSubtotal;

            // Giảm giá theo hạng thành viên.
            var memberDiscountRate = user.HangThanhVien?.TyLeGiamGia ?? 0m;
            var tienGiamHang = memberDiscountRate > 0m
                ? Math.Round(tongTienGoc * (memberDiscountRate / 100m), 0, MidpointRounding.AwayFromZero)
                : 0m;
            if (tienGiamHang > tongTienGoc)
            {
                tienGiamHang = tongTienGoc;
            }

            // Kiểm tra và giữ lượt voucher (KhuyenMai với UPDLOCK).
            KhuyenMai? appliedVoucher = null;
            decimal tienGiamVoucher = 0m;

            if (!string.IsNullOrWhiteSpace(request.MaVoucher))
            {
                var voucherCode = request.MaVoucher.Trim().ToUpperInvariant();
                appliedVoucher = await _db.KhuyenMais
                    .FromSqlRaw("SELECT * FROM dbo.KhuyenMai WITH (UPDLOCK, ROWLOCK) WHERE maVoucher = {0}", voucherCode)
                    .FirstOrDefaultAsync(cancellationToken);

                if (appliedVoucher is null || !appliedVoucher.TrangThai)
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.BadRequest("Mã ưu đãi không tồn tại hoặc đã ngừng áp dụng.");
                }

                var today = DateOnly.FromDateTime(now);
                if (today < appliedVoucher.NgayBatDau || today > appliedVoucher.NgayHetHan)
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.BadRequest("Mã ưu đãi đã hết hạn hoặc chưa tới ngày áp dụng.");
                }

                if (appliedVoucher.SoLuotDaDung >= appliedVoucher.SoLuotToiDa)
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.BadRequest("Mã ưu đãi đã hết lượt sử dụng.");
                }

                if (tongTienGoc < appliedVoucher.DonToiThieu)
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.BadRequest(
                        $"Đơn hàng cần tối thiểu {appliedVoucher.DonToiThieu:N0}đ để áp dụng mã {voucherCode}.");
                }

                if (appliedVoucher.MaHangNo.HasValue)
                {
                    var requiredRank = await _db.HangThanhViens
                        .AsNoTracking()
                        .FirstOrDefaultAsync(h => h.MaHang == appliedVoucher.MaHangNo.Value, cancellationToken);

                    if (requiredRank is not null && (user.HangThanhVien?.DiemToiThieu ?? 0) < requiredRank.DiemToiThieu)
                    {
                        await transaction.RollbackAsync(cancellationToken);
                        return ServiceResult<BookingDetailDto>.BadRequest(
                            $"Mã ưu đãi chỉ áp dụng từ hạng {requiredRank.TenHang} trở lên.");
                    }
                }

                var userVoucherUsed = await _db.DonDatVes
                    .AsNoTracking()
                    .CountAsync(d => d.MaNguoiDungNo == userId
                        && d.MaKhuyenMaiNo == appliedVoucher.MaKhuyenMai
                        && d.TrangThaiVe != "DA_HUY", cancellationToken);

                if (userVoucherUsed >= appliedVoucher.GioiHanMoiUser)
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return ServiceResult<BookingDetailDto>.BadRequest("Bạn đã dùng hết số lượt cho mã ưu đãi này.");
                }

                tienGiamVoucher = appliedVoucher.LoaiGiam switch
                {
                    "PHAN_TRAM" => Math.Round(tongTienGoc * (appliedVoucher.GiaTriGiam / 100m), 0, MidpointRounding.AwayFromZero),
                    "TIEN_MAT" => Math.Round(appliedVoucher.GiaTriGiam, 0, MidpointRounding.AwayFromZero),
                    _ => 0m
                };

                if (appliedVoucher.GiamToiDa.HasValue && tienGiamVoucher > appliedVoucher.GiamToiDa.Value)
                {
                    tienGiamVoucher = appliedVoucher.GiamToiDa.Value;
                }

                var maxVoucherDiscount = Math.Max(0m, tongTienGoc - tienGiamHang);
                if (tienGiamVoucher > maxVoucherDiscount)
                {
                    tienGiamVoucher = maxVoucherDiscount;
                }

                appliedVoucher.SoLuotDaDung += 1;
            }

            var tongThanhToan = Math.Max(0m, tongTienGoc - tienGiamHang - tienGiamVoucher);
            var maVeCode = GenerateBookingCode(now);
            var isFreeBooking = tongThanhToan == 0m;

            var booking = new DonDatVe
            {
                MaVeCode = maVeCode,
                MaNguoiDungNo = userId,
                MaSuatChieuNo = showtime.MaSuatChieu,
                MaPhongXemChungNo = request.MaPhongXemChung,
                MaKhuyenMaiNo = appliedVoucher?.MaKhuyenMai,
                TongTienGoc = tongTienGoc,
                TienGiamHang = tienGiamHang,
                TienGiamVoucher = tienGiamVoucher,
                TongThanhToan = tongThanhToan,
                MaQR = isFreeBooking ? $"CINENOW|{maVeCode}|FREE" : null,
                TrangThaiVe = isFreeBooking ? "SAP_XEM" : "CHO_THANH_TOAN",
                NgayDat = now,
                ThoiGianHetHan = isFreeBooking ? null : now.AddMinutes(BookingPaymentTimeoutMinutes),
                NgayHuy = null
            };

            foreach (var seat in seats)
            {
                booking.ChiTietVeGhes.Add(new ChiTietVeGhe
                {
                    MaGheNgoiNo = seat.MaGheNgoi,
                    GiaVeApDung = seatPriceMap[seat.MaGheNgoi],
                    TrangThaiGheVe = "DA_DAT"
                });
            }

            foreach (var combo in comboEntities)
            {
                booking.ChiTietDatCombos.Add(combo);
            }

            _db.DonDatVes.Add(booking);

            // Xóa các bản ghi GiuGheTam của user trong cùng transaction (theo Phần 9 dtb_CineNow.sql).
            var holdsToRemove = await _db.GiuGheTams
                .Where(h => h.MaSuatChieuNo == showtime.MaSuatChieu
                    && h.MaNguoiDungNo == userId
                    && (targetSeatIds.Contains(h.MaGheNgoiNo)
                        || (request.MaPhienGiu.HasValue && h.MaPhienGiu == request.MaPhienGiu.Value)))
                .ToListAsync(cancellationToken);

            if (holdsToRemove.Count > 0)
            {
                _db.GiuGheTams.RemoveRange(holdsToRemove);
            }

            await _db.SaveChangesAsync(cancellationToken);
            await transaction.CommitAsync(cancellationToken);
            createdBookingId = booking.MaDonDatVe;
        }
        catch (DbUpdateException ex) when (IsSqlUniqueViolation(ex))
        {
            await transaction.RollbackAsync(cancellationToken);
            _logger.LogWarning(ex, "Xung đột trùng ghế khi tạo booking suất {ShowtimeId}.", request.MaSuatChieu);
            return ServiceResult<BookingDetailDto>.Conflict(
                "Một hoặc nhiều ghế bạn chọn vừa được người khác đặt trước. Vui lòng tải lại sơ đồ ghế.");
        }

        var detail = await LoadBookingDetailAsync(createdBookingId, cancellationToken);
        return ServiceResult<BookingDetailDto>.Created(
            detail!,
            detail!.TrangThaiVe == "SAP_XEM"
                ? "Đặt vé thành công (đơn miễn phí đã tự động xác nhận)."
                : "Tạo đơn đặt vé thành công. Vui lòng hoàn tất thanh toán trước khi hết hạn.");
    }

    // ========================================================================
    // 5. GET /api/bookings/{id}
    // ========================================================================
    public async Task<ServiceResult<BookingDetailDto>> GetBookingByIdAsync(
        int bookingId,
        int currentUserId,
        bool isAdmin,
        CancellationToken cancellationToken)
    {
        await CleanupExpiredAsync(cancellationToken);

        var detail = await LoadBookingDetailAsync(bookingId, cancellationToken);
        if (detail is null)
        {
            return ServiceResult<BookingDetailDto>.NotFound("Không tìm thấy đơn đặt vé.");
        }

        if (!isAdmin && detail.MaNguoiDung != currentUserId)
        {
            return ServiceResult<BookingDetailDto>.Forbidden("Bạn không có quyền xem đơn đặt vé này.");
        }

        return ServiceResult<BookingDetailDto>.Ok(detail);
    }

    // ========================================================================
    // 6. POST /api/bookings/{id}/payments/mock
    // ========================================================================
    public async Task<ServiceResult<MockPaymentResponseDto>> ProcessMockPaymentAsync(
        int bookingId,
        int currentUserId,
        bool isAdmin,
        MockPaymentRequest request,
        CancellationToken cancellationToken)
    {
        var method = request.PhuongThuc.Trim().ToUpperInvariant();
        if (!AllowedPaymentMethods.Contains(method))
        {
            return ServiceResult<MockPaymentResponseDto>.BadRequest(
                "Phương thức thanh toán không hợp lệ. Chỉ chấp nhận: MOMO, ZALOPAY, THE_NGAN_HANG.");
        }

        await using var transaction = await _db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted, cancellationToken);
        try
        {
            // Khóa dòng DonDatVe bằng UPDLOCK để tránh race condition với sp_HuyDonQuaHanThanhToan.
            var booking = await _db.DonDatVes
                .FromSqlRaw("SELECT * FROM dbo.DonDatVe WITH (UPDLOCK, ROWLOCK) WHERE maDonDatVe = {0}", bookingId)
                .FirstOrDefaultAsync(cancellationToken);

            if (booking is null)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<MockPaymentResponseDto>.NotFound("Không tìm thấy đơn đặt vé.");
            }

            if (!isAdmin && booking.MaNguoiDungNo != currentUserId)
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<MockPaymentResponseDto>.Forbidden("Bạn không có quyền thanh toán đơn đặt vé này.");
            }

            if (booking.TrangThaiVe is "SAP_XEM" or "DA_SU_DUNG")
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<MockPaymentResponseDto>.Conflict("Đơn đặt vé này đã được thanh toán trước đó.");
            }

            if (string.Equals(booking.TrangThaiVe, "DA_HUY", StringComparison.OrdinalIgnoreCase))
            {
                await transaction.RollbackAsync(cancellationToken);
                return ServiceResult<MockPaymentResponseDto>.Conflict("Đơn đặt vé đã bị hủy và không thể thanh toán.");
            }

            var now = DateTime.Now;

            // Nếu đơn đã quá hạn ngay tại thời điểm thanh toán -> hủy đơn nhất quán để nhả ghế & hoàn voucher.
            if (booking.ThoiGianHetHan.HasValue && booking.ThoiGianHetHan.Value <= now)
            {
                booking.TrangThaiVe = "DA_HUY";
                booking.NgayHuy = now >= booking.NgayDat ? now : booking.NgayDat;

                var bookingSeats = await _db.ChiTietVeGhes
                    .Where(c => c.MaDonDatVeNo == booking.MaDonDatVe && c.TrangThaiGheVe == "DA_DAT")
                    .ToListAsync(cancellationToken);
                foreach (var seat in bookingSeats)
                {
                    seat.TrangThaiGheVe = "DA_HUY";
                }

                if (booking.MaKhuyenMaiNo.HasValue)
                {
                    var voucher = await _db.KhuyenMais
                        .FirstOrDefaultAsync(k => k.MaKhuyenMai == booking.MaKhuyenMaiNo.Value, cancellationToken);
                    if (voucher is not null && voucher.SoLuotDaDung > 0)
                    {
                        voucher.SoLuotDaDung -= 1;
                    }
                }

                await _db.SaveChangesAsync(cancellationToken);
                await transaction.CommitAsync(cancellationToken);

                return ServiceResult<MockPaymentResponseDto>.Conflict(
                    "Đơn đặt vé đã quá hạn thanh toán và đã được tự động hủy để nhả ghế.");
            }

            var user = await _db.NguoiDungs
                .Include(u => u.HangThanhVien)
                .FirstAsync(u => u.MaNguoiDung == booking.MaNguoiDungNo, cancellationToken);

            // Trường hợp đơn 0đ (giảm 100%): không ghi bản ghi ThanhToan do CK_ThanhToan_soTien > 0.
            if (booking.TongThanhToan <= 0m)
            {
                booking.TrangThaiVe = "SAP_XEM";
                booking.ThoiGianHetHan = null;
                booking.MaQR ??= $"CINENOW|{booking.MaVeCode}|{booking.MaDonDatVe}";

                await _db.SaveChangesAsync(cancellationToken);
                await transaction.CommitAsync(cancellationToken);

                return ServiceResult<MockPaymentResponseDto>.Ok(new MockPaymentResponseDto
                {
                    MaThanhToan = null,
                    MaDonDatVe = booking.MaDonDatVe,
                    MaVeCode = booking.MaVeCode,
                    PhuongThuc = method,
                    SoTien = 0m,
                    MaGiaoDichDoiTac = null,
                    TrangThaiThanhToan = "THANH_CONG",
                    TrangThaiVe = booking.TrangThaiVe,
                    MaQR = booking.MaQR,
                    DiemCinePointCongThem = 0,
                    TenHangHienTai = user.HangThanhVien?.TenHang ?? "Standard",
                    ThoiGianGiaoDich = now
                }, "Xác nhận đơn miễn phí thành công.");
            }

            var partnerTxId = string.IsNullOrWhiteSpace(request.MaGiaoDichDoiTac)
                ? $"MOCK-{booking.MaDonDatVe}-{Guid.NewGuid().ToString("N")[..12].ToUpperInvariant()}"
                : request.MaGiaoDichDoiTac.Trim();

            var payment = new ThanhToan
            {
                MaDonDatVeNo = booking.MaDonDatVe,
                PhuongThuc = method,
                SoTien = booking.TongThanhToan,
                MaGiaoDichDoiTac = partnerTxId,
                LoaiGiaoDich = "THANH_TOAN",
                TrangThai = request.GiaLapThanhCong ? "THANH_CONG" : "THAT_BAI",
                ThoiGianGiaoDich = now
            };

            _db.ThanhToans.Add(payment);

            int pointsEarned = 0;
            string currentRankName = user.HangThanhVien?.TenHang ?? "Standard";

            if (request.GiaLapThanhCong)
            {
                booking.TrangThaiVe = "SAP_XEM";
                booking.ThoiGianHetHan = null;
                booking.MaQR = $"CINENOW|{booking.MaVeCode}|{booking.MaDonDatVe}";

                pointsEarned = (int)(booking.TongThanhToan / 1000m);
                user.TongChiTieu += booking.TongThanhToan;

                if (pointsEarned > 0)
                {
                    user.DiemCinePoint += pointsEarned;
                    _db.LichSuDiems.Add(new LichSuDiem
                    {
                        MaNguoiDungNo = user.MaNguoiDung,
                        MaDonDatVeNo = booking.MaDonDatVe,
                        SoDiemThayDoi = pointsEarned,
                        LyDo = $"Tích điểm thanh toán đơn vé {booking.MaVeCode}",
                        NgayGiaoDich = now
                    });
                }

                var eligibleRank = await _db.HangThanhViens
                    .AsNoTracking()
                    .Where(h => h.DiemToiThieu <= user.DiemCinePoint || h.ChiTieuToiThieu <= user.TongChiTieu)
                    .OrderByDescending(h => h.DiemToiThieu)
                    .FirstOrDefaultAsync(cancellationToken);

                if (eligibleRank is not null && eligibleRank.DiemToiThieu > (user.HangThanhVien?.DiemToiThieu ?? 0))
                {
                    user.MaHangNo = eligibleRank.MaHang;
                    currentRankName = eligibleRank.TenHang;
                }

                _db.ThongBaos.Add(new ThongBao
                {
                    MaNguoiDungNo = user.MaNguoiDung,
                    TieuDe = "Đặt vé thành công",
                    NoiDung = $"Đơn vé {booking.MaVeCode} đã thanh toán {booking.TongThanhToan:N0}đ qua {method}.",
                    LoaiThongBao = "VE_PHIM",
                    DuLieuLienKet = $"/api/bookings/{booking.MaDonDatVe}",
                    DaDoc = false,
                    NgayTao = now
                });
            }

            await _db.SaveChangesAsync(cancellationToken);
            await transaction.CommitAsync(cancellationToken);

            var response = new MockPaymentResponseDto
            {
                MaThanhToan = payment.MaThanhToan,
                MaDonDatVe = booking.MaDonDatVe,
                MaVeCode = booking.MaVeCode,
                PhuongThuc = payment.PhuongThuc,
                SoTien = payment.SoTien,
                MaGiaoDichDoiTac = payment.MaGiaoDichDoiTac,
                TrangThaiThanhToan = payment.TrangThai,
                TrangThaiVe = booking.TrangThaiVe,
                MaQR = booking.MaQR,
                DiemCinePointCongThem = pointsEarned,
                TenHangHienTai = currentRankName,
                ThoiGianGiaoDich = payment.ThoiGianGiaoDich
            };

            return ServiceResult<MockPaymentResponseDto>.Ok(
                response,
                request.GiaLapThanhCong
                    ? "Thanh toán mô phỏng thành công. Vé đã sẵn sàng sử dụng."
                    : "Thanh toán mô phỏng thất bại. Đơn vẫn đang chờ thanh toán cho đến khi hết hạn.");
        }
        catch (DbUpdateException ex) when (IsSqlUniqueViolation(ex))
        {
            await transaction.RollbackAsync(cancellationToken);
            _logger.LogWarning(ex, "Trùng mã giao dịch đối tác khi thanh toán đơn {BookingId}.", bookingId);
            return ServiceResult<MockPaymentResponseDto>.Conflict("Mã giao dịch thanh toán đã được ghi nhận trước đó.");
        }
    }

    // ========================================================================
    // 7. GET /api/admin/bookings
    // ========================================================================
    public async Task<ServiceResult<AdminBookingListResponseDto>> GetAdminBookingsAsync(
        string? status,
        int? showtimeId,
        string? keyword,
        DateOnly? fromDate,
        DateOnly? toDate,
        int page,
        int pageSize,
        CancellationToken cancellationToken)
    {
        await CleanupExpiredAsync(cancellationToken);

        page = page < 1 ? 1 : page;
        pageSize = Math.Clamp(pageSize, 1, 100);

        var query = _db.DonDatVes.AsNoTracking().AsQueryable();

        if (!string.IsNullOrWhiteSpace(status))
        {
            var normalizedStatus = status.Trim().ToUpperInvariant();
            query = query.Where(d => d.TrangThaiVe == normalizedStatus);
        }

        if (showtimeId.HasValue)
        {
            query = query.Where(d => d.MaSuatChieuNo == showtimeId.Value);
        }

        if (fromDate.HasValue)
        {
            query = query.Where(d => d.SuatChieu.NgayChieu >= fromDate.Value);
        }

        if (toDate.HasValue)
        {
            query = query.Where(d => d.SuatChieu.NgayChieu <= toDate.Value);
        }

        if (!string.IsNullOrWhiteSpace(keyword))
        {
            var term = keyword.Trim();
            query = query.Where(d =>
                d.MaVeCode.Contains(term)
                || d.NguoiDung.HoTen.Contains(term)
                || d.NguoiDung.Email.Contains(term)
                || d.NguoiDung.SoDienThoai.Contains(term)
                || d.SuatChieu.Phim.TenPhim.Contains(term));
        }

        var totalCount = await query.CountAsync(cancellationToken);
        var pendingCount = await query.CountAsync(d => d.TrangThaiVe == "CHO_THANH_TOAN", cancellationToken);
        var paidCount = await query.CountAsync(d => d.TrangThaiVe == "SAP_XEM" || d.TrangThaiVe == "DA_SU_DUNG", cancellationToken);
        var cancelledCount = await query.CountAsync(d => d.TrangThaiVe == "DA_HUY", cancellationToken);
        var totalPaidRevenue = await query
            .Where(d => d.TrangThaiVe == "SAP_XEM" || d.TrangThaiVe == "DA_SU_DUNG")
            .SumAsync(d => (decimal?)d.TongThanhToan, cancellationToken) ?? 0m;

        var items = await query
            .OrderByDescending(d => d.NgayDat)
            .ThenByDescending(d => d.MaDonDatVe)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .Select(d => new AdminBookingListItemDto
            {
                MaDonDatVe = d.MaDonDatVe,
                MaVeCode = d.MaVeCode,
                TenNguoiDung = d.NguoiDung.HoTen,
                EmailNguoiDung = d.NguoiDung.Email,
                SoDienThoaiNguoiDung = d.NguoiDung.SoDienThoai,
                MaSuatChieu = d.MaSuatChieuNo,
                TenPhim = d.SuatChieu.Phim.TenPhim,
                TenRap = d.SuatChieu.PhongChieu.RapChieu.TenRap,
                TenPhong = d.SuatChieu.PhongChieu.TenPhong,
                TenDinhDang = d.SuatChieu.PhongChieu.DinhDangChieu.TenDinhDang,
                NgayChieu = d.SuatChieu.NgayChieu,
                GioBatDau = d.SuatChieu.GioBatDau,
                SeatCodes = d.ChiTietVeGhes
                    .OrderBy(c => c.GheNgoi.ToaDoY)
                    .ThenBy(c => c.GheNgoi.ToaDoX)
                    .Select(c => c.GheNgoi.KyHieuGhe)
                    .ToList(),
                SoLuongGhe = d.ChiTietVeGhes.Count,
                TongThanhToan = d.TongThanhToan,
                TrangThaiVe = d.TrangThaiVe,
                PhuongThucThanhToanMoiNhat = d.ThanhToans
                    .OrderByDescending(t => t.ThoiGianGiaoDich)
                    .Select(t => t.PhuongThuc)
                    .FirstOrDefault(),
                TrangThaiThanhToanMoiNhat = d.ThanhToans
                    .OrderByDescending(t => t.ThoiGianGiaoDich)
                    .Select(t => t.TrangThai)
                    .FirstOrDefault(),
                NgayDat = d.NgayDat,
                ThoiGianHetHan = d.ThoiGianHetHan,
                NgayHuy = d.NgayHuy
            })
            .ToListAsync(cancellationToken);

        var response = new AdminBookingListResponseDto
        {
            Page = page,
            PageSize = pageSize,
            TotalCount = totalCount,
            Summary = new AdminBookingSummaryDto
            {
                TotalBookings = totalCount,
                PendingPaymentCount = pendingCount,
                PaidCount = paidCount,
                CancelledCount = cancelledCount,
                TotalPaidRevenue = totalPaidRevenue
            },
            Items = items
        };

        return ServiceResult<AdminBookingListResponseDto>.Ok(response);
    }

    // ========================================================================
    // Helpers
    // ========================================================================
    private async Task<BookingDetailDto?> LoadBookingDetailAsync(int bookingId, CancellationToken cancellationToken)
    {
        return await _db.DonDatVes
            .AsNoTracking()
            .Where(d => d.MaDonDatVe == bookingId)
            .Select(d => new BookingDetailDto
            {
                MaDonDatVe = d.MaDonDatVe,
                MaVeCode = d.MaVeCode,
                MaNguoiDung = d.MaNguoiDungNo,
                TenNguoiDung = d.NguoiDung.HoTen,
                EmailNguoiDung = d.NguoiDung.Email,
                SoDienThoaiNguoiDung = d.NguoiDung.SoDienThoai,
                MaSuatChieu = d.MaSuatChieuNo,
                MaPhim = d.SuatChieu.MaPhimNo,
                TenPhim = d.SuatChieu.Phim.TenPhim,
                DuongDanPoster = d.SuatChieu.Phim.DuongDanPoster,
                PhanLoaiTuoi = d.SuatChieu.Phim.PhanLoaiTuoi,
                MaRapChieu = d.SuatChieu.PhongChieu.MaRapChieuNo,
                TenRap = d.SuatChieu.PhongChieu.RapChieu.TenRap,
                TenNgan = d.SuatChieu.PhongChieu.RapChieu.TenNgan,
                MaPhongChieu = d.SuatChieu.MaPhongChieuNo,
                TenPhong = d.SuatChieu.PhongChieu.TenPhong,
                Tang = d.SuatChieu.PhongChieu.Tang,
                TenDinhDang = d.SuatChieu.PhongChieu.DinhDangChieu.TenDinhDang,
                NgayChieu = d.SuatChieu.NgayChieu,
                GioBatDau = d.SuatChieu.GioBatDau,
                GioKetThuc = d.SuatChieu.GioKetThuc,
                MaPhongXemChung = d.MaPhongXemChungNo,
                MaVoucher = d.KhuyenMai != null ? d.KhuyenMai.MaVoucher : null,
                TongTienGoc = d.TongTienGoc,
                TienGiamHang = d.TienGiamHang,
                TienGiamVoucher = d.TienGiamVoucher,
                TongThanhToan = d.TongThanhToan,
                MaQR = d.MaQR,
                TrangThaiVe = d.TrangThaiVe,
                NgayDat = d.NgayDat,
                ThoiGianHetHan = d.ThoiGianHetHan,
                NgayHuy = d.NgayHuy,
                Seats = d.ChiTietVeGhes
                    .OrderBy(c => c.GheNgoi.ToaDoY)
                    .ThenBy(c => c.GheNgoi.ToaDoX)
                    .Select(c => new BookingSeatItemDto
                    {
                        MaChiTietVeGhe = c.MaChiTietVeGhe,
                        MaGheNgoi = c.MaGheNgoiNo,
                        KyHieuGhe = c.GheNgoi.KyHieuGhe,
                        TenLoaiGhe = c.GheNgoi.LoaiGhe.TenLoaiGhe,
                        GiaVeApDung = c.GiaVeApDung,
                        TrangThaiGheVe = c.TrangThaiGheVe
                    })
                    .ToList(),
                Combos = d.ChiTietDatCombos
                    .Select(cb => new BookingComboItemDto
                    {
                        MaCombo = cb.MaComboNo,
                        TenCombo = cb.ComboBapNuoc.TenCombo,
                        SoLuong = cb.SoLuong,
                        DonGiaApDung = cb.DonGiaApDung,
                        ThanhTien = cb.DonGiaApDung * cb.SoLuong
                    })
                    .ToList(),
                Payments = d.ThanhToans
                    .OrderByDescending(t => t.ThoiGianGiaoDich)
                    .Select(t => new BookingPaymentItemDto
                    {
                        MaThanhToan = t.MaThanhToan,
                        PhuongThuc = t.PhuongThuc,
                        SoTien = t.SoTien,
                        MaGiaoDichDoiTac = t.MaGiaoDichDoiTac,
                        LoaiGiaoDich = t.LoaiGiaoDich,
                        TrangThai = t.TrangThai,
                        ThoiGianGiaoDich = t.ThoiGianGiaoDich
                    })
                    .ToList()
            })
            .FirstOrDefaultAsync(cancellationToken);
    }

    private static DateTime TruncateToSeconds(DateTime value)
        => new(value.Year, value.Month, value.Day, value.Hour, value.Minute, value.Second, value.Kind);

    private static string GenerateBookingCode(DateTime now)
        => $"CN-{now:yyMMdd}-{Random.Shared.Next(100000, 999999)}";

    private static bool IsSqlUniqueViolation(DbUpdateException ex)
        => ex.InnerException is SqlException sqlEx && sqlEx.Number is 2601 or 2627;
}
