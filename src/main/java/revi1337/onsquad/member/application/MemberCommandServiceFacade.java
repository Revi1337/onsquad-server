package revi1337.onsquad.member.application;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import revi1337.onsquad.infrastructure.aws.s3.event.FileDeleteEvent;
import revi1337.onsquad.member.application.request.MemberCreateRequest;
import revi1337.onsquad.member.application.request.MemberPasswordUpdateRequest;
import revi1337.onsquad.member.application.request.MemberUpdateRequest;
import revi1337.onsquad.member.infrastructure.MemberFileStorageManager;

@Service
@RequiredArgsConstructor
public class MemberCommandServiceFacade {

    private final MemberCommandService memberCommandService;
    private final MemberFileStorageManager fileStorageManager;
    private final ApplicationEventPublisher eventPublisher;

    public void newMember(MemberCreateRequest dto) {
        memberCommandService.newMember(dto);
    }

    public void updateProfile(Long memberId, MemberUpdateRequest dto) {
        memberCommandService.updateProfile(memberId, dto);
    }

    public void updatePassword(Long memberId, MemberPasswordUpdateRequest dto) {
        memberCommandService.updatePassword(memberId, dto);
    }

    public void updateImage(Long memberId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return;
        }
        String imageUrl = null;
        try {
            imageUrl = fileStorageManager.upload(file);
            memberCommandService.updateImage(memberId, imageUrl);
        } catch (RuntimeException exception) {
            if (imageUrl != null) {
                eventPublisher.publishEvent(new FileDeleteEvent(imageUrl));
            }
            throw exception;
        }
    }

    public void deleteImage(Long memberId) {
        memberCommandService.deleteImage(memberId);
    }

    public void deleteMember(Long memberId) {
        memberCommandService.deleteMember(memberId);
    }
}
