using System.Net;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using CineNow.WebAdmin.Models;

namespace CineNow.WebAdmin.Services;

/// <summary>
/// Typed HTTP client cho phần quản trị Booking & Sơ đồ ghế của CineNow.WebAdmin.
/// Toàn bộ thao tác đều gọi qua CineNow.WebAPI, không kết nối SQL Server trực tiếp.
/// </summary>
public class BookingAdminApiClient
{
    private static readonly JsonSerializerOptions JsonOptions = new()
    {
        PropertyNameCaseInsensitive = true
    };

    private readonly HttpClient _httpClient;

    public BookingAdminApiClient(HttpClient httpClient)
    {
        _httpClient = httpClient;
    }

    public async Task<ApiCallResult<AuthLoginDataDto>> LoginAsync(
        string taiKhoan,
        string matKhau,
        CancellationToken cancellationToken = default)
    {
        var payload = new
        {
            taiKhoan = taiKhoan.Trim(),
            matKhau,
            tenThietBi = "CineNow.WebAdmin"
        };

        return await SendAsync<AuthLoginDataDto>(
            HttpMethod.Post,
            "api/auth/login",
            accessToken: null,
            body: payload,
            cancellationToken);
    }

    public async Task<ApiCallResult<List<ShowtimeOptionDto>>> GetShowtimesAsync(
        CancellationToken cancellationToken = default)
    {
        return await SendAsync<List<ShowtimeOptionDto>>(
            HttpMethod.Get,
            "api/showtimes",
            accessToken: null,
            body: null,
            cancellationToken);
    }

    public async Task<ApiCallResult<AdminBookingListResponseDto>> GetAdminBookingsAsync(
        string accessToken,
        string? status,
        int? showtimeId,
        string? keyword,
        DateOnly? fromDate,
        DateOnly? toDate,
        int page,
        int pageSize,
        CancellationToken cancellationToken = default)
    {
        var queryParts = new List<string>
        {
            $"page={Math.Max(1, page)}",
            $"pageSize={Math.Clamp(pageSize, 1, 100)}"
        };

        if (!string.IsNullOrWhiteSpace(status))
        {
            queryParts.Add($"status={Uri.EscapeDataString(status.Trim())}");
        }

        if (showtimeId.HasValue && showtimeId.Value > 0)
        {
            queryParts.Add($"showtimeId={showtimeId.Value}");
        }

        if (!string.IsNullOrWhiteSpace(keyword))
        {
            queryParts.Add($"keyword={Uri.EscapeDataString(keyword.Trim())}");
        }

        if (fromDate.HasValue)
        {
            queryParts.Add($"fromDate={fromDate.Value:yyyy-MM-dd}");
        }

        if (toDate.HasValue)
        {
            queryParts.Add($"toDate={toDate.Value:yyyy-MM-dd}");
        }

        var path = "api/admin/bookings?" + string.Join("&", queryParts);
        return await SendAsync<AdminBookingListResponseDto>(
            HttpMethod.Get,
            path,
            accessToken,
            body: null,
            cancellationToken);
    }

    public async Task<ApiCallResult<BookingDetailDto>> GetAdminBookingByIdAsync(
        string accessToken,
        int bookingId,
        CancellationToken cancellationToken = default)
    {
        return await SendAsync<BookingDetailDto>(
            HttpMethod.Get,
            $"api/admin/bookings/{bookingId}",
            accessToken,
            body: null,
            cancellationToken);
    }

    public async Task<ApiCallResult<CleanupExpiredResponseDto>> CleanupExpiredAsync(
        string accessToken,
        CancellationToken cancellationToken = default)
    {
        return await SendAsync<CleanupExpiredResponseDto>(
            HttpMethod.Post,
            "api/admin/bookings/cleanup-expired",
            accessToken,
            body: null,
            cancellationToken);
    }

    public async Task<ApiCallResult<ShowtimeSeatMapDto>> GetShowtimeSeatsAsync(
        string? accessToken,
        int showtimeId,
        CancellationToken cancellationToken = default)
    {
        return await SendAsync<ShowtimeSeatMapDto>(
            HttpMethod.Get,
            $"api/showtimes/{showtimeId}/seats",
            accessToken,
            body: null,
            cancellationToken);
    }

    public async Task<ApiCallResult<ReleaseSeatHoldResponseDto>> ReleaseSeatHoldAsync(
        string accessToken,
        Guid holdSessionId,
        CancellationToken cancellationToken = default)
    {
        return await SendAsync<ReleaseSeatHoldResponseDto>(
            HttpMethod.Delete,
            $"api/seat-holds/{holdSessionId}",
            accessToken,
            body: null,
            cancellationToken);
    }

    private async Task<ApiCallResult<T>> SendAsync<T>(
        HttpMethod method,
        string relativeUrl,
        string? accessToken,
        object? body,
        CancellationToken cancellationToken)
    {
        using var request = new HttpRequestMessage(method, relativeUrl);
        if (!string.IsNullOrWhiteSpace(accessToken))
        {
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", accessToken);
        }

        if (body is not null)
        {
            var json = JsonSerializer.Serialize(body, JsonOptions);
            request.Content = new StringContent(json, Encoding.UTF8, "application/json");
        }

        try
        {
            using var response = await _httpClient.SendAsync(request, cancellationToken);
            var raw = await response.Content.ReadAsStringAsync(cancellationToken);
            var statusCode = (int)response.StatusCode;

            ApiEnvelope<T>? envelope = null;
            if (!string.IsNullOrWhiteSpace(raw))
            {
                try
                {
                    envelope = JsonSerializer.Deserialize<ApiEnvelope<T>>(raw, JsonOptions);
                }
                catch (JsonException)
                {
                    envelope = null;
                }
            }

            if (response.IsSuccessStatusCode && envelope is not null && envelope.Success)
            {
                return new ApiCallResult<T>
                {
                    StatusCode = statusCode,
                    Message = string.IsNullOrWhiteSpace(envelope.Message) ? "Thành công" : envelope.Message,
                    Data = envelope.Data
                };
            }

            var message = envelope?.Message;
            if (string.IsNullOrWhiteSpace(message))
            {
                message = response.StatusCode switch
                {
                    HttpStatusCode.Unauthorized => "Phiên đăng nhập chưa có hoặc đã hết hạn (401). Vui lòng đăng nhập lại bằng tài khoản ADMIN.",
                    HttpStatusCode.Forbidden => "Tài khoản hiện tại không có quyền ADMIN để truy cập chức năng này (403).",
                    HttpStatusCode.NotFound => "Không tìm thấy dữ liệu yêu cầu (404).",
                    _ => $"WebAPI trả về lỗi HTTP {statusCode}."
                };
            }

            return new ApiCallResult<T>
            {
                StatusCode = statusCode,
                Message = message,
                Data = default
            };
        }
        catch (Exception ex)
        {
            return new ApiCallResult<T>
            {
                StatusCode = 503,
                Message = $"Không kết nối được tới CineNow.WebAPI ({ex.Message}). Hãy đảm bảo CineNow.WebAPI đang chạy.",
                Data = default
            };
        }
    }
}
