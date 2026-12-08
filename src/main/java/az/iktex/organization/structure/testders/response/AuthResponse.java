package az.iktex.organization.structure.testders.response;

// accessExpiresIn / refreshExpiresIn – saniyə ilə (900 və 604800)
public record AuthResponse(
        String tokenType,
        String accessToken,
        long accessExpiresIn,
        String refreshToken,
        long refreshExpiresIn
) {
}
