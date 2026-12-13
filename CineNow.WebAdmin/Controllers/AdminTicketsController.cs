using CineNow.WebAdmin.Models;
using CineNow.WebAdmin.Services;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAdmin.Controllers;

public class AdminTicketsController : Controller
{
    private readonly WebApiClient _apiClient;

    public AdminTicketsController(WebApiClient apiClient)
    {
        _apiClient = apiClient;
    }

    [HttpGet]
    public async Task<IActionResult> Index(
        string? status = null,
        string? search = null,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var queryParts = new List<string>();
        if (!string.IsNullOrWhiteSpace(status))
            queryParts.Add($"status={Uri.EscapeDataString(status.Trim())}");
        if (!string.IsNullOrWhiteSpace(search))
            queryParts.Add($"search={Uri.EscapeDataString(search.Trim())}");

        var url = queryParts.Count > 0
            ? $"api/admin/tickets?{string.Join("&", queryParts)}"
            : "api/admin/tickets";

        var (tickets, error, unauthorized) = await _apiClient.GetApiAsync<List<AdminTicketListItemDto>>(
            url, cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        ViewBag.Status = status;
        ViewBag.Search = search;
        ViewBag.ApiError = error;

        return View(tickets ?? new List<AdminTicketListItemDto>());
    }

    [HttpGet]
    public async Task<IActionResult> Detail(int id, CancellationToken cancellationToken)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (ticket, error, unauthorized) = await _apiClient.GetApiAsync<AdminTicketDetailDto>(
            $"api/admin/tickets/{id}", cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        if (ticket is null)
        {
            TempData["ErrorMessage"] = error ?? "Không tìm thấy đơn đặt vé.";
            return RedirectToAction(nameof(Index));
        }

        return View(ticket);
    }
}