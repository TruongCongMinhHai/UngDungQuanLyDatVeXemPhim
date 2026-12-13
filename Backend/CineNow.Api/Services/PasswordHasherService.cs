using CineNow.Api.Entities;
using Microsoft.AspNetCore.Identity;

namespace CineNow.Api.Services;

public class PasswordHasherService
{
    private readonly PasswordHasher<NguoiDung> _hasher = new();

    public string HashPassword(NguoiDung user, string password)
    {
        return _hasher.HashPassword(user, password);
    }

    public bool VerifyPassword(NguoiDung user, string hashedPassword, string providedPassword)
    {
        var result = _hasher.VerifyHashedPassword(user, hashedPassword, providedPassword);
        return result is PasswordVerificationResult.Success or PasswordVerificationResult.SuccessRehashNeeded;
    }
}
