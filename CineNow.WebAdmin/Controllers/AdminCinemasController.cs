using System.Globalization;
using CineNow.WebAdmin.Models;
using CineNow.WebAdmin.Services;
using Microsoft.AspNetCore.Mvc;

namespace CineNow.WebAdmin.Controllers;

public class AdminCinemasController : Controller
{
    private readonly WebApiClient _apiClient;

    public AdminCinemasController(WebApiClient apiClient)
    {
        _apiClient = apiClient;
    }

    [HttpGet]
    public async Task<IActionResult> Index(
        int? cinemaId = null,
        int? movieId = null,
        string? date = null,
        int? editCinemaId = null,
        int? editRoomId = null,
        int? editShowtimeId = null,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (areas, err1, u1) = await _apiClient.GetApiAsync<List<AdminAreaDto>>("api/admin/catalog/areas", cancellationToken);
        if (u1) return RedirectToAction("Login", "Account");

        var (formats, err2, u2) = await _apiClient.GetApiAsync<List<AdminFormatDto>>("api/admin/catalog/formats", cancellationToken);
        if (u2) return RedirectToAction("Login", "Account");

        var (cinemas, err3, u3) = await _apiClient.GetApiAsync<List<AdminCinemaItemDto>>("api/admin/catalog/cinemas", cancellationToken);
        if (u3) return RedirectToAction("Login", "Account");

        var roomsUrl = cinemaId.HasValue
            ? $"api/admin/catalog/screening-rooms?cinemaId={cinemaId.Value}"
            : "api/admin/catalog/screening-rooms";
        var (rooms, err4, u4) = await _apiClient.GetApiAsync<List<AdminScreeningRoomItemDto>>(roomsUrl, cancellationToken);
        if (u4) return RedirectToAction("Login", "Account");

        var (movies, err5, u5) = await _apiClient.GetApiAsync<List<AdminMovieItemDto>>("api/admin/catalog/movies", cancellationToken);
        if (u5) return RedirectToAction("Login", "Account");

        var stQuery = new List<string>();
        if (cinemaId.HasValue) stQuery.Add($"cinemaId={cinemaId.Value}");
        if (movieId.HasValue) stQuery.Add($"movieId={movieId.Value}");
        if (!string.IsNullOrWhiteSpace(date)) stQuery.Add($"date={Uri.EscapeDataString(date.Trim())}");
        var showtimesUrl = stQuery.Count > 0
            ? $"api/admin/catalog/showtimes?{string.Join("&", stQuery)}"
            : "api/admin/catalog/showtimes";

        var (showtimes, err6, u6) = await _apiClient.GetApiAsync<List<AdminShowtimeItemDto>>(showtimesUrl, cancellationToken);
        if (u6) return RedirectToAction("Login", "Account");

        var cinemaList = cinemas ?? new List<AdminCinemaItemDto>();
        var roomList = rooms ?? new List<AdminScreeningRoomItemDto>();
        var showtimeList = showtimes ?? new List<AdminShowtimeItemDto>();

        var vm = new AdminCinemasPageViewModel
        {
            Areas = areas ?? new List<AdminAreaDto>(),
            Formats = formats ?? new List<AdminFormatDto>(),
            Cinemas = cinemaList,
            Rooms = roomList,
            Showtimes = showtimeList,
            Movies = movies ?? new List<AdminMovieItemDto>(),
            EditingCinema = editCinemaId.HasValue ? cinemaList.FirstOrDefault(c => c.MaRapChieu == editCinemaId.Value) : null,
            EditingRoom = editRoomId.HasValue ? roomList.FirstOrDefault(r => r.MaPhongChieu == editRoomId.Value) : null,
            EditingShowtime = editShowtimeId.HasValue ? showtimeList.FirstOrDefault(s => s.MaSuatChieu == editShowtimeId.Value) : null,
            FilterCinemaId = cinemaId,
            FilterMovieId = movieId,
            FilterDate = date,
            ApiError = err1 ?? err2 ?? err3 ?? err4 ?? err5 ?? err6
        };

        return View(vm);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> SaveCinema(
        int maRapChieu,
        int maKhuVuc,
        string tenRap,
        string tenNgan,
        string? nhanBadge,
        string diaChi,
        string trangThai,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var payload = new
        {
            maKhuVuc,
            tenRap = (tenRap ?? "").Trim(),
            tenNgan = (tenNgan ?? "").Trim(),
            nhanBadge,
            diaChi = (diaChi ?? "").Trim(),
            trangThai = string.IsNullOrWhiteSpace(trangThai) ? "HOAT_DONG" : trangThai.Trim()
        };

        var (saved, error, unauthorized) = maRapChieu > 0
            ? await _apiClient.PutApiAsync<AdminCinemaItemDto>($"api/admin/catalog/cinemas/{maRapChieu}", payload, cancellationToken)
            : await _apiClient.PostApiAsync<AdminCinemaItemDto>("api/admin/catalog/cinemas", payload, cancellationToken);

        if (unauthorized) return RedirectToAction("Login", "Account");

        if (saved is not null)
            TempData["SuccessMessage"] = maRapChieu > 0 ? $"Đã cập nhật rạp \"{saved.TenRap}\"." : $"Đã thêm rạp \"{saved.TenRap}\".";
        else
            TempData["ErrorMessage"] = error ?? "Không thể lưu rạp chiếu.";

        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> DeleteCinema(int id, CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (deleted, error, unauthorized) = await _apiClient.DeleteApiAsync<bool>($"api/admin/catalog/cinemas/{id}", cancellationToken);
        if (unauthorized) return RedirectToAction("Login", "Account");

        if (deleted) TempData["SuccessMessage"] = $"Đã xóa rạp chiếu #{id}.";
        else TempData["ErrorMessage"] = error ?? "Không thể xóa rạp chiếu.";

        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> SaveRoom(
        int maPhongChieu,
        int maRapChieu,
        int maDinhDang,
        string tenPhong,
        string? tang,
        string trangThai,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var payload = new
        {
            maRapChieu,
            maDinhDang,
            tenPhong = (tenPhong ?? "").Trim(),
            tang,
            trangThai = string.IsNullOrWhiteSpace(trangThai) ? "HOAT_DONG" : trangThai.Trim()
        };

        var (saved, error, unauthorized) = maPhongChieu > 0
            ? await _apiClient.PutApiAsync<AdminScreeningRoomItemDto>($"api/admin/catalog/screening-rooms/{maPhongChieu}", payload, cancellationToken)
            : await _apiClient.PostApiAsync<AdminScreeningRoomItemDto>("api/admin/catalog/screening-rooms", payload, cancellationToken);

        if (unauthorized) return RedirectToAction("Login", "Account");

        if (saved is not null)
            TempData["SuccessMessage"] = maPhongChieu > 0 ? $"Đã cập nhật phòng \"{saved.TenPhong}\"." : $"Đã thêm phòng \"{saved.TenPhong}\".";
        else
            TempData["ErrorMessage"] = error ?? "Không thể lưu phòng chiếu.";

        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> DeleteRoom(int id, CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (deleted, error, unauthorized) = await _apiClient.DeleteApiAsync<bool>($"api/admin/catalog/screening-rooms/{id}", cancellationToken);
        if (unauthorized) return RedirectToAction("Login", "Account");

        if (deleted) TempData["SuccessMessage"] = $"Đã xóa phòng chiếu #{id}.";
        else TempData["ErrorMessage"] = error ?? "Không thể xóa phòng chiếu.";

        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> SaveShowtime(
        int maSuatChieu,
        int maPhim,
        int maPhongChieu,
        string ngayChieu,
        string gioBatDau,
        string? gioKetThuc,
        string ngonNguChieu,
        string giaVeCoBan,
        string? ghiChu,
        string trangThai,
        CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        if (!DateOnly.TryParse(ngayChieu, out var parsedDate))
        {
            TempData["ErrorMessage"] = "Ngày chiếu không hợp lệ.";
            return RedirectToAction(nameof(Index));
        }

        if (!TimeOnly.TryParse(gioBatDau, out var parsedStart))
        {
            TempData["ErrorMessage"] = "Giờ bắt đầu không hợp lệ.";
            return RedirectToAction(nameof(Index));
        }

        TimeOnly? parsedEnd = null;
        if (!string.IsNullOrWhiteSpace(gioKetThuc) && TimeOnly.TryParse(gioKetThuc, out var endVal))
            parsedEnd = endVal;

        var rawPrice = (giaVeCoBan ?? "95000").Trim().Replace(",", "").Replace(".", "");
        if (!decimal.TryParse(rawPrice, NumberStyles.Any, CultureInfo.InvariantCulture, out var price) || price <= 0)
            price = 95000m;

        var payload = new
        {
            maPhim,
            maPhongChieu,
            ngayChieu = parsedDate,
            gioBatDau = parsedStart,
            gioKetThuc = parsedEnd,
            ngonNguChieu = string.IsNullOrWhiteSpace(ngonNguChieu) ? "Phụ đề Việt" : ngonNguChieu.Trim(),
            giaVeCoBan = price,
            ghiChu,
            trangThai = string.IsNullOrWhiteSpace(trangThai) ? "MO_BAN" : trangThai.Trim()
        };

        var (saved, error, unauthorized) = maSuatChieu > 0
            ? await _apiClient.PutApiAsync<AdminShowtimeItemDto>($"api/admin/catalog/showtimes/{maSuatChieu}", payload, cancellationToken)
            : await _apiClient.PostApiAsync<AdminShowtimeItemDto>("api/admin/catalog/showtimes", payload, cancellationToken);

        if (unauthorized) return RedirectToAction("Login", "Account");

        if (saved is not null)
            TempData["SuccessMessage"] = maSuatChieu > 0
                ? $"Đã cập nhật suất chiếu #{saved.MaSuatChieu} ({saved.TenPhim})."
                : $"Đã tạo suất chiếu mới ({saved.TenPhim} • {saved.NgayChieu:dd/MM/yyyy} {saved.GioBatDau:HH:mm}).";
        else
            TempData["ErrorMessage"] = error ?? "Không thể lưu suất chiếu.";

        return RedirectToAction(nameof(Index));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> DeleteShowtime(int id, CancellationToken cancellationToken = default)
    {
        if (!_apiClient.IsAuthenticated())
            return RedirectToAction("Login", "Account");

        var (deleted, error, unauthorized) = await _apiClient.DeleteApiAsync<bool>($"api/admin/catalog/showtimes/{id}", cancellationToken);
        if (unauthorized) return RedirectToAction("Login", "Account");

        if (deleted) TempData["SuccessMessage"] = $"Đã xóa suất chiếu #{id}.";
        else TempData["ErrorMessage"] = error ?? "Không thể xóa suất chiếu.";

        return RedirectToAction(nameof(Index));
    }
}