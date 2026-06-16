package com.maesungan.onprem.event;

public final class KafkaTopics {

    public static final String ORDER_REQUEST = "order.request";
    public static final String ORDER_MODIFY = "order.modify";
    public static final String ORDER_CANCEL = "order.cancel";
    public static final String ORDER_CANCEL_RESULT = "order.cancel.result";
    public static final String EXECUTION_RESULT = "execution.result";
    public static final String EXECUTION_CONFIRMED = "execution.confirmed";
    public static final String MEMBER_COMMAND_RESULT = "member.command.result";
    public static final String MEMBER_SECURITY_EVENT = "member.security.event";
    public static final String MEMBER_SECURITY_COMMAND = "member.security.command";
    public static final String CONTEST_EVENT = "contest.event";
    public static final String ACCOUNT_EVENT = "account.event";
    public static final String CONTEST_PARTICIPATION_EVENT = "contest.participation.event";

    private KafkaTopics() {
    }
}
