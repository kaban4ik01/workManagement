package repository;

import model.Employee;
import model.EmployeeShort;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class EmployeeDbAdapter implements QueryableEmployeeRepository {
    private final EmployeeRepDb repository;

    public EmployeeDbAdapter(EmployeeRepDb repository) {
        this.repository = Objects.requireNonNull(repository, "Репозиторий БД обязателен.");
    }

    @Override
    public Optional<Employee> getById(long employeeId) {
        try {
            return repository.getById(employeeId);
        } catch (SQLException exception) {
            throw new IllegalStateException("Ошибка поиска сотрудника в БД.", exception);
        }
    }

    @Override
    public List<EmployeeShort> getKNShortList(int k, int n) {
        return getKNShortList(k, n, EmployeeQuery.all());
    }

    @Override
    public List<EmployeeShort> getKNShortList(int k, int n, EmployeeQuery query) {
        try {
            return repository.getKNShortList(k, n, query);
        } catch (SQLException exception) {
            throw new IllegalStateException("Ошибка чтения страницы сотрудников из БД.", exception);
        }
    }

    @Override
    public Employee add(Employee employee) {
        try {
            return repository.add(employee);
        } catch (SQLException exception) {
            throw new IllegalStateException("Ошибка добавления сотрудника в БД.", exception);
        }
    }

    @Override
    public Employee replaceById(long employeeId, Employee employee) {
        try {
            return repository.replaceById(employeeId, employee);
        } catch (SQLException exception) {
            throw new IllegalStateException("Ошибка замены сотрудника в БД.", exception);
        }
    }

    @Override
    public void deleteById(long employeeId) {
        try {
            repository.deleteById(employeeId);
        } catch (SQLException exception) {
            throw new IllegalStateException("Ошибка удаления сотрудника из БД.", exception);
        }
    }

    @Override
    public long getCount() {
        return getCount(EmployeeQuery.all());
    }

    @Override
    public long getCount(EmployeeQuery query) {
        try {
            return repository.getCount(query);
        } catch (SQLException exception) {
            throw new IllegalStateException("Ошибка подсчёта сотрудников в БД.", exception);
        }
    }
}
