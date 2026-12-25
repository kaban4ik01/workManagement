package controller;

import model.Employee;

import repository.ObservableEmployeeRepository;

import view.EmployeeFormFrame;

import java.util.concurrent.ExecutionException;

import javax.swing.SwingWorker;

public final class AddEmployeeController extends BaseEmployeeFormController {
    private boolean opened;
    private boolean closed;
    private boolean saving;

    public AddEmployeeController(ObservableEmployeeRepository repository, EmployeeFormFrame view) {
        super(repository, view);
        view.setOnSave(this::save);
        view.setOnClose(this::close);
    }

    @Override
    public void open() {
        if (opened || closed) {
            return;
        }
        opened = true;
        view.setTitle("Добавление сотрудника");
        view.setSaveButtonText("Добавить");
        view.setFields(new String[] {"", "", "", "", "", ""});
        view.setLoading(false);
        view.setVisible(true);
    }

    @Override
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
}
