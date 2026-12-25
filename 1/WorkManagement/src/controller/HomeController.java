package controller;

import model.EmployeeShort;

import repository.EmployeeQuery;
import repository.EmployeeRepositoryListener;
import repository.ObservableEmployeeRepository;

import view.DetailFrame;
import view.EmployeeFormFrame;
import view.HomeFrame;

import java.math.BigDecimal;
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
    private DeleteEmployeeController deleteController;
    private EmployeeQuery query = EmployeeQuery.all();
    private EmployeeQuery displayedQuery = EmployeeQuery.all();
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
        view.setOnDelete(this::deleteSelectedEmployee);
        view.setOnOpen(this::openSelectedEmployee);
        view.setOnSelectionChanged(this::updateActions);
        view.setOnPreviousPage(() -> loadPage(currentPage - 1));
        view.setOnNextPage(() -> loadPage(currentPage + 1));
        view.setOnApplyFilter(this::applyFilter);
        view.setOnResetFilter(this::resetFilter);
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
        if (closed || deleteController != null) {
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
        EmployeeQuery requestedQuery = query;
        view.setSummary("Загрузка…");
        updateActions();
        worker =
                new SwingWorker<>() {
                    @Override
                    protected Page doInBackground() {
                        long count = repository.getCount(requestedQuery);
                        long pages = count == 0 ? 1 : (count - 1) / PAGE_SIZE + 1;
                        int page = (int) Math.max(1, Math.min(requestedPage, pages));
                        return new Page(
                                page,
                                pages,
                                count,
                                repository.getKNShortList(page, PAGE_SIZE, requestedQuery),
                                requestedQuery);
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
                            query = displayedQuery;
                            view.showError(
                                    "Не удалось загрузить список сотрудников.\n"
                                            + exception.getCause().getMessage());
                        } finally {
                            loading = false;
                            view.setSummary(summaryText());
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
        displayedQuery = page.query();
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
        boolean available = !closed && !loading && deleteController == null;
        boolean selectedEmployee = available && selected >= 0 && selected < rows.size();
        view.setAddEnabled(available);
        view.setOpenEnabled(selectedEmployee);
        view.setEditEnabled(selectedEmployee);
        view.setDeleteEnabled(selectedEmployee);
        view.setFilterEnabled(
                !closed
                        && deleteController == null
                        && addController == null
                        && editController == null);
        view.setNavigationEnabled(
                available && currentPage > 1, available && currentPage < totalPages);
    }

    private void applyFilter() {
        if (closed || deleteController != null || addController != null || editController != null) {
            return;
        }
        try {
            query =
                    new EmployeeQuery(
                            view.getLastNameFilter(),
                            readSalaryBound(view.getMinSalaryFilter()),
                            readSalaryBound(view.getMaxSalaryFilter()),
                            query.sort());
        } catch (IllegalArgumentException exception) {
            view.showError(exception.getMessage());
            return;
        }
        loadPage(1);
    }

    private void resetFilter() {
        if (closed || deleteController != null || addController != null || editController != null) {
            return;
        }
        view.clearFilterFields();
        query = new EmployeeQuery("", null, null, query.sort());
        loadPage(1);
    }

    private String summaryText() {
        boolean filtered =
                !displayedQuery.lastName().isEmpty()
                        || displayedQuery.minSalary() != null
                        || displayedQuery.maxSalary() != null;
        return (filtered ? "Найдено: " : "Всего: ") + totalCount;
    }

    private static BigDecimal readSalaryBound(String text) {
        String value = text.strip();
        if (value.isEmpty()) {
            return null;
        }
        if (!value.matches("[0-9]+(?:[.,][0-9]+)?")) {
            throw new IllegalArgumentException(
                    "Граница оклада должна быть неотрицательным числом, например 30000 или"
                            + " 30000,50.");
        }
        return new BigDecimal(value.replace(',', '.'));
    }

    private void addEmployee() {
        if (closed
                || loading
                || addController != null
                || editController != null
                || deleteController != null) {
            return;
        }
        addController = new AddEmployeeController(repository, new EmployeeFormFrame(view));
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
                || deleteController != null
                || selected < 0
                || selected >= rows.size()) {
            return;
        }
        long employeeId = rows.get(selected).getEmployeeId();
        editController =
                new EditEmployeeController(repository, new EmployeeFormFrame(view), employeeId);
        try {
            editController.open();
        } finally {
            editController = null;
            loadPage(currentPage);
        }
    }

    private void openSelectedEmployee() {
        int selected = view.getSelectedRow();
        if (closed
                || loading
                || deleteController != null
                || selected < 0
                || selected >= rows.size()) {
            return;
        }
        if (detailController != null) {
            detailController.close();
        }
        long employeeId = rows.get(selected).getEmployeeId();
        detailController = new DetailController(repository, new DetailFrame(view), employeeId);
        detailController.open();
    }

    private void deleteSelectedEmployee() {
        int selected = view.getSelectedRow();
        if (closed
                || loading
                || addController != null
                || editController != null
                || deleteController != null
                || selected < 0
                || selected >= rows.size()) {
            return;
        }
        EmployeeShort employee = rows.get(selected);
        deleteController =
                new DeleteEmployeeController(
                        repository,
                        view,
                        () -> {
                            deleteController = null;
                            view.setDeleting(false);
                            loadPage(currentPage);
                        });
        updateActions();
        deleteController.delete(employee);
    }

    private record Page(
            int number,
            long totalPages,
            long totalCount,
            List<EmployeeShort> rows,
            EmployeeQuery query) {
        private Page {
            rows = List.copyOf(rows);
        }
    }
}
