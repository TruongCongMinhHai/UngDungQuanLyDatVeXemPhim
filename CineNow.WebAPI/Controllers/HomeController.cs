using System.Security.Claims;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.DTOs.Home;
using CineNow.WebAPI.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/[controller]")]
public class HomeController : ControllerBase
{
    private readonly HomeService _homeService;

    public HomeController(HomeService homeService)
    {
        _homeService = homeService;
    }

    [AllowAnonymous]
    [HttpGet]
    public async Task<ActionResult<ApiResponse<HomeResponseDto>>> GetHome(
        [FromQuery] int? khuVucId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        var data = await _homeService.GetHomeAsync(khuVucId, userId, cancellationToken);
        return Ok(ApiResponse<HomeResponseDto>.Ok(data));
    }

    [Authorize]
    [HttpPost("reminders/{movieId:int}")]
    public async Task<ActionResult<ApiResponse<ReminderStatusDto>>> EnableReminder(
        int movieId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
        {
            return Unauthorized(ApiResponse<ReminderStatusDto>.Fail("Không xác định được người dùng."));
        }

        var (exists, status) = await _homeService.SetReminderAsync(userId.Value, movieId, true, cancellationToken);
        if (!exists || status is null)
        {
            return NotFound(ApiResponse<ReminderStatusDto>.Fail("Không tìm thấy phim."));
        }

        return Ok(ApiResponse<ReminderStatusDto>.Ok(status, "Đã bật nhắc nhở phim."));
    }

    [Authorize]
    [HttpDelete("reminders/{movieId:int}")]
    public async Task<ActionResult<ApiResponse<ReminderStatusDto>>> DisableReminder(
        int movieId,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
        {
            return Unauthorized(ApiResponse<ReminderStatusDto>.Fail("Không xác định được người dùng."));
        }

        var (exists, status) = await _homeService.SetReminderAsync(userId.Value, movieId, false, cancellationToken);
        if (!exists || status is null)
        {
            return NotFound(ApiResponse<ReminderStatusDto>.Fail("Không tìm thấy phim."));
        }

        return Ok(ApiResponse<ReminderStatusDto>.Ok(status, "Đã tắt nhắc nhở phim."));
    }

    private int? GetCurrentUserId()
    {
        var raw = User.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }
}
