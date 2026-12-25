package repository;

import mapper.EmployeeMapper;

import model.Employee;
import model.EmployeeShort;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public final class EmployeeFileDecorator implements QueryableEmployeeRepository {
    private final EmployeeRepFile repository;
    private EmployeeQuery query = EmployeeQuery.all();

    public EmployeeFileDecorator(EmployeeRepFile repository) {
        this.repository = Objects.requireNonNull(repository, "Файловый репозиторий обязателен.");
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
        if (k < 1 || n < 1) {
            throw new IllegalArgumentException(
                    "Номер страницы и размер страницы должны быть больше нуля.");
        }
        return filtered(query)
                .sorted(sortOrder(query.sort()))
                .skip((long) (k - 1) * n)
                .limit(n)
                .map(EmployeeMapper::toShort)
                .toList();
    }

    @Override
    public long getCount() {
        return getCount(query);
    }

    @Override
    public long getCount(EmployeeQuery query) {
        return filtered(query).count();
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

    private Stream<Employee> filtered(EmployeeQuery query) {
        Objects.requireNonNull(query, "Параметры выборки обязательны.");
        String lastName = query.lastName().toLowerCase(Locale.ROOT);
        return repository.getAll().stream()
                .filter(
                        employee ->
                                employee.getLastName().toLowerCase(Locale.ROOT).contains(lastName))
                .filter(
                        employee ->
                                query.minSalary() == null
                                        || employee.getSalary() != null
                                                && employee.getSalary().compareTo(query.minSalary())
                                                        >= 0)
                .filter(
                        employee ->
                                query.maxSalary() == null
                                        || employee.getSalary() != null
                                                && employee.getSalary().compareTo(query.maxSalary())
                                                        <= 0);
    }

    private static Comparator<Employee> sortOrder(EmployeeQuery.Sort sort) {
        Comparator<Employee> order =
                switch (sort) {
                    case ID_ASC -> Comparator.comparingLong(Employee::getEmployeeId);
                    case ID_DESC -> Comparator.comparingLong(Employee::getEmployeeId).reversed();
                    case LAST_NAME_ASC -> Comparator.comparing(Employee::getLastName);
                    case LAST_NAME_DESC ->
                            Comparator.comparing(Employee::getLastName, Comparator.reverseOrder());
                    case SALARY_ASC ->
                            Comparator.comparing(
                                    Employee::getSalary,
                                    Comparator.nullsLast(Comparator.naturalOrder()));
                    case SALARY_DESC ->
                            Comparator.comparing(
                                    Employee::getSalary,
                                    Comparator.nullsLast(Comparator.reverseOrder()));
                };
        return order.thenComparingLong(Employee::getEmployeeId);
    }
}
