using System.Security.Claims;
using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.DTOs.Notifications;
using CineNow.WebAPI.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/me/notifications")]
[Authorize]
public class NotificationsController : ControllerBase
{
    private readonly CineNowDbContext _db;
    private readonly NotificationService _notificationService;

    public NotificationsController(CineNowDbContext db, NotificationService notificationService)
    {
        _db = db;
        _notificationService = notificationService;
    }

    // GET /api/me/notifications?unreadOnly=false
    [HttpGet]
    public async Task<ActionResult<ApiResponse<NotificationListResponseDto>>> GetMyNotifications(
        [FromQuery] bool unreadOnly = false,
        CancellationToken cancellationToken = default)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<NotificationListResponseDto>.Fail("Phiên đăng nhập không hợp lệ."));

        await _notificationService.EnsureUpcomingShowtimeRemindersAsync(userId.Value, cancellationToken);

        var allowed = NotificationService.AllowedTypes;
        var baseQuery = _db.ThongBaos
            .AsNoTracking()
            .Where(t => t.MaNguoiDungNo == userId.Value && allowed.Contains(t.LoaiThongBao));

        var unreadCount = await baseQuery.CountAsync(t => !t.DaDoc, cancellationToken);

        var listQuery = unreadOnly
            ? baseQuery.Where(t => !t.DaDoc)
            : baseQuery;

        var items = await listQuery
            .OrderByDescending(t => t.NgayTao)
            .ThenByDescending(t => t.MaThongBao)
            .Select(t => new NotificationItemDto
            {
                MaThongBao = t.MaThongBao,
                TieuDe = t.TieuDe,
                NoiDung = t.NoiDung,
                LoaiThongBao = t.LoaiThongBao,
                DuLieuLienKet = t.DuLieuLienKet,
                DaDoc = t.DaDoc,
                NgayTao = t.NgayTao
            })
            .ToListAsync(cancellationToken);

        var result = new NotificationListResponseDto
        {
            SoChuaDoc = unreadCount,
            DanhSach = items
        };

        return Ok(ApiResponse<NotificationListResponseDto>.Ok(result, "Lấy danh sách thông báo thành công."));
    }

    // PATCH /api/me/notifications/{id}/read
    [HttpPatch("{id:long}/read")]
    public async Task<ActionResult<ApiResponse<NotificationItemDto>>> MarkAsRead(
        long id,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<NotificationItemDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var notification = await _db.ThongBaos
            .FirstOrDefaultAsync(t => t.MaThongBao == id, cancellationToken);

        if (notification is null)
            return NotFound(ApiResponse<NotificationItemDto>.Fail("Không tìm thấy thông báo."));

        if (notification.MaNguoiDungNo != userId.Value)
        {
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<NotificationItemDto>.Fail("Bạn không có quyền cập nhật thông báo của người khác."));
        }

        if (!notification.DaDoc)
        {
            notification.DaDoc = true;
            await _db.SaveChangesAsync(cancellationToken);
        }

        var dto = new NotificationItemDto
        {
            MaThongBao = notification.MaThongBao,
            TieuDe = notification.TieuDe,
            NoiDung = notification.NoiDung,
            LoaiThongBao = notification.LoaiThongBao,
            DuLieuLienKet = notification.DuLieuLienKet,
            DaDoc = notification.DaDoc,
            NgayTao = notification.NgayTao
        };

        return Ok(ApiResponse<NotificationItemDto>.Ok(dto, "Đã đánh dấu thông báo là đã đọc."));
    }

    // PATCH /api/me/notifications/read-all
    [HttpPatch("read-all")]
    public async Task<ActionResult<ApiResponse<object>>> MarkAllAsRead(
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<object>.Fail("Phiên đăng nhập không hợp lệ."));

        var allowed = NotificationService.AllowedTypes;
        var unreadList = await _db.ThongBaos
            .Where(t => t.MaNguoiDungNo == userId.Value && !t.DaDoc && allowed.Contains(t.LoaiThongBao))
            .ToListAsync(cancellationToken);

        if (unreadList.Count > 0)
        {
            foreach (var item in unreadList)
            {
                item.DaDoc = true;
            }
            await _db.SaveChangesAsync(cancellationToken);
        }

        return Ok(ApiResponse<object>.Ok(new { daCapNhat = unreadList.Count }, "Đã đánh dấu tất cả thông báo là đã đọc."));
    }

    private int? GetCurrentUserId()
    {
        var raw = User.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }
}