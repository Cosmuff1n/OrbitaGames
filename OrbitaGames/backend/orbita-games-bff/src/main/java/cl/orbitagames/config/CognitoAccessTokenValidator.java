package cl.orbitagames.config;

import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

public final class CognitoAccessTokenValidator implements OAuth2TokenValidator<Jwt> {

    private final String appClientId;

    public CognitoAccessTokenValidator(String appClientId) {
        if (appClientId == null || appClientId.isBlank()) {
            throw new IllegalArgumentException("Debe configurarse el App Client de Cognito.");
        }
        this.appClientId = appClientId;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        boolean valid = "access".equals(token.getClaimAsString("token_use"))
                && appClientId.equals(token.getClaimAsString("client_id"));
        return valid ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(
                        "invalid_token", "Token de Cognito de tipo o cliente incorrecto.", null));
    }
}
