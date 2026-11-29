package club.app;

import club.model.AttendanceMark;
import club.model.Match;
import club.model.Membership;
import club.model.Player;
import club.model.Team;
import club.model.Training;
import club.model.TrainingCycle;

import java.time.LocalDate;
import java.util.List;

import static club.model.TrainingStatus.CANCELLED;
import static club.model.TrainingStatus.COMPLETED;
import static club.model.TrainingStatus.PLANNED;

final class DemoData {
    final List<Team> teams = List.of(
            new Team(1, "Вектор", "CS2"),
            new Team(2, "Орбита", "Dota 2"),
            new Team(3, "Импульс", "Dota 2")
    );

    final List<Player> players = List.of(
            new Player(10, "Антоха"), new Player(11, "Лена"), new Player(12, "Илья"),
            new Player(20, "Макс"), new Player(21, "Соня"), new Player(22, "Даня"),
            new Player(30, "Миша"), new Player(31, "Вика")
    );

    final List<Membership> memberships = List.of(
            new Membership(1, 10, day(9, 1), null),
            new Membership(1, 11, day(9, 1), day(9, 14)),
            new Membership(1, 12, day(9, 29), null),
            new Membership(2, 20, day(9, 16), null),
            new Membership(2, 21, day(9, 1), null),
            new Membership(2, 22, day(9, 1), day(9, 10)),
            new Membership(2, 22, day(9, 23), null),
            new Membership(3, 20, day(9, 1), null),
            new Membership(3, 30, day(9, 1), null),
            new Membership(3, 31, day(9, 1), null)
    );

    final List<TrainingCycle> cycles = List.of(
            new TrainingCycle(1, 1, "Осенний кубок", day(9, 1), day(10, 31)),
            new TrainingCycle(2, 2, "Осенний кубок", day(9, 1), day(10, 31)),
            new TrainingCycle(3, 3, "Осенний кубок", day(9, 1), day(10, 31))
    );

    final List<Training> trainings = List.of(
            new Training(101, day(9, 5), 1, COMPLETED),
            new Training(102, day(9, 12), 1, COMPLETED),
            new Training(103, day(9, 19), 1, COMPLETED),
            new Training(104, day(9, 26), 1, CANCELLED),
            new Training(201, day(9, 5), 2, COMPLETED),
            new Training(202, day(9, 17), 2, COMPLETED),
            new Training(203, day(9, 24), 2, COMPLETED),
            new Training(204, day(10, 8), 2, COMPLETED),
            new Training(205, day(10, 22), 2, PLANNED),
            new Training(301, day(9, 17), 3, COMPLETED),
            new Training(302, day(9, 25), 3, COMPLETED)
    );

    final List<AttendanceMark> marks = List.of(
            new AttendanceMark(101, 10), new AttendanceMark(101, 11),
            new AttendanceMark(102, 11), new AttendanceMark(103, 10),
            new AttendanceMark(201, 21), new AttendanceMark(201, 22),
            new AttendanceMark(202, 20), new AttendanceMark(202, 21),
            new AttendanceMark(203, 21), new AttendanceMark(204, 20),
            new AttendanceMark(204, 21), new AttendanceMark(204, 22),
            new AttendanceMark(301, 30), new AttendanceMark(302, 30),
            new AttendanceMark(302, 31)
    );

    final List<Match> matches = List.of(
            new Match(1, day(9, 6), 1, 2, 0),
            new Match(2, day(9, 20), 1, 1, 2),
            new Match(3, day(10, 11), 1, 2, 1),
            new Match(4, day(9, 6), 2, 0, 2),
            new Match(5, day(9, 20), 2, 2, 1),
            new Match(6, day(10, 11), 2, 1, 1),
            new Match(7, day(10, 25), 2, 2, 0),
            new Match(8, day(9, 20), 3, 1, 1),
            new Match(9, day(10, 4), 3, 0, 2),
            new Match(10, day(10, 25), 3, 2, 0)
    );

    private static LocalDate day(int month, int dayOfMonth) {
        return LocalDate.of(2026, month, dayOfMonth);
    }
}
