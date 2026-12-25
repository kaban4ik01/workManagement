package controller;

import model.Employee;

import repository.ObservableEmployeeRepository;

import view.EmployeeFormFrame;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class BaseEmployeeFormController {
    protected final ObservableEmployeeRepository repository;
    protected final EmployeeFormFrame view;

    protected BaseEmployeeFormController(
            ObservableEmployeeRepository repository, EmployeeFormFrame view) {
        this.repository = Objects.requireNonNull(repository, "Репозиторий обязателен.");
        this.view = Objects.requireNonNull(view, "Окно обязательно.");
    }

    public abstract void open();

    public abstract void close();

    protected final Employee readEmployee() {
        String patronymic = view.getPatronymic().strip();
        return new Employee(
                view.getLastName().strip(),
                view.getFirstName().strip(),
                patronymic.isEmpty() ? null : patronymic,
                view.getPhone().strip(),
                view.getEmail().strip(),
                readSalary(view.getSalary().strip()));
    }

    private static BigDecimal readSalary(String value) {
        if (value.isEmpty()) {
            return null;
        }
        if (!value.matches("[0-9]+(?:[.,][0-9]+)?")) {
            throw new IllegalArgumentException(
                    "Оклад должен быть положительным числом, например 50000 или 50000,50.");
        }
        return new BigDecimal(value.replace(',', '.'));
    }
}
