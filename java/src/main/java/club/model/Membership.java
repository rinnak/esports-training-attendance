package club.model;

import java.time.LocalDate;
import java.util.Objects;

public record Membership(int teamId, int playerId, LocalDate joinedOn, LocalDate leftOn) {
    public Membership {
        Objects.requireNonNull(joinedOn, "Укажите дату вступления");
        if (leftOn != null && leftOn.isBefore(joinedOn)) {
            throw new IllegalArgumentException("Дата выхода раньше даты вступления");
        }
    }

    public boolean includes(LocalDate day) {
        return !day.isBefore(joinedOn) && (leftOn == null || !day.isAfter(leftOn));
    }
}
