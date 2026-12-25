package repository;

import model.Employee;
import model.EmployeeShort;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ObservableEmployeeRepository implements QueryableEmployeeRepository {
    private static final System.Logger LOGGER =
            System.getLogger(ObservableEmployeeRepository.class.getName());

    private final EmployeeRepository repository;
    private final CopyOnWriteArrayList<EmployeeRepositoryListener> listeners =
            new CopyOnWriteArrayList<>();

    public ObservableEmployeeRepository(EmployeeRepository repository) {
        this.repository = Objects.requireNonNull(repository, "Репозиторий обязателен.");
    }

    public void addListener(EmployeeRepositoryListener listener) {
        listeners.addIfAbsent(Objects.requireNonNull(listener, "Наблюдатель обязателен."));
    }

    public void removeListener(EmployeeRepositoryListener listener) {
        listeners.remove(listener);
    }

    @Override
    public synchronized Optional<Employee> getById(long employeeId) {
        return repository.getById(employeeId);
    }

    @Override
    public synchronized List<EmployeeShort> getKNShortList(int k, int n) {
        return repository.getKNShortList(k, n);
    }

    @Override
    public synchronized List<EmployeeShort> getKNShortList(int k, int n, EmployeeQuery query) {
        Objects.requireNonNull(query, "Параметры выборки обязательны.");
        if (repository instanceof QueryableEmployeeRepository queryable) {
            return queryable.getKNShortList(k, n, query);
        }
        requireUnfilteredQuery(query);
        return repository.getKNShortList(k, n);
    }

    @Override
    public synchronized long getCount() {
        return repository.getCount();
    }

    @Override
    public synchronized long getCount(EmployeeQuery query) {
        Objects.requireNonNull(query, "Параметры выборки обязательны.");
        if (repository instanceof QueryableEmployeeRepository queryable) {
            return queryable.getCount(query);
        }
        requireUnfilteredQuery(query);
        return repository.getCount();
    }

    @Override
    public synchronized Employee add(Employee employee) {
        Employee added = repository.add(employee);
        notifyListeners();
        return added;
    }

    @Override
    public synchronized Employee replaceById(long employeeId, Employee employee) {
        Employee replaced = repository.replaceById(employeeId, employee);
        notifyListeners();
        return replaced;
    }

    @Override
    public synchronized void deleteById(long employeeId) {
        repository.deleteById(employeeId);
        notifyListeners();
    }

    private void notifyListeners() {
        for (EmployeeRepositoryListener listener : listeners) {
            try {
                listener.onEmployeesChanged();
            } catch (RuntimeException exception) {
                LOGGER.log(System.Logger.Level.WARNING, "Ошибка наблюдателя.", exception);
            }
        }
    }

    private static void requireUnfilteredQuery(EmployeeQuery query) {
        if (!query.equals(EmployeeQuery.all())) {
            throw new IllegalStateException("Репозиторий не поддерживает параметры выборки.");
        }
    }
}
