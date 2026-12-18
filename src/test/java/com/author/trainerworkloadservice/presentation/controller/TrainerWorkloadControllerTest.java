package com.author.trainerworkloadservice.presentation.controller;

import com.author.trainerworkloadservice.application.service.TrainerWorkloadService;
import com.author.trainerworkloadservice.domain.exception.ResourceNotFoundException;
import com.author.trainerworkloadservice.domain.model.MonthSummary;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.YearSummary;
import com.author.trainerworkloadservice.presentation.advice.RestExceptionHandler;
import com.author.trainerworkloadservice.presentation.config.RestTransactionFilter;
import com.author.trainerworkloadservice.presentation.config.RestWebConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadControllerTest {
    private static final String WORKLOADS_URL = "/api/workloads";
    private static final String TRAINER_SUMMARY_URL = "/api/workloads/{trainerUsername}";
    private static final String MONTHLY_SUMMARY_URL = "/api/workloads/{trainerUsername}/years/{year}/months/{month}";
    private static final String FIRST_NAME_PARAM = "firstName";
    private static final String LAST_NAME_PARAM = "lastName";
    private static final String BLANK_VALUE = "   ";
    private static final String TRANSACTION_ID = "tx-unit-42";
    private static final String TRAINER_USERNAME = "John.Doe";
    private static final String UNKNOWN_TRAINER = "Unknown.Trainer";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String NOT_FOUND_MESSAGE = "Trainer workload not found: Unknown.Trainer";
    private static final int YEAR_2026 = 2026;
    private static final int MONTH_JUNE = 6;
    private static final int INVALID_MONTH = 13;
    private static final int DURATION_60 = 60;
    private static final int DURATION_90 = 90;

    @Mock
    private TrainerWorkloadService workloadService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = RestWebConfiguration.createValidator();
        mockMvc = MockMvcBuilders.standaloneSetup(new TrainerWorkloadController(workloadService))
                .setControllerAdvice(new RestExceptionHandler())
                .setMessageConverters(RestWebConfiguration.createJsonConverter())
                .setValidator(validator)
                .addFilters(new RestTransactionFilter())
                .build();
    }

    @Test
    void getTrainerWorkloadReturnsSummaryAndHandlesNotFound() throws Exception {
        TrainerWorkload workload = new TrainerWorkload(
                TRAINER_USERNAME, FIRST_NAME, LAST_NAME, true,
                List.of(new YearSummary(YEAR_2026, List.of(new MonthSummary(MONTH_JUNE, DURATION_90))))
        );
        when(workloadService.getTrainerWorkload(TRAINER_USERNAME)).thenReturn(workload);
        when(workloadService.getTrainerWorkload(UNKNOWN_TRAINER))
                .thenThrow(new ResourceNotFoundException(NOT_FOUND_MESSAGE));

        mockMvc.perform(get(TRAINER_SUMMARY_URL, TRAINER_USERNAME)
                        .header(RestTransactionFilter.TRANSACTION_HEADER, TRANSACTION_ID))
                .andExpect(status().isOk())
                .andExpect(header().string(RestTransactionFilter.TRANSACTION_HEADER, TRANSACTION_ID))
                .andExpect(jsonPath("$.trainerUsername").value(TRAINER_USERNAME))
                .andExpect(jsonPath("$.trainerFirstName").value(FIRST_NAME))
                .andExpect(jsonPath("$.trainerLastName").value(LAST_NAME))
                .andExpect(jsonPath("$.trainerStatus").value(true))
                .andExpect(jsonPath("$.years[0].year").value(YEAR_2026))
                .andExpect(jsonPath("$.years[0].months[0].month").value(MONTH_JUNE))
                .andExpect(jsonPath("$.years[0].months[0].trainingSummaryDuration").value(DURATION_90));

        mockMvc.perform(get(TRAINER_SUMMARY_URL, UNKNOWN_TRAINER)
                        .header(RestTransactionFilter.TRANSACTION_HEADER, TRANSACTION_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(NOT_FOUND_MESSAGE))
                .andExpect(jsonPath("$.transactionId").value(TRANSACTION_ID));
    }

    @Test
    void getMonthlyWorkloadReturnsDurationAndRejectsInvalidMonth() throws Exception {
        when(workloadService.getMonthlyWorkloadDuration(TRAINER_USERNAME, YEAR_2026, MONTH_JUNE))
                .thenReturn(DURATION_60);

        mockMvc.perform(get(MONTHLY_SUMMARY_URL, TRAINER_USERNAME, YEAR_2026, MONTH_JUNE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainerUsername").value(TRAINER_USERNAME))
                .andExpect(jsonPath("$.year").value(YEAR_2026))
                .andExpect(jsonPath("$.month").value(MONTH_JUNE))
                .andExpect(jsonPath("$.trainingSummaryDuration").value(DURATION_60));

        mockMvc.perform(get(MONTHLY_SUMMARY_URL, TRAINER_USERNAME, YEAR_2026, INVALID_MONTH))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchByTrainerNameReturnsMatchingSummariesAndRejectsBlankParams() throws Exception {
        TrainerWorkload workload = new TrainerWorkload(
                TRAINER_USERNAME, FIRST_NAME, LAST_NAME, true,
                List.of(new YearSummary(YEAR_2026, List.of(new MonthSummary(MONTH_JUNE, DURATION_90))))
        );
        when(workloadService.findByTrainerName(FIRST_NAME, LAST_NAME)).thenReturn(List.of(workload));

        mockMvc.perform(get(WORKLOADS_URL)
                        .param(FIRST_NAME_PARAM, FIRST_NAME)
                        .param(LAST_NAME_PARAM, LAST_NAME)
                        .header(RestTransactionFilter.TRANSACTION_HEADER, TRANSACTION_ID))
                .andExpect(status().isOk())
                .andExpect(header().string(RestTransactionFilter.TRANSACTION_HEADER, TRANSACTION_ID))
                .andExpect(jsonPath("$[0].trainerUsername").value(TRAINER_USERNAME))
                .andExpect(jsonPath("$[0].trainerFirstName").value(FIRST_NAME))
                .andExpect(jsonPath("$[0].trainerLastName").value(LAST_NAME))
                .andExpect(jsonPath("$[0].trainerStatus").value(true));

        mockMvc.perform(get(WORKLOADS_URL)
                        .param(FIRST_NAME_PARAM, BLANK_VALUE)
                        .param(LAST_NAME_PARAM, LAST_NAME))
                .andExpect(status().isBadRequest());
    }
}
