package cl.jscarrera.taller.qr;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.dto.PublicVehicleDto;
import cl.jscarrera.taller.common.dto.VehicleStatusDto;
import cl.jscarrera.taller.common.dto.WorkOrderSummaryDto;
import cl.jscarrera.taller.vehicle.Vehicle;
import cl.jscarrera.taller.vehicle.VehicleRepository;
import cl.jscarrera.taller.workorder.WorkOrder;
import cl.jscarrera.taller.workorder.WorkOrderItem;
import cl.jscarrera.taller.workorder.WorkOrderItemRepository;
import cl.jscarrera.taller.workorder.WorkOrderRepository;
import lombok.RequiredArgsConstructor;

/** Vista pública: nunca expone datos del cliente ni precios o costos. */
@Service
@RequiredArgsConstructor
public class PublicVehicleService {
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final QrAccessTokenRepository tokenRepository;
    private final VehicleRepository vehicleRepository;
    private final WorkOrderRepository orderRepository;
    private final WorkOrderItemRepository itemRepository;

    @Transactional(readOnly = true)
    public PublicVehicleDto getPublicVehicleData(String publicId) {
        Optional<QrAccessToken> found = tokenRepository.findByPublicIdAndActiveTrueAndRevokedAtIsNull(publicId);
        if (found.isEmpty()) {
            return null;
        }
        QrAccessToken token = found.get();
        Vehicle v = vehicleRepository.findById(token.getVehicleId()).orElse(null);
        if (v == null || !v.isActive()) {
            return null;
        }

        Page<WorkOrder> orders = orderRepository.search(null, null, v.getId(),
            PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "entryAt")));
        boolean showRepairs = token.isVisible("repairs");

        List<WorkOrderSummaryDto> history = new ArrayList<>();
        VehicleStatusDto current = null;
        if (showRepairs) {
            for (WorkOrder o : orders) {
                List<String> items = itemRepository.findByOrderIdOrderByIdAsc(o.getId()).stream()
                    .filter(WorkOrderItem::isPublicVisible)
                    .map(WorkOrderItem::getDescription)
                    .toList();
                history.add(new WorkOrderSummaryDto(String.valueOf(o.getNumber()), o.getStatus().getDisplayName(),
                    local(o.getEntryAt()), local(o.getDeliveredAt()), items, null));
                if (current == null && !o.getStatus().isClosed()) {
                    current = new VehicleStatusDto(o.getStatus().name(), o.getStatus().getDisplayName(),
                        local(o.getUpdatedAt()),
                        o.getEstimatedDelivery() == null ? null : local(o.getEstimatedDelivery()).toString());
                }
            }
        }
        return new PublicVehicleDto(v.getPlate(), v.getBrand(), v.getModel(),
            v.getYear() == null ? null : v.getYear().intValue(), v.getFuel(), v.getMileage(), current,
            local(v.getUpdatedAt()), history, null, List.of());
    }

    private static LocalDateTime local(java.time.Instant i) {
        return i == null ? null : LocalDateTime.ofInstant(i, ZONE);
    }
}