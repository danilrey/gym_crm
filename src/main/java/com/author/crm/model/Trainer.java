package com.author.crm.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "trainers")
public class Trainer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "specialization_id", nullable = false)
    private TrainingType specialization;

    @ManyToMany(mappedBy = "trainers", fetch = FetchType.LAZY)
    private List<Trainee> trainees = new ArrayList<>();

    @OneToMany(mappedBy = "trainer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Training> trainings = new ArrayList<>();

    public Trainer() {
        this.user = new User();
    }

    public Trainer(User user, TrainingType specialization) {
        this.user = user != null ? user : new User();
        this.specialization = specialization;
    }

    public Trainer(Long id, String firstName, String lastName, String username, String password, boolean active, TrainingType specialization) {
        this.id = id;
        this.user = new User(firstName, lastName, username, password, active);
        this.specialization = specialization;
    }

    private User ensureUser() {
        if (this.user == null) {
            this.user = new User();
        }
        return this.user;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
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

    public Long getUserId() {
        return user != null ? user.getId() : null;
    }

    public void setUserId(Long userId) {
        ensureUser().setId(userId);
    }

    public String getFirstName() {
        return user != null ? user.getFirstName() : null;
    }

    public void setFirstName(String firstName) {
        ensureUser().setFirstName(firstName);
    }

    public String getLastName() {
        return user != null ? user.getLastName() : null;
    }

    public void setLastName(String lastName) {
        ensureUser().setLastName(lastName);
    }

    public String getUsername() {
        return user != null ? user.getUsername() : null;
    }

    public void setUsername(String username) {
        ensureUser().setUsername(username);
    }

    public String getPassword() {
        return user != null ? user.getPassword() : null;
    }

    public void setPassword(String password) {
        ensureUser().setPassword(password);
    }

    public boolean isActive() {
        return user != null && user.isActive();
    }

    public void setActive(boolean active) {
        ensureUser().setActive(active);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Trainer trainer)) return false;
        if (id != null && trainer.id != null) {
            return Objects.equals(id, trainer.id);
        }
        return Objects.equals(getUsername(), trainer.getUsername());
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : Objects.hash(getUsername());
    }

    @Override
    public String toString() {
        return "Trainer{" +
                "id=" + id +
                ", username=" + getUsername() +
                ", specialization=" + specialization +
                '}';
    }
}
