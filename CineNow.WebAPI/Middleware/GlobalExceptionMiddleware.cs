using System.Net;
using System.Text.Json;
using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;

using CineNow.WebAPI.DTOs.Common;

namespace CineNow.WebAPI.Middleware;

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
        catch (OperationCanceledException) when (context.RequestAborted.IsCancellationRequested)
        {
            _logger.LogInformation("Client da huy ket noi truoc khi request hoan tat.");
            context.Response.StatusCode = 499;
        }
        catch (DbUpdateException ex) when (IsSqlUniqueViolation(ex))
        {
            _logger.LogWarning(ex, "Xung Ä‘á»™t dá»¯ liá»‡u / rÃ ng buá»™c duy nháº¥t SQL.");
            await WriteErrorAsync(
                context,
                HttpStatusCode.Conflict,
                "Dá»¯ liá»‡u bá»‹ trÃ¹ng hoáº·c gháº¿ Ä‘Ã£ cÃ³ ngÆ°á»i giá»¯/Ä‘áº·t trÆ°á»›c. Vui lÃ²ng táº£i láº¡i dá»¯ liá»‡u.");
        }
        catch (SqlException ex) when (ex.Number is 2601 or 2627)
        {
            _logger.LogWarning(ex, "Lá»—i trÃ¹ng khÃ³a SQL {SqlErrorNumber}.", ex.Number);
            await WriteErrorAsync(
                context,
                HttpStatusCode.Conflict,
                "Dá»¯ liá»‡u bá»‹ trÃ¹ng hoáº·c xung Ä‘á»™t giao dá»‹ch.");
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Lá»—i há»‡ thá»‘ng chÆ°a xá»­ lÃ½.");
            await WriteErrorAsync(
                context,
                HttpStatusCode.InternalServerError,
                "ÄÃ£ xáº£y ra lá»—i há»‡ thá»‘ng. Vui lÃ²ng thá»­ láº¡i sau.");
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

