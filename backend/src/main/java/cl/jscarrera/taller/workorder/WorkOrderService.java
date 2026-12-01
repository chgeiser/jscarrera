package cl.jscarrera.taller.workorder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.catalog.CatalogService;
import cl.jscarrera.taller.catalog.SparePart;
import cl.jscarrera.taller.catalog.WorkService;
import cl.jscarrera.taller.customer.CustomerService;
import cl.jscarrera.taller.finance.PaymentRepository;
import cl.jscarrera.taller.mechanic.Mechanic;
import cl.jscarrera.taller.mechanic.MechanicService;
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
    private final WorkOrderPartRepository partRepository;
    private final WorkOrderMechanicRepository orderMechanicRepository;
    private final MechanicService mechanicService;
    private final CatalogService catalogService;
    private final WorkOrderChargeRepository chargeRepository;
    private final PaymentRepository paymentRepository;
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
        if (to == WorkOrderStatus.CANCELLED && paymentRepository.sumByOrder(o.getId()).signum() > 0) {
            throw new BusinessException("No se puede anular una orden con pagos registrados");
        }
        if (to == WorkOrderStatus.DELIVERED) {
            o.setDeliveredAt(Instant.now());
        } else if (from == WorkOrderStatus.FINISHED) {
            o.setDeliveredAt(null);
        }
        o.setStatus(to);
        if (to == WorkOrderStatus.CANCELLED) {
            releaseAllParts(o);
        }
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
        WorkOrderItem item = findItem(id, itemId);
        partRepository.findByItemId(itemId).forEach(p -> releasePart(o, p));
        itemRepository.delete(item);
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
        i.setMechanicId(r.mechanicId() == null ? null : mechanicService.find(r.mechanicId()).getId());
        if (r.serviceId() == null) {
            i.setServiceId(null);
        } else {
            WorkService s = catalogService.findService(r.serviceId());
            i.setServiceId(s.getId());
            if (r.laborPrice() == null) {
                i.setLaborPrice(s.getLaborPrice());
            }
            if (r.laborCost() == null) {
                i.setLaborCost(s.getEstimatedCost());
            }
            if (r.minutesUsed() == null) {
                i.setMinutesUsed(s.getEstimatedMinutes());
            }
        }
    }

    @Transactional
    public WorkOrderDtos.Detail addPart(Long id, Long itemId, WorkOrderDtos.PartRequest req) {
        WorkOrder o = editable(id);
        findItem(id, itemId);
        String description = req.description();
        BigDecimal price = req.salePrice();
        BigDecimal cost = BigDecimal.ZERO;
        if (req.partId() != null) {
            SparePart sp = catalogService.findPart(req.partId());
            if (!sp.isActive()) {
                throw new BusinessException("El repuesto está inactivo");
            }
            description = description == null || description.isBlank() ? sp.getName() : description;
            price = price == null ? sp.getUnitPrice() : price;
            cost = sp.getUnitCost();
            catalogService.consume(sp.getId(), req.quantity(), id, "Consumo OT " + o.getNumber());
        } else if (description == null || description.isBlank()) {
            throw new BusinessException("Indique un repuesto o una descripción");
        }
        partRepository.save(WorkOrderPart.builder().itemId(itemId).partId(req.partId()).description(description.trim())
            .quantity(req.quantity()).salePrice(price == null ? BigDecimal.ZERO : price).costPrice(cost)
            .publicVisible(req.publicVisible() == null || req.publicVisible()).build());
        recalc(o);
        return detail(o);
    }

    @Transactional
    public WorkOrderDtos.Detail removePart(Long id, Long itemId, Long partLineId) {
        WorkOrder o = editable(id);
        findItem(id, itemId);
        WorkOrderPart line = partRepository.findById(partLineId).filter(p -> p.getItemId().equals(itemId))
            .orElseThrow(() -> new NotFoundException("Repuesto de la orden no encontrado"));
        releasePart(o, line);
        partRepository.delete(line);
        partRepository.flush();
        recalc(o);
        return detail(o);
    }

    @Transactional
    public WorkOrderDtos.Detail assignMechanic(Long id, Long mechanicId, WorkOrderDtos.MechanicRequest req) {
        WorkOrder o = editable(id);
        Mechanic m = mechanicService.find(mechanicId);
        if (!m.isActive()) {
            throw new BusinessException("El mecánico está inactivo");
        }
        WorkOrderMechanic.Key key = new WorkOrderMechanic.Key(id, mechanicId);
        WorkOrderMechanic wm = orderMechanicRepository.findById(key)
            .orElseGet(() -> WorkOrderMechanic.builder().orderId(id).mechanicId(mechanicId).build());
        wm.setHoursWorked(req.hoursWorked() == null ? BigDecimal.ZERO : req.hoursWorked());
        wm.setActivity(req.activity());
        orderMechanicRepository.saveAndFlush(wm);
        recalc(o);
        return detail(o);
    }

    @Transactional
    public WorkOrderDtos.Detail unassignMechanic(Long id, Long mechanicId) {
        WorkOrder o = editable(id);
        orderMechanicRepository.deleteById(new WorkOrderMechanic.Key(id, mechanicId));
        orderMechanicRepository.flush();
        return detail(o);
    }

    private void releasePart(WorkOrder o, WorkOrderPart line) {
        if (line.getPartId() != null) {
            catalogService.restore(line.getPartId(), line.getQuantity(), o.getId(),
                "Devolución OT " + o.getNumber());
        }
    }

    private void releaseAllParts(WorkOrder o) {
        List<Long> itemIds = itemRepository.findByOrderIdOrderByIdAsc(o.getId()).stream().map(WorkOrderItem::getId).toList();
        if (!itemIds.isEmpty()) {
            partRepository.findByItemIdInOrderByIdAsc(itemIds).forEach(p -> releasePart(o, p));
        }
    }

    @Transactional
    public WorkOrderDtos.Detail addCharge(Long id, WorkOrderDtos.ChargeRequest req) {
        WorkOrder o = editable(id);
        chargeRepository.save(WorkOrderCharge.builder().orderId(o.getId()).kind(req.kind())
            .concept(req.concept().trim()).amount(req.amount()).build());
        recalc(o);
        return detail(o);
    }

    @Transactional
    public WorkOrderDtos.Detail removeCharge(Long id, Long chargeId) {
        WorkOrder o = editable(id);
        WorkOrderCharge c = chargeRepository.findById(chargeId).filter(x -> x.getOrderId().equals(id))
            .orElseThrow(() -> new NotFoundException("Cargo no encontrado"));
        chargeRepository.delete(c);
        chargeRepository.flush();
        recalc(o);
        return detail(o);
    }

    /** Total = (mano de obra + repuestos + cobros extra - descuento) + IVA; recalcula comisiones de mecánicos. */
    private void recalc(WorkOrder o) {
        List<WorkOrderItem> items = itemRepository.findByOrderIdOrderByIdAsc(o.getId());
        BigDecimal labor = items.stream().map(WorkOrderItem::getLaborPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = OrderTotals.compute(labor, partRepository.sumSale(o.getId()),
            chargeRepository.sum(o.getId(), WorkOrderCharge.Kind.INCOME), o.getDiscount(), o.getTaxRate()).total();
        if (total.compareTo(paymentRepository.sumByOrder(o.getId())) < 0) {
            throw new BusinessException("El total no puede quedar bajo lo ya pagado en la orden");
        }
        o.setTotalBilled(total);

        for (WorkOrderMechanic wm : orderMechanicRepository.findByOrderId(o.getId())) {
            BigDecimal base = items.stream().filter(i -> wm.getMechanicId().equals(i.getMechanicId()))
                .map(WorkOrderItem::getLaborPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal pct = mechanicService.find(wm.getMechanicId()).getCommissionPct();
            wm.setCommissionAmount(base.multiply(pct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
        }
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

    @Transactional(readOnly = true)
    public WorkOrder find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Orden no encontrada"));
    }

    private WorkOrderDtos.Detail detail(WorkOrder o) {
        List<WorkOrderItem> itemEntities = itemRepository.findByOrderIdOrderByIdAsc(o.getId());
        Map<Long, List<WorkOrderDtos.PartResponse>> partsByItem = itemEntities.isEmpty() ? Map.of()
            : partRepository.findByItemIdInOrderByIdAsc(itemEntities.stream().map(WorkOrderItem::getId).toList())
                .stream().collect(Collectors.groupingBy(WorkOrderPart::getItemId,
                    Collectors.mapping(WorkOrderDtos.PartResponse::from, Collectors.toList())));
        List<WorkOrderDtos.ItemResponse> items = itemEntities.stream()
            .map(i -> WorkOrderDtos.ItemResponse.from(i, partsByItem.getOrDefault(i.getId(), List.of()))).toList();
        List<WorkOrderDtos.MechanicResponse> mechanics = orderMechanicRepository.findByOrderId(o.getId()).stream()
            .map(wm -> new WorkOrderDtos.MechanicResponse(wm.getMechanicId(),
                mechanicService.find(wm.getMechanicId()).getFullName(), wm.getHoursWorked(), wm.getActivity(),
                wm.getCommissionAmount())).toList();
        List<WorkOrderDtos.HistoryResponse> history = historyRepository
            .findByOrderIdOrderByChangedAtAscIdAsc(o.getId()).stream().map(WorkOrderDtos.HistoryResponse::from).toList();
        BigDecimal labor = itemEntities.stream().map(WorkOrderItem::getLaborPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new WorkOrderDtos.Detail(WorkOrderDtos.Summary.from(o), o.getEntryMileage(), o.getFuelLevel(),
            o.getCustomerComplaint(), o.getInitialDiagnosis(), o.getNotes(), o.getDiscount(), o.getTaxRate(),
            labor, partRepository.sumSale(o.getId()), items, mechanics, history, List.copyOf(o.getStatus().next()),
            chargeRepository.findByOrderIdOrderByIdAsc(o.getId()).stream().map(WorkOrderDtos.ChargeResponse::from).toList(),
            paymentRepository.sumByOrder(o.getId()));
    }
}