using CineNow.WebAdmin.Models;
using CineNow.WebAdmin.Services;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAdmin.Controllers;

public class AccountController : Controller
{
    private readonly WebApiClient _apiClient;

    public AccountController(WebApiClient apiClient)
    {
        _apiClient = apiClient;
    }

    [HttpGet]
    public IActionResult Login()
    {
        if (_apiClient.IsAuthenticated())
            return RedirectToAction("Index", "Home");

        return View(new AdminLoginViewModel());
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Login(AdminLoginViewModel model, CancellationToken cancellationToken)
    {
        if (!ModelState.IsValid)
            return View(model);

        var (ok, error) = await _apiClient.LoginAsync(model.TaiKhoan, model.MatKhau, cancellationToken);
        if (!ok)
        {
            model.ErrorMessage = error;
            return View(model);
        }

        return RedirectToAction("Index", "Home");
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public IActionResult Logout()
    {
        _apiClient.ClearSession();
        return RedirectToAction("Login");
    }
}