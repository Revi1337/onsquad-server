package revi1337.onsquad.announce.application;

import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import revi1337.onsquad.announce.application.request.AnnounceCreateRequest;
import revi1337.onsquad.announce.application.request.AnnounceUpdateRequest;
import revi1337.onsquad.announce.domain.AnnouncePolicy;
import revi1337.onsquad.announce.domain.entity.Announce;
import revi1337.onsquad.announce.domain.event.AnnounceCreateEvent;
import revi1337.onsquad.announce.domain.event.AnnounceDeleteEvent;
import revi1337.onsquad.announce.domain.event.AnnouncePinnedEvent;
import revi1337.onsquad.announce.domain.event.AnnounceUpdateEvent;
import revi1337.onsquad.announce.domain.repository.AnnounceRepository;
import revi1337.onsquad.crew_member.application.CrewMemberAccessor;
import revi1337.onsquad.crew_member.domain.entity.CrewMember;

@Service
@Transactional
@RequiredArgsConstructor
public class AnnounceCommandService {

    private final CrewMemberAccessor crewMemberAccessor;
    private final AnnounceAccessor announceAccessor;
    private final AnnounceRepository announceRepository;
    private final ApplicationEventPublisher eventPublisher;

    public void newAnnounce(Long memberId, Long crewId, AnnounceCreateRequest dto) {
        CrewMember me = crewMemberAccessor.getByMemberIdAndCrewId(memberId, crewId);
        AnnouncePolicy.ensureWritable(me);
        announceRepository.save(dto.toEntity(me.getCrew(), me.getMember()));
        eventPublisher.publishEvent(new AnnounceCreateEvent(crewId));
    }

    public void updateAnnounce(Long memberId, Long crewId, Long announceId, AnnounceUpdateRequest dto) {
        Announce announce = announceAccessor.getById(announceId);
        AnnouncePolicy.ensureMatchCrew(announce, crewId);
        CrewMember me = crewMemberAccessor.getByMemberIdAndCrewId(memberId, crewId);
        AnnouncePolicy.ensureModifiable(announce, me);
        announce.update(dto.title(), dto.content());
        eventPublisher.publishEvent(new AnnounceUpdateEvent(crewId, announce.getId()));
    }

    public void deleteAnnounce(Long memberId, Long crewId, Long announceId) {
        Announce announce = announceAccessor.getById(announceId);
        AnnouncePolicy.ensureMatchCrew(announce, crewId);
        CrewMember me = crewMemberAccessor.getByMemberIdAndCrewId(memberId, crewId);
        AnnouncePolicy.ensureDeletable(announce, me);
        announceRepository.delete(announce);
        eventPublisher.publishEvent(new AnnounceDeleteEvent(crewId, announce.getId()));
    }

    public void changePinState(Long memberId, Long crewId, Long announceId, boolean state) {
        Announce announce = announceAccessor.getById(announceId);
        AnnouncePolicy.ensureMatchCrew(announce, crewId);
        CrewMember me = crewMemberAccessor.getByMemberIdAndCrewId(memberId, crewId);
        AnnouncePolicy.ensurePinnable(me);
        if (state) {
            pinAnnounce(crewId, announce);
            return;
        }
        unpinAnnounce(crewId, announce);
    }

    private void pinAnnounce(Long crewId, Announce announce) {
        if (announce.isUnpinned()) {
            announce.pin(LocalDateTime.now());
            eventPublisher.publishEvent(new AnnouncePinnedEvent(crewId, announce.getId()));
        }
    }

    private void unpinAnnounce(Long crewId, Announce announce) {
        if (announce.isPinned()) {
            announce.unpin();
            eventPublisher.publishEvent(new AnnouncePinnedEvent(crewId, announce.getId()));
        }
    }
}
