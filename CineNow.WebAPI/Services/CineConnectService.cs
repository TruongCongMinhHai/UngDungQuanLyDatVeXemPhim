using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.CineConnect;
using CineNow.WebAPI.Models;
using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Services;

public class CineConnectResult<T>
{
    public int StatusCode { get; init; }
    public bool IsSuccess => StatusCode is >= 200 and < 300;
    public string Message { get; init; } = string.Empty;
    public T? Data { get; init; }

    public static CineConnectResult<T> Ok(T data, string message = "Thành công") => new()
    {
        StatusCode = StatusCodes.Status200OK,
        Message = message,
        Data = data
    };

    public static CineConnectResult<T> Created(T data, string message = "Tạo thành công") => new()
    {
        StatusCode = StatusCodes.Status201Created,
        Message = message,
        Data = data
    };

    public static CineConnectResult<T> BadRequest(string message) => new()
    {
        StatusCode = StatusCodes.Status400BadRequest,
        Message = message
    };

    public static CineConnectResult<T> Forbidden(string message) => new()
    {
        StatusCode = StatusCodes.Status403Forbidden,
        Message = message
    };

    public static CineConnectResult<T> NotFound(string message) => new()
    {
        StatusCode = StatusCodes.Status404NotFound,
        Message = message
    };

    public static CineConnectResult<T> Conflict(string message) => new()
    {
        StatusCode = StatusCodes.Status409Conflict,
        Message = message
    };
}

/// <summary>
/// Nghiệp vụ CineConnect: bạn bè, lời mời kết bạn, rủ xem phim (MOI_XEM_PHIM),
/// chat 1-1 (TinNhan) và danh sách phim muốn xem chung (DanhSachXemChung).
/// Tuân thủ đúng schema CineMatchDB hiện có, không mở rộng bảng ngoài phạm vi.
/// </summary>
public class CineConnectService
{
    private readonly CineNowDbContext _db;

    public CineConnectService(CineNowDbContext db)
    {
        _db = db;
    }

    // ========================================================================
    // 1. Khám phá bạn xem phim & Danh sách bạn bè
    // ========================================================================

