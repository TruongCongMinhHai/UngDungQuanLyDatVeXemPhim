using CineNow.WebAdmin.Models;
using CineNow.WebAdmin.Services;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAdmin.Controllers;

/// <summary>
/// Quản trị Booking & Sơ đồ ghế (phần phụ trách của Nguyễn Thành Nguyên).
/// Mọi dữ liệu đều lấy trực tiếp từ CineNow.WebAPI qua BookingAdminApiClient.
/// Lưu JWT tạm trong Session theo chuẩn để dễ ghép vào module Auth dùng chung của Hải sau này.
/// </summary>
public class BookingsController : Controller
{
    public const string SessionAccessTokenKey = "AdminJwtToken";
    public const string SessionUserNameKey = "AdminFullName";
    public const string SessionUserEmailKey = "AdminEmail";
    public const string SessionUserRoleKey = "AdminRole";

    private readonly BookingAdminApiClient _apiClient;

    public BookingsController(BookingAdminApiClient apiClient)
    {
        _apiClient = apiClient;
    }

    private string? GetAccessToken() => HttpContext.Session.GetString(SessionAccessTokenKey);

    private bool IsAdminSession()
    {
        var token = GetAccessToken();
        var role = HttpContext.Session.GetString(SessionUserRoleKey);
        return !string.IsNullOrWhiteSpace(token)
            && string.Equals(role, "ADMIN", StringComparison.OrdinalIgnoreCase);
    }

    private void ClearAdminSession()
    {
        HttpContext.Session.Remove(SessionAccessTokenKey);
        HttpContext.Session.Remove(SessionUserNameKey);
        HttpContext.Session.Remove(SessionUserEmailKey);
        HttpContext.Session.Remove(SessionUserRoleKey);
    }

    [HttpGet]
    public async Task<IActionResult> Index(
        string? status,
        int? showtimeId,
        string? keyword,
        DateOnly? fromDate,
        DateOnly? toDate,
        int page = 1,
        int pageSize = 20,
        CancellationToken cancellationToken = default)
    {
        if (!IsAdminSession()) return RedirectToAction("Login", "Account");
        var token = GetAccessToken();
        var model = new AdminBookingIndexViewModel
        {
            IsAuthenticated = !string.IsNullOrWhiteSpace(token),
            AdminDisplayName = HttpContext.Session.GetString(SessionUserNameKey),
            AdminEmail = HttpContext.Session.GetString(SessionUserEmailKey),
            AdminRole = HttpContext.Session.GetString(SessionUserRoleKey),
            Status = status,
            ShowtimeId = showtimeId,
            Keyword = keyword,
            FromDate = fromDate,
            ToDate = toDate,
            Page = Math.Max(1, page),
            PageSize = Math.Clamp(pageSize, 1, 100),
            SuccessMessage = TempData["SuccessMessage"] as string,
            ErrorMessage = TempData["ErrorMessage"] as string
        };

        var showtimesResult = await _apiClient.GetShowtimesAsync(cancellationToken);
        if (showtimesResult.IsSuccess && showtimesResult.Data is not null)
        {
            model.ShowtimeOptions = showtimesResult.Data;
        }

        if (string.IsNullOrWhiteSpace(token))
        {
            return View(model);
        }

        var bookingsResult = await _apiClient.GetAdminBookingsAsync(
            token,
            status,
            showtimeId,
            keyword,
            fromDate,
            toDate,
            model.Page,
            model.PageSize,
            cancellationToken);

        if (bookingsResult.IsSuccess)
        {
            model.Data = bookingsResult.Data;
        }
        else
        {
            model.ErrorStatusCode = bookingsResult.StatusCode;
            model.ErrorMessage = bookingsResult.Message;
            if (bookingsResult.StatusCode == StatusCodes.Status401Unauthorized)
            {
                ClearAdminSession();
                model.IsAuthenticated = false;
            }
        }

        return View(model);
    }

    [HttpGet]
    public async Task<IActionResult> Details(int id, CancellationToken cancellationToken = default)
    {
        if (!IsAdminSession()) return RedirectToAction("Login", "Account");
        var token = GetAccessToken();
        var model = new AdminBookingDetailViewModel
        {
            IsAuthenticated = !string.IsNullOrWhiteSpace(token),
            AdminDisplayName = HttpContext.Session.GetString(SessionUserNameKey),
            AdminRole = HttpContext.Session.GetString(SessionUserRoleKey),
            BookingId = id
        };

        if (string.IsNullOrWhiteSpace(token))
        {
            model.ErrorStatusCode = StatusCodes.Status401Unauthorized;
            model.ErrorMessage = "Vui lòng đăng nhập tài khoản ADMIN để xem chi tiết đơn đặt vé.";
            return View(model);
        }

        var result = await _apiClient.GetAdminBookingByIdAsync(token, id, cancellationToken);
        if (result.IsSuccess)
        {
            model.Booking = result.Data;
        }
        else
        {
            model.ErrorStatusCode = result.StatusCode;
            model.ErrorMessage = result.Message;
            if (result.StatusCode == StatusCodes.Status401Unauthorized)
            {
                ClearAdminSession();
                model.IsAuthenticated = false;
            }
        }

        return View(model);
    }

