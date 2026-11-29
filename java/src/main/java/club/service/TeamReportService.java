package club.service; // Пакет, в котором находится сервис.

import club.model.*;  // Команда, периоды участия, тренировки и матчи.
import club.report.*; // Критерии отбора и модели результата.
import java.util.*;   // Коллекции и вспомогательные классы Java.

public class TeamReportService { // Объявляем класс сервиса.

    public TeamReport buildReport( // Возвращаем отчёт по одной команде.
            Team team, List<Membership> memberships,
            List<TrainingCycle> cycles, List<Training> trainings,
            List<AttendanceMark> marks, List<Match> matches,
            AttendanceScope scope) { // Критерий отбора по месяцу или циклу.
        Objects.requireNonNull(team, "Укажите команду"); // Отклоняем null.
        Objects.requireNonNull(scope, "Укажите период отчёта");

        // Собираем периоды участия и циклы команды.
        var periodsByPlayer = groupMemberships(team.id(), memberships);
        var cyclesById = new HashMap<Integer, TrainingCycle>(); // ID → цикл.
        for (TrainingCycle cycle : cycles) { // Перебираем все циклы.
            if (cyclesById.putIfAbsent(cycle.id(), cycle) != null) {
                throw new IllegalArgumentException("Повторный ID цикла: " + cycle.id());
            }
        }
        if (scope instanceof CycleScope selected) { // Проверяем тип критерия.
            TrainingCycle cycle = cyclesById.get(selected.cycleId());
            if (cycle == null || cycle.teamId() != team.id()) {
                throw new IllegalArgumentException("Цикл не принадлежит команде");
            }
        }

        // Индексируем тренировки и отбираем проведённые за нужный период.
        var allTrainingIds = new HashSet<Integer>(); // Уникальные ID по клубу.
        var teamTrainings = new HashMap<Integer, Training>(); // Тренировки команды по ID.
        var eligible = new ArrayList<Training>(); // Тренировки для расчёта.
        for (Training training : trainings) {
            if (!allTrainingIds.add(training.id())) { // false при повторе.
                throw new IllegalArgumentException("Повторный ID тренировки: " + training.id());
            }
            TrainingCycle cycle = cyclesById.get(training.cycleId());
            if (cycle == null) { // get возвращает null для отсутствующего ключа.
                throw new IllegalArgumentException("Неизвестный цикл: " + training.cycleId());
            }
            if (cycle.teamId() != team.id()) {
                continue; // Переходим к следующей тренировке.
            }
            if (!cycle.includes(training.date())) {
                throw new IllegalArgumentException("Тренировка вне цикла: " + training.id());
            }
            teamTrainings.put(training.id(), training); // Записываем по ID.
            if (training.status() == TrainingStatus.COMPLETED && scope.includes(training)) {
                eligible.add(training); // Оба условия должны выполняться.
            }
        }

        // Проверяем отметки присутствия и убираем дубли.
        var present = new HashSet<AttendanceMark>(); // Одна запись на пару ID.
        for (AttendanceMark mark : marks) {
            if (!allTrainingIds.contains(mark.trainingId())) {
                throw new IllegalArgumentException("Неизвестная тренировка: " + mark.trainingId());
            }
            Training training = teamTrainings.get(mark.trainingId());
            if (training == null) {
                continue; // Отметка другой команды.
            }
            var periods = periodsByPlayer.getOrDefault(mark.playerId(), List.of());
            if (training.status() != TrainingStatus.COMPLETED
                    || periods.stream().noneMatch(period -> period.includes(training.date()))) {
                throw new IllegalArgumentException(
                        "Некорректная отметка: тренировка " + mark.trainingId()
                                + ", игрок " + mark.playerId());
            }
            present.add(mark); // Добавляем после проверки.
        }

        //  Подсчитываем посещаемость для каждого игрока.
        var attendance = new ArrayList<PlayerAttendance>();
        for (var entry : periodsByPlayer.entrySet()) { // Перебираем пары ключ/значение.
            int playerId = entry.getKey(); // Ключ — ID игрока.
            int total = 0; // Сколько тренировок игрок мог посетить.
            int attended = 0; // На скольких есть отметка.
            for (Training training : eligible) {
                if (entry.getValue().stream().noneMatch(period -> period.includes(training.date()))) {
                    continue; // Игрок ещё не вступил или уже вышел.
                }
                total++;
                if (present.contains(new AttendanceMark(training.id(), playerId))) {
                    attended++;
                }
            }
            attendance.add(new PlayerAttendance(playerId, attended, total));
        }

        // Возвращаем посещаемость и сводку матчей.
        return new TeamReport(team.id(), attendance, summarizeMatches(team.id(), matches));
    }

    private Map<Integer, List<Membership>> groupMemberships(
            int teamId, List<Membership> memberships) {
        // LinkedHashMap сохраняет порядок появления игроков.
        Map<Integer, List<Membership>> result = new LinkedHashMap<>();
        for (Membership membership : memberships) {
            if (membership.teamId() == teamId) {
                result.computeIfAbsent(membership.playerId(), id -> new ArrayList<>())
                        .add(membership); // Добавляем период в список игрока.
            }
        }
        for (var entry : result.entrySet()) {
            var periods = entry.getValue(); // Список периодов игрока.
            periods.sort(Comparator.comparing(Membership::joinedOn)); // По дате вступления.
            for (int i = 1; i < periods.size(); i++) { // Сравниваем соседние записи.
                Membership previous = periods.get(i - 1);
                Membership current = periods.get(i);
                if (previous.leftOn() == null || !current.joinedOn().isAfter(previous.leftOn())) {
                    throw new IllegalArgumentException("Пересечение периодов игрока " + entry.getKey());
                }
            }
        }
        return result;
    }

    private MatchSummary summarizeMatches(int teamId, List<Match> matches) {
        int wins = 0;
        int draws = 0;
        int losses = 0;
        for (Match match : matches) {
            if (match.teamId() != teamId) {
                continue; // Пропускаем матчи других команд.
            }
            if (match.ownScore() > match.opponentScore()) {
                wins++;
            } else if (match.ownScore() == match.opponentScore()) {
                draws++;
            } else {
                losses++;
            }
        }
        return new MatchSummary(wins, draws, losses);
    }
}
