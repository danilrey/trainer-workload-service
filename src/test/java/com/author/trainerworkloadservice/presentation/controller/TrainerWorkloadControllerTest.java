package com.author.trainerworkloadservice.presentation.controller;

import com.author.trainerworkloadservice.application.service.TrainerWorkloadService;
import com.author.trainerworkloadservice.domain.exception.ResourceNotFoundException;
import com.author.trainerworkloadservice.domain.model.ActionType;
import com.author.trainerworkloadservice.domain.model.MonthSummary;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;
import com.author.trainerworkloadservice.domain.model.YearSummary;
import com.author.trainerworkloadservice.presentation.advice.RestExceptionHandler;
import com.author.trainerworkloadservice.presentation.config.RestTransactionFilter;
import com.author.trainerworkloadservice.presentation.config.RestWebConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadControllerTest {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String WORKLOADS_URL = "/api/workloads";
    private static final String TRAINER_SUMMARY_URL = "/api/workloads/{trainerUsername}";
    private static final String MONTHLY_SUMMARY_URL = "/api/workloads/{trainerUsername}/years/{year}/months/{month}";
    private static final String TRANSACTION_ID = "tx-unit-42";
    private static final String TRAINER_USERNAME = "John.Doe";
    private static final String UNKNOWN_TRAINER = "Unknown.Trainer";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String NOT_FOUND_MESSAGE = "Trainer workload not found: Unknown.Trainer";
    private static final LocalDate TRAINING_DATE = LocalDate.of(2026, 6, 15);
    private static final int YEAR_2026 = 2026;
    private static final int MONTH_JUNE = 6;
    private static final int INVALID_MONTH = 13;
    private static final int DURATION_60 = 60;
    private static final int DURATION_90 = 90;
    private static final String FIELD_ERRORS = "errors";
    private static final String FIELD_TRANSACTION_ID = "transactionId";

    private static final String VALID_ADD_BODY = """
            {
              "trainerUsername": "John.Doe",
              "trainerFirstName": "John",
              "trainerLastName": "Doe",
              "isActive": true,
              "trainingDate": "2026-06-15",
              "trainingDuration": 60,
              "actionType": "ADD"
            }
            """;
    private static final String INVALID_VALIDATION_BODY = """
            {
              "trainerUsername": "",
              "trainerFirstName": "John",
              "trainerLastName": "Doe",
              "isActive": true,
              "trainingDate": "2026-06-15",
              "trainingDuration": 0,
              "actionType": "ADD"
            }
            """;
    private static final String FLOAT_DURATION_BODY = """
            {
              "trainerUsername": "John.Doe",
              "trainerFirstName": "John",
              "trainerLastName": "Doe",
              "isActive": true,
              "trainingDate": "2026-06-15",
              "trainingDuration": 45.5,
              "actionType": "ADD"
            }
            """;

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
    void updateWorkloadDelegatesMappedActionAndReturnsOk() throws Exception {
        mockMvc.perform(post(WORKLOADS_URL)
                        .header(RestTransactionFilter.TRANSACTION_HEADER, TRANSACTION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ADD_BODY))
                .andExpect(status().isOk())
                .andExpect(header().string(RestTransactionFilter.TRANSACTION_HEADER, TRANSACTION_ID));

        ArgumentCaptor<WorkloadAction> captor = ArgumentCaptor.forClass(WorkloadAction.class);
        verify(workloadService).processWorkload(captor.capture());

        WorkloadAction captured = captor.getValue();
        assertEquals(TRAINER_USERNAME, captured.trainerUsername());
        assertEquals(FIRST_NAME, captured.trainerFirstName());
        assertEquals(LAST_NAME, captured.trainerLastName());
        assertTrue(captured.active());
        assertEquals(TRAINING_DATE, captured.trainingDate());
        assertEquals(DURATION_60, captured.trainingDuration());
        assertEquals(ActionType.ADD, captured.actionType());
    }

    @Test
    void updateWorkloadRejectsInvalidAndFractionalPayload() throws Exception {
        MvcResult validationResult = mockMvc.perform(post(WORKLOADS_URL)
                        .header(RestTransactionFilter.TRANSACTION_HEADER, TRANSACTION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_VALIDATION_BODY))
                .andExpect(status().isBadRequest())
                .andReturn();

        JsonNode body = JSON.readTree(validationResult.getResponse().getContentAsString());
        assertTrue(body.path(FIELD_ERRORS).isArray());
        assertEquals(TRANSACTION_ID, body.path(FIELD_TRANSACTION_ID).asString());

        mockMvc.perform(post(WORKLOADS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FLOAT_DURATION_BODY))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(workloadService);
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
}
