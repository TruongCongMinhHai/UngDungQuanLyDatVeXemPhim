using System.Security.Claims;
using CineNow.WebAPI.DTOs.Booking;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAPI.Controllers;

internal static class BookingControllerHelpers
{
    public static int? GetCurrentUserId(ClaimsPrincipal user)
    {
        var raw = user.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }

    public static bool IsAdmin(ClaimsPrincipal user)
    {
        return user.IsInRole("ADMIN")
            || string.Equals(user.FindFirstValue(ClaimTypes.Role), "ADMIN", StringComparison.OrdinalIgnoreCase);
    }

    public static ActionResult<ApiResponse<T>> ToActionResult<T>(ControllerBase controller, ServiceResult<T> result)
    {
        if (result.IsSuccess)
        {
            return controller.StatusCode(result.StatusCode, ApiResponse<T>.Ok(result.Data!, result.Message));
        }

        return controller.StatusCode(result.StatusCode, ApiResponse<T>.Fail(result.Message, result.Errors));
    }
}

/// <summary>
/// Sơ đồ ghế & trạng thái ghế theo suất chiếu (GET /api/showtimes/{id}/seats).
/// Tách controller riêng để không chỉnh sửa CatalogControllers.cs của nhóm trưởng.
/// </summary>
[ApiController]
[Route("api/showtimes")]
public class ShowtimeSeatsController : ControllerBase
{
    private readonly BookingService _bookingService;

    public ShowtimeSeatsController(BookingService bookingService)
    {
        _bookingService = bookingService;
    }

    [AllowAnonymous]
    [HttpGet("{id:int}/seats")]
    public async Task<ActionResult<ApiResponse<ShowtimeSeatMapDto>>> GetSeatsByShowtime(
        int id,
        CancellationToken cancellationToken)
    {
        var userId = BookingControllerHelpers.GetCurrentUserId(User);
        var isAdmin = BookingControllerHelpers.IsAdmin(User);
        var result = await _bookingService.GetShowtimeSeatsAsync(id, userId, isAdmin, cancellationToken);
        return BookingControllerHelpers.ToActionResult(this, result);
    }
}

/// <summary>
/// Giữ ghế tạm thời và giải phóng ghế giữ tạm (POST /api/seat-holds, DELETE /api/seat-holds/{id}).
/// </summary>
[ApiController]
[Authorize]
[Route("api/seat-holds")]
public class SeatHoldsController : ControllerBase
{
    private readonly BookingService _bookingService;

    public SeatHoldsController(BookingService bookingService)
    {
        _bookingService = bookingService;
    }

    [HttpPost]
    public async Task<ActionResult<ApiResponse<SeatHoldResponseDto>>> CreateSeatHold(
        [FromBody] CreateSeatHoldRequest request,
        CancellationToken cancellationToken)
    {
        var userId = BookingControllerHelpers.GetCurrentUserId(User);
        if (userId is null)
        {
            return Unauthorized(ApiResponse<SeatHoldResponseDto>.Fail("Không xác định được người dùng từ JWT token."));
        }

        var result = await _bookingService.CreateSeatHoldAsync(userId.Value, request, cancellationToken);
        return BookingControllerHelpers.ToActionResult(this, result);
    }

    [HttpDelete("{id:guid}")]
    public async Task<ActionResult<ApiResponse<ReleaseSeatHoldResponseDto>>> ReleaseSeatHold(
        Guid id,
        CancellationToken cancellationToken)
    {
        var userId = BookingControllerHelpers.GetCurrentUserId(User);
        if (userId is null)
        {
            return Unauthorized(ApiResponse<ReleaseSeatHoldResponseDto>.Fail("Không xác định được người dùng từ JWT token."));
        }

        var isAdmin = BookingControllerHelpers.IsAdmin(User);
        var result = await _bookingService.ReleaseSeatHoldAsync(userId.Value, isAdmin, id, cancellationToken);
        return BookingControllerHelpers.ToActionResult(this, result);
    }
}

/// <summary>
/// Tạo booking, xem chi tiết booking và thanh toán mô phỏng.
/// </summary>
[ApiController]
[Authorize]
[Route("api/bookings")]
public class BookingsController : ControllerBase
{
    private readonly BookingService _bookingService;

