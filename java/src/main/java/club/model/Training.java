package club.model;

import java.time.LocalDate;
import java.util.Objects;

public final class Training extends TeamEvent {
    private final int cycleId;
    private final TrainingStatus status;

    public Training(int id, LocalDate date, int cycleId, TrainingStatus status) {
        super(id, date);
        this.cycleId = cycleId;
        this.status = Objects.requireNonNull(status, "Укажите статус тренировки");
    }

    public int cycleId() {
        return cycleId;
    }

    public TrainingStatus status() {
        return status;
    }
}