    [HttpGet]
    public async Task<IActionResult> SeatMap(int? showtimeId, CancellationToken cancellationToken = default)
    {
        if (!IsAdminSession()) return RedirectToAction("Login", "Account");
        var token = GetAccessToken();
        var model = new AdminSeatMapViewModel
        {
            IsAuthenticated = !string.IsNullOrWhiteSpace(token),
            AdminDisplayName = HttpContext.Session.GetString(SessionUserNameKey),
            AdminRole = HttpContext.Session.GetString(SessionUserRoleKey),
            SelectedShowtimeId = showtimeId,
            SuccessMessage = TempData["SuccessMessage"] as string,
            ErrorMessage = TempData["ErrorMessage"] as string
        };

        var showtimesResult = await _apiClient.GetShowtimesAsync(cancellationToken);
        if (showtimesResult.IsSuccess && showtimesResult.Data is not null)
        {
            model.Showtimes = showtimesResult.Data;
        }
        else if (!showtimesResult.IsSuccess)
        {
            model.ErrorStatusCode = showtimesResult.StatusCode;
            model.ErrorMessage = showtimesResult.Message;
            return View(model);
        }

        var targetShowtimeId = showtimeId ?? model.Showtimes.FirstOrDefault()?.MaSuatChieu;
        model.SelectedShowtimeId = targetShowtimeId;

        if (targetShowtimeId.HasValue)
        {
            var seatMapResult = await _apiClient.GetShowtimeSeatsAsync(token, targetShowtimeId.Value, cancellationToken);
            if (seatMapResult.IsSuccess)
            {
                model.SeatMap = seatMapResult.Data;
            }
            else
            {
                model.ErrorStatusCode = seatMapResult.StatusCode;
                model.ErrorMessage = seatMapResult.Message;
            }
        }

        return View(model);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Login(AdminLoginInputModel input, CancellationToken cancellationToken = default)
    {
        if (!ModelState.IsValid)
        {
            TempData["ErrorMessage"] = "Vui lòng nhập đầy đủ tài khoản và mật khẩu.";
            return RedirectToReturnUrl(input.ReturnUrl);
        }

        var result = await _apiClient.LoginAsync(input.TaiKhoan, input.MatKhau, cancellationToken);
        if (!result.IsSuccess || result.Data is null)
        {
            TempData["ErrorMessage"] = $"Đăng nhập thất bại (HTTP {result.StatusCode}): {result.Message}";
            return RedirectToReturnUrl(input.ReturnUrl);
        }

        HttpContext.Session.SetString(SessionAccessTokenKey, result.Data.AccessToken);
        HttpContext.Session.SetString(SessionUserNameKey, result.Data.User.HoTen);
        HttpContext.Session.SetString(SessionUserEmailKey, result.Data.User.Email);
        HttpContext.Session.SetString(SessionUserRoleKey, result.Data.User.VaiTro);

        TempData["SuccessMessage"] = string.Equals(result.Data.User.VaiTro, "ADMIN", StringComparison.OrdinalIgnoreCase)
            ? $"Đã đăng nhập quản trị viên: {result.Data.User.HoTen} ({result.Data.User.Email})."
            : $"Đã đăng nhập {result.Data.User.HoTen} với vai trò {result.Data.User.VaiTro} (các API Admin sẽ trả 403 để kiểm thử phân quyền).";

        return RedirectToReturnUrl(input.ReturnUrl);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public IActionResult Logout(string? returnUrl)
    {
        ClearAdminSession();
        TempData["SuccessMessage"] = "Đã đăng xuất khỏi phiên WebAdmin.";
        return RedirectToReturnUrl(returnUrl);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> CleanupExpired(string? returnUrl, CancellationToken cancellationToken = default)
    {
        var token = GetAccessToken();
        if (string.IsNullOrWhiteSpace(token))
        {
            TempData["ErrorMessage"] = "Vui lòng đăng nhập tài khoản ADMIN trước khi dọn ghế/đơn quá hạn.";
            return RedirectToReturnUrl(returnUrl);
        }

        var result = await _apiClient.CleanupExpiredAsync(token, cancellationToken);
        if (result.IsSuccess)
        {
            TempData["SuccessMessage"] = result.Message;
        }
        else
        {
            TempData["ErrorMessage"] = $"Không thể dọn dữ liệu quá hạn (HTTP {result.StatusCode}): {result.Message}";
            if (result.StatusCode == StatusCodes.Status401Unauthorized)
            {
                ClearAdminSession();
            }
        }

        return RedirectToReturnUrl(returnUrl);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> ReleaseHold(
        Guid holdSessionId,
        int showtimeId,
        CancellationToken cancellationToken = default)
    {
        var token = GetAccessToken();
        if (string.IsNullOrWhiteSpace(token))
        {
            TempData["ErrorMessage"] = "Vui lòng đăng nhập tài khoản ADMIN để giải phóng phiên giữ ghế.";
            return RedirectToAction(nameof(SeatMap), new { showtimeId });
        }

        var result = await _apiClient.ReleaseSeatHoldAsync(token, holdSessionId, cancellationToken);
        if (result.IsSuccess && result.Data is not null)
        {
            TempData["SuccessMessage"] = $"Đã giải phóng phiên giữ ghế ({result.Data.ReleasedCount} ghế).";
        }
        else
        {
            TempData["ErrorMessage"] = $"Không thể giải phóng phiên giữ ghế (HTTP {result.StatusCode}): {result.Message}";
        }

        return RedirectToAction(nameof(SeatMap), new { showtimeId });
    }

    private IActionResult RedirectToReturnUrl(string? returnUrl)
    {
        if (!string.IsNullOrWhiteSpace(returnUrl) && Url.IsLocalUrl(returnUrl))
        {
            return Redirect(returnUrl);
        }

        return RedirectToAction(nameof(Index));
    }
}
