"""Демонстрация статистики за месяц и по циклу подготовки нескольких команд."""
from datetime import date


def attendance_report(memberships, trainings, attendance, cycles, *, year=None, month=None, cycle_id=None):
    """Посещаемость за месяц или цикл: пары (тренировка, игрок) означают присутствие.

    memberships: {игрок: [(дата_вступления, дата_выхода_или_None), ...]}.
    Даты включительны. trainings: (id, дата, id цикла, статус).
    cycles: {id цикла: (название, дата начала, дата окончания)}.
    Все входные данные относятся к одной команде.
    """
    # Проверяем, что выбран ровно один режим отчёта.
    if cycle_id is None:
        if year is None or month is None:
            raise ValueError('Укажите год и месяц')
        date(year, month, 1)
    elif year is not None or month is not None or cycle_id not in cycles:
        raise ValueError('Укажите существующий цикл без месяца')

    # Проверяем расписание и создаём индекс тренировок по ID.
    for start, end in ((c[1], c[2]) for c in cycles.values()):
        if end < start:
            raise ValueError('Некорректные даты цикла')
    by_id = {} # Словарь тренировок
    for tid, day, cycle, status in trainings:
        if tid in by_id or status not in {'planned', 'completed', 'cancelled'}:
            raise ValueError('Повторный идентификатор или неизвестный статус')
        if cycle not in cycles or not (cycles[cycle][1] <= day <= cycles[cycle][2]):
            raise ValueError('Неизвестный цикл или дата вне цикла')
        by_id[tid] = (day, cycle, status)

    # Проверяем историю участия каждого игрока в выбранной команде.
    for intervals in memberships.values():
        ordered = sorted(intervals, key=lambda item: item[0])
        previous_end = None
        for index, (start, end) in enumerate(ordered):
            if end is not None and end < start:
                raise ValueError('Дата выхода раньше даты вступления')
            if index and (previous_end is None or start <= previous_end):
                raise ValueError('Периоды участия пересекаются')
            previous_end = end

    # Убираем повторные отметки и проверяем право на посещение.
    present = set(attendance)
    for tid, player in present:
        if tid not in by_id or player not in memberships:
            raise ValueError('Неизвестный игрок или тренировка')
        day, _, status = by_id[tid]
        active = any(start <= day and (end is None or day <= end)
                     for start, end in memberships[player])
        if status != 'completed' or not active:
            raise ValueError('Отметка вне участия или проведённой тренировки')

    # Отбираем тренировки отдельно для каждого игрока и считаем процент.
    result = {}
    for player, intervals in memberships.items():
        eligible = [tid for tid, (day, cycle, status) in by_id.items()
                    if status == 'completed'
                    and ((cycle_id is not None and cycle == cycle_id)
                         or (cycle_id is None and day.year == year
                             and day.month == month))
                    and any(start <= day and (end is None or day <= end)
                            for start, end in intervals)]
        count = sum((tid, player) in present for tid in eligible)
        result[player] = {'attended': count, 'total': len(eligible),
                          'percent': count / len(eligible) * 100 if eligible else None}
    return result


def match_summary(matches):
    # Сравниваем счёт в каждом матче и подсчитываем исходы.
    wins = draws = losses = 0
    for own, opponent in matches:
        if (type(own) is not int or type(opponent) is not int
                or own < 0 or opponent < 0):
            raise ValueError('Счёт должен состоять из неотрицательных целых чисел')
        if own > opponent:
            wins += 1
        elif own == opponent:
            draws += 1
        else:
            losses += 1
    total = wins + draws + losses
    return {'matches': total, 'wins': wins, 'draws': draws, 'losses': losses,
            'win_rate': wins / total * 100 if total else None}


def team_report(team_id, teams, memberships, cycles, trainings, attendance,
                matches, *, year=None, month=None, cycle_id=None):
    """Отчёт для одной команды из общего набора данных.

    memberships и matches сгруппированы по ID команды.
    cycles: {ID цикла: (ID команды, название, начало, окончание)}.
    ID тренировок и циклов уникальны в общем наборе.
    """
    # Находим циклы выбранной команды. Дисциплина и название могут совпадать.
    if team_id not in teams:
        raise ValueError('Неизвестная команда')
    team_cycles = {
        cid: (name, start, end)
        for cid, (owner, name, start, end) in cycles.items()
        if owner == team_id
    }
    if cycle_id is not None and cycle_id not in team_cycles:
        raise ValueError('Цикл не принадлежит выбранной команде')

    # Проверяем идентификаторы во всём наборе до отбора данных команды.
    all_training_ids = set()
    team_trainings = []
    team_training_ids = set()
    for training in trainings:
        tid, _, cid, _ = training
        if tid in all_training_ids:
            raise ValueError(f'Повторный ID тренировки: {tid}')
        if cid not in cycles:
            raise ValueError(f'Неизвестный цикл: {cid}')
        all_training_ids.add(tid)
        if cid in team_cycles:
            team_trainings.append(training)
            team_training_ids.add(tid)

    team_attendance = []
    for tid, player in attendance:
        if tid not in all_training_ids:
            raise ValueError(f'Неизвестная тренировка: {tid}')
        if tid in team_training_ids:
            team_attendance.append((tid, player))

    # Передаём данные одной команды существующим функциям расчёта.
    return {
        'attendance': attendance_report(
            memberships.get(team_id, {}), team_trainings, team_attendance,
            team_cycles, year=year, month=month, cycle_id=cycle_id,
        ),
        'matches': match_summary(matches.get(team_id, [])),
    }


