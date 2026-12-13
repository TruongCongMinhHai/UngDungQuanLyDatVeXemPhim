using CineNow.WebAdmin.Models;
using CineNow.WebAdmin.Services;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAdmin.Controllers;

public class AdminUsersController : Controller
{
    private readonly WebApiClient _apiClient;

    public AdminUsersController(WebApiClient apiClient)
    {
        _apiClient = apiClient;
    }

    [HttpGet]
    public async Task<IActionResult> Index(
        string? search = null,
        string? role = null,
        string? active = null,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var queryParts = new List<string>();
        if (!string.IsNullOrWhiteSpace(search))
            queryParts.Add($"search={Uri.EscapeDataString(search.Trim())}");
        if (!string.IsNullOrWhiteSpace(role))
            queryParts.Add($"role={Uri.EscapeDataString(role.Trim())}");
        if (bool.TryParse(active, out var activeBool))
            queryParts.Add($"active={activeBool.ToString().ToLowerInvariant()}");

        var url = queryParts.Count > 0
            ? $"api/admin/users?{string.Join("&", queryParts)}"
            : "api/admin/users";

        var (users, error, unauthorized) = await _apiClient.GetApiAsync<List<AdminUserListItemDto>>(
            url, cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        ViewBag.Search = search;
        ViewBag.Role = role;
        ViewBag.Active = active;
        ViewBag.ApiError = error;

        return View(users ?? new List<AdminUserListItemDto>());
    }

    [HttpGet]
    public async Task<IActionResult> Detail(int id, CancellationToken cancellationToken)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (user, error, unauthorized) = await _apiClient.GetApiAsync<AdminUserDetailDto>(
            $"api/admin/users/{id}", cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        if (user is null)
        {
            TempData["ErrorMessage"] = error ?? "Không tìm thấy người dùng.";
            return RedirectToAction(nameof(Index));
        }

        return View(user);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> ToggleStatus(
        int id,
        bool targetStatus,
        string? returnUrl = null,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (updated, error, unauthorized) = await _apiClient.PatchApiAsync<AdminUserListItemDto>(
            $"api/admin/users/{id}/status",
            new { trangThaiHoatDong = targetStatus },
            cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        if (updated is not null)
        {
            TempData["SuccessMessage"] = targetStatus
                ? $"Đã mở khóa tài khoản {updated.HoTen}."
                : $"Đã khóa tài khoản {updated.HoTen}.";
        }
        else
        {
            TempData["ErrorMessage"] = error ?? "Không thể cập nhật trạng thái tài khoản.";
        }

        if (!string.IsNullOrWhiteSpace(returnUrl) && Url.IsLocalUrl(returnUrl))
            return Redirect(returnUrl);

        return RedirectToAction(nameof(Index));
    }
}