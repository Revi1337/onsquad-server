package revi1337.onsquad.crew.application.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import revi1337.onsquad.crew.domain.model.CrewCreateSpec;
import revi1337.onsquad.hashtag.domain.HashtagType;
import revi1337.onsquad.member.domain.entity.Member;

public record CrewCreateRequest(
        @NotEmpty String name,
        @NotEmpty String introduce,
        @NotEmpty String detail,
        @NotNull List<HashtagType> hashtags,
        String kakaoLink
) {

    public CrewCreateSpec toSpec(Member owner, String imageUrl) {
        return new CrewCreateSpec(
                owner,
                name,
                introduce,
                detail,
                hashtags,
                kakaoLink,
                imageUrl
        );
    }
}
