package club.report;

import java.util.OptionalDouble;

public record PlayerAttendance(int playerId, int attended, int total) {
    public PlayerAttendance {
        if (attended < 0 || attended > total) {
            throw new IllegalArgumentException("Некорректное число посещений");
        }
    }

    public int missed() {
        return total - attended;
    }

    public OptionalDouble percent() {
        return total == 0 ? OptionalDouble.empty() : OptionalDouble.of(100.0 * attended / total);
    }
}
