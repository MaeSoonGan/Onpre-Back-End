package com.maesungan.onprem.execution.order.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.dto.OrderStatusResponse;
import com.maesungan.onprem.execution.order.dto.PendingOrdersResponse;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrderQueryService {

    private final OrderRepository orderRepository;

    public OrderQueryService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public OrderStatusResponse getOrderStatus(Long orderId) {
        OrderEntity order = getOrderOrThrow(orderId);
        return OrderStatusResponse.from(order);
    }

    public PendingOrdersResponse getPendingOrders(Long accountId) {
        return PendingOrdersResponse.from(orderRepository.findPendingOrdersByAccountId(accountId));
    }

    public void validateOrderExists(Long orderId) {
        if (!orderRepository.existsById(orderId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
    }

    private OrderEntity getOrderOrThrow(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
    }
}
