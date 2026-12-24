package tr.gov.kurum.tasinir.application;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.gov.kurum.tasinir.application.Dtos.*;
import tr.gov.kurum.tasinir.domain.*;
import tr.gov.kurum.tasinir.infrastructure.persistence.*;
import tr.gov.kurum.tasinir.infrastructure.security.CurrentUser;

@Service
@Transactional
@RequiredArgsConstructor
public class AssignmentService {
    private final AssignmentRepository assignments;
    private final AssetRepository assets;
    private final UserRepository users;

    public AssignmentDto assign(Long assetId, AssignRequest r, CurrentUser by) {
        Asset asset = assets.findByIdAndDeletedFalse(assetId).orElseThrow(() -> new NotFoundException("Demirbaş"));
        AppUser target = users.findById(r.userId()).filter(u -> !u.isDeleted())
                .orElseThrow(() -> new NotFoundException("Personel"));
        AppUser assigner = users.getReferenceById(by.id());
        return AssignmentDto.of(assignments.save(new Assignment(asset, target, assigner, r.note())));
    }

    @Transactional(readOnly = true)
    public List<AssignmentDto> mine(CurrentUser user) {
        return assignments.findByUserIdOrderByAssignedAtDesc(user.id()).stream().map(AssignmentDto::of).toList();
    }

    /** Zimmet tutanağı: ilgili personel veya bilgi işlem görebilir. */
    @Transactional(readOnly = true)
    public AssignmentDto receipt(Long id, CurrentUser user) {
        Assignment a = get(id);
        if (!user.isStaff() && !a.getUser().getId().equals(user.id())) throw new NotFoundException("Zimmet");
        return AssignmentDto.of(a);
    }

    public AssignmentDto respond(Long id, boolean accept, CurrentUser user) {
        Assignment a = get(id);
        // Yalnızca teslim alacak kişi yanıtlayabilir; başkasının kaydının varlığı da belli edilmez.
        if (!a.getUser().getId().equals(user.id())) throw new NotFoundException("Zimmet");
        if (accept) a.accept(); else a.reject();
        return AssignmentDto.of(a);
    }

    public AssignmentDto giveBack(Long id) {
        Assignment a = get(id);
        a.giveBack();
        return AssignmentDto.of(a);
    }

    private Assignment get(Long id) {
        return assignments.findById(id).orElseThrow(() -> new NotFoundException("Zimmet"));
    }
}
