package com.author.crm.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Trainer {
    private Long id;

    private User user;

    private TrainingType specialization;

    private List<Trainee> trainees = new ArrayList<>();

    private List<Training> trainings = new ArrayList<>();

    public Trainer() {
        this.user = new User();
    }

    public Trainer(Long id) {
        this(id, new User(), null);
    }

    public Trainer(User user, TrainingType specialization) {
        this(null, user, specialization);
    }

    public Trainer(Long id, User user, TrainingType specialization) {
        this.id = id;
        this.user = user != null ? user : new User();
        this.specialization = specialization;
    }

    public Trainer(Long id, String firstName, String lastName, String username, String password, boolean active, TrainingType specialization) {
        this(id, new User(firstName, lastName, username, password, active), specialization);
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user != null ? user : new User();
    }

    public TrainingType getSpecialization() {
        return specialization;
    }

    public void setSpecialization(TrainingType specialization) {
        this.specialization = specialization;
    }

    public List<Trainee> getTrainees() {
        return trainees;
    }

    public void setTrainees(List<Trainee> trainees) {
        this.trainees = (trainees != null) ? trainees : new ArrayList<>();
    }

    public List<Training> getTrainings() {
        return trainings;
    }

    public void setTrainings(List<Training> trainings) {
        this.trainings = (trainings != null) ? trainings : new ArrayList<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Trainer trainer)) return false;
        if (id != null && trainer.id != null) {
            return Objects.equals(id, trainer.id);
        }
        return Objects.equals(user.getUsername(), trainer.user.getUsername());
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : Objects.hash(user.getUsername());
    }

    @Override
    public String toString() {
        return "Trainer{" +
                "id=" + id +
                ", username=" + user.getUsername() +
                ", specialization=" + specialization +
                '}';
    }
}
