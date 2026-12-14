namespace CineNow.WebAPI.Services;

/// <summary>
/// Background job định kỳ dọn giữ ghế tạm hết hạn (sp_DonDepGiuGheHetHan)
/// và tự động hủy đơn chờ thanh toán quá hạn (sp_HuyDonQuaHanThanhToan).
/// </summary>
public class BookingExpirationHostedService : BackgroundService
{
    private static readonly TimeSpan CleanupInterval = TimeSpan.FromSeconds(60);

    private readonly IServiceScopeFactory _scopeFactory;
    private readonly ILogger<BookingExpirationHostedService> _logger;

    public BookingExpirationHostedService(
        IServiceScopeFactory scopeFactory,
        ILogger<BookingExpirationHostedService> logger)
    {
        _scopeFactory = scopeFactory;
        _logger = logger;
    }

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        using var timer = new PeriodicTimer(CleanupInterval);

        while (!stoppingToken.IsCancellationRequested)
        {
            try
            {
                await using var scope = _scopeFactory.CreateAsyncScope();
                var bookingService = scope.ServiceProvider.GetRequiredService<BookingService>();
                await bookingService.CleanupExpiredAsync(stoppingToken);
            }
            catch (OperationCanceledException) when (stoppingToken.IsCancellationRequested)
            {
                break;
            }
            catch (Exception ex)
            {
                _logger.LogWarning(ex, "Không thể chạy tác vụ dọn ghế giữ tạm/đơn quá hạn trong chu kỳ này.");
            }

            try
            {
                if (!await timer.WaitForNextTickAsync(stoppingToken))
                {
                    break;
                }
            }
            catch (OperationCanceledException) when (stoppingToken.IsCancellationRequested)
            {
                break;
            }
        }
    }
}
