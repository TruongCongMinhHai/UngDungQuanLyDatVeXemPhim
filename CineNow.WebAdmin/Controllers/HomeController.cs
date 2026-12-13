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
        var health = await _apiClient.CheckApiHealthAsync(cancellationToken);
        return View(health);
    }

    [ResponseCache(Duration = 0, Location = ResponseCacheLocation.None, NoStore = true)]
    public IActionResult Error()
    {
        return View(new ErrorViewModel { RequestId = Activity.Current?.Id ?? HttpContext.TraceIdentifier });
    }
}