    public async Task<CineConnectResult<List<CineConnectUserDto>>> DiscoverUsersAsync(
        int currentUserId,
        string? genre,
        string? keyword,
        CancellationToken cancellationToken)
    {
        var myGenreIds = await _db.SoThichTheLoais
            .AsNoTracking()
            .Where(s => s.MaNguoiDungNo == currentUserId)
            .Select(s => s.MaTheLoaiNo)
            .ToListAsync(cancellationToken);
        var myGenreSet = myGenreIds.ToHashSet();

        var myWatchlistIds = await _db.DanhSachXemChungs
            .AsNoTracking()
            .Where(w => w.MaNguoiDungNo == currentUserId)
            .Select(w => w.MaPhimNo)
            .ToListAsync(cancellationToken);
        var myWatchSet = myWatchlistIds.ToHashSet();

        var connections = await _db.KetNoiBanBes
            .AsNoTracking()
            .Where(k => k.MaNguoiDungGuiNo == currentUserId || k.MaNguoiDungNhanNo == currentUserId)
            .ToListAsync(cancellationToken);

        var connectionByPeer = new Dictionary<int, KetNoiBanBe>();
        foreach (var conn in connections)
        {
            var peerId = conn.MaNguoiDungGuiNo == currentUserId ? conn.MaNguoiDungNhanNo : conn.MaNguoiDungGuiNo;
            connectionByPeer[peerId] = conn;
        }

        var query = _db.NguoiDungs
            .AsNoTracking()
            .Include(u => u.HangThanhVien)
            .Include(u => u.SoThichTheLoais)
                .ThenInclude(st => st.TheLoai)
            .Include(u => u.DanhSachXemChungs)
                .ThenInclude(w => w.Phim)
            .Where(u => u.MaNguoiDung != currentUserId && u.TrangThaiHoatDong);

        if (!string.IsNullOrWhiteSpace(keyword))
        {
            var term = keyword.Trim();
            query = query.Where(u =>
                u.HoTen.Contains(term)
                || (u.TenTaiKhoan != null && u.TenTaiKhoan.Contains(term))
                || (u.TieuSu != null && u.TieuSu.Contains(term)));
        }

        var users = await query.ToListAsync(cancellationToken);

        var results = new List<CineConnectUserDto>(users.Count);
        foreach (var u in users)
        {
            var genres = u.SoThichTheLoais.Select(st => st.TheLoai.TenTheLoai).Distinct().ToList();
            if (!string.IsNullOrWhiteSpace(genre)
                && !genres.Any(g => g.Contains(genre.Trim(), StringComparison.OrdinalIgnoreCase)))
            {
                continue;
            }

            var peerGenreIds = u.SoThichTheLoais.Select(st => st.MaTheLoaiNo).ToHashSet();
            var peerWatchIds = u.DanhSachXemChungs.Select(w => w.MaPhimNo).ToHashSet();

            var matchPercent = CalculateMatchPercent(myGenreSet, peerGenreIds, myWatchSet, peerWatchIds);
            var (status, connId) = ResolveConnectionStatus(currentUserId, u.MaNguoiDung, connectionByPeer);

            results.Add(new CineConnectUserDto
            {
                MaNguoiDung = u.MaNguoiDung,
                HoTen = u.HoTen,
                TenTaiKhoan = u.TenTaiKhoan,
                AnhDaiDien = u.AnhDaiDien,
                TieuSu = u.TieuSu,
                TenHang = u.HangThanhVien?.TenHang ?? "Standard",
                TheLoaiYeuThich = genres,
                PhimMuonXem = u.DanhSachXemChungs.Select(w => w.Phim.TenPhim).Distinct().ToList(),
                MatchPercent = matchPercent,
                ConnectionStatus = status,
                MaKetNoi = connId
            });
        }

        var ordered = results
            .OrderByDescending(x => x.ConnectionStatus == "FRIEND")
            .ThenByDescending(x => x.MatchPercent)
            .ThenBy(x => x.HoTen)
            .ToList();

        return CineConnectResult<List<CineConnectUserDto>>.Ok(ordered);
    }

    public async Task<CineConnectResult<List<CineConnectUserDto>>> GetFriendsAsync(
        int currentUserId,
        CancellationToken cancellationToken)
    {
        var all = await DiscoverUsersAsync(currentUserId, genre: null, keyword: null, cancellationToken);
        var friends = all.Data!.Where(u => u.ConnectionStatus == "FRIEND").ToList();
        return CineConnectResult<List<CineConnectUserDto>>.Ok(friends);
    }

    public async Task<CineConnectResult<FriendRequestsOverviewDto>> GetFriendRequestsAsync(
        int currentUserId,
        CancellationToken cancellationToken)
    {
        var pending = await _db.KetNoiBanBes
            .AsNoTracking()
            .Include(k => k.NguoiDungGui)
            .Include(k => k.NguoiDungNhan)
            .Where(k => k.TrangThai == "CHO_XAC_NHAN"
                && (k.MaNguoiDungGuiNo == currentUserId || k.MaNguoiDungNhanNo == currentUserId))
            .OrderByDescending(k => k.NgayTao)
            .ToListAsync(cancellationToken);

        var overview = new FriendRequestsOverviewDto();
        foreach (var item in pending)
        {
            if (item.MaNguoiDungNhanNo == currentUserId)
            {
                overview.Incoming.Add(new FriendRequestItemDto
                {
                    MaKetNoi = item.MaKetNoi,
                    MaNguoiDung = item.NguoiDungGui.MaNguoiDung,
                    HoTen = item.NguoiDungGui.HoTen,
                    TenTaiKhoan = item.NguoiDungGui.TenTaiKhoan,
                    AnhDaiDien = item.NguoiDungGui.AnhDaiDien,
                    TieuSu = item.NguoiDungGui.TieuSu,
                    TrangThai = item.TrangThai,
                    Direction = "INCOMING",
                    NgayTao = item.NgayTao
                });
            }
            else
            {
                overview.Outgoing.Add(new FriendRequestItemDto
                {
                    MaKetNoi = item.MaKetNoi,
                    MaNguoiDung = item.NguoiDungNhan.MaNguoiDung,
                    HoTen = item.NguoiDungNhan.HoTen,
                    TenTaiKhoan = item.NguoiDungNhan.TenTaiKhoan,
                    AnhDaiDien = item.NguoiDungNhan.AnhDaiDien,
                    TieuSu = item.NguoiDungNhan.TieuSu,
                    TrangThai = item.TrangThai,
                    Direction = "OUTGOING",
                    NgayTao = item.NgayTao
                });
            }
        }

        return CineConnectResult<FriendRequestsOverviewDto>.Ok(overview);
    }

