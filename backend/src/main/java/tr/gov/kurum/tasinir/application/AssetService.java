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

@Service
@Transactional
@RequiredArgsConstructor
public class AssetService {
    private final AssetRepository assets;
    private final UnitRepository units;
    private final AssignmentRepository assignments;
    private final RequestRepository requests;

    @Transactional(readOnly = true)
    public PageResult<AssetDto> search(String q, AssetStatus status, Long unitId, Pageable pageable) {
        Specification<Asset> spec = (root, query, cb) -> {
            var where = new ArrayList<Predicate>();
            where.add(cb.isFalse(root.get("deleted")));
            if (status != null) where.add(cb.equal(root.get("status"), status));
            if (unitId != null) where.add(cb.equal(root.get("unit").get("id"), unitId));
            if (q != null && !q.isBlank()) {
                String like = Paging.contains(q);
                where.add(cb.or(
                        cb.like(cb.lower(root.get("tag")), like, '\\'),
                        cb.like(cb.lower(root.get("name")), like, '\\'),
                        cb.like(cb.lower(root.get("serialNo")), like, '\\')));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
        var page = Paging.safe(pageable, Set.of("tag", "name", "category", "status", "warrantyUntil"), Sort.by("tag"));
        return PageResult.of(assets.findAll(spec, page).map(AssetDto::of));
    }

    @Transactional(readOnly = true)
    public AssetDetail detail(Long id) {
        Asset asset = get(id);
        return new AssetDetail(AssetDto.of(asset),
                requests.countByAssetIdAndTypeAndDeletedFalseAndStatusNot(id, RequestType.ARIZA, RequestStatus.IPTAL),
                assignments.findByAssetIdOrderByAssignedAtDesc(id).stream().map(AssignmentDto::of).toList());
    }

    public AssetDto create(AssetRequest r) {
        if (assets.existsByTagIgnoreCase(r.tag().trim())) throw new BusinessException("Bu demirbaş kodu kullanılmış");
        Asset asset = new Asset();
        apply(asset, r);
        return AssetDto.of(assets.save(asset));
    }

    public AssetDto update(Long id, AssetRequest r) {
        Asset asset = get(id);
        if (!asset.getTag().equalsIgnoreCase(r.tag().trim()) && assets.existsByTagIgnoreCase(r.tag().trim()))
            throw new BusinessException("Bu demirbaş kodu kullanılmış");
        apply(asset, r);
        return AssetDto.of(asset);
    }

    public void scrap(Long id) { get(id).scrap(); }

    public void delete(Long id) { get(id).softDelete(); }

    private Asset get(Long id) {
        return assets.findByIdAndDeletedFalse(id).orElseThrow(() -> new NotFoundException("Demirbaş"));
    }

    private void apply(Asset asset, AssetRequest r) {
        if (r.acquiredOn() != null && r.warrantyUntil() != null && r.warrantyUntil().isBefore(r.acquiredOn()))
            throw new BusinessException("Garanti bitişi alım tarihinden önce olamaz");
        asset.setTag(r.tag().trim().toUpperCase(Locale.ROOT));
        asset.setName(r.name().trim());
        asset.setCategory(r.category().trim());
        asset.setSerialNo(r.serialNo());
        asset.setUnit(units.findById(r.unitId()).orElseThrow(() -> new NotFoundException("Birim")));
        asset.setAcquiredOn(r.acquiredOn());
        asset.setWarrantyUntil(r.warrantyUntil());
    }
}
