using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Security.Cryptography;
using System.Text;
using CineNow.WebAPI.Models;
using Microsoft.IdentityModel.Tokens;

namespace CineNow.WebAPI.Services;

public class JwtTokenService
{
    private readonly IConfiguration _configuration;

    public JwtTokenService(IConfiguration configuration)
    {
        _configuration = configuration;
    }

    public (string AccessToken, DateTime ExpiresAtUtc) GenerateAccessToken(NguoiDung user)
    {
        var jwtSection = _configuration.GetSection("Jwt");
        var secretKey = jwtSection["SecretKey"]
            ?? throw new InvalidOperationException("ChÆ°a cáº¥u hÃ¬nh Jwt:SecretKey.");

        var issuer = jwtSection["Issuer"] ?? "CineNow.WebAPI";
        var audience = jwtSection["Audience"] ?? "CineNow.Clients";
        var accessMinutes = int.TryParse(jwtSection["AccessTokenMinutes"], out var mins) ? mins : 60;

        var key = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(secretKey));
        var credentials = new SigningCredentials(key, SecurityAlgorithms.HmacSha256);

        var expiresAtUtc = DateTime.UtcNow.AddMinutes(accessMinutes);

        var claims = new List<Claim>
        {
            new(JwtRegisteredClaimNames.Sub, user.MaNguoiDung.ToString()),
            new(ClaimTypes.NameIdentifier, user.MaNguoiDung.ToString()),
            new(ClaimTypes.Email, user.Email),
            new(ClaimTypes.Name, user.HoTen),
            new(ClaimTypes.Role, user.VaiTro),
            new("maDinhDanh", user.MaDinhDanh)
        };

        var token = new JwtSecurityToken(
            issuer: issuer,
            audience: audience,
            claims: claims,
            expires: expiresAtUtc,
            signingCredentials: credentials);

        return (new JwtSecurityTokenHandler().WriteToken(token), expiresAtUtc);
    }

    public (string RawRefreshToken, string RefreshTokenHash, DateTime ExpiresAt) GenerateRefreshToken()
    {
        var jwtSection = _configuration.GetSection("Jwt");
        var refreshDays = int.TryParse(jwtSection["RefreshTokenDays"], out var days) ? days : 7;

        var rawBytes = RandomNumberGenerator.GetBytes(48);
        var rawToken = Convert.ToBase64String(rawBytes);
        var hash = HashToken(rawToken);
        var expiresAt = DateTime.Now.AddDays(refreshDays);

        return (rawToken, hash, expiresAt);
    }

    public static string HashToken(string rawToken)
    {
        var bytes = SHA256.HashData(Encoding.UTF8.GetBytes(rawToken));
        return Convert.ToHexString(bytes);
    }
}

