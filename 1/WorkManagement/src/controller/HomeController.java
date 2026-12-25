package controller;

import model.EmployeeShort;

import repository.EmployeeRepositoryListener;
import repository.ObservableEmployeeRepository;

import view.AddEmployeeFrame;
import view.DetailFrame;
import view.EditEmployeeFrame;
import view.HomeFrame;

import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public final class HomeController implements EmployeeRepositoryListener {
    private static final int PAGE_SIZE = 20;

    private final ObservableEmployeeRepository repository;
    private final HomeFrame view;
    private List<EmployeeShort> rows = List.of();
    private SwingWorker<Page, Void> worker;
    private DetailController detailController;
    private AddEmployeeController addController;
    private EditEmployeeController editController;
    private int currentPage = 1;
    private long totalPages = 1;
    private long totalCount;
    private boolean loading;
    private boolean opened;
    private boolean closed;

    public HomeController(ObservableEmployeeRepository repository, HomeFrame view) {
        this.repository = repository;
        this.view = view;
        view.setOnAdd(this::addEmployee);
        view.setOnEdit(this::editSelectedEmployee);
        view.setOnOpen(this::openSelectedEmployee);
        view.setOnSelectionChanged(this::updateActions);
        view.setOnPreviousPage(() -> loadPage(currentPage - 1));
        view.setOnNextPage(() -> loadPage(currentPage + 1));
        view.setOnClose(this::close);
    }

    public void open() {
        if (opened || closed) {
            return;
        }
        opened = true;
        repository.addListener(this);
        view.setVisible(true);
        loadPage(currentPage);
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
        if (detailController != null) {
            detailController.close();
        }
        if (addController != null) {
            addController.close();
        }
        if (editController != null) {
            editController.close();
        }
        view.dispose();
    }

    @Override
    public void onEmployeesChanged() {
        if (SwingUtilities.isEventDispatchThread()) {
            loadPage(currentPage);
        } else {
            SwingUtilities.invokeLater(() -> loadPage(currentPage));
        }
    }

    private void loadPage(int requestedPage) {
        if (closed) {
            return;
        }
        if (worker != null) {
            worker.cancel(true);
        }
        loading = true;
        view.setSummary("Загрузка…");
        updateActions();
        worker =
                new SwingWorker<>() {
                    @Override
                    protected Page doInBackground() {
                        long count = repository.getCount();
                        long pages = count == 0 ? 1 : (count - 1) / PAGE_SIZE + 1;
                        int page = (int) Math.max(1, Math.min(requestedPage, pages));
                        return new Page(
                                page, pages, count, repository.getKNShortList(page, PAGE_SIZE));
                    }

                    @Override
                    protected void done() {
                        if (isCancelled() || closed || worker != this) {
                            return;
                        }
                        try {
                            showPage(get());
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                        } catch (ExecutionException exception) {
                            view.showError(
                                    "Не удалось загрузить список сотрудников.\n"
                                            + exception.getCause().getMessage());
                        } finally {
                            loading = false;
                            view.setSummary("Всего: " + totalCount);
                            updateActions();
                        }
                    }
                };
        worker.execute();
    }

    private void showPage(Page page) {
        currentPage = page.number();
        totalPages = page.totalPages();
        totalCount = page.totalCount();
        rows = page.rows();
        Object[][] tableRows = new Object[rows.size()][3];
        for (int index = 0; index < rows.size(); index++) {
            EmployeeShort employee = rows.get(index);
            tableRows[index] =
                    new Object[] {
                        employee.getEmployeeId(), employee.getShortName(), employee.getPhone()
                    };
        }
        view.setRows(tableRows);
        view.setPageLabel("Страница " + currentPage + " из " + totalPages);
    }

    private void updateActions() {
        int selected = view.getSelectedRow();
        view.setAddEnabled(!loading);
        view.setOpenEnabled(!loading && selected >= 0 && selected < rows.size());
        view.setEditEnabled(!loading && selected >= 0 && selected < rows.size());
        view.setNavigationEnabled(
                !loading && currentPage > 1, !loading && currentPage < totalPages);
    }

    private void addEmployee() {
        if (closed || loading || addController != null || editController != null) {
            return;
        }
        addController = new AddEmployeeController(repository, new AddEmployeeFrame(view));
        try {
            addController.open();
        } finally {
            addController = null;
            loadPage(currentPage);
        }
    }

    private void editSelectedEmployee() {
        int selected = view.getSelectedRow();
        if (closed
                || loading
                || addController != null
                || editController != null
                || selected < 0
                || selected >= rows.size()) {
            return;
        }
        long employeeId = rows.get(selected).getEmployeeId();
        editController =
                new EditEmployeeController(repository, new EditEmployeeFrame(view), employeeId);
        try {
            editController.open();
        } finally {
            editController = null;
            loadPage(currentPage);
        }
    }

    private void openSelectedEmployee() {
        int selected = view.getSelectedRow();
        if (loading || selected < 0 || selected >= rows.size()) {
            return;
        }
        if (detailController != null) {
            detailController.close();
        }
        long employeeId = rows.get(selected).getEmployeeId();
        detailController = new DetailController(repository, new DetailFrame(view), employeeId);
        detailController.open();
    }

    private record Page(int number, long totalPages, long totalCount, List<EmployeeShort> rows) {
        private Page {
            rows = List.copyOf(rows);
        }
    }
}
