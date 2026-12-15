using System.Security.Claims;
using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.CineTogether;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.Models;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.ModelBinding;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/rooms")]
[Authorize]
public class CineTogetherController : ControllerBase
{
    private const string InviteLinkPrefix = "ROOM_INVITE|";

    private readonly CineNowDbContext _db;

    public CineTogetherController(CineNowDbContext db)
    {
        _db = db;
    }

    // GET /api/rooms
    [HttpGet]
    public async Task<ActionResult<ApiResponse<CineTogetherOverviewDto>>> GetOverview(
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<CineTogetherOverviewDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var memberRecords = await _db.ThanhVienPhongs
            .AsNoTracking()
            .Where(tv => tv.MaNguoiDungNo == userId.Value)
            .Select(tv => new { tv.MaPhongXemChungNo, tv.TrangThaiThanhVien })
            .ToListAsync(cancellationToken);

        var memberStatusByRoom = memberRecords.ToDictionary(x => x.MaPhongXemChungNo, x => x.TrangThaiThanhVien);
        var participatedRoomIds = memberStatusByRoom.Keys.ToList();

        var rooms = await _db.PhongXemChungs
            .AsNoTracking()
            .Where(r => (r.MaNguoiDungNo == userId.Value || participatedRoomIds.Contains(r.MaPhongXemChung))
                && r.TrangThaiPhong != "DA_HUY")
            .OrderByDescending(r => r.NgayTao)
            .Select(r => new
            {
                r.MaPhongXemChung,
                r.MaPinPhong,
                r.TenPhong,
                TenRap = r.RapChieu != null ? r.RapChieu.TenRap : "Chưa chọn rạp",
                r.ThoiGianDuKien,
                r.SoThanhVienToiDa,
                r.TuDongChiaTien,
                r.TrangThaiPhong,
                r.MaNguoiDungNo,
                TenPhimChot = r.PhimChot != null ? r.PhimChot.TenPhim : null,
                PosterPhimChot = r.PhimChot != null ? r.PhimChot.DuongDanPoster : null,
                ActiveMemberIds = r.ThanhVienPhongs
                    .Where(tv => tv.TrangThaiThanhVien == "DANG_THAM_GIA")
                    .Select(tv => tv.MaNguoiDungNo)
                    .ToList(),
                Nominated = r.PhimDeCuPhongs
                    .Select(pdc => new
                    {
                        pdc.MaPhimNo,
                        pdc.Phim.TenPhim,
                        pdc.Phim.DuongDanPoster
                    })
                    .ToList(),
                Votes = r.PhimDeCuPhongs
                    .SelectMany(pdc => pdc.PhieuBauPhims.Select(pb => new { pb.MaPhimNo, pb.MaNguoiDungNo }))
                    .ToList()
            })
            .ToListAsync(cancellationToken);

        var overview = new CineTogetherOverviewDto
        {
            LoiMoiThamGia = await GetReceivedInvitationsInternalAsync(userId.Value, cancellationToken)
        };

        foreach (var r in rooms)
        {
            string? displayMovie = r.TenPhimChot;
            string? displayPoster = r.PosterPhimChot;

            if (r.TrangThaiPhong == "DANG_BINH_CHON" && r.Nominated.Count > 0)
            {
                var activeVotes = r.Votes.Where(v => r.ActiveMemberIds.Contains(v.MaNguoiDungNo)).ToList();
                var leaderVoteMovieId = activeVotes
                    .FirstOrDefault(v => v.MaNguoiDungNo == r.MaNguoiDungNo)?.MaPhimNo;

                var leading = r.Nominated
                    .Select(n => new
                    {
                        n.MaPhimNo,
                        n.TenPhim,
                        n.DuongDanPoster,
                        Count = activeVotes.Count(v => v.MaPhimNo == n.MaPhimNo)
                    })
                    .OrderByDescending(x => x.Count)
                    .ThenByDescending(x => x.MaPhimNo == leaderVoteMovieId)
                    .ThenBy(x => x.MaPhimNo)
                    .FirstOrDefault();

                displayMovie = activeVotes.Count > 0 ? leading?.TenPhim : null;
                displayPoster = leading?.DuongDanPoster;
            }

            var isActiveMember = memberStatusByRoom.TryGetValue(r.MaPhongXemChung, out var st)
                && string.Equals(st, "DANG_THAM_GIA", StringComparison.OrdinalIgnoreCase);

            var item = new RoomOverviewItemDto
            {
                MaPhongXemChung = r.MaPhongXemChung,
                MaPinPhong = r.MaPinPhong,
                TenPhong = r.TenPhong,
                TenRap = r.TenRap,
                ThoiGianDuKien = r.ThoiGianDuKien,
                SoThanhVienHienTai = r.ActiveMemberIds.Count,
                SoThanhVienToiDa = r.SoThanhVienToiDa,
                TuDongChiaTien = r.TuDongChiaTien,
                TrangThaiPhong = r.TrangThaiPhong,
                PhimDanDauHoacDaChot = displayMovie,
                DuongDanPoster = displayPoster,
                LaTruongPhong = r.MaNguoiDungNo == userId.Value,
                DangThamGia = isActiveMember,
                ConHoatDong = r.TrangThaiPhong == "DANG_BINH_CHON"
            };

            overview.LichSuPhong.Add(item);

            if (item.ConHoatDong && item.DangThamGia)
                overview.PhongDangBinhChon.Add(item);
            else
                overview.BuoiXemGanDay.Add(item);
        }

        return Ok(ApiResponse<CineTogetherOverviewDto>.Ok(overview, "Lấy tổng quan CineTogether thành công."));
    }

    // GET /api/rooms/invitations
    [HttpGet("invitations")]
    public async Task<ActionResult<ApiResponse<List<RoomInvitationDto>>>> GetMyInvitations(
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<List<RoomInvitationDto>>.Fail("Phiên đăng nhập không hợp lệ."));

