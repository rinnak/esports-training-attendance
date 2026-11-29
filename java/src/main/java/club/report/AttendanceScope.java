package club.report;

import club.model.Training;

public interface AttendanceScope {
    boolean includes(Training training);
}
