using System.Text.Json;
using CineNow.WebAdmin.Models;

namespace CineNow.WebAdmin.Services;

public class WebApiClient
{
    private readonly HttpClient _httpClient;
    private readonly IConfiguration _configuration;

    public WebApiClient(HttpClient httpClient, IConfiguration configuration)
    {
        _httpClient = httpClient;
        _configuration = configuration;
    }

    public async Task<ApiHealthViewModel> CheckApiHealthAsync(CancellationToken cancellationToken = default)
    {
        var baseUrl = _configuration["ApiSettings:BaseUrl"] ?? string.Empty;

        try
        {
            using var response = await _httpClient.GetAsync("api/health", cancellationToken);
            if (!response.IsSuccessStatusCode)
            {
                return new ApiHealthViewModel
                {
                    ApiBaseUrl = baseUrl,
                    IsApiReachable = false,
                    StatusMessage = $"CineNow.WebAPI trả về mã {(int)response.StatusCode}."
                };
            }

            var json = await response.Content.ReadAsStringAsync(cancellationToken);
            using var doc = JsonDocument.Parse(json);

            var dbConnected = false;
            if (doc.RootElement.TryGetProperty("data", out var data)
                && data.TryGetProperty("databaseConnected", out var dbProp))
            {
                dbConnected = dbProp.GetBoolean();
            }

            return new ApiHealthViewModel
            {
                ApiBaseUrl = baseUrl,
                IsApiReachable = true,
                IsDatabaseConnected = dbConnected,
                StatusMessage = dbConnected
                    ? "Đã kết nối CineNow.WebAPI và SQL Server CineMatchDB."
                    : "Đã kết nối CineNow.WebAPI (SQL Server chưa kết nối hoặc chưa chạy script)."
            };
        }
        catch (Exception ex)
        {
            return new ApiHealthViewModel
            {
                ApiBaseUrl = baseUrl,
                IsApiReachable = false,
                StatusMessage = $"Không kết nối được tới CineNow.WebAPI ({ex.Message})."
            };
        }
    }
}
