package club.report;

import java.util.OptionalDouble;

public record MatchSummary(int wins, int draws, int losses) {
    public MatchSummary {
        if (wins < 0 || draws < 0 || losses < 0) {
            throw new IllegalArgumentException("Число исходов не может быть отрицательным");
        }
    }

    public int total() {
        return wins + draws + losses;
    }

    public OptionalDouble winRate() {
        return total() == 0 ? OptionalDouble.empty() : OptionalDouble.of(100.0 * wins / total());
    }
}
