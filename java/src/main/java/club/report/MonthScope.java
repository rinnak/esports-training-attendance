package club.report;

import club.model.Training;
import java.time.YearMonth;
import java.util.Objects;

public record MonthScope(YearMonth month) implements AttendanceScope {
    public MonthScope {
        Objects.requireNonNull(month, "Укажите месяц отчёта");
    }

    @Override
    public boolean includes(Training training) {
        return month.equals(YearMonth.from(training.date()));
    }
}
