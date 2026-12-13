namespace CineNow.WebAdmin.Models;

public class ErrorViewModel
{
    public string? RequestId { get; set; }
    public bool ShowRequestId => !string.IsNullOrEmpty(RequestId);
}

public class ApiHealthViewModel
{
    public string ApiBaseUrl { get; set; } = string.Empty;
    public bool IsApiReachable { get; set; }
    public bool IsDatabaseConnected { get; set; }
    public string StatusMessage { get; set; } = string.Empty;
}
