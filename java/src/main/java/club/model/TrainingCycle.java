package club.model;

import java.time.LocalDate;
import java.util.Objects;

public record TrainingCycle(int id, int teamId, String name,
                            LocalDate startDate, LocalDate endDate) {
    public TrainingCycle {
        Objects.requireNonNull(startDate, "Укажите начало цикла");
        Objects.requireNonNull(endDate, "Укажите конец цикла");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Конец цикла раньше его начала");
        }
    }

    public boolean includes(LocalDate day) {
        return !day.isBefore(startDate) && !day.isAfter(endDate);
    }
}
