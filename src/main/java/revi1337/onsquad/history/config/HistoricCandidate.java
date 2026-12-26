package revi1337.onsquad.history.config;

import java.util.Set;
import revi1337.onsquad.crew.application.CrewCommandService;
import revi1337.onsquad.crew.application.request.CrewCreateRequest;
import revi1337.onsquad.crew_request.application.CrewRequestCommandService;
import revi1337.onsquad.squad.application.SquadCommandService;
import revi1337.onsquad.squad.domain.model.SquadCreateSpec;
import revi1337.onsquad.squad_request.application.SquadRequestCommandService;

public record HistoricCandidate(Class<?> clazz, String method, Class<?>[] paramTypes) {

    public static final Set<HistoricCandidate> CANDIDATES = Set.of(
            new HistoricCandidate(CrewCommandService.class, "newCrew", new Class<?>[]{Long.class, CrewCreateRequest.class, String.class}),
            new HistoricCandidate(CrewRequestCommandService.class, "cancelMyRequest", new Class<?>[]{Long.class, Long.class}),

            new HistoricCandidate(SquadCommandService.class, "newSquad", new Class<?>[]{Long.class, Long.class, SquadCreateSpec.class}),
            new HistoricCandidate(SquadRequestCommandService.class, "cancelMyRequest", new Class<?>[]{Long.class, Long.class})
    );
}
