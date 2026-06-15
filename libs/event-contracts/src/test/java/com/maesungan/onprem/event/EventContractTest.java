package com.maesungan.onprem.event;

import com.maesungan.onprem.event.execution.ExecutionResultEvent;
import com.maesungan.onprem.event.account.AccountCreatedEvent;
import com.maesungan.onprem.event.account.AccountEventStatus;
import com.maesungan.onprem.event.account.AccountEventType;
import com.maesungan.onprem.event.contest.ContestEvent;
import com.maesungan.onprem.event.contest.ContestEventType;
import com.maesungan.onprem.event.contest.participation.ContestParticipationEvent;
import com.maesungan.onprem.event.contest.participation.ContestParticipationEventType;
import com.maesungan.onprem.event.contest.participation.ContestParticipationStatus;
import com.maesungan.onprem.event.member.MemberSecurityAction;
import com.maesungan.onprem.event.member.MemberSecurityCommand;
import com.maesungan.onprem.event.member.MemberSecurityEvent;
import com.maesungan.onprem.event.member.MemberSecurityEventType;
import com.maesungan.onprem.event.member.MemberSecurityStatus;
import com.maesungan.onprem.event.order.ModifyType;
import com.maesungan.onprem.event.order.OrderCancelEvent;
import com.maesungan.onprem.event.order.OrderCancelResultEvent;
import com.maesungan.onprem.event.order.OrderCancelResultStatus;
import com.maesungan.onprem.event.order.OrderCancelResultType;
import com.maesungan.onprem.event.order.OrderModifyEvent;
import com.maesungan.onprem.event.order.OrderRequestEvent;
import com.maesungan.onprem.event.order.OrderStatus;
import com.maesungan.onprem.event.order.OrderType;
import com.maesungan.onprem.event.order.PriceType;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.LocalDateTime;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class EventContractTest {

    @Test
    void topicNamesMatchKafkaContract() {
        assertThat(KafkaTopics.ORDER_REQUEST).isEqualTo("order.request");
        assertThat(KafkaTopics.ORDER_MODIFY).isEqualTo("order.modify");
        assertThat(KafkaTopics.ORDER_CANCEL).isEqualTo("order.cancel");
        assertThat(KafkaTopics.ORDER_CANCEL_RESULT).isEqualTo("order.cancel.result");
        assertThat(KafkaTopics.EXECUTION_RESULT).isEqualTo("execution.result");
        assertThat(KafkaTopics.CONTEST_EVENT).isEqualTo("contest.event");
        assertThat(KafkaTopics.ACCOUNT_EVENT).isEqualTo("account.event");
        assertThat(KafkaTopics.CONTEST_PARTICIPATION_EVENT).isEqualTo("contest.participation.event");
        assertThat(KafkaTopics.MEMBER_SECURITY_EVENT).isEqualTo("member.security.event");
        assertThat(KafkaTopics.MEMBER_SECURITY_COMMAND).isEqualTo("member.security.command");
    }

    @Test
    void memberSecurityEventFieldsMatchContract() {
        assertRecordFields(MemberSecurityEvent.class,
                "eventId",
                "eventType",
                "memberId",
                "loginId",
                "status",
                "loginFailCount",
                "commandId",
                "reason",
                "occurredAt");

        assertThat(MemberSecurityEventType.values()).containsExactly(
                MemberSecurityEventType.LOGIN_AUTO_SUSPENDED,
                MemberSecurityEventType.ADMIN_SUSPENDED,
                MemberSecurityEventType.LOCK_RELEASED,
                MemberSecurityEventType.COMMAND_REJECTED);
        assertThat(MemberSecurityStatus.values()).containsExactly(
                MemberSecurityStatus.ACTIVE,
                MemberSecurityStatus.SUSPENDED);
    }

    @Test
    void memberSecurityCommandFieldsMatchContract() {
        assertRecordFields(MemberSecurityCommand.class,
                "commandId",
                "action",
                "memberId",
                "operator",
                "reason",
                "requestedAt");

        assertThat(MemberSecurityAction.values()).containsExactly(
                MemberSecurityAction.SUSPEND,
                MemberSecurityAction.RELEASE);
    }

    @Test
    void orderRequestFieldsMatchContract() {
        assertRecordFields(OrderRequestEvent.class,
                "orderId",
                "accountId",
                "stockCode",
                "stockName",
                "orderType",
                "priceType",
                "orderPrice",
                "orderQuantity",
                "requestedAt");

        OrderRequestEvent event = new OrderRequestEvent(
                5001L,
                1001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30));

        assertThat(event.orderType()).isEqualTo(OrderType.BUY);
        assertThat(event.priceType()).isEqualTo(PriceType.LIMIT);
    }

    @Test
    void orderModifyFieldsMatchContract() {
        assertRecordFields(OrderModifyEvent.class,
                "orderId",
                "accountId",
                "modifyType",
                "newPrice",
                "newQuantity",
                "requestedAt");

        assertThat(ModifyType.values()).containsExactly(ModifyType.PRICE, ModifyType.QUANTITY, ModifyType.BOTH);
    }

    @Test
    void orderCancelFieldsMatchContract() {
        assertRecordFields(OrderCancelEvent.class,
                "orderId",
                "accountId",
                "requestedAt");
    }

    @Test
    void orderCancelResultFieldsMatchContract() {
        assertRecordFields(OrderCancelResultEvent.class,
                "eventType",
                "eventId",
                "orderId",
                "accountId",
                "stockCode",
                "stockName",
                "side",
                "orderType",
                "orderPrice",
                "orderQuantity",
                "remainingQuantity",
                "canceledQuantity",
                "releasedAmount",
                "updatedDeposit",
                "updatedAvailableBalance",
                "status",
                "reason",
                "confirmedAt");

        assertThat(OrderCancelResultType.values()).containsExactly(
                OrderCancelResultType.ORDER_CANCEL_CONFIRMED,
                OrderCancelResultType.ORDER_CANCEL_REJECTED);
        assertThat(OrderCancelResultStatus.values()).containsExactly(
                OrderCancelResultStatus.CANCELED,
                OrderCancelResultStatus.CANCEL_REJECTED);
    }

    @Test
    void executionResultFieldsMatchContract() {
        assertRecordFields(ExecutionResultEvent.class,
                "executionId",
                "orderId",
                "accountId",
                "stockCode",
                "stockName",
                "orderType",
                "executedPrice",
                "executedQuantity",
                "executedAmount",
                "remainQuantity",
                "orderStatus",
                "executedAt");

        assertThat(OrderStatus.values()).containsExactly(
                OrderStatus.ACCEPTED,
                OrderStatus.FILLED,
                OrderStatus.PARTIAL_FILLED,
                OrderStatus.CANCELED,
                OrderStatus.REJECTED);
    }

    @Test
    void contestEventFieldsMatchContract() {
        assertRecordFields(ContestEvent.class,
                "eventType",
                "contestId",
                "title",
                "status",
                "initialCash",
                "startsAt",
                "endsAt",
                "createdAt",
                "updatedAt");

        assertThat(ContestEventType.values()).containsExactly(
                ContestEventType.CONTEST_CREATED,
                ContestEventType.CONTEST_UPDATED,
                ContestEventType.CONTEST_CLOSED,
                ContestEventType.CONTEST_DELETED);
    }

    @Test
    void accountCreatedEventFieldsMatchContract() {
        assertRecordFields(AccountCreatedEvent.class,
                "eventType",
                "requestId",
                "status",
                "memberId",
                "userId",
                "contestId",
                "accountId",
                "initialCash",
                "availableCash",
                "createdAt");

        assertThat(AccountEventType.values()).containsExactly(
                AccountEventType.BASIC_ACCOUNT_CREATED,
                AccountEventType.CONTEST_ACCOUNT_CREATED);
        assertThat(AccountEventStatus.values()).containsExactly(AccountEventStatus.SUCCESS);
    }

    @Test
    void contestParticipationEventFieldsMatchContract() {
        assertRecordFields(ContestParticipationEvent.class,
                "eventType",
                "requestId",
                "status",
                "memberId",
                "userId",
                "contestId",
                "confirmedAt");

        assertThat(ContestParticipationEventType.values()).containsExactly(
                ContestParticipationEventType.CONTEST_PARTICIPATION_CONFIRMED);
        assertThat(ContestParticipationStatus.values()).containsExactly(ContestParticipationStatus.CONFIRMED);
    }

    private static void assertRecordFields(Class<? extends Record> recordClass, String... expectedFields) {
        assertThat(Arrays.stream(recordClass.getRecordComponents())
                .map(RecordComponent::getName))
                .containsExactly(expectedFields);
    }
}
