using System.Globalization;
using CineNow.WebAdmin.Models;
using CineNow.WebAdmin.Services;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAdmin.Controllers;

public class AdminMoviesController : Controller
{
    private readonly WebApiClient _apiClient;

    public AdminMoviesController(WebApiClient apiClient)
    {
        _apiClient = apiClient;
    }

    [HttpGet]
    public async Task<IActionResult> Index(
        string? search = null,
        string? status = null,
        int? editMovieId = null,
        int? editGenreId = null,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var queryParts = new List<string>();
        if (!string.IsNullOrWhiteSpace(search))
            queryParts.Add($"search={Uri.EscapeDataString(search.Trim())}");
        if (!string.IsNullOrWhiteSpace(status))
            queryParts.Add($"status={Uri.EscapeDataString(status.Trim())}");

        var moviesUrl = queryParts.Count > 0
            ? $"api/admin/catalog/movies?{string.Join("&", queryParts)}"
            : "api/admin/catalog/movies";

        var (movies, moviesErr, unauth1) = await _apiClient.GetApiAsync<List<AdminMovieItemDto>>(moviesUrl, cancellationToken);
        if (unauth1) return RedirectToAction("Login", "Account");

        var (genres, genresErr, unauth2) = await _apiClient.GetApiAsync<List<AdminGenreItemDto>>("api/admin/catalog/genres", cancellationToken);
        if (unauth2) return RedirectToAction("Login", "Account");

        var movieList = movies ?? new List<AdminMovieItemDto>();
        var genreList = genres ?? new List<AdminGenreItemDto>();

        var vm = new AdminMoviesPageViewModel
        {
            Movies = movieList,
            Genres = genreList,
            EditingMovie = editMovieId.HasValue ? movieList.FirstOrDefault(m => m.MaPhim == editMovieId.Value) : null,
            EditingGenre = editGenreId.HasValue ? genreList.FirstOrDefault(g => g.MaTheLoai == editGenreId.Value) : null,
            Search = search,
            Status = status,
            ApiError = moviesErr ?? genresErr
        };

        return View(vm);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> SaveMovie(
        int maPhim,
        string tenPhim,
        string? tenGoc,
        string phanLoaiTuoi,
        int thoiLuongPhut,
        string? ngayKhoiChieu,
        string ngonNguChinh,
        string? moTaNoiDung,
        string? duongDanPoster,
        string? duongDanBanner,
        string? duongDanTrailer,
        string? diemDanhGiaTB,
        int tyLeKhuyenNghi,
        string trangThaiChieu,
        List<int>? theLoaiIds,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        DateOnly? releaseDate = null;
        if (!string.IsNullOrWhiteSpace(ngayKhoiChieu) && DateOnly.TryParse(ngayKhoiChieu, out var parsedDate))
            releaseDate = parsedDate;

        var rawScore = (diemDanhGiaTB ?? "8.0").Trim().Replace(',', '.');
        if (!decimal.TryParse(rawScore, NumberStyles.Any, CultureInfo.InvariantCulture, out var score))
            score = 8.0m;

        var payload = new
        {
            tenPhim = (tenPhim ?? "").Trim(),
            tenGoc,
            phanLoaiTuoi = string.IsNullOrWhiteSpace(phanLoaiTuoi) ? "T13" : phanLoaiTuoi.Trim(),
            thoiLuongPhut = thoiLuongPhut <= 0 ? 120 : thoiLuongPhut,
            ngayKhoiChieu = releaseDate,
            ngonNguChinh = string.IsNullOrWhiteSpace(ngonNguChinh) ? "Tiếng Anh - Phụ đề Việt" : ngonNguChinh.Trim(),
            moTaNoiDung,
            duongDanPoster,
            duongDanBanner,
            duongDanTrailer,
            diemDanhGiaTB = Math.Clamp(score, 0m, 10m),
            tyLeKhuyenNghi = Math.Clamp(tyLeKhuyenNghi, 0, 100),
            trangThaiChieu = string.IsNullOrWhiteSpace(trangThaiChieu) ? "DANG_CHIEU" : trangThaiChieu.Trim(),
            theLoaiIds = theLoaiIds ?? new List<int>()
        };

        var (saved, error, unauthorized) = maPhim > 0
            ? await _apiClient.PutApiAsync<AdminMovieItemDto>($"api/admin/catalog/movies/{maPhim}", payload, cancellationToken)
            : await _apiClient.PostApiAsync<AdminMovieItemDto>("api/admin/catalog/movies", payload, cancellationToken);

        if (unauthorized) return RedirectToAction("Login", "Account");

        if (saved is not null)
            TempData["SuccessMessage"] = maPhim > 0 ? $"Đã cập nhật phim \"{saved.TenPhim}\"." : $"Đã thêm phim \"{saved.TenPhim}\".";
        else
            TempData["ErrorMessage"] = error ?? "Không thể lưu thông tin phim.";

        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> DeleteMovie(int id, CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (deleted, error, unauthorized) = await _apiClient.DeleteApiAsync<bool>($"api/admin/catalog/movies/{id}", cancellationToken);
        if (unauthorized) return RedirectToAction("Login", "Account");

        if (deleted)
            TempData["SuccessMessage"] = $"Đã xóa phim #{id}.";
        else
            TempData["ErrorMessage"] = error ?? "Không thể xóa phim.";

        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> SaveGenre(
        int maTheLoai,
        string maCodeTheLoai,
        string tenTheLoai,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var payload = new
        {
            maCodeTheLoai = (maCodeTheLoai ?? "").Trim(),
            tenTheLoai = (tenTheLoai ?? "").Trim()
        };

        var (saved, error, unauthorized) = maTheLoai > 0
            ? await _apiClient.PutApiAsync<AdminGenreItemDto>($"api/admin/catalog/genres/{maTheLoai}", payload, cancellationToken)
            : await _apiClient.PostApiAsync<AdminGenreItemDto>("api/admin/catalog/genres", payload, cancellationToken);

        if (unauthorized) return RedirectToAction("Login", "Account");

        if (saved is not null)
            TempData["SuccessMessage"] = maTheLoai > 0 ? $"Đã cập nhật thể loại \"{saved.TenTheLoai}\"." : $"Đã thêm thể loại \"{saved.TenTheLoai}\".";
        else
            TempData["ErrorMessage"] = error ?? "Không thể lưu thể loại.";

        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> DeleteGenre(int id, CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (deleted, error, unauthorized) = await _apiClient.DeleteApiAsync<bool>($"api/admin/catalog/genres/{id}", cancellationToken);
        if (unauthorized) return RedirectToAction("Login", "Account");

        if (deleted)
            TempData["SuccessMessage"] = $"Đã xóa thể loại #{id}.";
        else
            TempData["ErrorMessage"] = error ?? "Không thể xóa thể loại.";

        return RedirectToAction(nameof(Index));
    }
}