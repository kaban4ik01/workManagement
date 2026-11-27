import model.Employee;
import model.EmployeeData;
import repository.EmployeeRepJson;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/** Проверки без дополнительной тестовой библиотеки. Запуск описан в README. */
public final class EmployeeRepJsonTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("employee-json-test-");
        try {
            checkOperations(directory.resolve("employees.json"));
            checkReadFailures(directory.resolve("invalid.json"));
            checkWriteFailure(directory);
            System.out.println("Успешно проверено условий: " + checks);
        } finally {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    private static void checkOperations(Path file) throws Exception {
        EmployeeRepJson repository = new EmployeeRepJson(file);
        repository.readAll();
        check(repository.getCount() == 0, "Отсутствующий файл — пустой список");
        check(repository.getById(1).isEmpty(), "Отсутствующий сотрудник");

        Employee first = repository.add(data("Иванов", "100000.10"));
        Employee second = repository.add(data("Петров", "50000.00"));
        Employee third = repository.add(data("Сидоров", null));
        Employee fourth = repository.add(data("Орлов", "50000.0"));
        check(first.getEmployeeId() == 1 && fourth.getEmployeeId() == 4, "Автоматические ID");
        check(repository.getCount() == 4, "Количество после добавления");
        first.setEmployeeId(999);
        first.setLastName("Изменено снаружи");
        check(repository.getById(1).orElseThrow().getLastName().equals("Иванов"), "Копия при добавлении");
        Employee found = repository.getById(1).orElseThrow();
        found.setEmployeeId(888);
        check(repository.getById(1).isPresent(), "Копия при поиске");

        var page = repository.getKNShortList(2, 2);
        check(page.size() == 2 && page.get(0).getEmployeeId() == third.getEmployeeId(), "Вторая страница");
        check(page.get(0).getShortName().equals("Сидоров И."), "Маппер без отчества");
        page.get(0).setPhone("89991112233");
        check(!repository.getById(3).orElseThrow().getPhone().equals("+79991112233"), "Краткий объект независим");
        check(repository.getKNShortList(2, 3).size() == 1, "Неполная последняя страница");
        check(repository.getKNShortList(3, 2).isEmpty(), "Страница за концом списка");
        check(repository.getKNShortList(Integer.MAX_VALUE, Integer.MAX_VALUE).isEmpty(), "Большое смещение");
        expect(IllegalArgumentException.class, () -> repository.getKNShortList(0, 2));
        expect(IllegalArgumentException.class, () -> repository.getKNShortList(1, -1));
        expect(IllegalArgumentException.class, () -> repository.getById(0));

        repository.sortBySalary(true);
        check(ids(repository).equals(List.of(2L, 4L, 1L, 3L)), "Оклад вверх, равные по ID, null в конце");
        repository.sortBySalary(false);
        check(ids(repository).equals(List.of(1L, 2L, 4L, 3L)), "Оклад вниз, null в конце");
        check(!Files.exists(file), "Изменения до сохранения только в памяти");
        repository.writeAll();
        EmployeeRepJson reloaded = new EmployeeRepJson(file);
        reloaded.readAll();
        check(ids(reloaded).equals(ids(repository)), "Порядок после сохранения");
        check(reloaded.getById(1).orElseThrow().getSalary().equals(new BigDecimal("100000.10")), "Точность оклада");
        check(reloaded.getById(3).orElseThrow().getSalary() == null, "Отсутствующий оклад");
        check(reloaded.getById(1).orElseThrow().getPatronymic() == null, "Отсутствующее отчество");
        reloaded.readAll();
        check(reloaded.getCount() == 4, "Повторное чтение не дублирует записи");

        Employee replacement = reloaded.replaceById(2, data("Новая фамилия", "70000.25"));
        check(replacement.getEmployeeId() == second.getEmployeeId(), "Замена сохраняет ID");
        replacement.setLastName("Изменено снаружи");
        check(reloaded.getById(2).orElseThrow().getLastName().equals("Новая фамилия"), "Копия после замены");
        expect(NoSuchElementException.class, () -> reloaded.replaceById(999, data("Нет", null)));
        expect(NoSuchElementException.class, () -> reloaded.deleteById(999));
        expect(IllegalArgumentException.class, () -> reloaded.add(null));
        expect(IllegalArgumentException.class, () -> reloaded.add(data("Нет", "-1")));
        check(reloaded.getCount() == 4, "Ошибки не меняют список");
        reloaded.deleteById(2);
        check(reloaded.getById(2).isEmpty() && reloaded.getCount() == 3, "Удаление по ID");
        check(reloaded.add(data("Новый", "1.01")).getEmployeeId() == 5, "ID берётся от максимума, не от размера");
        reloaded.writeAll();
        repository.readAll();
        check(repository.getById(2).isEmpty() && repository.getById(5).isPresent(), "Изменения сохраняются");
        for (long id : ids(repository)) {
            repository.deleteById(id);
        }
        repository.writeAll();
        reloaded.readAll();
        check(reloaded.getCount() == 0, "Сохранение пустого списка");
    }

    private static void checkReadFailures(Path file) throws Exception {
        EmployeeRepJson repository = new EmployeeRepJson(file);
        repository.add(data("Исходный", "12.30"));
        repository.writeAll();
        String valid = Files.readString(file, StandardCharsets.UTF_8);
        String object = valid.substring(valid.indexOf('{'), valid.lastIndexOf('}') + 1);
        for (String invalid : List.of("{broken", "{}", "null", "[null]", "[1]", "[{}]",
                "[" + object + "," + object + "]",
                valid.replace("12.30", "-1"),
                valid.replace("\"employeeId\": 1", "\"employeeId\": 1.5"),
                valid.replace("\"employeeId\": 1", "\"employeeId\": 0"),
                valid.replace("\"lastName\": \"Исходный\"", "\"lastName\": 123"),
                valid + " trailing text")) {
            Files.writeString(file, invalid, StandardCharsets.UTF_8);
            expect(IOException.class, repository::readAll);
            check(repository.getCount() == 1 && repository.getById(1).isPresent(), "Ошибка чтения сохраняет список");
        }
        Files.writeString(file, valid.replace("\"employeeId\": 1", "\"employeeId\": 9223372036854775807"));
        repository.readAll();
        expect(IllegalStateException.class, () -> repository.add(data("Лишний", null)));
        check(repository.getCount() == 1, "Переполнение ID не меняет список");
        Files.writeString(file, "");
        repository.readAll();
        check(repository.getCount() == 0, "Файл из нуля байт — пустой список");
    }

    private static void checkWriteFailure(Path directory) throws Exception {
        Path target = Files.createDirectory(directory.resolve("not-a-file"));
        Files.writeString(target.resolve("keep.txt"), "keep");
        EmployeeRepJson repository = new EmployeeRepJson(target);
        repository.add(data("Сотрудник", "100.00"));
        expect(IOException.class, repository::writeAll);
        check(Files.readString(target.resolve("keep.txt")).equals("keep"), "Ошибка записи не повреждает цель");
        check(repository.getCount() == 1, "Ошибка записи сохраняет список в памяти");
        try (var files = Files.list(directory)) {
            check(files.noneMatch(path -> path.getFileName().toString().endsWith(".tmp")), "Временный файл удаляется");
        }
    }

    private static EmployeeData data(String lastName, String salary) {
        return new EmployeeData(lastName, "Иван", null, "89991234567", "ivan@example.com",
                salary == null ? null : new BigDecimal(salary));
    }

    private static List<Long> ids(EmployeeRepJson repository) {
        return repository.getKNShortList(1, Integer.MAX_VALUE).stream()
                .map(employee -> employee.getEmployeeId()).toList();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }

    private static void expect(Class<? extends Exception> type, CheckedAction action) throws Exception {
        try {
            action.run();
        } catch (Exception exception) {
            if (type.isInstance(exception)) {
                checks++;
                return;
            }
            throw exception;
        }
        throw new AssertionError("Ожидалось исключение " + type.getSimpleName());
    }

    @FunctionalInterface
    private interface CheckedAction {
        void run() throws Exception;
    }
}
