PRAGMA foreign_keys = ON;
BEGIN; 

CREATE TABLE teams ( 
    id INTEGER PRIMARY KEY, 
    name TEXT NOT NULL CHECK (trim(name) <> ''), 
    discipline TEXT NOT NULL CHECK (trim(discipline) <> '') 
) STRICT; 

CREATE TABLE players ( 
    id INTEGER PRIMARY KEY,
    nickname TEXT NOT NULL CHECK (trim(nickname) <> '') 
) STRICT; 

CREATE TABLE memberships ( 
    team_id INTEGER NOT NULL REFERENCES teams(id),
    player_id INTEGER NOT NULL REFERENCES players(id),
    joined_on TEXT NOT NULL, 
    left_on TEXT, 
    PRIMARY KEY (team_id, player_id, joined_on), 
    CHECK (length(joined_on) = 10 AND date(joined_on, '+0 days') IS joined_on), 
    CHECK (left_on IS NULL OR (length(left_on) = 10 AND date(left_on, '+0 days') IS left_on)), 
    CHECK (left_on IS NULL OR left_on >= joined_on) 
) STRICT; 

CREATE TABLE training_cycles ( 
    id INTEGER PRIMARY KEY, 
    team_id INTEGER NOT NULL REFERENCES teams(id),
    name TEXT NOT NULL CHECK (trim(name) <> ''), 
    start_date TEXT NOT NULL, 
    end_date TEXT NOT NULL, 
    CHECK (length(start_date) = 10 AND date(start_date, '+0 days') IS start_date), 
    CHECK (length(end_date) = 10 AND date(end_date, '+0 days') IS end_date), 
    CHECK (end_date >= start_date)
) STRICT; 

CREATE TABLE trainings ( 
    id INTEGER PRIMARY KEY,
    cycle_id INTEGER NOT NULL REFERENCES training_cycles(id), 
    training_date TEXT NOT NULL, 
    status TEXT NOT NULL DEFAULT 'PLANNED', 
    CHECK (length(training_date) = 10 AND date(training_date, '+0 days') IS training_date), 
    CHECK (status IN ('PLANNED', 'COMPLETED', 'CANCELLED')) 
) STRICT; 

CREATE TABLE attendance_marks ( 
    training_id INTEGER NOT NULL REFERENCES trainings(id), 
    player_id INTEGER NOT NULL REFERENCES players(id), 
    PRIMARY KEY (training_id, player_id)
) STRICT; 

CREATE INDEX idx_cycles_team ON training_cycles(team_id); 
CREATE INDEX idx_trainings_cycle_date ON trainings(cycle_id, training_date); 
COMMIT; 