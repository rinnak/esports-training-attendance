package club.report;

import java.util.List;

public record TeamReport(int teamId, List<PlayerAttendance> attendance, MatchSummary matches) {
    public TeamReport {
        attendance = List.copyOf(attendance);
    }
}
