package controller;

import model.EmployeeShort;

import repository.ObservableEmployeeRepository;

import view.HomeFrame;

import java.util.Objects;
import java.util.concurrent.ExecutionException;

import javax.swing.SwingWorker;

public final class DeleteEmployeeController {
    private final ObservableEmployeeRepository repository;
    private final HomeFrame view;
    private final Runnable onFinished;
    private boolean started;

    public DeleteEmployeeController(
            ObservableEmployeeRepository repository, HomeFrame view, Runnable onFinished) {
        this.repository = Objects.requireNonNull(repository, "Репозиторий обязателен.");
        this.view = Objects.requireNonNull(view, "Окно обязательно.");
        this.onFinished = Objects.requireNonNull(onFinished, "Обработчик завершения обязателен.");
    }

    public void delete(EmployeeShort employee) {
        if (started) {
            return;
        }
        started = true;
        long employeeId = employee.getEmployeeId();
        String message =
                "Удалить сотрудника?\n" + employee.getShortName() + " (ID: " + employeeId + ")";
        if (!view.confirmDeletion(message)) {
            onFinished.run();
            return;
        }
        view.setDeleting(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                repository.deleteById(employeeId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException exception) {
                    view.showError(
                            "Не удалось удалить сотрудника.\n" + exception.getCause().getMessage());
                } finally {
                    onFinished.run();
                }
            }
        }.execute();
    }
}
