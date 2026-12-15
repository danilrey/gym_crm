package com.author.crm.domain.model;

import java.time.LocalDate;
import java.util.Objects;

public class Training {
    private Long id;

    private Trainee trainee;

    private Trainer trainer;

    private String name;

    private TrainingType type;

    private LocalDate date;

    private int duration;

    public Training() {
    }

    public Training(Trainee trainee, Trainer trainer, String name, TrainingType type, LocalDate date, int duration) {
        this(null, trainee, trainer, name, type, date, duration);
    }

    public Training(Long id, Trainee trainee, Trainer trainer, String name, TrainingType type, LocalDate date, int duration) {
        this.id = id;
        this.trainee = trainee;
        this.trainer = trainer;
        this.name = name;
        this.type = type;
        this.date = date;
        this.duration = duration;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Trainee getTrainee() {
        return trainee;
    }

    public void setTrainee(Trainee trainee) {
        this.trainee = trainee;
    }

    public Trainer getTrainer() {
        return trainer;
    }

    public void setTrainer(Trainer trainer) {
        this.trainer = trainer;
    }

    public Long getTraineeId() {
        return trainee != null ? trainee.getId() : null;
    }

    public Long getTrainerId() {
        return trainer != null ? trainer.getId() : null;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public TrainingType getType() {
        return type;
    }

    public void setType(TrainingType type) {
        this.type = type;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public int getDuration() {
        return duration;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Training training)) return false;
        return Objects.equals(id, training.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Training{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", date=" + date +
                ", duration=" + duration +
                '}';
    }
}
