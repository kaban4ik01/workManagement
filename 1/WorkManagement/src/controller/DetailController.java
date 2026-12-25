package controller;

import model.Employee;

import repository.EmployeeRepositoryListener;
import repository.ObservableEmployeeRepository;

import view.DetailFrame;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public final class DetailController implements EmployeeRepositoryListener {
    private final ObservableEmployeeRepository repository;
    private final DetailFrame view;
    private final long employeeId;
    private SwingWorker<Optional<Employee>, Void> worker;
    private boolean opened;
    private boolean closed;

    public DetailController(
            ObservableEmployeeRepository repository, DetailFrame view, long employeeId) {
        this.repository = repository;
        this.view = view;
        this.employeeId = employeeId;
        view.setTitle("Сотрудник №" + employeeId);
        view.setOnClose(this::close);
    }

    public void open() {
        if (opened || closed) {
            return;
        }
        opened = true;
        repository.addListener(this);
        view.setVisible(true);
        refresh();
    }

    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        repository.removeListener(this);
        if (worker != null) {
            worker.cancel(true);
        }
        view.dispose();
    }

    @Override
    public void onEmployeesChanged() {
        if (SwingUtilities.isEventDispatchThread()) {
            refresh();
        } else {
            SwingUtilities.invokeLater(this::refresh);
        }
    }

    private void refresh() {
        if (closed) {
            return;
        }
        if (worker != null) {
            worker.cancel(true);
        }
        worker =
                new SwingWorker<>() {
                    @Override
                    protected Optional<Employee> doInBackground() {
                        return repository.getById(employeeId);
                    }

                    @Override
                    protected void done() {
                        if (isCancelled() || closed || worker != this) {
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
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                        } catch (ExecutionException exception) {
                            view.showError(
                                    "Не удалось загрузить карточку сотрудника.\n"
                                            + exception.getCause().getMessage());
                            close();
                        }
                    }
                };
        worker.execute();
    }

    private void showEmployee(Employee employee) {
        view.setDetails(
                new String[] {
                    Long.toString(employee.getEmployeeId()),
                    employee.getLastName(),
                    employee.getFirstName(),
                    textOrDash(employee.getPatronymic()),
                    employee.getPhone(),
                    employee.getEmail(),
                    formatSalary(employee.getSalary())
                });
    }

    private static String textOrDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private static String formatSalary(BigDecimal salary) {
        if (salary == null) {
            return "—";
        }
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru-RU"));
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(salary) + " ₽";
    }
}
