package repository;

import mapper.EmployeeMapper;

import model.Employee;
import model.EmployeeShort;

import serializer.EmployeeSerializer;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class EmployeeRepFile implements EmployeeRepository {
    private EmployeeSerializer serializer;
    private List<Employee> employees = new ArrayList<>();

    public EmployeeRepFile(EmployeeSerializer serializer) {
        setSerializer(serializer);
    }

    public void setSerializer(EmployeeSerializer serializer) {
        this.serializer = Objects.requireNonNull(serializer, "Сериализатор обязателен.");
    }

    public void readAll() throws IOException {
        List<Employee> loaded = new ArrayList<>(serializer.readAll());
        Set<Long> ids = new HashSet<>();
        for (Employee employee : loaded) {
            if (!ids.add(employee.getEmployeeId())) {
                throw new IOException("Повторный ID: " + employee.getEmployeeId());
            }
        }
        employees = loaded;
    }

    public void writeAll() throws IOException {
        serializer.writeAll(employees);
    }

    public List<Employee> getAll() {
        return employees.stream().map(EmployeeMapper::copy).toList();
    }

    @Override
    public Optional<Employee> getById(long employeeId) {
        Employee.validateEmployeeId(employeeId);
        return employees.stream()
                .filter(employee -> employee.getEmployeeId() == employeeId)
                .findFirst()
                .map(EmployeeMapper::copy);
    }

    @Override
    public List<EmployeeShort> getKNShortList(int k, int n) {
        if (k < 1 || n < 1) {
            throw new IllegalArgumentException(
                    "Номер страницы и размер страницы должны быть больше нуля.");
        }
        return employees.stream()
                .skip((long) (k - 1) * n)
                .limit(n)
                .map(EmployeeMapper::toShort)
                .toList();
    }

    public void sortBySalary(boolean ascending) {
        Comparator<BigDecimal> salaryOrder =
                ascending ? Comparator.naturalOrder() : Comparator.reverseOrder();
        employees.sort(
                Comparator.comparing(Employee::getSalary, Comparator.nullsLast(salaryOrder))
                        .thenComparingLong(Employee::getEmployeeId));
    }

    @Override
    public Employee add(Employee employee) {
        long maximum = employees.stream().mapToLong(Employee::getEmployeeId).max().orElse(0);
        long nextId;
        try {
            nextId = Math.addExact(maximum, 1);
        } catch (ArithmeticException exception) {
            throw new IllegalStateException(
                    "Невозможно назначить новый ID: исчерпан диапазон long.", exception);
        }
        Employee stored = EmployeeMapper.copyWithId(employee, nextId);
        employees.add(stored);
        return EmployeeMapper.copy(stored);
    }

    @Override
    public Employee replaceById(long employeeId, Employee employee) {
        Employee.validateEmployeeId(employeeId);
        for (int i = 0; i < employees.size(); i++) {
            if (employees.get(i).getEmployeeId() == employeeId) {
                Employee replacement = EmployeeMapper.copyWithId(employee, employeeId);
                employees.set(i, replacement);
                return EmployeeMapper.copy(replacement);
            }
        }
        throw notFound(employeeId);
    }

    @Override
    public void deleteById(long employeeId) {
        Employee.validateEmployeeId(employeeId);
        if (!employees.removeIf(employee -> employee.getEmployeeId() == employeeId)) {
            throw notFound(employeeId);
        }
    }

    @Override
    public long getCount() {
        return employees.size();
    }

    private static NoSuchElementException notFound(long employeeId) {
        return new NoSuchElementException("Сотрудник с ID " + employeeId + " не найден.");
    }
}
