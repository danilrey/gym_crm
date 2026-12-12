package com.author.crm.infrastructure.dao;

import com.author.crm.dao.TrainerDao;
import com.author.crm.infrastructure.entity.TrainerEntity;
import com.author.crm.infrastructure.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.entity.UserEntity;
import com.author.crm.model.Trainer;
import com.author.crm.model.User;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TrainerDaoImpl implements TrainerDao {
    private static final Logger LOG = LoggerFactory.getLogger(TrainerDaoImpl.class);
    private static final String PARAM_USERNAME = "username";
    private static final String PARAM_TRAINEE_USERNAME = "traineeUsername";
    private static final String PARAM_ID = "id";
    private static final String FIND_BY_USERNAME_QUERY = """
            SELECT DISTINCT tr
            FROM Trainer tr
            LEFT JOIN FETCH tr.user u
            LEFT JOIN FETCH tr.specialization
            LEFT JOIN FETCH tr.trainees tn
            LEFT JOIN FETCH tn.user
            WHERE u.username = :username
            """;
    private static final String FIND_WITH_TRAINEES_BY_ID_QUERY = """
            SELECT DISTINCT tr
            FROM Trainer tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            LEFT JOIN FETCH tr.trainees tn
            LEFT JOIN FETCH tn.user
            WHERE tr.id = :id
            """;
    private static final String FIND_WITH_TRAININGS_BY_ID_QUERY = """
            SELECT DISTINCT tr
            FROM Trainer tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            LEFT JOIN FETCH tr.trainings training
            LEFT JOIN FETCH training.trainee trainingTrainee
            LEFT JOIN FETCH trainingTrainee.user
            LEFT JOIN FETCH training.type
            WHERE tr.id = :id
            """;
    private static final String FIND_ALL_WITH_TRAINEES_QUERY = """
            SELECT DISTINCT tr
            FROM Trainer tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            LEFT JOIN FETCH tr.trainees tn
            LEFT JOIN FETCH tn.user
            """;
    private static final String FIND_ALL_WITH_TRAININGS_QUERY = """
            SELECT DISTINCT tr
            FROM Trainer tr
            LEFT JOIN FETCH tr.user
            LEFT JOIN FETCH tr.specialization
            LEFT JOIN FETCH tr.trainings training
            LEFT JOIN FETCH training.trainee trainingTrainee
            LEFT JOIN FETCH trainingTrainee.user
            LEFT JOIN FETCH training.type
            """;
    private static final String FIND_UNASSIGNED_TRAINERS_QUERY = """
            SELECT tr
            FROM Trainer tr
            JOIN FETCH tr.user u
            LEFT JOIN FETCH tr.specialization
            WHERE tr NOT IN (
                SELECT t
                FROM Trainee tn
                JOIN tn.trainers t
                WHERE tn.user.username = :traineeUsername
            )
            AND u.active = true
            """;

    private final SessionFactory sessionFactory;

    public TrainerDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Trainer create(Trainer trainer) {
        User user = trainer.getUser();
        
        LOG.debug("Creating trainer: {}", user.getUsername());
        
        Session session = sessionFactory.getCurrentSession();
        TrainerEntity entity = new TrainerEntity();
        
        entity.setUser(new UserEntity());
        PersistenceMapper.copyUser(user, entity.getUser());
        entity.setSpecialization(session.find(TrainingTypeEntity.class, trainer.getSpecialization().getId()));
        session.persist(entity);

        return PersistenceMapper.toTrainerProfile(entity);
    }

    @Override
    public void update(Trainer trainer) {
        LOG.debug("Updating trainer id: {}", trainer.getId());

        Session session = sessionFactory.getCurrentSession();
        TrainerEntity existing = session.getReference(TrainerEntity.class, trainer.getId());

        PersistenceMapper.copyUser(trainer.getUser(), existing.getUser());
        existing.setSpecialization(session.getReference(TrainingTypeEntity.class, trainer.getSpecialization().getId()));
    }

    @Override
    public Optional<Trainer> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        Session session = sessionFactory.getCurrentSession();
        Optional<TrainerEntity> trainer = session.createQuery(FIND_WITH_TRAINEES_BY_ID_QUERY, TrainerEntity.class)
                .setParameter(PARAM_ID, id)
                .uniqueResultOptional();

        if (trainer.isEmpty()) {
            return Optional.empty();
        }
        loadTrainings(session, id);

        return trainer.map(PersistenceMapper::toTrainerProfile);
    }

    @Override
    public Optional<Trainer> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }

        Session session = sessionFactory.getCurrentSession();
        TrainerEntity trainer = findEntityByUsername(session, username).orElse(null);
        
        if (trainer == null) {
            return Optional.empty();
        }
        loadTrainings(session, trainer.getId());

        return Optional.of(PersistenceMapper.toTrainerProfile(trainer));
    }

    @Override
    public List<Trainer> findAll() {
        Session session = sessionFactory.getCurrentSession();
        session.createQuery(FIND_ALL_WITH_TRAINEES_QUERY, TrainerEntity.class).getResultList();

        List<TrainerEntity> resultList = session.createQuery(FIND_ALL_WITH_TRAININGS_QUERY, TrainerEntity.class).getResultList();

        return resultList.stream()
                .map(PersistenceMapper::toTrainerProfile)
                .toList();
    }

    private Optional<TrainerEntity> findEntityByUsername(Session session, String username) {
        return session.createQuery(FIND_BY_USERNAME_QUERY, TrainerEntity.class)
                .setParameter(PARAM_USERNAME, username)
                .uniqueResultOptional();
    }

    private void loadTrainings(Session session, Long trainerId) {
        session.createQuery(FIND_WITH_TRAININGS_BY_ID_QUERY, TrainerEntity.class)
                .setParameter(PARAM_ID, trainerId)
                .uniqueResultOptional();
    }

    @Override
    public List<Trainer> findUnassignedTrainersByTraineeUsername(String traineeUsername) {
        LOG.debug("Finding unassigned trainers for trainee: {}", traineeUsername);

        return sessionFactory.getCurrentSession().createQuery(FIND_UNASSIGNED_TRAINERS_QUERY, TrainerEntity.class)
                .setParameter(PARAM_TRAINEE_USERNAME, traineeUsername)
                .getResultList().stream().map(PersistenceMapper::toTrainerReference).toList();
    }
}
