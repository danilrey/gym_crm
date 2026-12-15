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
        this.trainee = trainee;
        this.trainer = trainer;
        this.name = name;
        this.type = type;
        this.date = date;
        this.duration = duration;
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

    public Training(Long id, Long traineeId, Long trainerId, String name, TrainingType type, LocalDate date, int duration) {
        this.id = id;
        this.trainee = traineeId != null ? new Trainee(traineeId) : null;
        this.trainer = trainerId != null ? new Trainer(trainerId) : null;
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

    public void setTraineeId(Long traineeId) {
        if (traineeId == null) {
            this.trainee = null;
        } else if (this.trainee == null) {
            this.trainee = new Trainee(traineeId);
        } else {
            this.trainee = new Trainee(traineeId, this.trainee.getUser(), this.trainee.getDateOfBirth(), this.trainee.getAddress());
        }
    }

    public Long getTrainerId() {
        return trainer != null ? trainer.getId() : null;
    }

    public void setTrainerId(Long trainerId) {
        if (trainerId == null) {
            this.trainer = null;
        } else if (this.trainer == null) {
            this.trainer = new Trainer(trainerId);
        } else {
            this.trainer = new Trainer(trainerId, this.trainer.getUser(), this.trainer.getSpecialization());
        }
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
