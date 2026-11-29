package club.model;

import java.time.LocalDate;
import java.util.Objects;

public abstract class TeamEvent {
    private final int id;
    private final LocalDate date;

    protected TeamEvent(int id, LocalDate date) {
        this.id = id;
        this.date = Objects.requireNonNull(date, "Укажите дату события");
    }

    public final int id() {
        return id;
    }

    public final LocalDate date() {
        return date;
    }
}