    // ========================================================================
    // 2. Gửi / Chấp nhận / Từ chối / Hủy kết bạn
    // ========================================================================

    public async Task<CineConnectResult<FriendConnectionResponseDto>> SendFriendRequestAsync(
        int currentUserId,
        int targetUserId,
        CancellationToken cancellationToken)
    {
        if (currentUserId == targetUserId)
        {
            return CineConnectResult<FriendConnectionResponseDto>.BadRequest("Không thể tự gửi lời mời kết bạn cho chính mình.");
        }

        var targetUser = await _db.NguoiDungs
            .AsNoTracking()
            .FirstOrDefaultAsync(u => u.MaNguoiDung == targetUserId && u.TrangThaiHoatDong, cancellationToken);
        if (targetUser is null)
        {
            return CineConnectResult<FriendConnectionResponseDto>.NotFound("Không tìm thấy người dùng nhận lời mời.");
        }

        var sender = await _db.NguoiDungs
            .AsNoTracking()
            .FirstAsync(u => u.MaNguoiDung == currentUserId, cancellationToken);

        var (minId, maxId) = currentUserId < targetUserId
            ? (currentUserId, targetUserId)
            : (targetUserId, currentUserId);

        var existing = await _db.KetNoiBanBes
            .FirstOrDefaultAsync(k => k.CapNho == minId && k.CapLon == maxId, cancellationToken);

        var now = DateTime.Now;

        if (existing is not null)
        {
            if (existing.TrangThai == "BAN_BE")
            {
                return CineConnectResult<FriendConnectionResponseDto>.Conflict("Hai bạn đã là bạn bè trên CineConnect.");
            }

            if (existing.TrangThai == "CHO_XAC_NHAN")
            {
                return CineConnectResult<FriendConnectionResponseDto>.Conflict(
                    existing.MaNguoiDungGuiNo == currentUserId
                        ? "Bạn đã gửi lời mời kết bạn trước đó và đang chờ phản hồi."
                        : "Người này đã gửi lời mời kết bạn cho bạn. Hãy chấp nhận trong danh sách lời mời.");
            }

            // Nếu trước đó đã TU_CHOI -> cập nhật lại thành CHO_XAC_NHAN theo chiều mới để tránh vi phạm UQ_KetNoiBanBe_CapKhongHuong.
            existing.MaNguoiDungGuiNo = currentUserId;
            existing.MaNguoiDungNhanNo = targetUserId;
            existing.TrangThai = "CHO_XAC_NHAN";
            existing.NgayCapNhat = now;
        }
        else
        {
            existing = new KetNoiBanBe
            {
                MaNguoiDungGuiNo = currentUserId,
                MaNguoiDungNhanNo = targetUserId,
                TrangThai = "CHO_XAC_NHAN",
                NgayTao = now,
                NgayCapNhat = null
            };
            _db.KetNoiBanBes.Add(existing);
        }

        _db.ThongBaos.Add(new ThongBao
        {
            MaNguoiDungNo = targetUserId,
            TieuDe = "Lời mời kết bạn mới",
            NoiDung = $"{sender.HoTen} muốn kết bạn với bạn trên CineConnect.",
            LoaiThongBao = "KET_BAN",
            DuLieuLienKet = "/api/friends/requests",
            DaDoc = false,
            NgayTao = now
        });

        try
        {
            await _db.SaveChangesAsync(cancellationToken);
        }
        catch (DbUpdateException ex) when (IsSqlUniqueViolation(ex))
        {
            return CineConnectResult<FriendConnectionResponseDto>.Conflict("Yêu cầu kết bạn đã tồn tại.");
        }

        return CineConnectResult<FriendConnectionResponseDto>.Created(ToConnectionDto(existing), "Đã gửi lời mời kết bạn.");
    }

