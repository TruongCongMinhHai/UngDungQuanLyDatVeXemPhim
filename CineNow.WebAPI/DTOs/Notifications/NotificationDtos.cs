namespace CineNow.WebAPI.DTOs.Notifications;

public class NotificationItemDto
{
    public long MaThongBao { get; set; }
    public string TieuDe { get; set; } = string.Empty;
    public string NoiDung { get; set; } = string.Empty;
    public string LoaiThongBao { get; set; } = string.Empty;
    public string? DuLieuLienKet { get; set; }
    public bool DaDoc { get; set; }
    public DateTime NgayTao { get; set; }
}

public class NotificationListResponseDto
{
    public int SoChuaDoc { get; set; }
    public List<NotificationItemDto> DanhSach { get; set; } = new();
}