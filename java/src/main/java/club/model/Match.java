package club.model;

import java.time.LocalDate;

public final class Match extends TeamEvent {
    private final int teamId;
    private final int ownScore;
    private final int opponentScore;

    public Match(int id, LocalDate date, int teamId, int ownScore, int opponentScore) {
        super(id, date);
        if (ownScore < 0 || opponentScore < 0) {
            throw new IllegalArgumentException("Счёт матча не может быть отрицательным");
        }
        this.teamId = teamId;
        this.ownScore = ownScore;
        this.opponentScore = opponentScore;
    }

    public int teamId() {
        return teamId;
    }

    public int ownScore() {
        return ownScore;
    }

    public int opponentScore() {
        return opponentScore;
    }
}
