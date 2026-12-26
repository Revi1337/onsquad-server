package revi1337.onsquad.announce.application.request;

import jakarta.validation.constraints.NotEmpty;

public record AnnounceUpdateRequest(
        @NotEmpty String title,
        @NotEmpty String content
) {

}
