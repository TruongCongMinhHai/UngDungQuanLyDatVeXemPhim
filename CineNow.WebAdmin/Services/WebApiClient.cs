using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text.Json;
using CineNow.WebAdmin.Models;

namespace CineNow.WebAdmin.Services;

public class WebApiClient
{
    private const string SessionTokenKey = "AdminJwtToken";
    private const string SessionNameKey = "AdminFullName";
    private const string SessionEmailKey = "AdminEmail";
    private const string SessionRoleKey = "AdminRole";

    private static readonly JsonSerializerOptions JsonOptions = new()
    {
        PropertyNameCaseInsensitive = true
    };

    private readonly HttpClient _httpClient;
    private readonly IHttpContextAccessor _httpContextAccessor;
    private readonly string _baseUrl;

    public WebApiClient(
        HttpClient httpClient,
        IConfiguration configuration,
        IHttpContextAccessor httpContextAccessor)
    {
        _httpClient = httpClient;
        _httpContextAccessor = httpContextAccessor;
        _baseUrl = configuration["ApiSettings:BaseUrl"] ?? "http://localhost:5150";
    }

    private ISession? Session => _httpContextAccessor.HttpContext?.Session;

    public bool IsAuthenticated()
    {
        var token = Session?.GetString(SessionTokenKey);
        var role = Session?.GetString(SessionRoleKey);
        return !string.IsNullOrWhiteSpace(token)
            && string.Equals(role, "ADMIN", StringComparison.OrdinalIgnoreCase);
    }

    public string CurrentAdminName => Session?.GetString(SessionNameKey) ?? "Quản trị viên";
    public string CurrentAdminEmail => Session?.GetString(SessionEmailKey) ?? "";

    public void ClearSession()
    {
        Session?.Remove(SessionTokenKey);
        Session?.Remove(SessionNameKey);
        Session?.Remove(SessionEmailKey);
        Session?.Remove(SessionRoleKey);
    }

    public async Task<ApiHealthViewModel> CheckApiHealthAsync(CancellationToken cancellationToken)
    {
        var result = new ApiHealthViewModel { ApiBaseUrl = _baseUrl };
        try
        {
            using var response = await _httpClient.GetAsync("api/health", cancellationToken);
            if (!response.IsSuccessStatusCode)
            {
                result.StatusMessage = $"WebAPI phản hồi mã HTTP {(int)response.StatusCode}";
                return result;
            }

            result.IsApiReachable = true;
            var body = await response.Content.ReadFromJsonAsync<ApiEnvelope<JsonElement>>(JsonOptions, cancellationToken);
            if (body?.Data.ValueKind == JsonValueKind.Object &&
                body.Data.TryGetProperty("databaseConnected", out var dbProp) &&
                dbProp.ValueKind == JsonValueKind.True)
            {
                result.IsDatabaseConnected = true;
                result.StatusMessage = "WebAPI và SQL Server đang hoạt động bình thường.";
            }
            else
            {
                result.StatusMessage = "WebAPI chạy nhưng chưa kết nối được SQL Server.";
            }
        }
        catch (Exception ex)
        {
            result.StatusMessage = $"Chưa kết nối được WebAPI ({ex.Message})";
        }

        return result;
    }

    public async Task<(bool Ok, string? Error)> LoginAsync(
        string taiKhoan,
        string matKhau,
        CancellationToken cancellationToken)
    {
        try
        {
            using var response = await _httpClient.PostAsJsonAsync(
                "api/auth/login",
                new { taiKhoan = taiKhoan.Trim(), matKhau },
                cancellationToken);

            var body = await response.Content.ReadFromJsonAsync<ApiEnvelope<LoginResponseApiDto>>(
                JsonOptions, cancellationToken);

            if (!response.IsSuccessStatusCode || body is null || !body.Success || body.Data is null)
            {
                return (false, body?.Message ?? $"Đăng nhập thất bại (HTTP {(int)response.StatusCode}).");
            }

            if (!string.Equals(body.Data.User.VaiTro, "ADMIN", StringComparison.OrdinalIgnoreCase))
            {
                return (false, "Tài khoản này không có quyền Quản trị viên (ADMIN).");
            }

            Session?.SetString(SessionTokenKey, body.Data.AccessToken);
            Session?.SetString(SessionNameKey, body.Data.User.HoTen);
            Session?.SetString(SessionEmailKey, body.Data.User.Email);
            Session?.SetString(SessionRoleKey, body.Data.User.VaiTro);
            return (true, null);
        }
        catch (Exception ex)
        {
            return (false, $"Không thể kết nối WebAPI: {ex.Message}");
        }
    }

    public async Task<(T? Data, string? Error, bool Unauthorized)> GetApiAsync<T>(
        string relativeUrl,
        CancellationToken cancellationToken)
    {
        return await SendApiAsync<T>(HttpMethod.Get, relativeUrl, null, cancellationToken);
    }

    public async Task<(T? Data, string? Error, bool Unauthorized)> PostApiAsync<T>(
        string relativeUrl,
        object payload,
        CancellationToken cancellationToken)
    {
        return await SendApiAsync<T>(HttpMethod.Post, relativeUrl, payload, cancellationToken);
    }

    public async Task<(T? Data, string? Error, bool Unauthorized)> PatchApiAsync<T>(
        string relativeUrl,
        object payload,
        CancellationToken cancellationToken)
    {
        return await SendApiAsync<T>(HttpMethod.Patch, relativeUrl, payload, cancellationToken);
    }

    public async Task<(T? Data, string? Error, bool Unauthorized)> PutApiAsync<T>(
        string relativeUrl,
        object payload,
        CancellationToken cancellationToken)
    {
        return await SendApiAsync<T>(HttpMethod.Put, relativeUrl, payload, cancellationToken);
    }

    public async Task<(T? Data, string? Error, bool Unauthorized)> DeleteApiAsync<T>(
        string relativeUrl,
        CancellationToken cancellationToken)
    {
        return await SendApiAsync<T>(HttpMethod.Delete, relativeUrl, null, cancellationToken);
    }

    private async Task<(T? Data, string? Error, bool Unauthorized)> SendApiAsync<T>(
        HttpMethod method,
        string relativeUrl,
        object? payload,
        CancellationToken cancellationToken)
    {
        var token = Session?.GetString(SessionTokenKey);
        if (string.IsNullOrWhiteSpace(token))
        {
            return (default, "Chưa đăng nhập phiên Admin.", true);
        }

        try
        {
            using var request = new HttpRequestMessage(method, relativeUrl);
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
            if (payload is not null)
            {
                request.Content = JsonContent.Create(payload);
            }

            using var response = await _httpClient.SendAsync(request, cancellationToken);
            if (response.StatusCode == HttpStatusCode.Unauthorized || response.StatusCode == HttpStatusCode.Forbidden)
            {
                ClearSession();
                return (default, "Phiên đăng nhập hết hạn hoặc không có quyền Admin.", true);
            }

            var body = await response.Content.ReadFromJsonAsync<ApiEnvelope<T>>(JsonOptions, cancellationToken);
            if (!response.IsSuccessStatusCode || body is null || !body.Success)
            {
                return (default, body?.Message ?? $"Lỗi API HTTP {(int)response.StatusCode}", false);
            }

            return (body.Data, null, false);
        }
        catch (Exception ex)
        {
            return (default, $"Lỗi kết nối WebAPI: {ex.Message}", false);
        }
    }
}