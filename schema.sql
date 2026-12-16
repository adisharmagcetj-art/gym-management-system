PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS members (
    member_id INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name TEXT NOT NULL,
    phone TEXT,
    membership_plan TEXT,
    trainer TEXT,
    status TEXT NOT NULL DEFAULT 'Active',
    join_date TEXT DEFAULT CURRENT_DATE
);

CREATE TABLE IF NOT EXISTS payments (
    payment_id INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id INTEGER NOT NULL,
    plan_name TEXT NOT NULL,
    amount TEXT NOT NULL,
    payment_method TEXT,
    status TEXT NOT NULL DEFAULT 'Paid',
    payment_date TEXT DEFAULT CURRENT_DATE,
    FOREIGN KEY (member_id) REFERENCES members(member_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS workout_logs (
    log_id INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id INTEGER NOT NULL,
    workout_type TEXT NOT NULL,
    notes TEXT,
    log_date TEXT DEFAULT CURRENT_DATE,
    FOREIGN KEY (member_id) REFERENCES members(member_id) ON DELETE CASCADE
);
