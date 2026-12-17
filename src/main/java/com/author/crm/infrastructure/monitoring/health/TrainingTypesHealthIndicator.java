package com.author.crm.infrastructure.monitoring.health;

import com.author.crm.domain.dao.TrainingTypeDao;
import com.author.crm.domain.model.TrainingType;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class TrainingTypesHealthIndicator implements HealthIndicator {
    private static final Logger LOG = LoggerFactory.getLogger(TrainingTypesHealthIndicator.class);
    private static final String DETAIL_EXPECTED_COUNT = "expectedCount";
    private static final String DETAIL_AVAILABLE_COUNT = "availableCount";
    private static final String DETAIL_TRAINING_TYPES = "trainingTypes";
    private static final String DETAIL_MISSING_TYPES = "missingTypes";
    private static final String DETAIL_REASON = "reason";
    private static final String REASON_CATALOG_INCOMPLETE = "Required reference training types are missing";
    private static final String REASON_CATALOG_UNAVAILABLE = "Failed to query training types catalog";

    private final TrainingTypeDao trainingTypeDao;
    private final TransactionTemplate readOnlyTransactionTemplate;

    public TrainingTypesHealthIndicator(TrainingTypeDao trainingTypeDao,
                                        TransactionTemplate readOnlyTransactionTemplate) {
        this.trainingTypeDao = trainingTypeDao;
        this.readOnlyTransactionTemplate = readOnlyTransactionTemplate;
    }

    @Override
    public @NonNull Health health() {
        try {
            Map<TrainingType, Long> storedTypes = readOnlyTransactionTemplate.execute(
                    status -> trainingTypeDao.findAllWithIds());
            Set<TrainingType> availableTypes = storedTypes != null ? storedTypes.keySet() : Set.of();

            List<String> missingTypes = Arrays.stream(TrainingType.values())
                    .filter(expected -> !availableTypes.contains(expected))
                    .map(TrainingType::getDisplayName)
                    .toList();

            int expectedCount = TrainingType.values().length;
            int availableCount = availableTypes.size();

            if (!missingTypes.isEmpty()) {
                LOG.warn("Training types catalog health check failed: missing {}", missingTypes);

                return Health.down()
                        .withDetail(DETAIL_REASON, REASON_CATALOG_INCOMPLETE)
                        .withDetail(DETAIL_EXPECTED_COUNT, expectedCount)
                        .withDetail(DETAIL_AVAILABLE_COUNT, availableCount)
                        .withDetail(DETAIL_MISSING_TYPES, missingTypes)
                        .build();
            }

            List<String> typeNames = availableTypes.stream()
                    .map(TrainingType::getDisplayName)
                    .toList();

            LOG.debug("Training types catalog health check passed with {} types", availableCount);

            return Health.up()
                    .withDetail(DETAIL_EXPECTED_COUNT, expectedCount)
                    .withDetail(DETAIL_AVAILABLE_COUNT, availableCount)
                    .withDetail(DETAIL_TRAINING_TYPES, typeNames)
                    .build();
        } catch (RuntimeException exception) {
            LOG.error("Training types catalog health check threw an exception", exception);

            return Health.down(exception)
                    .withDetail(DETAIL_REASON, REASON_CATALOG_UNAVAILABLE)
                    .build();
        }
    }
}
