package com.paymentplatform.common.util;

public final class KafkaTopics {

    private KafkaTopics() {}

    public static final String TXN_CREATED = "txn.created";
    public static final String TXN_SETTLED = "txn.settled";
    public static final String TXN_COMPENSATION_REQUIRED = "txn.compensation.required";
    public static final String FRAUD_ALERT = "fraud.alert";
    public static final String RECONCILIATION_MISMATCH = "reconciliation.mismatch";
    public static final String NOTIF_SEND = "notif.send";
}
