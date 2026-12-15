package com.author.crm.domain.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class Trainee {
    private Long id;

    private LocalDate dateOfBirth;

    private String address;

    private User user;

    private Set<Trainer> trainers = new LinkedHashSet<>();

    private List<Training> trainings = new ArrayList<>();

    public Trainee() {
        this.user = new User();
    }

    public Trainee(Long id) {
        this(id, new User(), null, null);
    }

    public Trainee(User user, LocalDate dateOfBirth, String address) {
        this(null, user, dateOfBirth, address);
    }

    public Trainee(Long id, User user, LocalDate dateOfBirth, String address) {
        this.id = id;
        this.user = user != null ? user : new User();
        this.dateOfBirth = dateOfBirth;
        this.address = address;
    }

    public Trainee(Long id, String firstName, String lastName, String username, String password, boolean active, LocalDate dateOfBirth, String address) {
        this(id, new User(firstName, lastName, username, password, active), dateOfBirth, address);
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

    public Set<Trainer> getTrainers() {
        return trainers;
    }

    public void setTrainers(Set<Trainer> trainers) {
        this.trainers = (trainers != null) ? trainers : new LinkedHashSet<>();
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
        if (!(o instanceof Trainee trainee)) return false;
        if (id != null && trainee.id != null) {
            return Objects.equals(id, trainee.id);
        }
        return Objects.equals(user.getUsername(), trainee.user.getUsername());
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : Objects.hash(user.getUsername());
    }

    @Override
    public String toString() {
        return "Trainee{" +
                "id=" + id +
                ", username=" + user.getUsername() +
                ", dateOfBirth=" + dateOfBirth +
                ", address='" + address + '\'' +
                '}';
    }
}
