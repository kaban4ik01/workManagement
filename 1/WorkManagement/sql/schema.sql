CREATE TABLE employees (
    employee_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY CHECK (employee_id > 0),
    last_name TEXT NOT NULL CHECK (last_name ~ '[^[:space:]]'),
    first_name TEXT NOT NULL CHECK (first_name ~ '[^[:space:]]'),
    patronymic TEXT CHECK (patronymic IS NULL OR patronymic = '' OR patronymic ~ '[^[:space:]]'),
    phone TEXT NOT NULL CHECK (phone ~ '^\+7[0-9]{10}$'),
    email TEXT NOT NULL CHECK (email ~ '^[^[:space:]@]+@[^[:space:]@.]+(\.[^[:space:]@.]+)+$'),
    salary NUMERIC CHECK (salary IS NULL OR (salary > 0 AND salary < 'Infinity'::NUMERIC
        AND salary = ROUND(salary, 2)))
);
