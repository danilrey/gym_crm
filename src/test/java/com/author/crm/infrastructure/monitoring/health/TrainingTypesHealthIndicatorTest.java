package com.author.crm.infrastructure.monitoring.health;

import com.author.crm.domain.dao.TrainingTypeDao;
import com.author.crm.domain.model.TrainingType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypesHealthIndicatorTest {
    private static final long FIRST_ID = 1L;
    private static final int ZERO_COUNT = 0;
    private static final String DETAIL_EXPECTED_COUNT = "expectedCount";
    private static final String DETAIL_AVAILABLE_COUNT = "availableCount";
    private static final String DETAIL_MISSING_TYPES = "missingTypes";
    private static final String DETAIL_REASON = "reason";
    private static final String REASON_CATALOG_INCOMPLETE = "Required reference training types are missing";
    private static final String REASON_CATALOG_UNAVAILABLE = "Failed to query training types catalog";
    private static final String DB_ERROR_MESSAGE = "Database unavailable";

    @Mock
    private TrainingTypeDao trainingTypeDao;
    @Mock
    private TransactionTemplate transactionTemplate;

    @Test
    void reportsUpWhenAllReferenceTrainingTypesExist() {
        Map<TrainingType, Long> allTypes = new LinkedHashMap<>();
        long id = FIRST_ID;

        for (TrainingType type : TrainingType.values()) {
            allTypes.put(type, id++);
        }
        stubTransaction(allTypes);

        TrainingTypesHealthIndicator indicator = new TrainingTypesHealthIndicator(trainingTypeDao, transactionTemplate);
        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(TrainingType.values().length, health.getDetails().get(DETAIL_EXPECTED_COUNT));
        assertEquals(TrainingType.values().length, health.getDetails().get(DETAIL_AVAILABLE_COUNT));
    }

    @Test
    void reportsDownWhenRequiredTrainingTypesAreMissing() {
        Map<TrainingType, Long> partialTypes = Map.of(TrainingType.FITNESS, FIRST_ID);
        stubTransaction(partialTypes);

        TrainingTypesHealthIndicator indicator = new TrainingTypesHealthIndicator(trainingTypeDao, transactionTemplate);
        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(REASON_CATALOG_INCOMPLETE, health.getDetails().get(DETAIL_REASON));
        List<?> missing = assertInstanceOf(List.class, health.getDetails().get(DETAIL_MISSING_TYPES));
        assertTrue(missing.contains(TrainingType.YOGA.getDisplayName()));
        assertEquals(TrainingType.values().length - 1, missing.size());
    }

    @Test
    void reportsDownWhenTransactionReturnsNull() {
        when(transactionTemplate.execute(any())).thenReturn(null);

        TrainingTypesHealthIndicator indicator = new TrainingTypesHealthIndicator(trainingTypeDao, transactionTemplate);
        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(ZERO_COUNT, health.getDetails().get(DETAIL_AVAILABLE_COUNT));
    }

    @Test
    void reportsDownWhenQueryThrowsException() {
        when(transactionTemplate.execute(any())).thenThrow(new IllegalStateException(DB_ERROR_MESSAGE));

        TrainingTypesHealthIndicator indicator = new TrainingTypesHealthIndicator(trainingTypeDao, transactionTemplate);
        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(REASON_CATALOG_UNAVAILABLE, health.getDetails().get(DETAIL_REASON));
    }

    private void stubTransaction(Map<TrainingType, Long> result) {
        when(trainingTypeDao.findAllWithIds()).thenReturn(result);
        when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<Map<TrainingType, Long>> callback = invocation.getArgument(0);

            return callback.doInTransaction(mock(TransactionStatus.class));
        });
    }
}
