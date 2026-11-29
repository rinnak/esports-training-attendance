package club.app;

import club.model.Player;
import club.model.Team;
import club.report.AttendanceScope;
import club.report.CycleScope;
import club.report.MonthScope;
import club.service.TeamReportService;

import java.time.DateTimeException;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class Main {
    private final DemoData data = new DemoData();
    private final TeamReportService service = new TeamReportService();
    private final Map<Integer, String> namesById = new HashMap<>();

    private Main() {
        for (Player player : data.players) {
            namesById.put(player.id(), player.nickname());
        }
    }

    public static void main(String[] args) {
        try {
            new Main().run(args);
        } catch (IllegalArgumentException | DateTimeException exception) {
            System.err.println("Ошибка: " + exception.getMessage());
            System.err.println("Запуск: club.app.Main [ID_команды month ГГГГ-ММ | ID_команды cycle ID_цикла]");
            System.exit(1);
        }
    }

    private void run(String[] args) {
        if (args.length == 0) {
            var september = new MonthScope(YearMonth.of(2026, 9));
            for (Team team : data.teams) {
                printReport(team, september, "сентябрь 2026");
            }
            printReport(findTeam(2), new CycleScope(2), "цикл «Осенний кубок»");
            return;
        }

        if (args.length != 3) {
            throw new IllegalArgumentException("Укажите команду, режим и период");
        }

        Team team = findTeam(Integer.parseInt(args[0]));
        switch (args[1]) {
            case "month" -> {
                YearMonth month = YearMonth.parse(args[2]);
                printReport(team, new MonthScope(month), "месяц " + month);
            }
            case "cycle" -> {
                int cycleId = Integer.parseInt(args[2]);
                printReport(team, new CycleScope(cycleId), "цикл №" + cycleId);
            }
            default -> throw new IllegalArgumentException("Выберите режим month или cycle");
        }
    }

    private Team findTeam(int teamId) {
        return data.teams.stream()
                .filter(team -> team.id() == teamId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Неизвестная команда: " + teamId));
    }

    private void printReport(Team team, AttendanceScope scope, String period) {
        var report = service.buildReport(team, data.memberships, data.cycles,
                data.trainings, data.marks, data.matches, scope);

        System.out.printf("%n%s (%s) — %s%n", team.name(), team.discipline(), period);
        if (report.attendance().isEmpty()) {
            System.out.println("В составе нет игроков.");
        }
        for (var player : report.attendance()) {
            String name = namesById.getOrDefault(player.playerId(), "Игрок №" + player.playerId());
            var percent = player.percent();
            if (percent.isEmpty()) {
                System.out.printf("%s: нет тренировок для расчёта посещаемости.%n", name);
                continue;
            }
            System.out.printf(Locale.ROOT,
                    "%s: посетил %d из %d, пропустил %d. Посещаемость — %.1f%%.%n",
                    name, player.attended(), player.total(), player.missed(), percent.getAsDouble());
        }

        var matches = report.matches();
        var winRate = matches.winRate();
        if (winRate.isEmpty()) {
            System.out.println("Матчей в сводке нет.");
        } else {
            System.out.printf(Locale.ROOT,
                    "Матчи команды: %d. Побед: %d, ничьих: %d, поражений: %d. Доля побед — %.1f%%.%n",
                    matches.total(), matches.wins(), matches.draws(), matches.losses(),
                    winRate.getAsDouble());
        }
    }
}
