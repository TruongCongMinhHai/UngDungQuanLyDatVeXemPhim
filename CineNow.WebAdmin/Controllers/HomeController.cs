using System.Diagnostics;
using CineNow.WebAdmin.Models;
using CineNow.WebAdmin.Services;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAdmin.Controllers;

public class HomeController : Controller
{
    private readonly WebApiClient _apiClient;

    public HomeController(WebApiClient apiClient)
    {
        _apiClient = apiClient;
    }

    public async Task<IActionResult> Index(CancellationToken cancellationToken)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var health = await _apiClient.CheckApiHealthAsync(cancellationToken);
        var (stats, error, unauthorized) = await _apiClient.GetApiAsync<AdminDashboardDto>(
            "api/admin/dashboard", cancellationToken);

        if (unauthorized)
            return RedirectToAction("Login", "Account");

        return View(new AdminDashboardViewModel
        {
            Health = health,
            Stats = stats,
            ErrorMessage = error
        });
    }

    [ResponseCache(Duration = 0, Location = ResponseCacheLocation.None, NoStore = true)]
    public IActionResult Error()
    {
        return View(new ErrorViewModel { RequestId = Activity.Current?.Id ?? HttpContext.TraceIdentifier });
    }
}