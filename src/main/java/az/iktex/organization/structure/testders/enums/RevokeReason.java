package az.iktex.organization.structure.testders.enums;

public enum RevokeReason {
    LOGOUT,                 // POST /api/auth/logout
    LOGOUT_ALL,             // POST /api/auth/logout-all
    SESSION_REVOKED,        // DELETE /api/auth/sessions/{sessionId}
    REFRESH_ROTATION,       // refresh zamanı köhnə access + refresh cütü
    REFRESH_REUSE_DETECTED, // artıq istifadə olunmuş refresh token yenidən gəldi
    PASSWORD_CHANGED,       // istifadəçi şifrəsini dəyişdi
    ACCOUNT_DISABLED,       // admin hesabı söndürdü
    ADMIN_REVOKE            // admin tokenləri ləğv etdi və ya rolu dəyişdi
}
