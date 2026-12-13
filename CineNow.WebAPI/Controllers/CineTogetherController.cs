using System.Security.Claims;
using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.CineTogether;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.Models;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/rooms")]
[Authorize]
public class CineTogetherController : ControllerBase
{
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

        var roomIds = await _db.ThanhVienPhongs
            .AsNoTracking()
            .Where(tv => tv.MaNguoiDungNo == userId.Value && tv.TrangThaiThanhVien == "DANG_THAM_GIA")
            .Select(tv => tv.MaPhongXemChungNo)
            .ToListAsync(cancellationToken);

        var rooms = await _db.PhongXemChungs
            .AsNoTracking()
            .Where(r => roomIds.Contains(r.MaPhongXemChung) && r.TrangThaiPhong != "DA_HUY")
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

        var overview = new CineTogetherOverviewDto();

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

                displayMovie = leading?.TenPhim;
                displayPoster = leading?.DuongDanPoster;
            }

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
                LaTruongPhong = r.MaNguoiDungNo == userId.Value
            };

            if (r.TrangThaiPhong == "DANG_BINH_CHON")
                overview.PhongDangBinhChon.Add(item);
            else
                overview.BuoiXemGanDay.Add(item);
        }

        return Ok(ApiResponse<CineTogetherOverviewDto>.Ok(overview, "Lấy tổng quan CineTogether thành công."));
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

            if (movieIds.Count == 0)
                return BadRequest(ApiResponse<RoomDetailDto>.Fail("Hệ thống chưa có phim đang chiếu để đề cử."));
        }

        string pinCode;
        do
        {
            pinCode = $"CT{Random.Shared.Next(1000, 9999)}";
        }
        while (await _db.PhongXemChungs.AnyAsync(r => r.MaPinPhong == pinCode, cancellationToken));

        await using var tx = await _db.Database.BeginTransactionAsync(cancellationToken);

        var now = DateTime.Now;
        var room = new PhongXemChung
        {
            MaPinPhong = pinCode,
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

        // Bắt buộc thêm trưởng phòng vào ThanhVienPhong trong cùng transaction để có thể chat & bầu phim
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
        return Ok(ApiResponse<RoomDetailDto>.Ok(detail!, $"Tạo phòng thành công! Mã PIN: {room.MaPinPhong}"));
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

        var rawPin = request.MaPinPhong.Trim().Replace(" ", "").TrimStart('#').ToUpperInvariant();
        if (string.IsNullOrWhiteSpace(rawPin))
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Mã PIN phòng không hợp lệ."));

        var room = await _db.PhongXemChungs
            .FirstOrDefaultAsync(r =>
                r.MaPinPhong.ToUpper() == rawPin
                || r.MaPinPhong.ToUpper() == "#" + rawPin,
                cancellationToken);

        if (room is null)
            return NotFound(ApiResponse<RoomDetailDto>.Fail("Không tìm thấy phòng với mã PIN này."));

        if (room.TrangThaiPhong != "DANG_BINH_CHON")
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phòng này đã chốt phim hoặc đã đóng."));

        var existingMember = await _db.ThanhVienPhongs
            .FirstOrDefaultAsync(tv =>
                tv.MaPhongXemChungNo == room.MaPhongXemChung
                && tv.MaNguoiDungNo == userId.Value,
                cancellationToken);

        if (existingMember is not null && existingMember.TrangThaiThanhVien == "DANG_THAM_GIA")
        {
            var currentDetail = await BuildRoomDetailAsync(room.MaPhongXemChung, userId.Value, cancellationToken);
            return Ok(ApiResponse<RoomDetailDto>.Ok(currentDetail!, "Bạn đã ở trong phòng này."));
        }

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
                ApiResponse<RoomDetailDto>.Fail("Bạn không phải thành viên của phòng này."));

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
                ApiResponse<RoomMembersResponseDto>.Fail("Bạn không có quyền xem thành viên phòng này."));

        var room = await _db.PhongXemChungs
            .AsNoTracking()
            .Where(r => r.MaPhongXemChung == roomId)
            .Select(r => new
            {
                r.MaPhongXemChung,
                r.MaPinPhong,
                r.TenPhong,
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

        var response = new RoomMembersResponseDto
        {
            MaPhongXemChung = room.MaPhongXemChung,
            MaPinPhong = room.MaPinPhong,
            TenPhong = room.TenPhong,
            TrangThaiPhong = room.TrangThaiPhong,
            SoThanhVienHienTai = room.Members.Count,
            SoThanhVienToiDa = room.SoThanhVienToiDa,
            SoChoConTrong = Math.Max(0, room.SoThanhVienToiDa - room.Members.Count),
            ThanhVien = room.Members.Select(m => new RoomMemberItemDto
            {
                MaNguoiDung = m.MaNguoiDungNo,
                HoTen = m.HoTen,
                AnhDaiDien = m.AnhDaiDien,
                VaiTroTrongPhong = m.VaiTroTrongPhong,
                ThoiGianThamGia = m.ThoiGianThamGia,
                MaPhimDaBau = m.Vote?.MaPhimNo,
                TenPhimDaBau = m.Vote?.TenPhim
            }).ToList()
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
            return BadRequest(ApiResponse<RoomDetailDto>.Fail("Phòng đã kết thúc bình chọn."));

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
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<RoomResultDto>.Fail("Phiên đăng nhập không hợp lệ."));

        try
        {
            await _db.Database
                .SqlQueryRaw<FinalizeSpResultDto>(
                    "EXEC dbo.sp_ChotPhimCineTogether @maPhongXemChung = {0}, @maNguoiThucHien = {1}",
                    roomId, userId.Value)
                .ToListAsync(cancellationToken);
        }
        catch (SqlException ex) when (ex.Number == 50000)
        {
            if (ex.Message.Contains("trưởng phòng", StringComparison.OrdinalIgnoreCase))
                return StatusCode(StatusCodes.Status403Forbidden, ApiResponse<RoomResultDto>.Fail(ex.Message));

            if (ex.Message.Contains("Không tìm thấy", StringComparison.OrdinalIgnoreCase))
                return NotFound(ApiResponse<RoomResultDto>.Fail(ex.Message));

            return BadRequest(ApiResponse<RoomResultDto>.Fail(ex.Message));
        }

        var result = await BuildRoomResultAsync(roomId, cancellationToken);
        return Ok(ApiResponse<RoomResultDto>.Ok(result!, "Chốt phim bình chọn thành công!"));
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

        if (!await CanAccessRoomAsync(roomId, userId.Value, cancellationToken))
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
            return BadRequest(ApiResponse<object?>.Fail("Trưởng phòng không thể rời khỏi phòng khi đang mở bình chọn."));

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
        var leaderVoteMovieId = activeVotes.FirstOrDefault(v => v.MaNguoiDungNo == room.MaNguoiDungNo)?.MaPhimNo;
        var myVoteMovieId = activeVotes.FirstOrDefault(v => v.MaNguoiDungNo == currentUserId)?.MaPhimNo;

        var leadingMovieId = room.MaPhimNo ?? room.Nominated
            .Select(n => new
            {
                n.MaPhimNo,
                Count = activeVotes.Count(v => v.MaPhimNo == n.MaPhimNo)
            })
            .OrderByDescending(x => x.Count)
            .ThenByDescending(x => x.MaPhimNo == leaderVoteMovieId)
            .ThenBy(x => x.MaPhimNo)
            .Select(x => (int?)x.MaPhimNo)
            .FirstOrDefault();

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
                LaPhimDanDau = leadingMovieId == n.MaPhimNo,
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
            ThoiGianDuKien = room.ThoiGianDuKien,
            SoThanhVienHienTai = room.ActiveMembers.Count,
            SoThanhVienToiDa = room.SoThanhVienToiDa,
            TuDongChiaTien = room.TuDongChiaTien,
            TrangThaiPhong = room.TrangThaiPhong,
            MaPhimChot = room.MaPhimNo,
            MaPhimToiDaBau = myVoteMovieId,
            TongSoPhieuDaBau = totalVotes,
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