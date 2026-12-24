package tr.gov.kurum.tasinir.application;

import jakarta.persistence.criteria.Predicate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.gov.kurum.tasinir.application.Dtos.*;
import tr.gov.kurum.tasinir.domain.*;
import tr.gov.kurum.tasinir.infrastructure.persistence.*;
import tr.gov.kurum.tasinir.infrastructure.security.CurrentUser;

@Service
@Transactional
@RequiredArgsConstructor
public class RequestService {
    private final RequestRepository requests;
    private final AssetRepository assets;
    private final AssignmentRepository assignments;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public PageResult<RequestDto> search(String q, RequestStatus status, CurrentUser user, Pageable pageable) {
        Specification<ServiceRequest> spec = (root, query, cb) -> {
            var where = new ArrayList<Predicate>();
            where.add(cb.isFalse(root.get("deleted")));
            if (!user.isStaff()) where.add(cb.equal(root.get("requester").get("id"), user.id()));
            if (status != null) where.add(cb.equal(root.get("status"), status));
            if (q != null && !q.isBlank()) where.add(cb.like(cb.lower(root.get("title")), Paging.contains(q), '\\'));
            return cb.and(where.toArray(Predicate[]::new));
        };
        var page = Paging.safe(pageable, Set.of("createdAt", "priority", "status"), Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResult.of(requests.findAll(spec, page).map(RequestDto::of));
    }

    public RequestDto create(RequestForm form, CurrentUser user) {
        ServiceRequest request = new ServiceRequest(users.getReferenceById(user.id()));
        apply(request, form, user);
        requests.save(request);
        return RequestDto.of(request);
    }

    public RequestDto update(Long id, RequestForm form, CurrentUser user) {
        ServiceRequest request = owned(id, user);
        apply(request, form, user);
        return RequestDto.of(request);
    }

    public RequestDto take(Long id, CurrentUser user) {
        ServiceRequest request = get(id);
        request.take(users.getReferenceById(user.id()));
        return RequestDto.of(request);
    }

    public RequestDto resolve(Long id, ResolveForm form, CurrentUser user) {
        ServiceRequest request = get(id);
        request.resolve(users.getReferenceById(user.id()), form.resolution());
        return RequestDto.of(request);
    }

    public RequestDto cancel(Long id, CurrentUser user) {
        ServiceRequest request = owned(id, user);
        request.cancel();
        return RequestDto.of(request);
    }

    public void delete(Long id) { get(id).softDelete(); }

    private void apply(ServiceRequest request, RequestForm form, CurrentUser user) {
        Asset asset = null;
        if (form.assetId() != null) {
            asset = assets.findByIdAndDeletedFalse(form.assetId()).orElseThrow(() -> new NotFoundException("Demirbaş"));
            if (!user.isStaff() && !assignments.existsByAssetIdAndUserIdAndStatus(
                    asset.getId(), user.id(), AssignmentStatus.ONAYLANDI))
                throw new BusinessException("Yalnızca üzerinize zimmetli demirbaş için talep açabilirsiniz");
        }
        request.edit(form.type(), form.priority(), form.title().trim(), form.description().trim(), asset);
    }

    private ServiceRequest get(Long id) {
        return requests.findByIdAndDeletedFalse(id).orElseThrow(() -> new NotFoundException("Talep"));
    }

    private ServiceRequest owned(Long id, CurrentUser user) {
        ServiceRequest r = get(id);
        if (!user.isStaff() && !r.getRequester().getId().equals(user.id())) throw new NotFoundException("Talep");
        return r;
    }
}
