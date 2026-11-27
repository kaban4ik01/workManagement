package repository;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import mapper.EmployeeMapper;
import model.Employee;
import model.EmployeeData;
import model.EmployeeShort;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Один JSON-файл — один список сотрудников. Изменения сохраняются только через writeAll(). */
public final class EmployeeRepJson {
    private final Path file;
    private final Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT)
            .setPrettyPrinting().serializeNulls().create();
    private List<Employee> employees = new ArrayList<>();

    public EmployeeRepJson(Path file) {
        this.file = Objects.requireNonNull(file, "Путь к JSON-файлу обязателен.").toAbsolutePath();
    }

    /** Успешное чтение заменяет список целиком; при ошибке прежний список остаётся. */
    public void readAll() throws IOException {
        List<Employee> loaded = new ArrayList<>();
        if (Files.notExists(file) || Files.size(file) == 0) {
            employees = loaded;
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement root = gson.fromJson(reader, JsonElement.class);
            if (root == null || !root.isJsonArray()) {
                throw new IllegalArgumentException("Ожидался JSON-массив сотрудников [...].");
            }
            Set<Long> ids = new HashSet<>();
            int position = 0;
            for (JsonElement element : root.getAsJsonArray()) {
                position++;
                if (!element.isJsonObject()) {
                    throw new IllegalArgumentException("Запись №" + position + " должна быть объектом.");
                }
                // Конструктор проверяет поля; десериализация напрямую в Employee обошла бы проверки.
                Employee employee;
                try {
                    employee = new Employee(element.getAsJsonObject());
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException("Запись №" + position + ": " + exception.getMessage(), exception);
                }
                if (!ids.add(employee.getEmployeeId())) {
                    throw new IllegalArgumentException("Повторный ID: " + employee.getEmployeeId());
                }
                loaded.add(employee);
            }
        } catch (JsonParseException | IllegalArgumentException exception) {
            throw new IOException("Не удалось прочитать " + file + ": " + exception.getMessage(), exception);
        }
        employees = loaded;
    }

    /** Сначала записывается временный файл; основной заменяется только после успешной записи. */
    public void writeAll() throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "employees-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                JsonArray array = new JsonArray();
                for (Employee employee : employees) {
                    array.add(gson.toJsonTree(employee));
                }
                gson.toJson(array, writer);
            }
            // Если файловая система не поддерживает атомарную замену, сохраняем старый файл и сообщаем ошибку.
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public Optional<Employee> getById(long employeeId) {
        Employee.validateEmployeeId(employeeId);
        return employees.stream().filter(employee -> employee.getEmployeeId() == employeeId)
                .findFirst().map(EmployeeMapper::copy);
    }

    /** k — номер страницы с 1, n — размер страницы. */
    public List<EmployeeShort> getKNShortList(int k, int n) {
        if (k < 1 || n < 1) {
            throw new IllegalArgumentException("Номер страницы и размер страницы должны быть больше нуля.");
        }
        return employees.stream().skip((long) (k - 1) * n).limit(n)
                .map(EmployeeMapper::toShort).toList();
    }

    /** Без оклада — всегда в конце; при равном окладе сортируем по ID. */
    public void sortBySalary(boolean ascending) {
        Comparator<BigDecimal> salaryOrder = ascending ? Comparator.naturalOrder() : Comparator.reverseOrder();
        employees.sort(Comparator.comparing(Employee::getSalary, Comparator.nullsLast(salaryOrder))
                .thenComparingLong(Employee::getEmployeeId));
    }

    public Employee add(EmployeeData data) {
        long maximum = employees.stream().mapToLong(Employee::getEmployeeId).max().orElse(0);
        long nextId;
        try {
            nextId = Math.addExact(maximum, 1);
        } catch (ArithmeticException exception) {
            throw new IllegalStateException("Невозможно назначить новый ID: исчерпан диапазон long.", exception);
        }
        Employee employee = EmployeeMapper.toEmployee(nextId, data);
        employees.add(employee);
        return EmployeeMapper.copy(employee);
    }

    public Employee replaceById(long employeeId, EmployeeData data) {
        Employee.validateEmployeeId(employeeId);
        for (int i = 0; i < employees.size(); i++) {
            if (employees.get(i).getEmployeeId() == employeeId) {
                Employee replacement = EmployeeMapper.toEmployee(employeeId, data);
                employees.set(i, replacement);
                return EmployeeMapper.copy(replacement);
            }
        }
        throw notFound(employeeId);
    }

    public void deleteById(long employeeId) {
        Employee.validateEmployeeId(employeeId);
        if (!employees.removeIf(employee -> employee.getEmployeeId() == employeeId)) {
            throw notFound(employeeId);
        }
    }

    public int getCount() {
        return employees.size();
    }

    private static NoSuchElementException notFound(long employeeId) {
        return new NoSuchElementException("Сотрудник с ID " + employeeId + " не найден.");
    }
}