    public async Task<CineConnectResult<FriendConnectionResponseDto>> RespondFriendRequestAsync(
        int currentUserId,
        int connectionId,
        bool accept,
        CancellationToken cancellationToken)
    {
        var conn = await _db.KetNoiBanBes
            .FirstOrDefaultAsync(k => k.MaKetNoi == connectionId, cancellationToken);

        if (conn is null)
        {
            return CineConnectResult<FriendConnectionResponseDto>.NotFound("Không tìm thấy lời mời kết bạn.");
        }

        if (conn.MaNguoiDungNhanNo != currentUserId)
        {
            return CineConnectResult<FriendConnectionResponseDto>.Forbidden("Chỉ người nhận mới có quyền phản hồi lời mời kết bạn này.");
        }

        if (conn.TrangThai != "CHO_XAC_NHAN")
        {
            return CineConnectResult<FriendConnectionResponseDto>.Conflict($"Lời mời kết bạn không còn ở trạng thái chờ xác nhận (hiện tại: {conn.TrangThai}).");
        }

        var now = DateTime.Now;
        conn.TrangThai = accept ? "BAN_BE" : "TU_CHOI";
        conn.NgayCapNhat = now;

        if (accept)
        {
            var responder = await _db.NguoiDungs
                .AsNoTracking()
                .FirstAsync(u => u.MaNguoiDung == currentUserId, cancellationToken);

            _db.ThongBaos.Add(new ThongBao
            {
                MaNguoiDungNo = conn.MaNguoiDungGuiNo,
                TieuDe = "Đã trở thành bạn bè",
                NoiDung = $"{responder.HoTen} đã chấp nhận lời mời kết bạn của bạn.",
                LoaiThongBao = "KET_BAN",
                DuLieuLienKet = "/api/friends",
                DaDoc = false,
                NgayTao = now
            });
        }

        await _db.SaveChangesAsync(cancellationToken);

        return CineConnectResult<FriendConnectionResponseDto>.Ok(
            ToConnectionDto(conn),
            accept ? "Đã chấp nhận kết bạn." : "Đã từ chối lời mời kết bạn.");
    }

    public async Task<CineConnectResult<object>> RemoveConnectionAsync(
        int currentUserId,
        int peerUserId,
        CancellationToken cancellationToken)
    {
        var (minId, maxId) = currentUserId < peerUserId
            ? (currentUserId, peerUserId)
            : (peerUserId, currentUserId);

        var conn = await _db.KetNoiBanBes
            .FirstOrDefaultAsync(k => k.CapNho == minId && k.CapLon == maxId, cancellationToken);

        if (conn is null)
        {
            return CineConnectResult<object>.NotFound("Không tìm thấy kết nối giữa hai tài khoản.");
        }

        _db.KetNoiBanBes.Remove(conn);
        await _db.SaveChangesAsync(cancellationToken);

        return CineConnectResult<object>.Ok(new { removedConnectionId = conn.MaKetNoi }, "Đã xóa kết nối bạn bè.");
    }

    // ========================================================================
    // 3. Lời mời xem phim (MOI_XEM_PHIM) & Nhắn tin 1-1 (TinNhan)
    // ========================================================================

    public async Task<CineConnectResult<List<ChatMessageItemDto>>> GetMovieInvitationsAsync(
        int currentUserId,
        CancellationToken cancellationToken)
    {
        var items = await _db.TinNhans
            .AsNoTracking()
            .Include(t => t.NguoiDungGui)
            .Include(t => t.NguoiDungNhan)
            .Include(t => t.Phim)
            .Where(t => t.LoaiTinNhan == "MOI_XEM_PHIM"
                && (t.MaNguoiDungGuiNo == currentUserId || t.MaNguoiDungNhanNo == currentUserId))
            .OrderByDescending(t => t.ThoiGianGui)
            .Take(50)
            .ToListAsync(cancellationToken);

        return CineConnectResult<List<ChatMessageItemDto>>.Ok(
            items.Select(t => ToMessageDto(t, currentUserId)).ToList());
    }

