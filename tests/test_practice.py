"""Проверки расчётов Python, консольного запуска Java и ограничений SQLite."""

import sqlite3
import subprocess
import sys
import unittest
from datetime import date
from pathlib import Path
from tempfile import TemporaryDirectory

PROJECT = Path(__file__).resolve().parents[1]
# Добавляем корень проекта для прямого запуска файла тестов.
sys.path.insert(0, str(PROJECT))
from python.club import team_report


class PythonAttendanceTests(unittest.TestCase):
    def setUp(self):
        # У одного игрока два периода в «Орбите» и непрерывное участие в «Импульсе».
        self.teams = {1: ("Орбита", "Dota 2"), 2: ("Импульс", "Dota 2")}
        self.memberships = {
            1: {20: [(date(2026, 9, 10), date(2026, 9, 15)), (date(2026, 9, 23), None)]},
            2: {20: [(date(2026, 9, 1), None)]},
        }
        self.cycles = {
            team: (team, "Осенний кубок", date(2026, 9, 1), date(2026, 10, 31))
            for team in self.teams
        }
        self.trainings = [
            (101, date(2026, 9, 5), 1, "completed"),   # До вступления.
            (102, date(2026, 9, 10), 1, "completed"),  # День вступления.
            (103, date(2026, 9, 15), 1, "completed"),  # День выхода.
            (104, date(2026, 9, 17), 1, "completed"),  # Между периодами.
            (105, date(2026, 9, 23), 1, "completed"),  # День возвращения.
            (106, date(2026, 9, 25), 1, "cancelled"),
            (107, date(2026, 9, 26), 1, "planned"),
            (108, date(2026, 10, 8), 1, "completed"),
            (201, date(2026, 9, 23), 2, "completed"),
        ]
        self.marks = [(102, 20), (105, 20), (108, 20)]

    def attendance(self, team_id=1, **period):
        report = team_report(
            team_id, self.teams, self.memberships, self.cycles,
            self.trainings, self.marks, {}, **period,
        )
        return report["attendance"][20]

    def test_membership_boundaries_and_missing_mark(self):
        # В сентябре учитываются 10, 15 и 23 числа. Отметки есть на 10 и 23.
        stats = self.attendance(year=2026, month=9)
        self.assertEqual((stats["attended"], stats["total"]), (2, 3))
        self.assertAlmostEqual(stats["percent"], 200 / 3)

    def test_cycle_includes_october(self):
        self.assertEqual(
            self.attendance(cycle_id=1), {"attended": 3, "total": 4, "percent": 75.0},
        )

    def test_same_player_in_other_team(self):
        self.assertEqual(
            self.attendance(2, year=2026, month=9),
            {"attended": 0, "total": 1, "percent": 0.0},
        )

    def test_empty_month(self):
        self.assertEqual(
            self.attendance(year=2026, month=11),
            {"attended": 0, "total": 0, "percent": None},
        )

    def test_foreign_cycle_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "Цикл не принадлежит"):
            self.attendance(cycle_id=2)

    def test_duplicate_mark_is_counted_once(self):
        self.marks.append((102, 20))
        self.assertEqual(self.attendance(year=2026, month=9)["attended"], 2)

    def test_marks_on_ineligible_trainings_are_rejected(self):
        for training_id in (104, 106, 107):
            with self.subTest(training_id=training_id):
                self.marks.append((training_id, 20))
                try:
                    with self.assertRaisesRegex(ValueError, "Отметка вне участия"):
                        self.attendance(year=2026, month=9)
                finally:
                    self.marks.pop()

    def test_mark_for_unknown_training_is_rejected(self):
        self.marks.append((999, 20))
        with self.assertRaisesRegex(ValueError, "Неизвестная тренировка"):
            self.attendance(year=2026, month=9)

    def test_training_with_unknown_cycle_is_rejected(self):
        self.trainings.append((999, date(2026, 9, 23), 999, "completed"))
        with self.assertRaisesRegex(ValueError, "Неизвестный цикл"):
            self.attendance(year=2026, month=9)

    def test_duplicate_training_id_across_teams_is_rejected(self):
        self.trainings.append((102, date(2026, 9, 23), 2, "completed"))
        with self.assertRaisesRegex(ValueError, "Повторный ID тренировки"):
            self.attendance(year=2026, month=9)


