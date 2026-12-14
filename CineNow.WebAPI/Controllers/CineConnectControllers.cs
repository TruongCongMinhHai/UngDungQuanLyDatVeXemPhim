using System.Security.Claims;
using CineNow.WebAPI.DTOs.CineConnect;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAPI.Controllers;

internal static class CineConnectControllerHelpers
{
    public static int? GetCurrentUserId(ClaimsPrincipal user)
    {
        var raw = user.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }

    public static ActionResult<ApiResponse<T>> ToActionResult<T>(ControllerBase controller, CineConnectResult<T> result)
    {
        if (result.IsSuccess)
        {
            return controller.StatusCode(result.StatusCode, ApiResponse<T>.Ok(result.Data!, result.Message));
        }

        return controller.StatusCode(result.StatusCode, ApiResponse<T>.Fail(result.Message));
    }
}

/// <summary>
/// CineConnect - Bạn bè, lời mời kết bạn và danh sách phim muốn xem chung (/api/friends).
/// </summary>
[ApiController]
[Authorize]
[Route("api/friends")]
public class FriendsController : ControllerBase
{
    private readonly CineConnectService _service;

    public FriendsController(CineConnectService service)
    {
        _service = service;
    }

    [HttpGet("discover")]
    public async Task<ActionResult<ApiResponse<List<CineConnectUserDto>>>> Discover(
        [FromQuery] string? genre,
        [FromQuery] string? keyword,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<List<CineConnectUserDto>>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.DiscoverUsersAsync(userId.Value, genre, keyword, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<List<CineConnectUserDto>>>> GetFriends(CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<List<CineConnectUserDto>>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.GetFriendsAsync(userId.Value, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpGet("requests")]
    public async Task<ActionResult<ApiResponse<FriendRequestsOverviewDto>>> GetRequests(CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<FriendRequestsOverviewDto>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.GetFriendRequestsAsync(userId.Value, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpPost("requests")]
    public async Task<ActionResult<ApiResponse<FriendConnectionResponseDto>>> SendRequest(
        [FromBody] SendFriendRequestDto request,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<FriendConnectionResponseDto>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.SendFriendRequestAsync(userId.Value, request.TargetUserId, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpPost("requests/{connectionId:int}/accept")]
    public async Task<ActionResult<ApiResponse<FriendConnectionResponseDto>>> AcceptRequest(
        int connectionId,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<FriendConnectionResponseDto>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.RespondFriendRequestAsync(userId.Value, connectionId, accept: true, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpPost("requests/{connectionId:int}/reject")]
    public async Task<ActionResult<ApiResponse<FriendConnectionResponseDto>>> RejectRequest(
        int connectionId,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<FriendConnectionResponseDto>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.RespondFriendRequestAsync(userId.Value, connectionId, accept: false, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpDelete("{peerUserId:int}")]
    public async Task<ActionResult<ApiResponse<object>>> RemoveConnection(
        int peerUserId,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<object>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.RemoveConnectionAsync(userId.Value, peerUserId, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpGet("watchlist")]
    public async Task<ActionResult<ApiResponse<List<WatchlistItemDto>>>> GetWatchlist(CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<List<WatchlistItemDto>>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.GetWatchlistAsync(userId.Value, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpPost("watchlist/{movieId:int}")]
    public async Task<ActionResult<ApiResponse<WatchlistItemDto>>> AddToWatchlist(
        int movieId,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<WatchlistItemDto>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.AddToWatchlistAsync(userId.Value, movieId, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpDelete("watchlist/{movieId:int}")]
    public async Task<ActionResult<ApiResponse<object>>> RemoveFromWatchlist(
        int movieId,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<object>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.RemoveFromWatchlistAsync(userId.Value, movieId, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }
}

/// <summary>
/// CineConnect - Lời mời đi xem phim (MOI_XEM_PHIM) theo bảng TinNhan (/api/invitations).
/// </summary>
[ApiController]
[Authorize]
[Route("api/invitations")]
public class InvitationsController : ControllerBase
{
    private readonly CineConnectService _service;

    public InvitationsController(CineConnectService service)
    {
        _service = service;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<List<ChatMessageItemDto>>>> GetInvitations(CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<List<ChatMessageItemDto>>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.GetMovieInvitationsAsync(userId.Value, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpPost]
    public async Task<ActionResult<ApiResponse<ChatMessageItemDto>>> SendInvitation(
        [FromBody] SendMovieInviteRequestDto request,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<ChatMessageItemDto>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.SendMovieInvitationAsync(userId.Value, request, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpPatch("{messageId:long}/respond")]
    public async Task<ActionResult<ApiResponse<ChatMessageItemDto>>> RespondInvitation(
        long messageId,
        [FromBody] RespondMovieInviteRequestDto request,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<ChatMessageItemDto>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.RespondMovieInvitationAsync(userId.Value, messageId, request.ChapNhan, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }
}

/// <summary>
/// CineConnect - Tin nhắn 1-1 giữa bạn bè theo bảng TinNhan (/api/messages).
/// </summary>
[ApiController]
[Authorize]
[Route("api/messages")]
public class MessagesController : ControllerBase
{
    private readonly CineConnectService _service;

    public MessagesController(CineConnectService service)
    {
        _service = service;
    }

    [HttpGet("{peerUserId:int}")]
    public async Task<ActionResult<ApiResponse<List<ChatMessageItemDto>>>> GetConversation(
        int peerUserId,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<List<ChatMessageItemDto>>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.GetConversationAsync(userId.Value, peerUserId, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }

    [HttpPost("{peerUserId:int}")]
    public async Task<ActionResult<ApiResponse<ChatMessageItemDto>>> SendMessage(
        int peerUserId,
        [FromBody] SendTextMessageRequestDto request,
        CancellationToken cancellationToken)
    {
        var userId = CineConnectControllerHelpers.GetCurrentUserId(User);
        if (userId is null) return Unauthorized(ApiResponse<ChatMessageItemDto>.Fail("Thiếu thông tin người dùng."));

        var result = await _service.SendTextMessageAsync(userId.Value, peerUserId, request.NoiDung, cancellationToken);
        return CineConnectControllerHelpers.ToActionResult(this, result);
    }
}
