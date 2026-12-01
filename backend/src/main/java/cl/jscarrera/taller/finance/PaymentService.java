package cl.jscarrera.taller.finance;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.finance.FinanceDtos.PaymentResponse;
import cl.jscarrera.taller.workorder.WorkOrder;
import cl.jscarrera.taller.workorder.WorkOrderService;
import cl.jscarrera.taller.workorder.WorkOrderStatus;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final PaymentMethodRepository methodRepository;
    private final WorkOrderService orderService;
    private final CurrentUser currentUser;
    private final jakarta.persistence.EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<FinanceDtos.MethodResponse> methods() {
        return methodRepository.findByActiveTrueOrderByNameAsc().stream().map(FinanceDtos.MethodResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public FinanceDtos.PaymentsView list(Long orderId) {
        return view(orderService.find(orderId));
    }

    @Transactional
    public FinanceDtos.PaymentsView register(Long orderId, FinanceDtos.PaymentRequest req) {
        // Bloqueo pesimista: evita que dos pagos simultáneos superen el saldo.
        WorkOrder order = entityManager.find(WorkOrder.class, orderId, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if (order == null) {
            throw new NotFoundException("Orden no encontrada");
        }
        PaymentMethod method = methodRepository.findById(req.methodId())
            .filter(PaymentMethod::isActive).orElseThrow(() -> new BusinessException("Medio de pago inválido"));
        checkPayable(order.getStatus(), order.getTotalBilled(), paymentRepository.sumByOrder(orderId), req.amount());
        paymentRepository.save(Payment.builder().orderId(orderId).methodId(method.getId()).amount(req.amount())
            .paidAt(req.paidAt() == null ? java.time.Instant.now() : req.paidAt())
            .reference(req.reference()).receivedBy(currentUser.id()).build());
        return view(order);
    }

    /** Valida la regla de pago y devuelve el saldo restante tras abonar {@code amount}. */
    public static BigDecimal checkPayable(WorkOrderStatus status, BigDecimal total, BigDecimal paid, BigDecimal amount) {
        if (status == WorkOrderStatus.CANCELLED) {
            throw new BusinessException("No se pueden registrar pagos en una orden anulada");
        }
        BigDecimal remaining = total.subtract(paid).subtract(amount);
        if (remaining.signum() < 0) {
            throw new BusinessException("El pago excede el saldo pendiente de la orden");
        }
        return remaining;
    }

    @Transactional
    public FinanceDtos.PaymentsView delete(Long orderId, Long paymentId) {
        WorkOrder order = orderService.find(orderId);
        Payment p = paymentRepository.findById(paymentId).filter(x -> x.getOrderId().equals(orderId))
            .orElseThrow(() -> new NotFoundException("Pago no encontrado"));
        paymentRepository.delete(p);
        paymentRepository.flush();
        return view(order);
    }

    private FinanceDtos.PaymentsView view(WorkOrder order) {
        Map<Long, String> methods = methodRepository.findAll().stream()
            .collect(Collectors.toMap(PaymentMethod::getId, PaymentMethod::getName, (a, b) -> a));
        List<PaymentResponse> payments = paymentRepository.findByOrderIdOrderByPaidAtAscIdAsc(order.getId()).stream()
            .map(p -> new PaymentResponse(p.getId(), p.getOrderId(), p.getMethodId(), methods.get(p.getMethodId()),
                p.getAmount(), p.getPaidAt(), p.getReference())).toList();
        BigDecimal paid = payments.stream().map(PaymentResponse::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new FinanceDtos.PaymentsView(order.getTotalBilled(), paid, order.getTotalBilled().subtract(paid), payments);
    }
}
