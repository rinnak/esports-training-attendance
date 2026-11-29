package club.report;

import club.model.Training;

public record CycleScope(int cycleId) implements AttendanceScope {
    @Override
    public boolean includes(Training training) {
        return cycleId == training.cycleId();
    }
}
