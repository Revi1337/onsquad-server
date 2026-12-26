package revi1337.onsquad.member.application.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotEmpty;
import java.util.Map;
import revi1337.onsquad.common.application.validator.StringComparator;
import revi1337.onsquad.common.application.validator.StringCompare;

@StringCompare
public record MemberPasswordUpdateRequest(
        @NotEmpty String currentPassword,
        @NotEmpty String newPassword,
        @NotEmpty String newPasswordConfirm
) implements StringComparator {

    @JsonIgnore
    @Override
    public Map<String, String> getComparedFields() {
        return StringComparator.fields("newPassword", newPassword, "newPasswordConfirm", newPasswordConfirm);
    }
}