    public async Task<CineConnectResult<ChatMessageItemDto>> SendMovieInvitationAsync(
        int currentUserId,
        SendMovieInviteRequestDto request,
        CancellationToken cancellationToken)
    {
        if (currentUserId == request.RecipientUserId)
        {
            return CineConnectResult<ChatMessageItemDto>.BadRequest("Không thể tự gửi lời mời xem phim cho chính mình.");
        }

        if (!await AreFriendsAsync(currentUserId, request.RecipientUserId, cancellationToken))
        {
            return CineConnectResult<ChatMessageItemDto>.Forbidden("Chỉ có thể gửi lời mời xem phim cho người đã là bạn bè.");
        }

        var movie = await _db.Phims
            .AsNoTracking()
            .FirstOrDefaultAsync(p => p.MaPhim == request.MaPhim, cancellationToken);
        if (movie is null)
        {
            return CineConnectResult<ChatMessageItemDto>.NotFound("Không tìm thấy phim được mời.");
        }

        var sender = await _db.NguoiDungs
            .AsNoTracking()
            .FirstAsync(u => u.MaNguoiDung == currentUserId, cancellationToken);

        var now = DateTime.Now;
        var text = string.IsNullOrWhiteSpace(request.NoiDung)
            ? $"Đi xem phim {movie.TenPhim} cùng mình nhé!"
            : request.NoiDung.Trim();

        var msg = new TinNhan
        {
            MaNguoiDungGuiNo = currentUserId,
            MaNguoiDungNhanNo = request.RecipientUserId,
            LoaiTinNhan = "MOI_XEM_PHIM",
            NoiDung = text,
            MaPhimNo = movie.MaPhim,
            ThoiGianMoiChieu = request.ThoiGianMoiChieu,
            TrangThaiLoiMoi = "CHO_PHAN_HOI",
            DaDoc = false,
            ThoiGianGui = now
        };

        _db.TinNhans.Add(msg);
        _db.ThongBaos.Add(new ThongBao
        {
            MaNguoiDungNo = request.RecipientUserId,
            TieuDe = "Lời mời đi xem phim",
            NoiDung = $"{sender.HoTen} mời bạn đi xem phim {movie.TenPhim}.",
            LoaiThongBao = "TIN_NHAN",
            DuLieuLienKet = "/api/invitations",
            DaDoc = false,
            NgayTao = now
        });

        await _db.SaveChangesAsync(cancellationToken);

        var loaded = await LoadMessageByIdAsync(msg.MaTinNhan, cancellationToken);
        return CineConnectResult<ChatMessageItemDto>.Created(
            ToMessageDto(loaded!, currentUserId),
            "Đã gửi lời mời xem phim.");
    }

    public async Task<CineConnectResult<ChatMessageItemDto>> RespondMovieInvitationAsync(
        int currentUserId,
        long messageId,
        bool accept,
        CancellationToken cancellationToken)
    {
        var msg = await _db.TinNhans
            .Include(t => t.NguoiDungGui)
            .Include(t => t.NguoiDungNhan)
            .Include(t => t.Phim)
            .FirstOrDefaultAsync(t => t.MaTinNhan == messageId && t.LoaiTinNhan == "MOI_XEM_PHIM", cancellationToken);

        if (msg is null)
        {
            return CineConnectResult<ChatMessageItemDto>.NotFound("Không tìm thấy lời mời xem phim.");
        }

        if (msg.MaNguoiDungNhanNo != currentUserId)
        {
            return CineConnectResult<ChatMessageItemDto>.Forbidden("Chỉ người nhận mới có quyền phản hồi lời mời xem phim này.");
        }

        if (msg.TrangThaiLoiMoi != "CHO_PHAN_HOI")
        {
            return CineConnectResult<ChatMessageItemDto>.Conflict("Lời mời xem phim này đã được phản hồi trước đó.");
        }

        var now = DateTime.Now;
        msg.TrangThaiLoiMoi = accept ? "DA_CHAP_NHAN" : "DA_TU_CHOI";
        msg.DaDoc = true;
        msg.ThoiGianDoc = now;

        _db.ThongBaos.Add(new ThongBao
        {
            MaNguoiDungNo = msg.MaNguoiDungGuiNo,
            TieuDe = accept ? "Lời mời xem phim được chấp nhận" : "Lời mời xem phim bị từ chối",
            NoiDung = $"{msg.NguoiDungNhan.HoTen} đã {(accept ? "đồng ý" : "từ chối")} lời mời xem phim {msg.Phim?.TenPhim ?? ""}.",
            LoaiThongBao = "TIN_NHAN",
            DuLieuLienKet = $"/api/messages/{currentUserId}",
            DaDoc = false,
            NgayTao = now
        });

        await _db.SaveChangesAsync(cancellationToken);

        return CineConnectResult<ChatMessageItemDto>.Ok(
            ToMessageDto(msg, currentUserId),
            accept ? "Đã chấp nhận lời mời xem phim." : "Đã từ chối lời mời xem phim.");
    }

