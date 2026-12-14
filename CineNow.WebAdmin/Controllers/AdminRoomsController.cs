using CineNow.WebAdmin.Models;
using CineNow.WebAdmin.Services;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAdmin.Controllers;

public class AdminRoomsController : Controller
{
    private readonly WebApiClient _apiClient;

    public AdminRoomsController(WebApiClient apiClient)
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
            ? $"api/admin/rooms?{string.Join("&", queryParts)}"
            : "api/admin/rooms";

        var (rooms, error, unauthorized) = await _apiClient.GetApiAsync<List<AdminRoomListItemDto>>(
            url, cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        ViewBag.Status = status;
        ViewBag.Search = search;
        ViewBag.ApiError = error;

        return View(rooms ?? new List<AdminRoomListItemDto>());
    }

    [HttpGet]
    public async Task<IActionResult> Detail(int id, CancellationToken cancellationToken)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (room, error, unauthorized) = await _apiClient.GetApiAsync<AdminRoomDetailDto>(
            $"api/admin/rooms/{id}", cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        if (room is null)
        {
            TempData["ErrorMessage"] = error ?? "Không tìm thấy phòng xem chung.";
            return RedirectToAction(nameof(Index));
        }

        return View(room);
    }
}