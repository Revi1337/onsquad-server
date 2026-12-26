package revi1337.onsquad.auth.token.application.request;

import jakarta.validation.constraints.NotEmpty;

public record ReissueRequest(
        @NotEmpty String refreshToken
) {

}
