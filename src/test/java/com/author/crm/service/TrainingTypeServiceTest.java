package com.author.crm.service;

import com.author.crm.dao.TrainingTypeDao;
import com.author.crm.model.TrainingType;
import com.author.crm.service.impl.TrainingTypeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypeServiceTest {
    private static final long TYPE_ID = 1L;
    private static final long MISSING_TYPE_ID = 99L;
    private static final String TYPE_NAME = "Yoga";
    private static final String MISSING_TYPE_NAME = "Unknown";

    @Mock
    private TrainingTypeDao trainingTypeDao;

    private TrainingTypeServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainingTypeServiceImpl(trainingTypeDao);
    }

    @Test
    void resolvesTrainingTypeById() {
        TrainingType persisted = new TrainingType(TYPE_ID, TYPE_NAME);
        when(trainingTypeDao.findById(TYPE_ID)).thenReturn(Optional.of(persisted));

        assertSame(persisted, service.getExistingTrainingType(new TrainingType(TYPE_ID, null)));
    }

    @Test
    void resolvesTrainingTypeByName() {
        TrainingType persisted = new TrainingType(TYPE_ID, TYPE_NAME);
        when(trainingTypeDao.findByName(TYPE_NAME)).thenReturn(Optional.of(persisted));

        assertSame(persisted, service.getExistingTrainingType(new TrainingType(TYPE_NAME)));
    }

    @Test
    void throwsWhenTrainingTypeCannotBeResolved() {
        when(trainingTypeDao.findById(MISSING_TYPE_ID)).thenReturn(Optional.empty());
        when(trainingTypeDao.findByName(MISSING_TYPE_NAME)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.getExistingTrainingType(new TrainingType(MISSING_TYPE_ID, null)));
        assertThrows(IllegalArgumentException.class,
                () -> service.getExistingTrainingType(new TrainingType(MISSING_TYPE_NAME)));
        assertThrows(IllegalArgumentException.class,
                () -> service.getExistingTrainingType(new TrainingType()));
        assertThrows(IllegalArgumentException.class,
                () -> service.getExistingTrainingType(null));
    }
}
