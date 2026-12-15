package com.author.crm.service;

import com.author.crm.application.service.impl.TrainingTypeServiceImpl;
import com.author.crm.domain.dao.TrainingTypeDao;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.exception.ValidationException;
import com.author.crm.domain.model.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypeServiceTest {
    private static final long TYPE_ID = 1L;
    private static final long MISSING_TYPE_ID = 99L;
    private static final TrainingType TYPE = TrainingType.YOGA;
    private static final TrainingType MISSING_TYPE = TrainingType.ZUMBA;

    @Mock
    private TrainingTypeDao trainingTypeDao;

    private TrainingTypeServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainingTypeServiceImpl(trainingTypeDao);
    }

    @Test
    void resolvesTrainingTypeById() {
        when(trainingTypeDao.findById(TYPE_ID)).thenReturn(Optional.of(TYPE));

        assertSame(TYPE, service.getById(TYPE_ID));
    }

    @Test
    void verifiesExistingTrainingType() {
        when(trainingTypeDao.existsByType(TYPE)).thenReturn(true);

        assertSame(TYPE, service.requireExisting(TYPE));
    }

    @Test
    void selectsAllTrainingTypesWithIds() {
        Map<TrainingType, Long> catalog = Map.of(TYPE, TYPE_ID);
        when(trainingTypeDao.findAllWithIds()).thenReturn(catalog);

        assertEquals(catalog, service.selectAllWithIds());
    }

    @Test
    void throwsWhenTrainingTypeCannotBeResolved() {
        when(trainingTypeDao.findById(MISSING_TYPE_ID)).thenReturn(Optional.empty());
        when(trainingTypeDao.existsByType(MISSING_TYPE)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.getById(MISSING_TYPE_ID));
        assertThrows(ValidationException.class, () -> service.getById(null));
        assertThrows(ResourceNotFoundException.class, () -> service.requireExisting(MISSING_TYPE));
        assertThrows(ValidationException.class, () -> service.requireExisting(null));
    }
}
