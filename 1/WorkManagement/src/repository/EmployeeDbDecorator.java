package repository;

import model.Employee;
import model.EmployeeShort;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class EmployeeDbDecorator implements QueryableEmployeeRepository {
    private final EmployeeDbAdapter repository;
    private EmployeeQuery query = EmployeeQuery.all();

    public EmployeeDbDecorator(EmployeeDbAdapter repository) {
        this.repository = Objects.requireNonNull(repository, "Адаптер БД обязателен.");
    }

    public EmployeeQuery getQuery() {
        return query;
    }

    public void setQuery(EmployeeQuery query) {
        this.query = Objects.requireNonNull(query, "Параметры выборки обязательны.");
    }

    @Override
    public Optional<Employee> getById(long employeeId) {
        return repository.getById(employeeId);
    }

    @Override
    public List<EmployeeShort> getKNShortList(int k, int n) {
        return getKNShortList(k, n, query);
    }

    @Override
    public List<EmployeeShort> getKNShortList(int k, int n, EmployeeQuery query) {
        return repository.getKNShortList(k, n, query);
    }

    @Override
    public long getCount() {
        return getCount(query);
    }

    @Override
    public long getCount(EmployeeQuery query) {
        return repository.getCount(query);
    }

    @Override
    public Employee add(Employee employee) {
        return repository.add(employee);
    }

    @Override
    public Employee replaceById(long employeeId, Employee employee) {
        return repository.replaceById(employeeId, employee);
    }

    @Override
    public void deleteById(long employeeId) {
        repository.deleteById(employeeId);
    }
}
