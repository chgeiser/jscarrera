package cl.jscarrera.taller.workorder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.customer.CustomerService;
import cl.jscarrera.taller.vehicle.Vehicle;
import cl.jscarrera.taller.vehicle.VehicleService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WorkOrderService {
    private final WorkOrderRepository repository;
    private final WorkOrderItemRepository itemRepository;
    private final WorkOrderStatusHistoryRepository historyRepository;
    private final VehicleHistoryRepository vehicleHistoryRepository;
    private final VehicleService vehicleService;
    private final CustomerService customerService;
    private final CurrentUser currentUser;
    private final jakarta.persistence.EntityManager entityManager;

    @Transactional(readOnly = true)
    public Page<WorkOrderDtos.Summary> search(WorkOrderStatus status, Long customerId, Long vehicleId,
                                              Pageable pageable) {
        return repository.search(status, customerId, vehicleId, pageable).map(WorkOrderDtos.Summary::from);
    }

    @Transactional(readOnly = true)
    public WorkOrderDtos.Detail get(Long id) {
        return detail(find(id));
    }

    @Transactional
    public WorkOrderDtos.Detail create(WorkOrderDtos.CreateRequest req) {
        customerService.find(req.customerId());
        Vehicle vehicle = vehicleService.find(req.vehicleId());
        if (!vehicle.getCustomerId().equals(req.customerId())) {
            throw new BusinessException("El vehículo no pertenece al cliente indicado");
        }
        if (!vehicle.isActive()) {
            throw new BusinessException("El vehículo está inactivo");
        }
        int mileage = req.entryMileage() == null ? vehicle.getMileage() : req.entryMileage();

        WorkOrder order = repository.saveAndFlush(WorkOrder.builder()
            .customerId(req.customerId())
            .vehicleId(vehicle.getId())
            .entryMileage(mileage)
            .fuelLevel(req.fuelLevel())
            .customerComplaint(req.customerComplaint())
            .initialDiagnosis(req.initialDiagnosis())
            .notes(req.notes())
            .estimatedDelivery(req.estimatedDelivery())
            .createdBy(currentUser.id())
            .build());
        entityManager.refresh(order);

        if (mileage > vehicle.getMileage()) {
            vehicle.setMileage(mileage);
        }
        record(order, null, WorkOrderStatus.RECEIVED, "Orden creada");
        vehicleHistoryRepository.save(VehicleHistory.builder()
            .vehicleId(vehicle.getId()).orderId(order.getId()).eventType("ORDER_CREATED")
            .title("Ingreso al taller - OT " + order.getNumber()).mileage(mileage).build());
        return detail(order);
    }

    @Transactional
    public WorkOrderDtos.Detail update(Long id, WorkOrderDtos.UpdateRequest req) {
        WorkOrder o = editable(id);
        o.setFuelLevel(req.fuelLevel());
        o.setCustomerComplaint(req.customerComplaint());
        o.setInitialDiagnosis(req.initialDiagnosis());
        o.setNotes(req.notes());
        o.setEstimatedDelivery(req.estimatedDelivery());
        if (req.discount() != null) {
            o.setDiscount(req.discount());
        }
        if (req.taxRate() != null) {
            o.setTaxRate(req.taxRate());
        }
        recalc(o);
        return detail(o);
    }

    @Transactional
    public WorkOrderDtos.Detail changeStatus(Long id, WorkOrderDtos.StatusRequest req) {
        WorkOrder o = find(id);
        WorkOrderStatus from = o.getStatus();
        WorkOrderStatus to = req.status();
        if (!from.canTransitionTo(to)) {
            throw new BusinessException("Transición no permitida: " + from + " -> " + to);
        }
        if (to == WorkOrderStatus.DELIVERED) {
            o.setDeliveredAt(Instant.now());
        } else if (from == WorkOrderStatus.FINISHED) {
            o.setDeliveredAt(null);
        }
        o.setStatus(to);
        record(o, from, to, req.comment());
        vehicleHistoryRepository.save(VehicleHistory.builder()
            .vehicleId(o.getVehicleId()).orderId(o.getId()).eventType("STATUS_CHANGE")
            .title("OT " + o.getNumber() + ": " + to.getDisplayName())
            .publicSummary(to.getDisplayName()).build());
        return detail(o);
    }

    @Transactional
    public WorkOrderDtos.Detail addItem(Long id, WorkOrderDtos.ItemRequest req) {
        WorkOrder o = editable(id);
        WorkOrderItem item = new WorkOrderItem();
        item.setOrderId(id);
        applyItem(item, req);
        itemRepository.save(item);
        recalc(o);
        return detail(o);
    }

    @Transactional
    public WorkOrderDtos.Detail updateItem(Long id, Long itemId, WorkOrderDtos.ItemRequest req) {
        WorkOrder o = editable(id);
        applyItem(findItem(id, itemId), req);
        itemRepository.flush();
        recalc(o);
        return detail(o);
    }

    @Transactional
    public WorkOrderDtos.Detail removeItem(Long id, Long itemId) {
        WorkOrder o = editable(id);
        itemRepository.delete(findItem(id, itemId));
        itemRepository.flush();
        recalc(o);
        return detail(o);
    }

    private void applyItem(WorkOrderItem i, WorkOrderDtos.ItemRequest r) {
        i.setDescription(r.description().trim());
        i.setDiagnosis(r.diagnosis());
        i.setProcedureDone(r.procedureDone());
        i.setTechnicalNotes(r.technicalNotes());
        i.setMinutesUsed(r.minutesUsed() == null ? 0 : r.minutesUsed());
        i.setLaborPrice(r.laborPrice() == null ? BigDecimal.ZERO : r.laborPrice());
        i.setLaborCost(r.laborCost() == null ? BigDecimal.ZERO : r.laborCost());
        i.setPublicVisible(r.publicVisible() == null || r.publicVisible());
    }

    /** Total = (suma de mano de obra - descuento) + IVA. */
    private void recalc(WorkOrder o) {
        BigDecimal subtotal = itemRepository.findByOrderIdOrderByIdAsc(o.getId()).stream()
            .map(WorkOrderItem::getLaborPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal net = subtotal.subtract(o.getDiscount()).max(BigDecimal.ZERO);
        BigDecimal tax = net.multiply(o.getTaxRate()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        o.setTotalBilled(net.add(tax));
    }

    private void record(WorkOrder o, WorkOrderStatus from, WorkOrderStatus to, String comment) {
        historyRepository.save(WorkOrderStatusHistory.builder()
            .orderId(o.getId()).fromStatus(from).toStatus(to).changedBy(currentUser.id()).comment(comment).build());
    }

    private WorkOrder editable(Long id) {
        WorkOrder o = find(id);
        if (o.getStatus().isClosed()) {
            throw new BusinessException("La orden está cerrada y no puede modificarse");
        }
        return o;
    }

    private WorkOrderItem findItem(Long orderId, Long itemId) {
        return itemRepository.findById(itemId).filter(i -> i.getOrderId().equals(orderId))
            .orElseThrow(() -> new NotFoundException("Ítem no encontrado"));
    }

    private WorkOrder find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Orden no encontrada"));
    }

    private WorkOrderDtos.Detail detail(WorkOrder o) {
        List<WorkOrderDtos.ItemResponse> items = itemRepository.findByOrderIdOrderByIdAsc(o.getId()).stream()
            .map(WorkOrderDtos.ItemResponse::from).toList();
        List<WorkOrderDtos.HistoryResponse> history = historyRepository
            .findByOrderIdOrderByChangedAtAscIdAsc(o.getId()).stream().map(WorkOrderDtos.HistoryResponse::from).toList();
        return new WorkOrderDtos.Detail(WorkOrderDtos.Summary.from(o), o.getEntryMileage(), o.getFuelLevel(),
            o.getCustomerComplaint(), o.getInitialDiagnosis(), o.getNotes(), o.getDiscount(), o.getTaxRate(),
            items, history, List.copyOf(o.getStatus().next()));
    }
}