    public async Task<CineConnectResult<List<ChatMessageItemDto>>> GetConversationAsync(
        int currentUserId,
        int peerUserId,
        CancellationToken cancellationToken)
    {
        if (currentUserId == peerUserId)
        {
            return CineConnectResult<List<ChatMessageItemDto>>.BadRequest("Mã người dùng hội thoại không hợp lệ.");
        }

        var peerExists = await _db.NguoiDungs
            .AsNoTracking()
            .AnyAsync(u => u.MaNguoiDung == peerUserId, cancellationToken);
        if (!peerExists)
        {
            return CineConnectResult<List<ChatMessageItemDto>>.NotFound("Không tìm thấy người dùng.");
        }

        var now = DateTime.Now;
        var unreadIncoming = await _db.TinNhans
            .Where(t => t.MaNguoiDungGuiNo == peerUserId
                && t.MaNguoiDungNhanNo == currentUserId
                && !t.DaDoc)
            .ToListAsync(cancellationToken);

        if (unreadIncoming.Count > 0)
        {
            foreach (var u in unreadIncoming)
            {
                u.DaDoc = true;
                u.ThoiGianDoc = now;
            }
            await _db.SaveChangesAsync(cancellationToken);
        }

        var messages = await _db.TinNhans
            .AsNoTracking()
            .Include(t => t.NguoiDungGui)
            .Include(t => t.NguoiDungNhan)
            .Include(t => t.Phim)
            .Where(t =>
                (t.MaNguoiDungGuiNo == currentUserId && t.MaNguoiDungNhanNo == peerUserId)
                || (t.MaNguoiDungGuiNo == peerUserId && t.MaNguoiDungNhanNo == currentUserId))
            .OrderBy(t => t.ThoiGianGui)
            .ThenBy(t => t.MaTinNhan)
            .Take(100)
            .ToListAsync(cancellationToken);

        return CineConnectResult<List<ChatMessageItemDto>>.Ok(
            messages.Select(m => ToMessageDto(m, currentUserId)).ToList());
    }

    public async Task<CineConnectResult<ChatMessageItemDto>> SendTextMessageAsync(
        int currentUserId,
        int peerUserId,
        string noiDung,
        CancellationToken cancellationToken)
    {
        if (currentUserId == peerUserId)
        {
            return CineConnectResult<ChatMessageItemDto>.BadRequest("Không thể tự nhắn tin cho chính mình.");
        }

        var trimmed = noiDung.Trim();
        if (string.IsNullOrWhiteSpace(trimmed))
        {
            return CineConnectResult<ChatMessageItemDto>.BadRequest("Nội dung tin nhắn không được để trống.");
        }

        if (!await AreFriendsAsync(currentUserId, peerUserId, cancellationToken))
        {
            return CineConnectResult<ChatMessageItemDto>.Forbidden("Chỉ có thể nhắn tin với người đã là bạn bè trên CineConnect.");
        }

        var msg = new TinNhan
        {
            MaNguoiDungGuiNo = currentUserId,
            MaNguoiDungNhanNo = peerUserId,
            LoaiTinNhan = "VAN_BAN",
            NoiDung = trimmed,
            DaDoc = false,
            ThoiGianGui = DateTime.Now
        };

        _db.TinNhans.Add(msg);
        await _db.SaveChangesAsync(cancellationToken);

        var loaded = await LoadMessageByIdAsync(msg.MaTinNhan, cancellationToken);
        return CineConnectResult<ChatMessageItemDto>.Created(
            ToMessageDto(loaded!, currentUserId),
            "Gửi tin nhắn thành công.");
    }

