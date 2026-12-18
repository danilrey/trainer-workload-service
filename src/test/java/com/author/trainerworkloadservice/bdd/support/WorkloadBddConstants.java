package com.author.trainerworkloadservice.bdd.support;

import java.time.Duration;

public final class WorkloadBddConstants {
    public static final String API_WORKLOADS = "/api/workloads";
    public static final String PARAM_FIRST_NAME = "firstName";
    public static final String PARAM_LAST_NAME = "lastName";

    public static final String FIELD_TRAINER_USERNAME = "trainerUsername";
    public static final String FIELD_TRAINER_FIRST_NAME = "trainerFirstName";
    public static final String FIELD_TRAINER_LAST_NAME = "trainerLastName";
    public static final String FIELD_IS_ACTIVE = "isActive";
    public static final String FIELD_TRAINING_DATE = "trainingDate";
    public static final String FIELD_TRAINING_DURATION = "trainingDuration";
    public static final String FIELD_ACTION_TYPE = "actionType";
    public static final String FIELD_TRAINING_SUMMARY_DURATION = "trainingSummaryDuration";
    public static final String FIELD_YEARS = "years";
    public static final String FIELD_YEAR = "year";
    public static final String FIELD_MONTHS = "months";
    public static final String FIELD_MONTH = "month";

    public static final String MAIN_TOPIC = "trainer-workload-events";
    public static final String DLT_TOPIC = "trainer-workload-events.dlt";
    public static final int KAFKA_PARTITION_ZERO = 0;
    public static final String AUTO_OFFSET_RESET_LATEST = "latest";

    public static final String BEARER_PREFIX = "Bearer ";
    public static final String INVALID_BEARER_TOKEN = "Bearer invalid.jwt.token";
    public static final String SERVICE_SUBJECT = "gym-crm";
    public static final String ROLE_SERVICE = "ROLE_SERVICE";
    public static final String DLT_VERIFIER_GROUP_PREFIX = "wl-dlt-verifier";

    public static final Duration AWAIT_TIMEOUT = Duration.ofSeconds(15);
    public static final Duration POLL_INTERVAL = Duration.ofMillis(250);

    private WorkloadBddConstants() {
    }
}
