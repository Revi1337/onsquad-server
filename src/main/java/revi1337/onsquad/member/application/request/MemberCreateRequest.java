package revi1337.onsquad.member.application.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotEmpty;
import java.util.Map;
import revi1337.onsquad.common.application.validator.StringComparator;
import revi1337.onsquad.common.application.validator.StringCompare;
import revi1337.onsquad.member.domain.entity.Member;

@StringCompare
public record MemberCreateRequest(
        @NotEmpty String email,
        @NotEmpty String password,
        @NotEmpty String passwordConfirm,
        @NotEmpty String nickname,
        @NotEmpty String address,
        @NotEmpty String addressDetail
) implements StringComparator {

    public Member toEntity() {
        return Member.general(email, password, nickname, address, addressDetail);
    }

    @JsonIgnore
    @Override
    public Map<String, String> getComparedFields() {
        return StringComparator.fields("password", password, "passwordConfirm", passwordConfirm);
    }
}
