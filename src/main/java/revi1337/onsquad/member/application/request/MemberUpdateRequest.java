package revi1337.onsquad.member.application.request;

import jakarta.validation.constraints.NotEmpty;
import revi1337.onsquad.member.domain.model.ProfileSpec;

public record MemberUpdateRequest(
        @NotEmpty String nickname,
        @NotEmpty String introduce,
        @NotEmpty String mbti,
        @NotEmpty String kakaoLink,
        @NotEmpty String address,
        @NotEmpty String addressDetail
) {

    public ProfileSpec toSpec() {
        return new ProfileSpec(nickname, introduce, mbti, address, addressDetail, kakaoLink);
    }
}