class SQLiteSchemaTests(unittest.TestCase):
    def setUp(self):
        # Поднимаем настоящую схему в отдельной базе, которая исчезнет после теста.
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        schema = (PROJECT / "database" / "schema.sql").read_text(encoding="utf-8")
        self.db.executescript(schema)
        self.db.executescript("""
            INSERT INTO teams VALUES (1, 'Орбита', 'Dota 2');
            INSERT INTO players VALUES (20, 'Макс');
            INSERT INTO memberships VALUES (1, 20, '2026-09-10', '2026-09-15');
            INSERT INTO training_cycles VALUES
                (1, 1, 'Осенний кубок', '2026-09-01', '2026-10-31');
            INSERT INTO trainings VALUES (101, 1, '2026-09-10', 'COMPLETED');
            INSERT INTO attendance_marks VALUES (101, 20);
        """)

    def test_foreign_key_rejects_unknown_training(self):
        with self.assertRaisesRegex(sqlite3.IntegrityError, "FOREIGN KEY"):
            self.db.execute("INSERT INTO attendance_marks VALUES (999, 20)")

    def test_duplicate_attendance_mark_is_rejected(self):
        with self.assertRaisesRegex(sqlite3.IntegrityError, "UNIQUE"):
            self.db.execute("INSERT INTO attendance_marks VALUES (101, 20)")

    def test_invalid_date_and_status_are_rejected(self):
        for day, status in (("2026-09-31", "COMPLETED"), ("2026-09-12", "UNKNOWN")):
            with self.subTest(day=day, status=status):
                with self.assertRaisesRegex(sqlite3.IntegrityError, "CHECK"):
                    self.db.execute("INSERT INTO trainings VALUES (102, 1, ?, ?)", (day, status))

    def test_returning_player_keeps_both_membership_periods(self):
        self.db.execute("INSERT INTO memberships VALUES (1, 20, '2026-09-23', NULL)")
        periods = self.db.execute(
            "SELECT joined_on, left_on FROM memberships ORDER BY joined_on"
        ).fetchall()
        self.assertEqual(periods, [("2026-09-10", "2026-09-15"), ("2026-09-23", None)])


class JavaConsoleTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        # Компилируем текущие исходники один раз во временную папку.
        build = TemporaryDirectory()
        cls.addClassCleanup(build.cleanup)
        sources = sorted((PROJECT / "java" / "src" / "main" / "java").rglob("*.java"))
        subprocess.run(
            ["javac", "--release", "21", "-encoding", "UTF-8", "-d", build.name,
             *map(str, sources)], check=True,
        )
        cls.java = ["java", "-cp", build.name, "club.app.Main"]

    def run_java(self, *args):
        return subprocess.run([*self.java, *args], capture_output=True, encoding="utf-8")

    def test_demonstration_matches_python_output(self):
        python = subprocess.run(
            [sys.executable, str(PROJECT / "python" / "club.py")],
            capture_output=True, encoding="utf-8", check=True,
        )
        java = self.run_java()
        self.assertEqual(java.returncode, 0, java.stderr)
        self.assertEqual(java.stdout, python.stdout)

    def test_month_and_cycle_have_different_counts(self):
        for args, expected in (
            (("2", "month", "2026-09"), "Соня: посетил 3 из 3"),
            (("2", "cycle", "2"), "Соня: посетил 4 из 4"),
        ):
            with self.subTest(args=args):
                result = self.run_java(*args)
                self.assertEqual(result.returncode, 0, result.stderr)
                self.assertIn(expected, result.stdout)

    def test_empty_month(self):
        result = self.run_java("2", "month", "2026-11")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout.count("нет тренировок для расчёта посещаемости"), 3)

    def test_foreign_cycle_is_rejected(self):
        result = self.run_java("1", "cycle", "2")
        self.assertEqual(result.returncode, 1)
        self.assertIn("Цикл не принадлежит команде", result.stderr)


if __name__ == "__main__":
    unittest.main()
