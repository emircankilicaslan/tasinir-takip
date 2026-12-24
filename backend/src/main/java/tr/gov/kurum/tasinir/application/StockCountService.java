package tr.gov.kurum.tasinir.application;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.gov.kurum.tasinir.application.Dtos.*;
import tr.gov.kurum.tasinir.domain.*;
import tr.gov.kurum.tasinir.infrastructure.persistence.*;

@Service
@Transactional
@RequiredArgsConstructor
public class StockCountService {
    private final StockCountRepository counts;
    private final StockCountItemRepository items;
    private final AssetRepository assets;
    private final UnitRepository units;

    @Transactional(readOnly = true)
    public List<CountDto> list() {
        return counts.findAllByOrderByStartedAtDesc().stream().map(CountDto::of).toList();
    }

    /** Sayım açılırken birimin o anki demirbaş listesi dondurulur. */
    public CountDto open(CountRequest r) {
        Unit unit = units.findById(r.unitId()).orElseThrow(() -> new NotFoundException("Birim"));
        if (counts.existsByUnitIdAndClosedFalse(unit.getId())) throw new BusinessException("Bu birim için açık bir sayım var");
        StockCount count = counts.save(new StockCount(r.name().trim(), unit));
        assets.findByUnitIdAndDeletedFalseAndStatusNot(unit.getId(), AssetStatus.HURDA)
                .forEach(a -> items.save(new StockCountItem(count, a, true)));
        return CountDto.of(count);
    }

    public CountDetail scan(Long id, String tag) {
        StockCount count = get(id);
        count.requireOpen();
        Asset asset = assets.findByTagIgnoreCaseAndDeletedFalse(tag.trim())
                .orElseThrow(() -> new NotFoundException("Demirbaş kodu"));
        items.findByCountIdAndAssetId(id, asset.getId())
                .orElseGet(() -> items.save(new StockCountItem(count, asset, false)))
                .markFound();
        return detail(id);
    }

    public CountDetail close(Long id) {
        get(id).close();
        return detail(id);
    }

    @Transactional(readOnly = true)
    public CountDetail detail(Long id) {
        StockCount count = get(id);
        var list = items.findByCountIdOrderByAssetTag(id).stream()
                .map(i -> new CountItemDto(i.getAsset().getTag(), i.getAsset().getName(), i.isExpected(), i.getFoundAt()))
                .toList();
        long expected = list.stream().filter(CountItemDto::expected).count();
        long found = list.stream().filter(i -> i.foundAt() != null).count();
        long missing = list.stream().filter(i -> i.expected() && i.foundAt() == null).count();
        return new CountDetail(CountDto.of(count), expected, found, missing, list.size() - expected, list);
    }

    private StockCount get(Long id) {
        return counts.findById(id).orElseThrow(() -> new NotFoundException("Sayım"));
    }
}
