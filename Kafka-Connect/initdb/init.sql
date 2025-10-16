CREATE TABLE students
(
    id         SERIAL PRIMARY KEY,
    name       VARCHAR(100),
    email      VARCHAR(150),
    major      VARCHAR(100),
    gpa        NUMERIC(3, 2),
    created_at TIMESTAMP DEFAULT NOW()
);

INSERT INTO students (name, email, major, gpa)
VALUES ('Alice Johnson', 'alice@example.com', 'Computer Science', 3.8),
       ('Bob Smith', 'bob@example.com', 'Mathematics', 3.6);