    // ========================================================================
    // 4. Danh sách phim muốn xem chung (DanhSachXemChung)
    // ========================================================================

    public async Task<CineConnectResult<List<WatchlistItemDto>>> GetWatchlistAsync(
        int currentUserId,
        CancellationToken cancellationToken)
    {
        var items = await _db.DanhSachXemChungs
            .AsNoTracking()
            .Where(w => w.MaNguoiDungNo == currentUserId)
            .OrderByDescending(w => w.NgayThem)
            .Select(w => new WatchlistItemDto
            {
                MaPhim = w.MaPhimNo,
                TenPhim = w.Phim.TenPhim,
                DuongDanPoster = w.Phim.DuongDanPoster,
                PhanLoaiTuoi = w.Phim.PhanLoaiTuoi,
                DiemDanhGiaTB = w.Phim.DiemDanhGiaTB,
                NgayThem = w.NgayThem
            })
            .ToListAsync(cancellationToken);

        return CineConnectResult<List<WatchlistItemDto>>.Ok(items);
    }

    public async Task<CineConnectResult<WatchlistItemDto>> AddToWatchlistAsync(
        int currentUserId,
        int movieId,
        CancellationToken cancellationToken)
    {
        var movie = await _db.Phims
            .AsNoTracking()
            .FirstOrDefaultAsync(p => p.MaPhim == movieId, cancellationToken);
        if (movie is null)
        {
            return CineConnectResult<WatchlistItemDto>.NotFound("Không tìm thấy phim.");
        }

        var existing = await _db.DanhSachXemChungs
            .FirstOrDefaultAsync(w => w.MaNguoiDungNo == currentUserId && w.MaPhimNo == movieId, cancellationToken);
        if (existing is not null)
        {
            return CineConnectResult<WatchlistItemDto>.Ok(new WatchlistItemDto
            {
                MaPhim = movie.MaPhim,
                TenPhim = movie.TenPhim,
                DuongDanPoster = movie.DuongDanPoster,
                PhanLoaiTuoi = movie.PhanLoaiTuoi,
                DiemDanhGiaTB = movie.DiemDanhGiaTB,
                NgayThem = existing.NgayThem
            }, "Phim đã có trong danh sách muốn xem chung.");
        }

        var now = DateTime.Now;
        _db.DanhSachXemChungs.Add(new DanhSachXemChung
        {
            MaNguoiDungNo = currentUserId,
            MaPhimNo = movieId,
            NgayThem = now
        });
        await _db.SaveChangesAsync(cancellationToken);

        return CineConnectResult<WatchlistItemDto>.Created(new WatchlistItemDto
        {
            MaPhim = movie.MaPhim,
            TenPhim = movie.TenPhim,
            DuongDanPoster = movie.DuongDanPoster,
            PhanLoaiTuoi = movie.PhanLoaiTuoi,
            DiemDanhGiaTB = movie.DiemDanhGiaTB,
            NgayThem = now
        }, "Đã thêm phim vào danh sách muốn xem chung.");
    }

    public async Task<CineConnectResult<object>> RemoveFromWatchlistAsync(
        int currentUserId,
        int movieId,
        CancellationToken cancellationToken)
    {
        var existing = await _db.DanhSachXemChungs
            .FirstOrDefaultAsync(w => w.MaNguoiDungNo == currentUserId && w.MaPhimNo == movieId, cancellationToken);
        if (existing is null)
        {
            return CineConnectResult<object>.NotFound("Phim không có trong danh sách muốn xem chung.");
        }

        _db.DanhSachXemChungs.Remove(existing);
        await _db.SaveChangesAsync(cancellationToken);
        return CineConnectResult<object>.Ok(new { removedMovieId = movieId }, "Đã xóa phim khỏi danh sách muốn xem chung.");
    }

