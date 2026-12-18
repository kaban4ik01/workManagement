package serializer;

import model.Employee;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class EmployeeYamlSerializer implements EmployeeSerializer {
    private final Path file;

    public EmployeeYamlSerializer(Path file) {
        this.file = Objects.requireNonNull(file, "Путь к YAML-файлу обязателен.").toAbsolutePath();
    }

    @Override
    public List<Employee> readAll() throws IOException {
        List<Employee> loaded = new ArrayList<>();
        if (Files.notExists(file) || Files.size(file) == 0) {
            return loaded;
        }
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Yaml yaml = new Yaml(new SafeConstructor(options));
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Object root = yaml.load(reader);
            if (!(root instanceof List<?> rows)) {
                throw new IllegalArgumentException("Ожидался YAML-список сотрудников.");
            }
            int position = 0;
            for (Object row : rows) {
                position++;
                if (!(row instanceof Map<?, ?> fields)) {
                    throw new IllegalArgumentException(
                            "Запись №" + position + " должна содержать поля сотрудника.");
                }
                Employee employee;
                try {
                    employee =
                            new Employee(
                                    readId(fields),
                                    readText(fields, "lastName"),
                                    readText(fields, "firstName"),
                                    readText(fields, "patronymic"),
                                    readText(fields, "phone"),
                                    readText(fields, "email"),
                                    readSalary(fields));
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException(
                            "Запись №" + position + ": " + exception.getMessage(), exception);
                }
                loaded.add(employee);
            }
        } catch (YAMLException | IllegalArgumentException exception) {
            throw new IOException(
                    "Не удалось прочитать " + file + ": " + exception.getMessage(), exception);
        }
        return loaded;
    }

    @Override
    public void writeAll(List<Employee> employees) throws IOException {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Employee employee : employees) {
            Map<String, Object> fields = new LinkedHashMap<>();
            fields.put("employeeId", employee.getEmployeeId());
            fields.put("lastName", employee.getLastName());
            fields.put("firstName", employee.getFirstName());
            fields.put("patronymic", employee.getPatronymic());
            fields.put("phone", employee.getPhone());
            fields.put("email", employee.getEmail());
            fields.put(
                    "salary",
                    employee.getSalary() == null ? null : employee.getSalary().toPlainString());
            rows.add(fields);
        }
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        Yaml yaml = new Yaml(options);
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "employees-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                yaml.dump(rows, writer);
            }
            Files.move(
                    temporary,
                    file,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static long readId(Map<?, ?> fields) {
        Object value = fields.get("employeeId");
        if (!(value instanceof Byte
                || value instanceof Short
                || value instanceof Integer
                || value instanceof Long
                || value instanceof BigInteger)) {
            throw new IllegalArgumentException("employeeId должен быть целым числом.");
        }
        try {
            return new BigInteger(value.toString()).longValueExact();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("employeeId выходит за диапазон long.", exception);
        }
    }

    private static String readText(Map<?, ?> fields, String name) {
        Object value = fields.get(name);
        if (value == null) {
            return null;
        }
        if (!(value instanceof String text)) {
            throw new IllegalArgumentException("Поле " + name + " должно быть строкой.");
        }
        return text;
    }

    private static BigDecimal readSalary(Map<?, ?> fields) {
        Object value = fields.get("salary");
        if (value == null) {
            return null;
        }
        if (!(value instanceof String
                || value instanceof Byte
                || value instanceof Short
                || value instanceof Integer
                || value instanceof Long
                || value instanceof BigInteger)) {
            throw new IllegalArgumentException(
                    "Оклад с копейками задайте в кавычках, например: salary: '50000.00'.");
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Оклад должен быть числом с точкой в качестве разделителя.", exception);
        }
    }
}
