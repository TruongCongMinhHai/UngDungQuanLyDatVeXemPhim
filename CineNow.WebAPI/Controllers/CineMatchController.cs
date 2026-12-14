using System.Security.Claims;
using CineNow.WebAPI.DTOs.CineMatch;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/[controller]")]
public class CineMatchController : ControllerBase
{
    private readonly CineMatchService _cineMatchService;

    public CineMatchController(CineMatchService cineMatchService)
    {
        _cineMatchService = cineMatchService;
    }

    [Authorize]
    [HttpGet("preferences")]
    public async Task<ActionResult<ApiResponse<CineMatchPreferencesDto>>> GetPreferences(CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
        {
            return Unauthorized(ApiResponse<CineMatchPreferencesDto>.Fail("Không xác định được người dùng."));
        }

        var data = await _cineMatchService.GetPreferencesAsync(userId.Value, cancellationToken);
        return Ok(ApiResponse<CineMatchPreferencesDto>.Ok(data));
    }

    [Authorize]
    [HttpPut("preferences")]
    public async Task<ActionResult<ApiResponse<CineMatchPreferencesDto>>> SavePreferences(
        [FromBody] SaveCineMatchPreferencesRequest request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
        {
            return Unauthorized(ApiResponse<CineMatchPreferencesDto>.Fail("Không xác định được người dùng."));
        }

        var (ok, error, data) = await _cineMatchService.SavePreferencesAsync(userId.Value, request, cancellationToken);
        if (!ok || data is null)
        {
            return BadRequest(ApiResponse<CineMatchPreferencesDto>.Fail(error ?? "Không thể lưu sở thích."));
        }

        return Ok(ApiResponse<CineMatchPreferencesDto>.Ok(data, "Đã lưu sở thích CineMatch."));
    }

    [AllowAnonymous]
    [HttpPost("recommend")]
    public async Task<ActionResult<ApiResponse<CineMatchRecommendResponseDto>>> Recommend(
        [FromBody] CineMatchRecommendRequest request,
        CancellationToken cancellationToken)
    {
        var data = await _cineMatchService.RecommendAsync(request, cancellationToken);
        return Ok(ApiResponse<CineMatchRecommendResponseDto>.Ok(data));
    }

    private int? GetCurrentUserId()
    {
        var raw = User.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }
}