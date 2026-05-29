package com.maesungan.onprem.execution.order.service;

import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class OrderAutoCancelService {

    private static final Logger log = LoggerFactory.getLogger(OrderAutoCancelService.class);

    private final OrderRepository orderRepository;

    public OrderAutoCancelService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public int cancelPendingOrders(LocalDateTime canceledAt) {
        List<OrderEntity> pendingOrders = orderRepository.findPendingOrdersForUpdate();
        for (OrderEntity order : pendingOrders) {
            order.cancel(canceledAt);
        }
        orderRepository.saveAll(pendingOrders);

        if (!pendingOrders.isEmpty()) {
            log.info("Auto-canceled pending orders. count={}", pendingOrders.size());
        }
        return pendingOrders.size();
    }
}
