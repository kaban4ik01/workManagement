package repository;

import model.Employee;
import model.EmployeeShort;

import serializer.EmployeeSerializer;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

public final class PersistentEmployeeFileRepository implements QueryableEmployeeRepository {
    private final EmployeeSerializer serializer;
    private EmployeeFileDecorator repository;

    public PersistentEmployeeFileRepository(EmployeeSerializer serializer) throws IOException {
        this.serializer = Objects.requireNonNull(serializer, "Сериализатор обязателен.");
        repository = new EmployeeFileDecorator(readFile());
    }

    @Override
    public Optional<Employee> getById(long employeeId) {
        return repository.getById(employeeId);
    }

    @Override
    public List<EmployeeShort> getKNShortList(int k, int n) {
        return repository.getKNShortList(k, n);
    }

    @Override
    public List<EmployeeShort> getKNShortList(int k, int n, EmployeeQuery query) {
        return repository.getKNShortList(k, n, query);
    }

    @Override
    public long getCount() {
        return repository.getCount();
    }

    @Override
    public long getCount(EmployeeQuery query) {
        return repository.getCount(query);
    }

    @Override
    public Employee add(Employee employee) {
        return save(file -> file.add(employee));
    }

    @Override
    public Employee replaceById(long employeeId, Employee employee) {
        return save(file -> file.replaceById(employeeId, employee));
    }

    @Override
    public void deleteById(long employeeId) {
        save(
                file -> {
                    file.deleteById(employeeId);
                    return null;
                });
    }

    private EmployeeRepFile readFile() throws IOException {
        EmployeeRepFile file = new EmployeeRepFile(serializer);
        file.readAll();
        return file;
    }

    private <T> T save(Function<EmployeeRepFile, T> operation) {
        try {
            EmployeeRepFile pending = readFile();
            T result = operation.apply(pending);
            pending.writeAll();
            EmployeeFileDecorator saved = new EmployeeFileDecorator(pending);
            saved.setQuery(repository.getQuery());
            repository = saved;
            return result;
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Не удалось сохранить данные в файл. " + exception.getMessage(), exception);
        }
    }
}