def print_attendance(attendance, player_names):
    # Пропуски считаем только среди тренировок, доступных игроку.
    if not attendance:
        print('В составе нет игроков.')
    for player_id, stats in attendance.items():
        name = player_names.get(player_id, f'Игрок №{player_id}')
        total = stats['total']
        if total == 0:
            print(f'{name}: нет тренировок для расчёта посещаемости.')
            continue
        attended = stats['attended']
        missed = total - attended
        print(f'{name}: посетил {attended} из {total}, пропустил {missed}. '
              f'Посещаемость — {stats["percent"]:.1f}%.')


def print_matches(summary):
    if summary['matches'] == 0:
        print('Матчей в сводке нет.')
        return
    print(f'Матчи команды: {summary["matches"]}. Побед: {summary["wins"]}, '
          f'ничьих: {summary["draws"]}, поражений: {summary["losses"]}. '
          f'Доля побед — {summary["win_rate"]:.1f}%.')


def main():
    # Две команды одной дисциплины и один игрок в составах двух команд.
    teams = {1: ('Вектор', 'CS2'), 2: ('Орбита', 'Dota 2'),
             3: ('Импульс', 'Dota 2')}
    player_names = {
        10: 'Антоха', 11: 'Лена', 12: 'Илья',
        20: 'Макс', 21: 'Соня', 22: 'Даня',
        30: 'Миша', 31: 'Вика',
    }
    september_start = date(2026, 9, 1)
    members = {
        1: {10: [(september_start, None)],
            11: [(september_start, date(2026, 9, 14))],
            12: [(date(2026, 9, 29), None)]},
        2: {20: [(date(2026, 9, 16), None)],
            21: [(september_start, None)],
            22: [(september_start, date(2026, 9, 10)),
                 (date(2026, 9, 23), None)]},
        3: {20: [(september_start, None)],
            30: [(september_start, None)],
            31: [(september_start, None)]},
    }
    cycles = {
        cid: (cid, 'Осенний кубок', september_start, date(2026, 10, 31))
        for cid in teams
    }
    trainings = [
        (101, date(2026, 9, 5), 1, 'completed'),
        (102, date(2026, 9, 12), 1, 'completed'),
        (103, date(2026, 9, 19), 1, 'completed'),
        (104, date(2026, 9, 26), 1, 'cancelled'),
        (201, date(2026, 9, 5), 2, 'completed'),
        (202, date(2026, 9, 17), 2, 'completed'),
        (203, date(2026, 9, 24), 2, 'completed'),
        (204, date(2026, 10, 8), 2, 'completed'),
        (205, date(2026, 10, 22), 2, 'planned'),
        (301, date(2026, 9, 17), 3, 'completed'),
        (302, date(2026, 9, 25), 3, 'completed'),
    ]
    attendance = [
        (101, 10), (101, 11), (102, 11), (103, 10),
        (201, 21), (201, 22), (202, 20), (202, 21),
        (203, 21), (204, 20), (204, 21), (204, 22),
        (301, 30), (302, 30), (302, 31),
    ]
    matches = {
        1: [(2, 0), (1, 2), (2, 1)],
        2: [(0, 2), (2, 1), (1, 1), (2, 0)],
        3: [(1, 1), (0, 2), (2, 0)],
    }

    # Сравниваем месячные отчёты. Сводка матчей охватывает все
    # переданные матчи команды, поскольку в примере у них нет дат.
    for team_id, (name, discipline) in teams.items():
        report = team_report(
            team_id, teams, members, cycles, trainings, attendance, matches,
            year=2026, month=9,
        )
        print(f'\n{name} ({discipline}) — сентябрь 2026')
        print_attendance(report['attendance'], player_names)
        print_matches(report['matches'])

    print('\nОрбита (Dota 2) — цикл «Осенний кубок»')
    report = team_report(
        2, teams, members, cycles, trainings, attendance, matches, cycle_id=2,
    )
    print_attendance(report['attendance'], player_names)
    print_matches(report['matches'])


if __name__ == '__main__':
    main()
