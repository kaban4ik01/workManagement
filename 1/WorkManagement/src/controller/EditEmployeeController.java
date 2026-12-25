package controller;

import model.Employee;

import repository.ObservableEmployeeRepository;

import view.EmployeeFormFrame;

import java.util.Optional;
import java.util.concurrent.ExecutionException;

import javax.swing.SwingWorker;

public final class EditEmployeeController extends BaseEmployeeFormController {
    private final long employeeId;
    private SwingWorker<Optional<Employee>, Void> loader;
    private boolean opened;
    private boolean closed;
    private boolean loading;
    private boolean saving;

    public EditEmployeeController(
            ObservableEmployeeRepository repository, EmployeeFormFrame view, long employeeId) {
        super(repository, view);
        this.employeeId = employeeId;
        view.setTitle("Редактирование сотрудника №" + employeeId);
        view.setSaveButtonText("Сохранить");
        view.setOnSave(this::save);
        view.setOnClose(this::close);
    }

    @Override
    public void open() {
        if (opened || closed) {
            return;
        }
        opened = true;
        loadEmployee();
        view.setVisible(true);
    }

    @Override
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
            employee.setEmployeeId(employeeId);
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
}