    // ========================================================================
    // Helpers
    // ========================================================================

    private async Task<bool> AreFriendsAsync(int userA, int userB, CancellationToken cancellationToken)
    {
        var (minId, maxId) = userA < userB ? (userA, userB) : (userB, userA);
        return await _db.KetNoiBanBes
            .AsNoTracking()
            .AnyAsync(k => k.CapNho == minId && k.CapLon == maxId && k.TrangThai == "BAN_BE", cancellationToken);
    }

    private async Task<TinNhan?> LoadMessageByIdAsync(long messageId, CancellationToken cancellationToken)
    {
        return await _db.TinNhans
            .AsNoTracking()
            .Include(t => t.NguoiDungGui)
            .Include(t => t.NguoiDungNhan)
            .Include(t => t.Phim)
            .FirstOrDefaultAsync(t => t.MaTinNhan == messageId, cancellationToken);
    }

    private static (string status, int? connId) ResolveConnectionStatus(
        int currentUserId,
        int peerUserId,
        Dictionary<int, KetNoiBanBe> map)
    {
        if (!map.TryGetValue(peerUserId, out var conn))
        {
            return ("NOT_CONNECTED", null);
        }

        return conn.TrangThai switch
        {
            "BAN_BE" => ("FRIEND", conn.MaKetNoi),
            "CHO_XAC_NHAN" when conn.MaNguoiDungGuiNo == currentUserId => ("REQUEST_SENT", conn.MaKetNoi),
            "CHO_XAC_NHAN" => ("REQUEST_RECEIVED", conn.MaKetNoi),
            _ => ("NOT_CONNECTED", conn.MaKetNoi)
        };
    }

    private static int CalculateMatchPercent(
        HashSet<int> myGenres,
        HashSet<int> peerGenres,
        HashSet<int> myWatch,
        HashSet<int> peerWatch)
    {
        int score = 70;
        var commonGenres = myGenres.Intersect(peerGenres).Count();
        var commonMovies = myWatch.Intersect(peerWatch).Count();
        score += Math.Min(20, commonGenres * 7);
        score += Math.Min(10, commonMovies * 5);
        return Math.Clamp(score, 60, 99);
    }

    private static FriendConnectionResponseDto ToConnectionDto(KetNoiBanBe conn) => new()
    {
        MaKetNoi = conn.MaKetNoi,
        MaNguoiDungGui = conn.MaNguoiDungGuiNo,
        MaNguoiDungNhan = conn.MaNguoiDungNhanNo,
        TrangThai = conn.TrangThai,
        NgayTao = conn.NgayTao,
        NgayCapNhat = conn.NgayCapNhat
    };

    private static ChatMessageItemDto ToMessageDto(TinNhan m, int currentUserId) => new()
    {
        MaTinNhan = m.MaTinNhan,
        MaNguoiDungGui = m.MaNguoiDungGuiNo,
        TenNguoiGui = m.NguoiDungGui.HoTen,
        MaNguoiDungNhan = m.MaNguoiDungNhanNo,
        TenNguoiNhan = m.NguoiDungNhan.HoTen,
        LoaiTinNhan = m.LoaiTinNhan,
        NoiDung = m.NoiDung,
        MaPhim = m.MaPhimNo,
        TenPhim = m.Phim?.TenPhim,
        DuongDanPoster = m.Phim?.DuongDanPoster,
        ThoiGianMoiChieu = m.ThoiGianMoiChieu,
        TrangThaiLoiMoi = m.TrangThaiLoiMoi,
        DaDoc = m.DaDoc,
        ThoiGianDoc = m.ThoiGianDoc,
        ThoiGianGui = m.ThoiGianGui,
        IsMe = m.MaNguoiDungGuiNo == currentUserId
    };

    private static bool IsSqlUniqueViolation(DbUpdateException ex)
        => ex.InnerException is SqlException sqlEx && sqlEx.Number is 2601 or 2627;
}