        var items = await GetReceivedInvitationsInternalAsync(userId.Value, cancellationToken);
        return Ok(ApiResponse<List<RoomInvitationDto>>.Ok(items, "Lấy danh sách lời mời tham gia phòng thành công."));
    }

    // GET /api/rooms/{roomId}/invitable-friends
    [HttpGet("{roomId:int}/invitable-friends")]
    public async Task<ActionResult<ApiResponse<List<InvitableFriendDto>>>> GetInvitableFriends(
        int roomId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<List<InvitableFriendDto>>.Fail("Phiên đăng nhập không hợp lệ."));

        var room = await _db.PhongXemChungs
            .AsNoTracking()
            .FirstOrDefaultAsync(r => r.MaPhongXemChung == roomId, cancellationToken);
        if (room is null)
            return NotFound(ApiResponse<List<InvitableFriendDto>>.Fail("Không tìm thấy phòng xem chung."));

        if (room.MaNguoiDungNo != userId.Value)
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<List<InvitableFriendDto>>.Fail("Chỉ trưởng nhóm mới có quyền mời bạn bè vào phòng."));

        var friendConnections = await _db.KetNoiBanBes
            .AsNoTracking()
            .Where(k => k.TrangThai == "BAN_BE"
                && (k.MaNguoiDungGuiNo == userId.Value || k.MaNguoiDungNhanNo == userId.Value))
            .Select(k => new
            {
                FriendId = k.MaNguoiDungGuiNo == userId.Value ? k.MaNguoiDungNhanNo : k.MaNguoiDungGuiNo,
                HoTen = k.MaNguoiDungGuiNo == userId.Value ? k.NguoiDungNhan.HoTen : k.NguoiDungGui.HoTen,
                Email = k.MaNguoiDungGuiNo == userId.Value ? k.NguoiDungNhan.Email : k.NguoiDungGui.Email,
                AnhDaiDien = k.MaNguoiDungGuiNo == userId.Value ? k.NguoiDungNhan.AnhDaiDien : k.NguoiDungGui.AnhDaiDien
            })
            .ToListAsync(cancellationToken);

        var activeMemberIds = (await _db.ThanhVienPhongs
            .AsNoTracking()
            .Where(tv => tv.MaPhongXemChungNo == roomId && tv.TrangThaiThanhVien == "DANG_THAM_GIA")
            .Select(tv => tv.MaNguoiDungNo)
            .ToListAsync(cancellationToken)).ToHashSet();

        var roomInviteToken = $"{InviteLinkPrefix}roomId={roomId}|";
        var pendingRecipientIds = (await _db.ThongBaos
            .AsNoTracking()
            .Where(tb => tb.LoaiThongBao == "CINE_TOGETHER"
                && tb.DuLieuLienKet != null
                && tb.DuLieuLienKet.StartsWith(roomInviteToken)
                && tb.DuLieuLienKet.EndsWith("|status=PENDING"))
            .Select(tb => tb.MaNguoiDungNo)
            .ToListAsync(cancellationToken)).ToHashSet();

        var list = friendConnections
            .OrderBy(f => f.HoTen)
            .Select(f => new InvitableFriendDto
            {
                MaNguoiDung = f.FriendId,
                HoTen = f.HoTen,
                Email = f.Email,
                AnhDaiDien = f.AnhDaiDien,
                DaLaThanhVien = activeMemberIds.Contains(f.FriendId),
                DaGuiLoiMoiDangCho = pendingRecipientIds.Contains(f.FriendId)
            })
            .ToList();

        return Ok(ApiResponse<List<InvitableFriendDto>>.Ok(list, "Lấy danh sách bạn bè CineConnect thành công."));
    }

    // POST /api/rooms/{roomId}/invitations
    [HttpPost("{roomId:int}/invitations")]
    public async Task<ActionResult<ApiResponse<RoomInvitationDto>>> SendInvitation(
        int roomId,
        [FromBody] SendRoomInvitationRequest request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomInvitationDto>.Fail("Phiên đăng nhập không hợp lệ."));

        if (request.MaNguoiDungNhan == userId.Value)
            return BadRequest(ApiResponse<RoomInvitationDto>.Fail("Bạn không thể tự gửi lời mời cho chính mình."));

        var room = await _db.PhongXemChungs
            .AsNoTracking()
            .Include(r => r.RapChieu)
            .Include(r => r.TruongPhong)
            .FirstOrDefaultAsync(r => r.MaPhongXemChung == roomId, cancellationToken);

        if (room is null)
            return NotFound(ApiResponse<RoomInvitationDto>.Fail("Không tìm thấy phòng xem chung."));

        if (room.MaNguoiDungNo != userId.Value)
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<RoomInvitationDto>.Fail("Chỉ trưởng nhóm mới có quyền gửi lời mời trực tiếp."));

        if (room.TrangThaiPhong != "DANG_BINH_CHON")
            return BadRequest(ApiResponse<RoomInvitationDto>.Fail("Phòng đã kết thúc, không thể gửi thêm lời mời."));

        var activeCount = await _db.ThanhVienPhongs.CountAsync(
            tv => tv.MaPhongXemChungNo == roomId && tv.TrangThaiThanhVien == "DANG_THAM_GIA",
            cancellationToken);
        if (activeCount >= room.SoThanhVienToiDa)
            return BadRequest(ApiResponse<RoomInvitationDto>.Fail("Phòng đã đủ số lượng thành viên tối đa."));

        var isFriend = await _db.KetNoiBanBes.AnyAsync(k =>
            k.TrangThai == "BAN_BE"
            && ((k.MaNguoiDungGuiNo == userId.Value && k.MaNguoiDungNhanNo == request.MaNguoiDungNhan)
                || (k.MaNguoiDungGuiNo == request.MaNguoiDungNhan && k.MaNguoiDungNhanNo == userId.Value)),
            cancellationToken);

        if (!isFriend)
            return BadRequest(ApiResponse<RoomInvitationDto>.Fail("Chỉ có thể gửi lời mời trực tiếp cho bạn bè trên CineConnect."));

        var alreadyMember = await IsActiveMemberAsync(roomId, request.MaNguoiDungNhan, cancellationToken);
        if (alreadyMember)
            return BadRequest(ApiResponse<RoomInvitationDto>.Fail("Người này đã là thành viên của phòng."));

        var roomInviteToken = $"{InviteLinkPrefix}roomId={roomId}|";
        var hasPending = await _db.ThongBaos.AnyAsync(tb =>
            tb.MaNguoiDungNo == request.MaNguoiDungNhan
            && tb.LoaiThongBao == "CINE_TOGETHER"
            && tb.DuLieuLienKet != null
            && tb.DuLieuLienKet.StartsWith(roomInviteToken)
            && tb.DuLieuLienKet.EndsWith("|status=PENDING"),
            cancellationToken);

        if (hasPending)
            return BadRequest(ApiResponse<RoomInvitationDto>.Fail("Bạn đã gửi lời mời cho người này và đang chờ phản hồi."));

        var now = DateTime.Now;
        var invite = new ThongBao
        {
            MaNguoiDungNo = request.MaNguoiDungNhan,
            TieuDe = $"Lời mời vào phòng: {room.TenPhong}",
            NoiDung = $"{room.TruongPhong.HoTen} mời bạn tham gia phòng \"{room.TenPhong}\" (Mã phòng: {room.MaPinPhong}).",
            LoaiThongBao = "CINE_TOGETHER",
            DuLieuLienKet = BuildInviteLink(roomId, userId.Value, "PENDING"),
            DaDoc = false,
            NgayTao = now
        };

        _db.ThongBaos.Add(invite);
        await _db.SaveChangesAsync(cancellationToken);

        var dto = new RoomInvitationDto
        {
            MaLoiMoi = invite.MaThongBao,
            MaPhongXemChung = room.MaPhongXemChung,
            MaPhong = room.MaPinPhong,
            TenPhong = room.TenPhong,
            TenRap = room.RapChieu?.TenRap ?? "Chưa chọn rạp",
            MaNguoiMoi = userId.Value,
            TenNguoiMoi = room.TruongPhong.HoTen,
            TrangThaiLoiMoi = "PENDING",
            TrangThaiHienThi = "Đang chờ",
            TrangThaiPhong = room.TrangThaiPhong,
            NgayTao = invite.NgayTao
        };

        return Ok(ApiResponse<RoomInvitationDto>.Ok(dto, "Đã gửi lời mời tham gia phòng thành công."));
    }

    // POST /api/rooms/{roomId}/invitations/batch
    [HttpPost("{roomId:int}/invitations/batch")]
    public async Task<ActionResult<ApiResponse<BatchInviteResultDto>>> SendBatchInvitations(
        int roomId,
        [FromBody] SendBatchRoomInvitationsRequest request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<BatchInviteResultDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var targetIds = request.MaNguoiDungNhans
            .Where(id => id > 0 && id != userId.Value)
            .Distinct()
            .ToList();

        if (targetIds.Count == 0)
            return BadRequest(ApiResponse<BatchInviteResultDto>.Fail("Vui lòng chọn ít nhất một bạn bè hợp lệ."));

        var room = await _db.PhongXemChungs
            .AsNoTracking()
            .Include(r => r.TruongPhong)
            .FirstOrDefaultAsync(r => r.MaPhongXemChung == roomId, cancellationToken);

        if (room is null)
            return NotFound(ApiResponse<BatchInviteResultDto>.Fail("Không tìm thấy phòng xem chung."));

        if (room.MaNguoiDungNo != userId.Value)
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<BatchInviteResultDto>.Fail("Chỉ trưởng nhóm mới có quyền gửi lời mời trực tiếp."));

        if (room.TrangThaiPhong != "DANG_BINH_CHON")
            return BadRequest(ApiResponse<BatchInviteResultDto>.Fail("Phòng đã kết thúc, không thể gửi thêm lời mời."));

        var activeMemberIds = (await _db.ThanhVienPhongs
            .AsNoTracking()
            .Where(tv => tv.MaPhongXemChungNo == roomId && tv.TrangThaiThanhVien == "DANG_THAM_GIA")
            .Select(tv => tv.MaNguoiDungNo)
            .ToListAsync(cancellationToken)).ToHashSet();

        if (activeMemberIds.Count >= room.SoThanhVienToiDa)
            return BadRequest(ApiResponse<BatchInviteResultDto>.Fail("Phòng đã đủ số lượng thành viên tối đa."));

        var friendRows = await _db.KetNoiBanBes
            .AsNoTracking()
            .Where(k => k.TrangThai == "BAN_BE"
                && (k.MaNguoiDungGuiNo == userId.Value || k.MaNguoiDungNhanNo == userId.Value))
            .Select(k => new
            {
                FriendId = k.MaNguoiDungGuiNo == userId.Value ? k.MaNguoiDungNhanNo : k.MaNguoiDungGuiNo,
                HoTen = k.MaNguoiDungGuiNo == userId.Value ? k.NguoiDungNhan.HoTen : k.NguoiDungGui.HoTen
            })
            .ToListAsync(cancellationToken);
        var friendsMap = friendRows.ToDictionary(f => f.FriendId, f => f.HoTen);

        var roomInviteToken = $"{InviteLinkPrefix}roomId={roomId}|";
        var pendingIds = (await _db.ThongBaos
            .AsNoTracking()
            .Where(tb => tb.LoaiThongBao == "CINE_TOGETHER"
                && tb.DuLieuLienKet != null
                && tb.DuLieuLienKet.StartsWith(roomInviteToken)
                && tb.DuLieuLienKet.EndsWith("|status=PENDING"))
            .Select(tb => tb.MaNguoiDungNo)
            .ToListAsync(cancellationToken)).ToHashSet();

        var result = new BatchInviteResultDto();
        var now = DateTime.Now;

        foreach (var targetId in targetIds)
        {
            if (!friendsMap.TryGetValue(targetId, out var friendName))
            {
                result.DanhSachBoQua.Add($"#{targetId} (chưa kết bạn CineConnect)");
                continue;
            }
            if (activeMemberIds.Contains(targetId))
            {
                result.DanhSachBoQua.Add($"{friendName} (đã trong phòng)");
                continue;
            }
            if (pendingIds.Contains(targetId))
            {
                result.DanhSachBoQua.Add($"{friendName} (đang chờ phản hồi)");
                continue;
            }

            _db.ThongBaos.Add(new ThongBao
            {
                MaNguoiDungNo = targetId,
                TieuDe = $"Lời mời vào phòng: {room.TenPhong}",
                NoiDung = $"{room.TruongPhong.HoTen} mời bạn tham gia phòng \"{room.TenPhong}\" (Mã phòng: {room.MaPinPhong}).",
                LoaiThongBao = "CINE_TOGETHER",
                DuLieuLienKet = BuildInviteLink(roomId, userId.Value, "PENDING"),
                DaDoc = false,
                NgayTao = now
            });
            pendingIds.Add(targetId);
            result.DanhSachDaGui.Add(friendName);
        }

        result.SoLoiMoiDaGui = result.DanhSachDaGui.Count;
        if (result.SoLoiMoiDaGui == 0)
        {
            return BadRequest(ApiResponse<BatchInviteResultDto>.Fail(
                "Không có lời mời mới nào được gửi (người được chọn đã trong phòng, đang chờ phản hồi hoặc chưa kết bạn)."));
        }

        await _db.SaveChangesAsync(cancellationToken);

        var msg = $"Đã gửi lời mời tham gia phòng cho {result.SoLoiMoiDaGui} bạn bè.";
        return Ok(ApiResponse<BatchInviteResultDto>.Ok(result, msg));
    }

    // POST /api/rooms/{roomId}/movies
    [HttpPost("{roomId:int}/movies")]
    public async Task<ActionResult<ApiResponse<RoomDetailDto>>> AddNominatedMovie(
        int roomId,
        [FromBody] AddRoomMovieRequest request,
        CancellationToken cancellationToken)
    {
        const int maxNominatedMovies = 5;

        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomDetailDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var room = await _db.PhongXemChungs.FirstOrDefaultAsync(r => r.MaPhongXemChung == roomId, cancellationToken);
        if (room is null)
            return NotFound(ApiResponse<RoomDetailDto>.Fail("Không tìm thấy phòng xem chung."));

        var isActiveMember = await IsActiveMemberAsync(roomId, userId.Value, cancellationToken);
        if (!isActiveMember)
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<RoomDetailDto>.Fail("Chỉ thành viên đang tham gia phòng mới có quyền đề xuất phim."));

        if (room.TrangThaiPhong != "DANG_BINH_CHON")
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phòng đã kết thúc, không thể đề xuất thêm phim."));

        var currentCount = await _db.PhimDeCuPhongs.CountAsync(
            p => p.MaPhongXemChungNo == roomId,
            cancellationToken);
        if (currentCount >= maxNominatedMovies)
            return BadRequest(ApiResponse<RoomDetailDto>.Fail($"Mỗi phòng chỉ được tối đa {maxNominatedMovies} phim đề cử."));

        var movie = await _db.Phims
            .AsNoTracking()
            .FirstOrDefaultAsync(p => p.MaPhim == request.MaPhim, cancellationToken);
        if (movie is null)
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phim được chọn không tồn tại."));
        if (movie.TrangThaiChieu != "DANG_CHIEU")
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Chỉ có thể đề xuất các phim đang chiếu."));

        var alreadyAdded = await _db.PhimDeCuPhongs.AnyAsync(
            p => p.MaPhongXemChungNo == roomId && p.MaPhimNo == request.MaPhim,
            cancellationToken);
        if (alreadyAdded)
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phim này đã nằm trong danh sách đề cử của phòng."));

        _db.PhimDeCuPhongs.Add(new PhimDeCuPhong
        {
            MaPhongXemChungNo = roomId,
            MaPhimNo = request.MaPhim
        });
        await _db.SaveChangesAsync(cancellationToken);

        var detail = await BuildRoomDetailAsync(roomId, userId.Value, cancellationToken);
        return Ok(ApiResponse<RoomDetailDto>.Ok(detail!, $"Đã đề xuất phim \"{movie.TenPhim}\" vào phòng ({currentCount + 1}/{maxNominatedMovies})."));
    }

    // POST /api/rooms/invitations/{inviteId}/accept
    [HttpPost("invitations/{inviteId:long}/accept")]
    public async Task<ActionResult<ApiResponse<RoomDetailDto>>> AcceptInvitation(
        long inviteId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomDetailDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var tb = await _db.ThongBaos.FirstOrDefaultAsync(t =>
            t.MaThongBao == inviteId
            && t.MaNguoiDungNo == userId.Value
            && t.LoaiThongBao == "CINE_TOGETHER",
            cancellationToken);

        if (tb is null || !TryParseInviteLink(tb.DuLieuLienKet, out var roomId, out var inviterId, out var status))
            return NotFound(ApiResponse<RoomDetailDto>.Fail("Không tìm thấy lời mời tham gia phòng."));

        var room = await _db.PhongXemChungs.FirstOrDefaultAsync(r => r.MaPhongXemChung == roomId, cancellationToken);
        if (room is null || room.TrangThaiPhong != "DANG_BINH_CHON")
        {
            if (status == "PENDING")
            {
                tb.DuLieuLienKet = BuildInviteLink(roomId, inviterId, "EXPIRED");
                tb.DaDoc = true;
                await _db.SaveChangesAsync(cancellationToken);
            }
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Lời mời đã hết hạn vì phòng đã kết thúc."));
        }

        if (status == "DECLINED")
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Lời mời này đã bị từ chối trước đó."));
        if (status == "EXPIRED")
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Lời mời này đã hết hạn."));

        var existingMember = await _db.ThanhVienPhongs.FirstOrDefaultAsync(
            tv => tv.MaPhongXemChungNo == roomId && tv.MaNguoiDungNo == userId.Value,
            cancellationToken);

        if (existingMember is not null && existingMember.TrangThaiThanhVien == "DANG_THAM_GIA")
        {
            if (status != "ACCEPTED")
            {
                tb.DuLieuLienKet = BuildInviteLink(roomId, inviterId, "ACCEPTED");
                tb.DaDoc = true;
                await _db.SaveChangesAsync(cancellationToken);
            }
            var existingDetail = await BuildRoomDetailAsync(roomId, userId.Value, cancellationToken);
            return Ok(ApiResponse<RoomDetailDto>.Ok(existingDetail!, $"Bạn đã là thành viên của phòng {room.MaPinPhong}."));
        }

        var activeCount = await _db.ThanhVienPhongs.CountAsync(
            tv => tv.MaPhongXemChungNo == roomId && tv.TrangThaiThanhVien == "DANG_THAM_GIA",
            cancellationToken);
        if (activeCount >= room.SoThanhVienToiDa)
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phòng đã đủ số lượng thành viên tối đa."));

        if (existingMember is not null)
        {
            existingMember.TrangThaiThanhVien = "DANG_THAM_GIA";
            existingMember.ThoiGianThamGia = DateTime.Now;
        }
        else
        {
            _db.ThanhVienPhongs.Add(new ThanhVienPhong
            {
                MaPhongXemChungNo = roomId,
                MaNguoiDungNo = userId.Value,
                VaiTroTrongPhong = "THANH_VIEN",
                TrangThaiThanhVien = "DANG_THAM_GIA",
                ThoiGianThamGia = DateTime.Now
            });
        }

        tb.DuLieuLienKet = BuildInviteLink(roomId, inviterId, "ACCEPTED");
        tb.DaDoc = true;
        await _db.SaveChangesAsync(cancellationToken);

        var detail = await BuildRoomDetailAsync(roomId, userId.Value, cancellationToken);
        return Ok(ApiResponse<RoomDetailDto>.Ok(detail!, $"Đã chấp nhận lời mời và tham gia phòng {room.MaPinPhong}!"));
    }

    // POST /api/rooms/invitations/{inviteId}/decline
    [HttpPost("invitations/{inviteId:long}/decline")]
    public async Task<ActionResult<ApiResponse<object?>>> DeclineInvitation(
        long inviteId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<object?>.Fail("Phiên đăng nhập không hợp lệ."));

        var tb = await _db.ThongBaos.FirstOrDefaultAsync(t =>
            t.MaThongBao == inviteId
            && t.MaNguoiDungNo == userId.Value
            && t.LoaiThongBao == "CINE_TOGETHER",
            cancellationToken);

        if (tb is null || !TryParseInviteLink(tb.DuLieuLienKet, out var roomId, out var inviterId, out var status))
            return NotFound(ApiResponse<object?>.Fail("Không tìm thấy lời mời tham gia phòng."));

        if (status != "PENDING")
            return BadRequest(ApiResponse<object?>.Fail("Lời mời này đã được xử lý trước đó."));

        var roomActive = await _db.PhongXemChungs.AnyAsync(
            r => r.MaPhongXemChung == roomId && r.TrangThaiPhong == "DANG_BINH_CHON",
            cancellationToken);

        if (!roomActive)
        {
            tb.DuLieuLienKet = BuildInviteLink(roomId, inviterId, "EXPIRED");
            tb.DaDoc = true;
            await _db.SaveChangesAsync(cancellationToken);
            return BadRequest(ApiResponse<object?>.Fail("Lời mời đã hết hạn do phòng đã kết thúc."));
        }

        tb.DuLieuLienKet = BuildInviteLink(roomId, inviterId, "DECLINED");
        tb.DaDoc = true;
        await _db.SaveChangesAsync(cancellationToken);

        return Ok(ApiResponse<object?>.Ok(null, "Đã từ chối lời mời tham gia phòng."));
    }

    // POST /api/rooms
    [HttpPost]
    public async Task<ActionResult<ApiResponse<RoomDetailDto>>> CreateRoom(
        [FromBody] CreateRoomRequest request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomDetailDto>.Fail("Phiên đăng nhập không hợp lệ."));

        int? cinemaId = request.MaRapChieu;
        if (cinemaId.HasValue)
        {
            var cinemaExists = await _db.RapChieus.AnyAsync(r => r.MaRapChieu == cinemaId.Value, cancellationToken);
            if (!cinemaExists)
                return BadRequest(ApiResponse<RoomDetailDto>.Fail("Rạp chiếu được chọn không tồn tại."));
        }
        else
        {
            cinemaId = await _db.RapChieus
                .Where(r => r.TrangThai == "HOAT_DONG")
                .OrderBy(r => r.MaRapChieu)
                .Select(r => (int?)r.MaRapChieu)
                .FirstOrDefaultAsync(cancellationToken);
        }

        List<int> movieIds;
        if (request.PhimDeCuIds is { Count: > 0 })
        {
            movieIds = request.PhimDeCuIds.Distinct().ToList();
            if (movieIds.Count > 5)
                return BadRequest(ApiResponse<RoomDetailDto>.Fail("Mỗi phòng chỉ được tối đa 5 phim đề cử."));
            var validCount = await _db.Phims.CountAsync(p => movieIds.Contains(p.MaPhim), cancellationToken);
            if (validCount != movieIds.Count)
                return BadRequest(ApiResponse<RoomDetailDto>.Fail("Danh sách phim đề cử có mã phim không tồn tại."));
        }
        else
        {
            movieIds = await _db.Phims
                .Where(p => p.TrangThaiChieu == "DANG_CHIEU")
                .OrderByDescending(p => p.DiemDanhGiaTB)
                .Take(3)
                .Select(p => p.MaPhim)
                .ToListAsync(cancellationToken);
        }

        string roomCode;
        do
        {
            roomCode = $"CT-{Random.Shared.Next(1000, 9999)}";
        }
        while (await _db.PhongXemChungs.AnyAsync(r => r.MaPinPhong == roomCode, cancellationToken));

        await using var tx = await _db.Database.BeginTransactionAsync(cancellationToken);

        var now = DateTime.Now;
        var room = new PhongXemChung
        {
            MaPinPhong = roomCode,
            TenPhong = request.TenPhong.Trim(),
            MaNguoiDungNo = userId.Value,
            MaRapChieuNo = cinemaId,
            ThoiGianDuKien = request.ThoiGianDuKien ?? now.AddHours(6),
            SoThanhVienToiDa = request.SoThanhVienToiDa,
            TuDongChiaTien = request.TuDongChiaTien,
            TrangThaiPhong = "DANG_BINH_CHON",
            NgayTao = now
        };

        _db.PhongXemChungs.Add(room);
        await _db.SaveChangesAsync(cancellationToken);

        // Chỉ thêm đúng 1 thành viên duy nhất là người tạo phòng (trưởng nhóm)
        _db.ThanhVienPhongs.Add(new ThanhVienPhong
        {
            MaPhongXemChungNo = room.MaPhongXemChung,
            MaNguoiDungNo = userId.Value,
            VaiTroTrongPhong = "TRUONG_PHONG",
            TrangThaiThanhVien = "DANG_THAM_GIA",
            ThoiGianThamGia = now
        });

        foreach (var movieId in movieIds)
        {
            _db.PhimDeCuPhongs.Add(new PhimDeCuPhong
            {
                MaPhongXemChungNo = room.MaPhongXemChung,
                MaPhimNo = movieId
            });
        }

        await _db.SaveChangesAsync(cancellationToken);
        await tx.CommitAsync(cancellationToken);

        var detail = await BuildRoomDetailAsync(room.MaPhongXemChung, userId.Value, cancellationToken);
        return Ok(ApiResponse<RoomDetailDto>.Ok(detail!, $"Tạo phòng thành công! Mã phòng: {room.MaPinPhong}"));
    }

    // POST /api/rooms/join
    [HttpPost("join")]
    public async Task<ActionResult<ApiResponse<RoomDetailDto>>> JoinRoom(
        [FromBody] JoinRoomRequest request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomDetailDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var normalized = NormalizeRoomCode(request.MaPinPhong);
        var normalizedNoDash = normalized.Replace("-", "");
        if (string.IsNullOrWhiteSpace(normalizedNoDash) || normalizedNoDash.Length < 4)
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Mã phòng không hợp lệ. Vui lòng nhập đúng mã (VD: CT-8821)."));

        var room = await _db.PhongXemChungs
            .FirstOrDefaultAsync(r =>
                r.MaPinPhong.ToUpper() == normalized
                || r.MaPinPhong.ToUpper() == normalizedNoDash
                || r.MaPinPhong.ToUpper().Replace("-", "") == normalizedNoDash,
                cancellationToken);

        if (room is null)
            return NotFound(ApiResponse<RoomDetailDto>.Fail("Không tìm thấy phòng với mã phòng này."));

        var existingMember = await _db.ThanhVienPhongs
            .FirstOrDefaultAsync(tv =>
                tv.MaPhongXemChungNo == room.MaPhongXemChung
                && tv.MaNguoiDungNo == userId.Value,
                cancellationToken);

        if (existingMember is not null && existingMember.TrangThaiThanhVien == "DANG_THAM_GIA")
        {
            if (room.TrangThaiPhong != "DANG_BINH_CHON")
                return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phòng này đã kết thúc. Bạn có thể xem lại kết quả trong Lịch sử phòng gần đây."));

            var currentDetail = await BuildRoomDetailAsync(room.MaPhongXemChung, userId.Value, cancellationToken);
            return Ok(ApiResponse<RoomDetailDto>.Ok(currentDetail!, $"Chào mừng quay lại phòng {room.MaPinPhong}!"));
        }

        if (room.TrangThaiPhong != "DANG_BINH_CHON")
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phòng này đã kết thúc, không thể tham gia thêm thành viên mới."));

        var activeCount = await _db.ThanhVienPhongs
            .CountAsync(tv =>
                tv.MaPhongXemChungNo == room.MaPhongXemChung
                && tv.TrangThaiThanhVien == "DANG_THAM_GIA",
                cancellationToken);

        if (activeCount >= room.SoThanhVienToiDa)
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phòng đã đủ số lượng thành viên tối đa."));

        if (existingMember is not null)
        {
            existingMember.TrangThaiThanhVien = "DANG_THAM_GIA";
            existingMember.ThoiGianThamGia = DateTime.Now;
        }
        else
        {
            _db.ThanhVienPhongs.Add(new ThanhVienPhong
            {
                MaPhongXemChungNo = room.MaPhongXemChung,
                MaNguoiDungNo = userId.Value,
                VaiTroTrongPhong = "THANH_VIEN",
                TrangThaiThanhVien = "DANG_THAM_GIA",
                ThoiGianThamGia = DateTime.Now
            });
        }

        var roomInviteToken = $"{InviteLinkPrefix}roomId={room.MaPhongXemChung}|";
        var pendingInvites = await _db.ThongBaos
            .Where(tb => tb.MaNguoiDungNo == userId.Value
                && tb.LoaiThongBao == "CINE_TOGETHER"
                && tb.DuLieuLienKet != null
                && tb.DuLieuLienKet.StartsWith(roomInviteToken)
                && tb.DuLieuLienKet.EndsWith("|status=PENDING"))
            .ToListAsync(cancellationToken);

        foreach (var inv in pendingInvites)
        {
            if (TryParseInviteLink(inv.DuLieuLienKet, out var rId, out var invId, out _))
            {
                inv.DuLieuLienKet = BuildInviteLink(rId, invId, "ACCEPTED");
                inv.DaDoc = true;
            }
        }

        await _db.SaveChangesAsync(cancellationToken);

        var detail = await BuildRoomDetailAsync(room.MaPhongXemChung, userId.Value, cancellationToken);
        return Ok(ApiResponse<RoomDetailDto>.Ok(detail!, $"Tham gia phòng {room.MaPinPhong} thành công!"));
    }

    // GET /api/rooms/{roomId}
    [HttpGet("{roomId:int}")]
    public async Task<ActionResult<ApiResponse<RoomDetailDto>>> GetRoomDetail(
        int roomId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomDetailDto>.Fail("Phiên đăng nhập không hợp lệ."));

        if (!await CanAccessRoomAsync(roomId, userId.Value, cancellationToken))
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<RoomDetailDto>.Fail("Chỉ thành viên của phòng mới được xem nội dung bình chọn."));

        var detail = await BuildRoomDetailAsync(roomId, userId.Value, cancellationToken);
        if (detail is null)
            return NotFound(ApiResponse<RoomDetailDto>.Fail("Không tìm thấy phòng xem chung."));

        return Ok(ApiResponse<RoomDetailDto>.Ok(detail, "Lấy thông tin phòng bình chọn thành công."));
    }

    // GET /api/rooms/{roomId}/members
    [HttpGet("{roomId:int}/members")]
    public async Task<ActionResult<ApiResponse<RoomMembersResponseDto>>> GetRoomMembers(
        int roomId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomMembersResponseDto>.Fail("Phiên đăng nhập không hợp lệ."));

        if (!await CanAccessRoomAsync(roomId, userId.Value, cancellationToken))
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<RoomMembersResponseDto>.Fail("Chỉ thành viên của phòng mới được xem danh sách thành viên."));

        var room = await _db.PhongXemChungs
            .AsNoTracking()
            .Where(r => r.MaPhongXemChung == roomId)
            .Select(r => new
            {
                r.MaPhongXemChung,
                r.MaPinPhong,
                r.TenPhong,
                r.MaNguoiDungNo,
                r.TrangThaiPhong,
                r.SoThanhVienToiDa,
                Members = r.ThanhVienPhongs
                    .Where(tv => tv.TrangThaiThanhVien == "DANG_THAM_GIA")
                    .OrderBy(tv => tv.VaiTroTrongPhong == "TRUONG_PHONG" ? 0 : 1)
                    .ThenBy(tv => tv.ThoiGianThamGia)
                    .Select(tv => new
                    {
                        tv.MaNguoiDungNo,
                        tv.NguoiDung.HoTen,
                        tv.NguoiDung.AnhDaiDien,
                        tv.VaiTroTrongPhong,
                        tv.ThoiGianThamGia,
                        Vote = tv.PhieuBauPhims
                            .Select(pb => new { pb.MaPhimNo, pb.PhimDeCuPhong.Phim.TenPhim })
                            .FirstOrDefault()
                    })
                    .ToList()
            })
            .FirstOrDefaultAsync(cancellationToken);

        if (room is null)
            return NotFound(ApiResponse<RoomMembersResponseDto>.Fail("Không tìm thấy phòng xem chung."));

        var pendingInvites = new List<PendingInviteSummaryDto>();
        if (room.TrangThaiPhong == "DANG_BINH_CHON")
        {
            var roomInviteToken = $"{InviteLinkPrefix}roomId={roomId}|";
            var activeIds = room.Members.Select(m => m.MaNguoiDungNo).ToHashSet();
            var rawPending = await _db.ThongBaos
                .AsNoTracking()
                .Where(tb => tb.LoaiThongBao == "CINE_TOGETHER"
                    && tb.DuLieuLienKet != null
                    && tb.DuLieuLienKet.StartsWith(roomInviteToken)
                    && tb.DuLieuLienKet.EndsWith("|status=PENDING"))
                .OrderByDescending(tb => tb.NgayTao)
                .Select(tb => new PendingInviteSummaryDto
                {
                    MaLoiMoi = tb.MaThongBao,
                    MaNguoiDung = tb.MaNguoiDungNo,
                    HoTen = tb.NguoiDung.HoTen,
                    Email = tb.NguoiDung.Email,
                    NgayGui = tb.NgayTao
                })
                .ToListAsync(cancellationToken);

            pendingInvites = rawPending
                .Where(p => !activeIds.Contains(p.MaNguoiDung))
                .GroupBy(p => p.MaNguoiDung)
                .Select(g => g.First())
                .ToList();
        }

        var response = new RoomMembersResponseDto
        {
            MaPhongXemChung = room.MaPhongXemChung,
            MaPinPhong = room.MaPinPhong,
            TenPhong = room.TenPhong,
            TrangThaiPhong = room.TrangThaiPhong,
            LaTruongPhong = room.MaNguoiDungNo == userId.Value,
            SoThanhVienHienTai = room.Members.Count,
            SoThanhVienToiDa = room.SoThanhVienToiDa,
            SoChoConTrong = Math.Max(0, room.SoThanhVienToiDa - room.Members.Count),
            SoLoiMoiDangCho = pendingInvites.Count,
            ThanhVien = room.Members.Select(m => new RoomMemberItemDto
            {
                MaNguoiDung = m.MaNguoiDungNo,
                HoTen = m.HoTen,
                AnhDaiDien = m.AnhDaiDien,
                VaiTroTrongPhong = m.VaiTroTrongPhong,
                ThoiGianThamGia = m.ThoiGianThamGia,
                MaPhimDaBau = m.Vote?.MaPhimNo,
                TenPhimDaBau = m.Vote?.TenPhim
            }).ToList(),
            LoiMoiDangCho = pendingInvites
        };

        return Ok(ApiResponse<RoomMembersResponseDto>.Ok(response, "Lấy danh sách thành viên thành công."));
    }

    // POST /api/rooms/{roomId}/vote
    [HttpPost("{roomId:int}/vote")]
    public async Task<ActionResult<ApiResponse<RoomDetailDto>>> VoteMovie(
        int roomId,
        [FromBody] VoteMovieRequest request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomDetailDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var room = await _db.PhongXemChungs
            .FirstOrDefaultAsync(r => r.MaPhongXemChung == roomId, cancellationToken);
        if (room is null)
            return NotFound(ApiResponse<RoomDetailDto>.Fail("Không tìm thấy phòng xem chung."));

        var isMember = await IsActiveMemberAsync(roomId, userId.Value, cancellationToken);
        if (!isMember)
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<RoomDetailDto>.Fail("Chỉ thành viên đang tham gia phòng mới được bình chọn."));

        if (room.TrangThaiPhong != "DANG_BINH_CHON")
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phòng đã chốt phim, không thể thay đổi phiếu bình chọn."));

        var isNominated = await _db.PhimDeCuPhongs
            .AnyAsync(pdc => pdc.MaPhongXemChungNo == roomId && pdc.MaPhimNo == request.MaPhim, cancellationToken);
        if (!isNominated)
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phim này không nằm trong danh sách đề cử của phòng."));

        var existingVote = await _db.PhieuBauPhims
            .FirstOrDefaultAsync(pb => pb.MaPhongXemChungNo == roomId && pb.MaNguoiDungNo == userId.Value, cancellationToken);

        if (existingVote is not null)
        {
            existingVote.MaPhimNo = request.MaPhim;
            existingVote.ThoiGianBau = DateTime.Now;
        }
        else
        {
            _db.PhieuBauPhims.Add(new PhieuBauPhim
            {
                MaPhongXemChungNo = roomId,
                MaNguoiDungNo = userId.Value,
                MaPhimNo = request.MaPhim,
                ThoiGianBau = DateTime.Now
            });
        }

        await _db.SaveChangesAsync(cancellationToken);

        var detail = await BuildRoomDetailAsync(roomId, userId.Value, cancellationToken);
        return Ok(ApiResponse<RoomDetailDto>.Ok(detail!, "Ghi nhận phiếu bầu thành công."));
    }

    // POST /api/rooms/{roomId}/finalize
    [HttpPost("{roomId:int}/finalize")]
    public async Task<ActionResult<ApiResponse<RoomResultDto>>> FinalizeRoom(
        int roomId,
        [FromBody(EmptyBodyBehavior = EmptyBodyBehavior.Allow)] FinalizeRoomRequest? request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomResultDto>.Fail("Phiên đăng nhập không hợp lệ."));

        await using var tx = await _db.Database.BeginTransactionAsync(cancellationToken);

        var room = await _db.PhongXemChungs
            .FirstOrDefaultAsync(r => r.MaPhongXemChung == roomId, cancellationToken);
        if (room is null)
            return NotFound(ApiResponse<RoomResultDto>.Fail("Không tìm thấy phòng xem chung."));

        if (room.MaNguoiDungNo != userId.Value)
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<RoomResultDto>.Fail("Chỉ trưởng nhóm mới có quyền chốt phim."));

        if (room.TrangThaiPhong != "DANG_BINH_CHON")
            return BadRequest(ApiResponse<RoomResultDto>.Fail("Phòng này đã chốt phim hoặc đã kết thúc."));

        var activeMemberIds = await _db.ThanhVienPhongs
            .AsNoTracking()
            .Where(tv => tv.MaPhongXemChungNo == roomId && tv.TrangThaiThanhVien == "DANG_THAM_GIA")
            .Select(tv => tv.MaNguoiDungNo)
            .ToListAsync(cancellationToken);

        var activeVotes = await _db.PhieuBauPhims
            .AsNoTracking()
            .Where(pb => pb.MaPhongXemChungNo == roomId && activeMemberIds.Contains(pb.MaNguoiDungNo))
            .Select(pb => new { pb.MaPhimNo, pb.MaNguoiDungNo })
            .ToListAsync(cancellationToken);

        if (activeVotes.Count == 0)
            return BadRequest(ApiResponse<RoomResultDto>.Fail("Chưa có phiếu bình chọn hợp lệ nào. Cần ít nhất 1 phiếu trước khi chốt phim."));

        var voteGroups = activeVotes
            .GroupBy(v => v.MaPhimNo)
            .Select(g => new { MaPhim = g.Key, Count = g.Count() })
            .ToList();

        var maxVotes = voteGroups.Max(x => x.Count);
        var topMovieIds = voteGroups
            .Where(x => x.Count == maxVotes)
            .Select(x => x.MaPhim)
            .OrderBy(id => id)
            .ToList();

        int winningMovieId;
        if (topMovieIds.Count > 1)
        {
            if (request?.MaPhimChot is int chosenId)
            {
                if (!topMovieIds.Contains(chosenId))
                    return BadRequest(ApiResponse<RoomResultDto>.Fail("Phim trưởng nhóm chọn không nằm trong nhóm phim đang hòa phiếu cao nhất."));
                winningMovieId = chosenId;
            }
            else
            {
                var leaderVote = activeVotes.FirstOrDefault(v => v.MaNguoiDungNo == room.MaNguoiDungNo)?.MaPhimNo;
                winningMovieId = leaderVote.HasValue && topMovieIds.Contains(leaderVote.Value)
                    ? leaderVote.Value
                    : topMovieIds.First();
            }
        }
        else
        {
            winningMovieId = topMovieIds[0];
        }

        var winningMovieTitle = await _db.Phims
            .AsNoTracking()
            .Where(p => p.MaPhim == winningMovieId)
            .Select(p => p.TenPhim)
            .FirstOrDefaultAsync(cancellationToken) ?? "Phim đã chọn";

        room.MaPhimNo = winningMovieId;
        room.TrangThaiPhong = "DA_CHOT_PHIM";

        // Hết hạn mọi lời mời đang chờ của phòng này
        var roomInviteToken = $"{InviteLinkPrefix}roomId={roomId}|";
        var pendingInvites = await _db.ThongBaos
            .Where(tb => tb.LoaiThongBao == "CINE_TOGETHER"
                && tb.DuLieuLienKet != null
                && tb.DuLieuLienKet.StartsWith(roomInviteToken)
                && tb.DuLieuLienKet.EndsWith("|status=PENDING"))
            .ToListAsync(cancellationToken);

        foreach (var inv in pendingInvites)
        {
            if (TryParseInviteLink(inv.DuLieuLienKet, out var rId, out var invId, out _))
            {
                inv.DuLieuLienKet = BuildInviteLink(rId, invId, "EXPIRED");
            }
        }

        // Gửi thông báo kết quả chốt phim cho tất cả thành viên đang tham gia trong phòng
        var now = DateTime.Now;
        foreach (var memberId in activeMemberIds)
        {
            _db.ThongBaos.Add(new ThongBao
            {
                MaNguoiDungNo = memberId,
                TieuDe = $"Phòng \"{room.TenPhong}\" đã chốt phim",
                NoiDung = $"Kết quả bình chọn phòng {room.MaPinPhong}: {winningMovieTitle}. Cùng chuẩn bị đặt ghế nhé!",
                LoaiThongBao = "CINE_TOGETHER",
                DuLieuLienKet = $"ROOM_RESULT|roomId={roomId}",
                DaDoc = false,
                NgayTao = now
            });
        }

        await _db.SaveChangesAsync(cancellationToken);
        await tx.CommitAsync(cancellationToken);

        var result = await BuildRoomResultAsync(roomId, cancellationToken);
        return Ok(ApiResponse<RoomResultDto>.Ok(result!, $"Đã chốt phim \"{winningMovieTitle}\" và thông báo tới cả nhóm!"));
    }

    // GET /api/rooms/{roomId}/result
    [HttpGet("{roomId:int}/result")]
    public async Task<ActionResult<ApiResponse<RoomResultDto>>> GetRoomResult(
        int roomId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomResultDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var canViewResult = await CanAccessRoomAsync(roomId, userId.Value, cancellationToken)
            || await _db.ThanhVienPhongs.AnyAsync(
                tv => tv.MaPhongXemChungNo == roomId && tv.MaNguoiDungNo == userId.Value,
                cancellationToken);

        if (!canViewResult)
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<RoomResultDto>.Fail("Bạn không có quyền xem kết quả phòng này."));

        var result = await BuildRoomResultAsync(roomId, cancellationToken);
        if (result is null)
            return NotFound(ApiResponse<RoomResultDto>.Fail("Không tìm thấy phòng xem chung."));

        return Ok(ApiResponse<RoomResultDto>.Ok(result, "Lấy kết quả bình chọn thành công."));
    }

    // POST /api/rooms/{roomId}/leave
    [HttpPost("{roomId:int}/leave")]
    public async Task<ActionResult<ApiResponse<object?>>> LeaveRoom(
        int roomId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<object?>.Fail("Phiên đăng nhập không hợp lệ."));

        var member = await _db.ThanhVienPhongs
            .FirstOrDefaultAsync(tv =>
                tv.MaPhongXemChungNo == roomId
                && tv.MaNguoiDungNo == userId.Value
                && tv.TrangThaiThanhVien == "DANG_THAM_GIA",
                cancellationToken);

        if (member is null)
            return NotFound(ApiResponse<object?>.Fail("Bạn không phải thành viên đang tham gia phòng này."));

        if (member.VaiTroTrongPhong == "TRUONG_PHONG")
            return BadRequest(ApiResponse<object?>.Fail("Trưởng nhóm không thể rời khỏi phòng khi đang mở bình chọn."));

        member.TrangThaiThanhVien = "DA_ROI_PHONG";
        await _db.SaveChangesAsync(cancellationToken);

        return Ok(ApiResponse<object?>.Ok(null, "Đã rời phòng xem chung."));
    }

    // GET /api/rooms/{roomId}/messages
    [HttpGet("{roomId:int}/messages")]
    public async Task<ActionResult<ApiResponse<List<RoomMessageDto>>>> GetMessages(
        int roomId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<List<RoomMessageDto>>.Fail("Phiên đăng nhập không hợp lệ."));

        if (!await CanAccessRoomAsync(roomId, userId.Value, cancellationToken))
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<List<RoomMessageDto>>.Fail("Chỉ thành viên phòng mới được xem tin nhắn phòng."));

        var messages = await _db.TinNhanPhongs
            .AsNoTracking()
            .Where(m => m.MaPhongXemChungNo == roomId)
            .OrderBy(m => m.ThoiGianGui)
            .ThenBy(m => m.MaTinNhanPhong)
            .Select(m => new RoomMessageDto
            {
                MaTinNhanPhong = m.MaTinNhanPhong,
                MaNguoiDung = m.MaNguoiDungNo,
                HoTen = m.ThanhVienPhong.NguoiDung.HoTen,
                AnhDaiDien = m.ThanhVienPhong.NguoiDung.AnhDaiDien,
                VaiTroTrongPhong = m.ThanhVienPhong.VaiTroTrongPhong,
                NoiDung = m.NoiDung,
                ThoiGianGui = m.ThoiGianGui,
                LaCuaToi = m.MaNguoiDungNo == userId.Value
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<RoomMessageDto>>.Ok(messages, "Lấy tin nhắn phòng thành công."));
    }

    // POST /api/rooms/{roomId}/messages
    [HttpPost("{roomId:int}/messages")]
    public async Task<ActionResult<ApiResponse<RoomMessageDto>>> SendMessage(
        int roomId,
        [FromBody] SendRoomMessageRequest request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomMessageDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var member = await _db.ThanhVienPhongs
            .AsNoTracking()
            .Include(tv => tv.NguoiDung)
            .FirstOrDefaultAsync(tv =>
                tv.MaPhongXemChungNo == roomId
                && tv.MaNguoiDungNo == userId.Value
                && tv.TrangThaiThanhVien == "DANG_THAM_GIA",
                cancellationToken);

        if (member is null)
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<RoomMessageDto>.Fail("Chỉ thành viên đang tham gia phòng mới được gửi tin nhắn."));

        var message = new TinNhanPhong
        {
            MaPhongXemChungNo = roomId,
            MaNguoiDungNo = userId.Value,
            NoiDung = request.NoiDung.Trim(),
            ThoiGianGui = DateTime.Now
        };

        _db.TinNhanPhongs.Add(message);
        await _db.SaveChangesAsync(cancellationToken);

        var dto = new RoomMessageDto
        {
            MaTinNhanPhong = message.MaTinNhanPhong,
            MaNguoiDung = userId.Value,
            HoTen = member.NguoiDung.HoTen,
            AnhDaiDien = member.NguoiDung.AnhDaiDien,
            VaiTroTrongPhong = member.VaiTroTrongPhong,
            NoiDung = message.NoiDung,
            ThoiGianGui = message.ThoiGianGui,
            LaCuaToi = true
        };

        return Ok(ApiResponse<RoomMessageDto>.Ok(dto, "Gửi tin nhắn phòng thành công."));
    }

    // ==================== PRIVATE HELPERS ====================

    private async Task<List<RoomInvitationDto>> GetReceivedInvitationsInternalAsync(
        int userId,
        CancellationToken cancellationToken)
    {
        var rawNotifs = await _db.ThongBaos
            .Where(tb => tb.MaNguoiDungNo == userId
                && tb.LoaiThongBao == "CINE_TOGETHER"
                && tb.DuLieuLienKet != null
                && tb.DuLieuLienKet.StartsWith(InviteLinkPrefix))
            .OrderByDescending(tb => tb.NgayTao)
            .Take(50)
            .ToListAsync(cancellationToken);

        if (rawNotifs.Count == 0)
            return new List<RoomInvitationDto>();

        var parsed = new List<(ThongBao Notif, int RoomId, int InviterId, string Status)>();
        foreach (var n in rawNotifs)
        {
            if (TryParseInviteLink(n.DuLieuLienKet, out var rId, out var invId, out var st))
            {
                parsed.Add((n, rId, invId, st));
            }
        }

        if (parsed.Count == 0)
            return new List<RoomInvitationDto>();

        var roomIds = parsed.Select(x => x.RoomId).Distinct().ToList();
        var inviterIds = parsed.Select(x => x.InviterId).Distinct().ToList();

        var roomsMap = await _db.PhongXemChungs
            .AsNoTracking()
            .Where(r => roomIds.Contains(r.MaPhongXemChung))
            .Select(r => new
            {
                r.MaPhongXemChung,
                r.MaPinPhong,
                r.TenPhong,
                TenRap = r.RapChieu != null ? r.RapChieu.TenRap : "Chưa chọn rạp",
                r.TrangThaiPhong
            })
            .ToDictionaryAsync(r => r.MaPhongXemChung, cancellationToken);

        var invitersMap = await _db.NguoiDungs
            .AsNoTracking()
            .Where(u => inviterIds.Contains(u.MaNguoiDung))
            .ToDictionaryAsync(u => u.MaNguoiDung, u => u.HoTen, cancellationToken);

        var needSave = false;
        var result = new List<RoomInvitationDto>();

        foreach (var item in parsed)
        {
            var hasRoom = roomsMap.TryGetValue(item.RoomId, out var room);
            var effectiveStatus = item.Status;

            if (effectiveStatus == "PENDING" && (!hasRoom || room!.TrangThaiPhong != "DANG_BINH_CHON"))
            {
                effectiveStatus = "EXPIRED";
                item.Notif.DuLieuLienKet = BuildInviteLink(item.RoomId, item.InviterId, "EXPIRED");
                needSave = true;
            }

            result.Add(new RoomInvitationDto
            {
                MaLoiMoi = item.Notif.MaThongBao,
                MaPhongXemChung = item.RoomId,
                MaPhong = room?.MaPinPhong ?? "",
                TenPhong = room?.TenPhong ?? "Phòng đã đóng",
                TenRap = room?.TenRap ?? "Chưa chọn rạp",
                MaNguoiMoi = item.InviterId,
                TenNguoiMoi = invitersMap.TryGetValue(item.InviterId, out var name) ? name : "Bạn bè CineConnect",
                TrangThaiLoiMoi = effectiveStatus,
                TrangThaiHienThi = MapInviteStatusLabel(effectiveStatus),
                TrangThaiPhong = room?.TrangThaiPhong ?? "DA_HUY",
                NgayTao = item.Notif.NgayTao
            });
        }

        if (needSave)
            await _db.SaveChangesAsync(cancellationToken);

        return result
            .OrderBy(i => i.TrangThaiLoiMoi == "PENDING" ? 0 : 1)
            .ThenByDescending(i => i.NgayTao)
            .ToList();
    }

    private static string BuildInviteLink(int roomId, int inviterId, string status)
        => $"{InviteLinkPrefix}roomId={roomId}|inviterId={inviterId}|status={status}";

    private static bool TryParseInviteLink(string? raw, out int roomId, out int inviterId, out string status)
    {
        roomId = 0;
        inviterId = 0;
        status = "PENDING";
        if (string.IsNullOrWhiteSpace(raw) || !raw.StartsWith(InviteLinkPrefix, StringComparison.Ordinal))
            return false;

        var parts = raw.Split('|', StringSplitOptions.RemoveEmptyEntries);
        foreach (var part in parts.Skip(1))
        {
            var kv = part.Split('=', 2);
            if (kv.Length != 2) continue;
            switch (kv[0])
            {
                case "roomId":
                    int.TryParse(kv[1], out roomId);
                    break;
                case "inviterId":
                    int.TryParse(kv[1], out inviterId);
                    break;
                case "status":
                    status = kv[1].Trim().ToUpperInvariant();
                    break;
            }
        }
        return roomId > 0 && inviterId > 0;
    }

    private static string MapInviteStatusLabel(string status) => status switch
    {
        "PENDING" => "Đang chờ",
        "ACCEPTED" => "Đã chấp nhận",
        "DECLINED" => "Đã từ chối",
        "EXPIRED" => "Đã hết hạn",
        _ => "Đang chờ"
    };

    private static string NormalizeRoomCode(string raw)
        => (raw ?? string.Empty).Trim().Replace(" ", "").TrimStart('#').ToUpperInvariant();

    private int? GetCurrentUserId()
    {
        var raw = User.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }

    private Task<bool> IsActiveMemberAsync(int roomId, int userId, CancellationToken cancellationToken)
    {
        return _db.ThanhVienPhongs.AnyAsync(tv =>
            tv.MaPhongXemChungNo == roomId
            && tv.MaNguoiDungNo == userId
            && tv.TrangThaiThanhVien == "DANG_THAM_GIA",
            cancellationToken);
    }

    private async Task<bool> CanAccessRoomAsync(int roomId, int userId, CancellationToken cancellationToken)
    {
        if (User.IsInRole("ADMIN")) return true;
        return await IsActiveMemberAsync(roomId, userId, cancellationToken);
    }

    private async Task<RoomDetailDto?> BuildRoomDetailAsync(
        int roomId,
        int currentUserId,
        CancellationToken cancellationToken)
    {
        var room = await _db.PhongXemChungs
            .AsNoTracking()
            .Where(r => r.MaPhongXemChung == roomId)
            .Select(r => new
            {
                r.MaPhongXemChung,
                r.MaPinPhong,
                r.TenPhong,
                r.MaNguoiDungNo,
                TenTruongPhong = r.TruongPhong.HoTen,
                TenRap = r.RapChieu != null ? r.RapChieu.TenRap : "Chưa chọn rạp",
                DiaChiRap = r.RapChieu != null ? r.RapChieu.DiaChi : null,
                r.ThoiGianDuKien,
                r.SoThanhVienToiDa,
                r.TuDongChiaTien,
                r.TrangThaiPhong,
                r.MaPhimNo,
                ActiveMembers = r.ThanhVienPhongs
                    .Where(tv => tv.TrangThaiThanhVien == "DANG_THAM_GIA")
                    .Select(tv => new { tv.MaNguoiDungNo, tv.NguoiDung.HoTen })
                    .ToList(),
                Nominated = r.PhimDeCuPhongs
                    .Select(pdc => new
                    {
                        pdc.MaPhimNo,
                        pdc.Phim.TenPhim,
                        pdc.Phim.PhanLoaiTuoi,
                        pdc.Phim.ThoiLuongPhut,
                        pdc.Phim.DiemDanhGiaTB,
                        pdc.Phim.DuongDanPoster
                    })
                    .ToList(),
                Votes = r.PhimDeCuPhongs
                    .SelectMany(pdc => pdc.PhieuBauPhims.Select(pb => new
                    {
                        pb.MaPhimNo,
                        pb.MaNguoiDungNo,
                        HoTen = pb.ThanhVienPhong.NguoiDung.HoTen
                    }))
                    .ToList()
            })
            .FirstOrDefaultAsync(cancellationToken);

        if (room is null) return null;

        var activeMemberIds = room.ActiveMembers.Select(m => m.MaNguoiDungNo).ToHashSet();
        var activeVotes = room.Votes.Where(v => activeMemberIds.Contains(v.MaNguoiDungNo)).ToList();
        var totalVotes = activeVotes.Count;
        var myVoteMovieId = activeVotes.FirstOrDefault(v => v.MaNguoiDungNo == currentUserId)?.MaPhimNo;

        var voteCountsByMovie = room.Nominated.ToDictionary(
            n => n.MaPhimNo,
            n => activeVotes.Count(v => v.MaPhimNo == n.MaPhimNo));
        var maxVotes = voteCountsByMovie.Values.DefaultIfEmpty(0).Max();
        var tiedMovieIds = maxVotes > 0
            ? voteCountsByMovie.Where(kv => kv.Value == maxVotes).Select(kv => kv.Key).OrderBy(id => id).ToList()
            : new List<int>();
        var isTied = tiedMovieIds.Count > 1;
        int? leadingMovieId = room.MaPhimNo ?? (tiedMovieIds.Count == 1 ? tiedMovieIds[0] : null);

        var pendingInviteCount = 0;
        if (room.TrangThaiPhong == "DANG_BINH_CHON")
        {
            var roomInviteToken = $"{InviteLinkPrefix}roomId={roomId}|";
            var pendingUserIds = await _db.ThongBaos
                .AsNoTracking()
                .Where(tb => tb.LoaiThongBao == "CINE_TOGETHER"
                    && tb.DuLieuLienKet != null
                    && tb.DuLieuLienKet.StartsWith(roomInviteToken)
                    && tb.DuLieuLienKet.EndsWith("|status=PENDING"))
                .Select(tb => tb.MaNguoiDungNo)
                .Distinct()
                .ToListAsync(cancellationToken);
            pendingInviteCount = pendingUserIds.Count(uid => !activeMemberIds.Contains(uid));
        }

        var nominatedDtos = room.Nominated.Select(n =>
        {
            var voters = activeVotes.Where(v => v.MaPhimNo == n.MaPhimNo).Select(v => v.HoTen).ToList();
            var percent = totalVotes == 0 ? 0 : (int)Math.Round(voters.Count * 100.0 / totalVotes);

            return new NominatedMovieVoteDto
            {
                MaPhim = n.MaPhimNo,
                TenPhim = n.TenPhim,
                PhanLoaiTuoi = n.PhanLoaiTuoi,
                ThoiLuongPhut = n.ThoiLuongPhut,
                DiemDanhGiaTB = n.DiemDanhGiaTB,
                DuongDanPoster = n.DuongDanPoster,
                SoPhieu = voters.Count,
                TyLePhanTram = percent,
                LaPhimDanDau = leadingMovieId == n.MaPhimNo || (room.MaPhimNo is null && isTied && tiedMovieIds.Contains(n.MaPhimNo)),
                ToiDaChon = myVoteMovieId == n.MaPhimNo,
                NguoiDaChon = voters
            };
        }).ToList();

        return new RoomDetailDto
        {
            MaPhongXemChung = room.MaPhongXemChung,
            MaPinPhong = room.MaPinPhong,
            TenPhong = room.TenPhong,
            MaTruongPhong = room.MaNguoiDungNo,
            TenTruongPhong = room.TenTruongPhong,
            LaTruongPhong = room.MaNguoiDungNo == currentUserId,
            TenRap = room.TenRap,
            DiaChiRap = room.DiaChiRap,
            ThoiGianDuKien = room.ThoiGianDuKien,
            SoThanhVienHienTai = room.ActiveMembers.Count,
            SoThanhVienToiDa = room.SoThanhVienToiDa,
            SoLoiMoiDangCho = pendingInviteCount,
            TuDongChiaTien = room.TuDongChiaTien,
            TrangThaiPhong = room.TrangThaiPhong,
            MaPhimChot = room.MaPhimNo,
            MaPhimToiDaBau = myVoteMovieId,
            TongSoPhieuDaBau = totalVotes,
            DangHoaPhieu = room.MaPhimNo is null && isTied,
            CacPhimHoaPhieuIds = room.MaPhimNo is null && isTied ? tiedMovieIds : new List<int>(),
            DanhSachPhimDeCu = nominatedDtos
        };
    }

    private async Task<RoomResultDto?> BuildRoomResultAsync(int roomId, CancellationToken cancellationToken)
    {
        var room = await _db.PhongXemChungs
            .AsNoTracking()
            .Where(r => r.MaPhongXemChung == roomId)
            .Select(r => new
            {
                r.MaPhongXemChung,
                r.MaPinPhong,
                r.TenPhong,
                r.TrangThaiPhong,
                TenRap = r.RapChieu != null ? r.RapChieu.TenRap : "Chưa chọn rạp",
                r.ThoiGianDuKien,
                r.TuDongChiaTien,
                ActiveMemberIds = r.ThanhVienPhongs
                    .Where(tv => tv.TrangThaiThanhVien == "DANG_THAM_GIA")
                    .Select(tv => tv.MaNguoiDungNo)
                    .ToList(),
                PhimChot = r.PhimChot == null ? null : new
                {
                    r.PhimChot.MaPhim,
                    r.PhimChot.TenPhim,
                    r.PhimChot.PhanLoaiTuoi,
                    r.PhimChot.ThoiLuongPhut,
                    r.PhimChot.DiemDanhGiaTB,
                    r.PhimChot.DuongDanPoster
                },
                Votes = r.PhimDeCuPhongs
                    .SelectMany(pdc => pdc.PhieuBauPhims.Select(pb => new { pb.MaPhimNo, pb.MaNguoiDungNo }))
                    .ToList(),
                ActiveOrder = r.DonDatVes
                    .Where(d => d.TrangThaiVe != "DA_HUY")
                    .OrderByDescending(d => d.NgayDat)
                    .Select(d => new
                    {
                        d.MaDonDatVe,
                        Splits = d.ChiaTienVeNhoms.Select(c => new SplitBillItemDto
                        {
                            MaNguoiDung = c.MaNguoiDungNo,
                            HoTen = c.NguoiDung.HoTen,
                            SoTienPhaiTra = c.SoTienPhaiTra,
                            PhuongThucVi = c.PhuongThucVi,
                            TrangThaiTra = c.TrangThaiTra
                        }).ToList()
                    })
                    .FirstOrDefault()
            })
            .FirstOrDefaultAsync(cancellationToken);

        if (room is null) return null;

        var activeIds = room.ActiveMemberIds.ToHashSet();
        var activeVotes = room.Votes.Where(v => activeIds.Contains(v.MaNguoiDungNo)).ToList();
        var totalVotes = activeVotes.Count;
        var winVotes = room.PhimChot is null ? 0 : activeVotes.Count(v => v.MaPhimNo == room.PhimChot.MaPhim);
        var ratio = totalVotes == 0 ? 0 : (int)Math.Round(winVotes * 100.0 / totalVotes);

        return new RoomResultDto
        {
            MaPhongXemChung = room.MaPhongXemChung,
            MaPinPhong = room.MaPinPhong,
            TenPhong = room.TenPhong,
            TrangThaiPhong = room.TrangThaiPhong,
            TenRap = room.TenRap,
            ThoiGianDuKien = room.ThoiGianDuKien,
            TuDongChiaTien = room.TuDongChiaTien,
            SoThanhVienHienTai = room.ActiveMemberIds.Count,
            MaPhimChot = room.PhimChot?.MaPhim,
            TenPhimChot = room.PhimChot?.TenPhim,
            PhanLoaiTuoi = room.PhimChot?.PhanLoaiTuoi,
            ThoiLuongPhut = room.PhimChot?.ThoiLuongPhut,
            DiemDanhGiaTB = room.PhimChot?.DiemDanhGiaTB,
            DuongDanPoster = room.PhimChot?.DuongDanPoster,
            SoPhieuPhimThang = winVotes,
            TongSoPhieu = totalVotes,
            TyLeDongThuan = ratio,
            MaDonDatVe = room.ActiveOrder?.MaDonDatVe,
            DanhSachChiaTien = room.ActiveOrder?.Splits ?? new List<SplitBillItemDto>()
        };
    }
}