    public BookingsController(BookingService bookingService)
    {
        _bookingService = bookingService;
    }

    [HttpPost]
    public async Task<ActionResult<ApiResponse<BookingDetailDto>>> CreateBooking(
        [FromBody] CreateBookingRequest request,
        CancellationToken cancellationToken)
    {
        var userId = BookingControllerHelpers.GetCurrentUserId(User);
        if (userId is null)
        {
            return Unauthorized(ApiResponse<BookingDetailDto>.Fail("Không xác định được người dùng từ JWT token."));
        }

        var result = await _bookingService.CreateBookingAsync(userId.Value, request, cancellationToken);
        return BookingControllerHelpers.ToActionResult(this, result);
    }

    [HttpGet("{id:int}")]
    public async Task<ActionResult<ApiResponse<BookingDetailDto>>> GetBookingById(
        int id,
        CancellationToken cancellationToken)
    {
        var userId = BookingControllerHelpers.GetCurrentUserId(User);
        if (userId is null)
        {
            return Unauthorized(ApiResponse<BookingDetailDto>.Fail("Không xác định được người dùng từ JWT token."));
        }

        var isAdmin = BookingControllerHelpers.IsAdmin(User);
        var result = await _bookingService.GetBookingByIdAsync(id, userId.Value, isAdmin, cancellationToken);
        return BookingControllerHelpers.ToActionResult(this, result);
    }

    [HttpPost("{id:int}/payments/mock")]
    public async Task<ActionResult<ApiResponse<MockPaymentResponseDto>>> ProcessMockPayment(
        int id,
        [FromBody] MockPaymentRequest request,
        CancellationToken cancellationToken)
    {
        var userId = BookingControllerHelpers.GetCurrentUserId(User);
        if (userId is null)
        {
            return Unauthorized(ApiResponse<MockPaymentResponseDto>.Fail("Không xác định được người dùng từ JWT token."));
        }

        var isAdmin = BookingControllerHelpers.IsAdmin(User);
        var result = await _bookingService.ProcessMockPaymentAsync(id, userId.Value, isAdmin, request, cancellationToken);
        return BookingControllerHelpers.ToActionResult(this, result);
    }
}

/// <summary>
/// Tra cứu danh sách booking, chi tiết đơn và dọn ghế/đơn quá hạn cho Web Admin.
/// </summary>
[ApiController]
[Authorize(Roles = "ADMIN")]
[Route("api/admin/bookings")]
public class AdminBookingsController : ControllerBase
{
    private readonly BookingService _bookingService;

    public AdminBookingsController(BookingService bookingService)
    {
        _bookingService = bookingService;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<AdminBookingListResponseDto>>> GetAdminBookings(
        [FromQuery] string? status,
        [FromQuery] int? showtimeId,
        [FromQuery] string? keyword,
        [FromQuery] DateOnly? fromDate,
        [FromQuery] DateOnly? toDate,
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 20,
        CancellationToken cancellationToken = default)
    {
        var result = await _bookingService.GetAdminBookingsAsync(
            status, showtimeId, keyword, fromDate, toDate, page, pageSize, cancellationToken);
        return BookingControllerHelpers.ToActionResult(this, result);
    }

    [HttpGet("{id:int}")]
    public async Task<ActionResult<ApiResponse<BookingDetailDto>>> GetAdminBookingById(
        int id,
        CancellationToken cancellationToken)
    {
        var userId = BookingControllerHelpers.GetCurrentUserId(User) ?? 0;
        var result = await _bookingService.GetBookingByIdAsync(id, userId, isAdmin: true, cancellationToken);
        return BookingControllerHelpers.ToActionResult(this, result);
    }

    [HttpPost("cleanup-expired")]
    public async Task<ActionResult<ApiResponse<CleanupExpiredResponseDto>>> CleanupExpired(
        CancellationToken cancellationToken)
    {
        await _bookingService.CleanupExpiredAsync(cancellationToken);
        return Ok(ApiResponse<CleanupExpiredResponseDto>.Ok(
            new CleanupExpiredResponseDto
            {
                ExecutedAt = DateTime.Now,
                Note = "Đã chạy sp_DonDepGiuGheHetHan và sp_HuyDonQuaHanThanhToan."
            },
            "Dọn ghế giữ tạm và đơn quá hạn thành công."));
    }
}
