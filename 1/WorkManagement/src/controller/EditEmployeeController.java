package controller;

import model.Employee;

import repository.ObservableEmployeeRepository;

import view.EditEmployeeFrame;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

import javax.swing.SwingWorker;

public final class EditEmployeeController {
    private final ObservableEmployeeRepository repository;
    private final EditEmployeeFrame view;
    private final long employeeId;
    private SwingWorker<Optional<Employee>, Void> loader;
    private boolean opened;
    private boolean closed;
    private boolean loading;
    private boolean saving;

    public EditEmployeeController(
            ObservableEmployeeRepository repository, EditEmployeeFrame view, long employeeId) {
        this.repository = repository;
        this.view = view;
        this.employeeId = employeeId;
        view.setTitle("Редактирование сотрудника №" + employeeId);
        view.setOnSave(this::save);
        view.setOnClose(this::close);
    }

    public void open() {
        if (opened || closed) {
            return;
        }
        opened = true;
        loadEmployee();
        view.setVisible(true);
    }

    public void close() {
        if (closed || saving) {
            return;
        }
        closed = true;
        if (loader != null) {
            loader.cancel(true);
        }
        view.dispose();
    }

    private void loadEmployee() {
        loading = true;
        view.setLoading(true);
        loader =
                new SwingWorker<>() {
                    @Override
                    protected Optional<Employee> doInBackground() {
                        return repository.getById(employeeId);
                    }

                    @Override
                    protected void done() {
                        if (isCancelled() || closed) {
                            return;
                        }
                        try {
                            Optional<Employee> employee = get();
                            if (employee.isEmpty()) {
                                view.showError("Сотрудник с ID " + employeeId + " не найден.");
                                close();
                                return;
                            }
                            showEmployee(employee.orElseThrow());
                            loading = false;
                            view.setLoading(false);
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                            view.showError("Загрузка данных сотрудника была прервана.");
                            close();
                        } catch (ExecutionException exception) {
                            view.showError(
                                    "Не удалось загрузить данные сотрудника.\n"
                                            + exception.getCause().getMessage());
                            close();
                        }
                    }
                };
        loader.execute();
    }

    private void showEmployee(Employee employee) {
        view.setFields(
                new String[] {
                    employee.getLastName(),
                    employee.getFirstName(),
                    employee.getPatronymic() == null ? "" : employee.getPatronymic(),
                    employee.getPhone(),
                    employee.getEmail(),
                    employee.getSalary() == null ? "" : employee.getSalary().toPlainString()
                });
    }

    private void save() {
        if (closed || loading || saving) {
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
                return repository.replaceById(employeeId, employee);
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
                            "Не удалось сохранить изменения сотрудника.\n"
                                    + exception.getCause().getMessage());
                }
            }
        }.execute();
    }

    private Employee readEmployee() {
        String patronymic = view.getPatronymic().strip();
        return new Employee(
                employeeId,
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
