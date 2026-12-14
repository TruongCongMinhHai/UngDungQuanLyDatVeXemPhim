using CineNow.WebAdmin.Models;
using CineNow.WebAdmin.Services;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAdmin.Controllers;

public class AdminNotificationsController : Controller
{
    private readonly WebApiClient _apiClient;

    public AdminNotificationsController(WebApiClient apiClient)
    {
        _apiClient = apiClient;
    }

    [HttpGet]
    public async Task<IActionResult> Index(
        string? type = null,
        bool unreadOnly = false,
        string? search = null,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var queryParts = new List<string>();
        if (!string.IsNullOrWhiteSpace(type))
            queryParts.Add($"type={Uri.EscapeDataString(type.Trim())}");
        if (unreadOnly)
            queryParts.Add("unreadOnly=true");
        if (!string.IsNullOrWhiteSpace(search))
            queryParts.Add($"search={Uri.EscapeDataString(search.Trim())}");

        var url = queryParts.Count > 0
            ? $"api/admin/notifications?{string.Join("&", queryParts)}"
            : "api/admin/notifications";

        var (notifications, error, unauthorized) = await _apiClient.GetApiAsync<List<AdminNotificationItemDto>>(
            url, cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        var (customers, _, _) = await _apiClient.GetApiAsync<List<AdminUserListItemDto>>(
            "api/admin/users?role=CUSTOMER&active=true", cancellationToken);

        ViewBag.Type = type;
        ViewBag.UnreadOnly = unreadOnly;
        ViewBag.Search = search;
        ViewBag.ApiError = error;
        ViewBag.Customers = customers ?? new List<AdminUserListItemDto>();

        return View(notifications ?? new List<AdminNotificationItemDto>());
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Send(
        CreateAdminNotificationForm form,
        CancellationToken cancellationToken)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        if (!ModelState.IsValid)
        {
            TempData["ErrorMessage"] = "Vui lòng nhập đầy đủ Tiêu đề và Nội dung thông báo.";
            return RedirectToAction(nameof(Index));
        }

        var (sentCount, error, unauthorized) = await _apiClient.PostApiAsync<int>(
            "api/admin/notifications",
            new
            {
                maNguoiDung = form.MaNguoiDung,
                tieuDe = form.TieuDe.Trim(),
                noiDung = form.NoiDung.Trim(),
                loaiThongBao = form.LoaiThongBao,
                duLieuLienKet = string.IsNullOrWhiteSpace(form.DuLieuLienKet) ? null : form.DuLieuLienKet.Trim()
            },
            cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        if (error is not null)
        {
            TempData["ErrorMessage"] = error;
        }
        else
        {
            TempData["SuccessMessage"] = $"Đã gửi thành công {sentCount} thông báo.";
        }

        return RedirectToAction(nameof(Index));
    }
}