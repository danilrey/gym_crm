package com.author.crm.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "trainees")
public class Trainee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "address")
    private String address;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false, unique = true)
    private User user;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "trainee_trainer",
            joinColumns = @JoinColumn(name = "trainee_id"),
            inverseJoinColumns = @JoinColumn(name = "trainer_id")
    )
    private List<Trainer> trainers = new ArrayList<>();

    @OneToMany(mappedBy = "trainee", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Training> trainings = new ArrayList<>();

    public Trainee() {
        this.user = new User();
    }

    public Trainee(User user, LocalDate dateOfBirth, String address) {
        this.user = user != null ? user : new User();
        this.dateOfBirth = dateOfBirth;
        this.address = address;
    }

    public Trainee(Long id, String firstName, String lastName, String username, String password, boolean active, LocalDate dateOfBirth, String address) {
        this.id = id;
        this.user = new User(firstName, lastName, username, password, active);
        this.dateOfBirth = dateOfBirth;
        this.address = address;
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

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public List<Trainer> getTrainers() {
        return trainers;
    }

    public void setTrainers(List<Trainer> trainers) {
        this.trainers = (trainers != null) ? trainers : new ArrayList<>();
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
        if (!(o instanceof Trainee trainee)) return false;
        if (id != null && trainee.id != null) {
            return Objects.equals(id, trainee.id);
        }
        return Objects.equals(getUsername(), trainee.getUsername());
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : Objects.hash(getUsername());
    }

    @Override
    public String toString() {
        return "Trainee{" +
                "id=" + id +
                ", username=" + getUsername() +
                ", dateOfBirth=" + dateOfBirth +
                ", address='" + address + '\'' +
                '}';
    }
}
