package revi1337.onsquad.squad_comment.application.request;

import jakarta.validation.constraints.NotEmpty;

public record CommentCreateRequest(
        @NotEmpty String content
) {

}
