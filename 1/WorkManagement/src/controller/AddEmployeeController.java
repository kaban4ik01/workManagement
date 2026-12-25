package controller;

import model.Employee;

import repository.ObservableEmployeeRepository;

import view.AddEmployeeFrame;

import java.math.BigDecimal;
import java.util.concurrent.ExecutionException;

import javax.swing.SwingWorker;

public final class AddEmployeeController {
    private final ObservableEmployeeRepository repository;
    private final AddEmployeeFrame view;
    private boolean opened;
    private boolean closed;
    private boolean saving;

    public AddEmployeeController(ObservableEmployeeRepository repository, AddEmployeeFrame view) {
        this.repository = repository;
        this.view = view;
        view.setOnSave(this::save);
        view.setOnClose(this::close);
    }

    public void open() {
        if (opened || closed) {
            return;
        }
        opened = true;
        view.setVisible(true);
    }

    public void close() {
        if (closed || saving) {
            return;
        }
        closed = true;
        view.dispose();
    }

    private void save() {
        if (closed || saving) {
            return;
        }
        Employee employee;
        try {
            employee = readEmployee();
        } catch (IllegalArgumentException exception) {
            view.showError(exception.getMessage());
            return;
        }
        saving = true;
        view.setSaving(true);
        new SwingWorker<Employee, Void>() {
            @Override
            protected Employee doInBackground() {
                return repository.add(employee);
            }

            @Override
            protected void done() {
                saving = false;
                view.setSaving(false);
                if (!view.isDisplayable()) {
                    closed = true;
                    return;
                }
                try {
                    get();
                    close();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    view.showError("Ожидание результата сохранения было прервано.");
                } catch (ExecutionException exception) {
                    view.showError(
                            "Не удалось добавить сотрудника.\n"
                                    + exception.getCause().getMessage());
                }
            }
        }.execute();
    }

    private Employee readEmployee() {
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
