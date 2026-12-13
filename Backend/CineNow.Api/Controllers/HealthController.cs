using CineNow.Api.Common;
using CineNow.Api.Data;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CineNow.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
public class HealthController : ControllerBase
{
    private readonly CineNowDbContext _db;

    public HealthController(CineNowDbContext db)
    {
        _db = db;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<object>>> Check(CancellationToken cancellationToken)
    {
        var canConnect = false;
        string? dbError = null;

        try
        {
            canConnect = await _db.Database.CanConnectAsync(cancellationToken);
        }
        catch (Exception ex)
        {
            dbError = ex.Message;
        }

        return Ok(ApiResponse<object>.Ok(new
        {
            service = "CineNow.Api",
            status = "running",
            databaseConnected = canConnect,
            databaseError = dbError,
            serverTime = DateTime.Now
        }));
    }
}
