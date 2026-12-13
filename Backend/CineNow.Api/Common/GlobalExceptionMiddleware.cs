using System.Net;
using System.Text.Json;
using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;

namespace CineNow.Api.Common;

public class GlobalExceptionMiddleware
{
    private readonly RequestDelegate _next;
    private readonly ILogger<GlobalExceptionMiddleware> _logger;

    public GlobalExceptionMiddleware(RequestDelegate next, ILogger<GlobalExceptionMiddleware> logger)
    {
        _next = next;
        _logger = logger;
    }

    public async Task InvokeAsync(HttpContext context)
    {
        try
        {
            await _next(context);
        }
        catch (DbUpdateException ex) when (IsSqlUniqueViolation(ex))
        {
            _logger.LogWarning(ex, "Xung đột dữ liệu / ràng buộc duy nhất SQL.");
            await WriteErrorAsync(
                context,
                HttpStatusCode.Conflict,
                "Dữ liệu bị trùng hoặc ghế đã có người giữ/đặt trước. Vui lòng tải lại dữ liệu.");
        }
        catch (SqlException ex) when (ex.Number is 2601 or 2627)
        {
            _logger.LogWarning(ex, "Lỗi trùng khóa SQL {SqlErrorNumber}.", ex.Number);
            await WriteErrorAsync(
                context,
                HttpStatusCode.Conflict,
                "Dữ liệu bị trùng hoặc xung đột giao dịch.");
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Lỗi hệ thống chưa xử lý.");
            await WriteErrorAsync(
                context,
                HttpStatusCode.InternalServerError,
                "Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.");
        }
    }

    private static bool IsSqlUniqueViolation(DbUpdateException ex)
    {
        return ex.InnerException is SqlException sqlEx && sqlEx.Number is 2601 or 2627;
    }

    private static async Task WriteErrorAsync(HttpContext context, HttpStatusCode statusCode, string message)
    {
        context.Response.ContentType = "application/json";
        context.Response.StatusCode = (int)statusCode;

        var payload = ApiResponse<object?>.Fail(message);
        await context.Response.WriteAsync(JsonSerializer.Serialize(payload, new JsonSerializerOptions
        {
            PropertyNamingPolicy = JsonNamingPolicy.CamelCase
        }));
    }
}
