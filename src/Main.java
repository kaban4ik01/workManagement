import database.DatabaseConnectionManager;
import model.Employee;
import model.EmployeeShort;
import repository.EmployeeRepDb;
import repository.EmployeeRepFile;
import serializer.EmployeeJsonSerializer;
import serializer.EmployeeSerializer;
import serializer.EmployeeYamlSerializer;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Properties;
import java.util.Scanner;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        boolean changed = false;
        try (Scanner scanner = new Scanner(System.in)) {
            String format = args.length == 0 ? read(scanner, "Хранение: 1 — JSON, 2 — YAML, 3 — БД: ")
                    : (args[0].equals("--db") ? "3"
                    : (args[0].endsWith(".yaml") || args[0].endsWith(".yml") ? "2" : "1"));
            if (format.equals("3")) {
                runDatabaseMenu(scanner);
                return;
            }
            if (!format.equals("1") && !format.equals("2")) {
                System.out.println("Выберите 1, 2 или 3.");
                return;
            }
            boolean useYaml = format.equals("2");
            Path file = Path.of(args.length == 0 ? "data/employees." + (useYaml ? "yaml" : "json") : args[0]);
            EmployeeSerializer serializer = useYaml ? new EmployeeYamlSerializer(file) : new EmployeeJsonSerializer(file);
            EmployeeRepFile repository = new EmployeeRepFile(serializer);
            try {
                repository.readAll();
            } catch (IOException exception) {
                System.out.println("Ошибка загрузки: " + exception.getMessage());
                return;
            }
            System.out.println("Файл: " + file.toAbsolutePath());
            System.out.println("Загружено сотрудников: " + repository.getCount());
            while (true) {
                System.out.println("""

                        1 — прочитать файл заново; 2 — сохранить в файл
                        3 — найти по ID; 4 — страница краткого списка
                        5 — сортировать по окладу; 6 — добавить
                        7 — заменить по ID; 8 — удалить по ID
                        9 — количество сотрудников; 0 — выход
                        """);
                System.out.println("Состояние: " + (changed ? "есть несохранённые изменения" : "изменений нет"));
                String choice = read(scanner, "Команда: ");
                try {
                    switch (choice) {
                        case "1" -> {
                            if (changed && !read(scanner, "Отменить изменения и перечитать файл? да/нет: ")
                                    .equalsIgnoreCase("да")) {
                                continue;
                            }
                            repository.readAll();
                            changed = false;
                            System.out.println("Прочитано сотрудников: " + repository.getCount());
                        }
                        case "2" -> {
                            repository.writeAll();
                            changed = false;
                            System.out.println("Список сохранён.");
                        }
                        case "3" -> {
                            long id = readId(scanner);
                            System.out.println(repository.getById(id)
                                    .map(Employee::toString).orElse("Сотрудник не найден."));
                        }
                        case "4" -> {
                            int page = Integer.parseInt(read(scanner, "Номер страницы (с 1): "));
                            int size = Integer.parseInt(read(scanner, "Размер страницы: "));
                            List<EmployeeShort> employees = repository.getKNShortList(page, size);
                            if (employees.isEmpty()) {
                                System.out.println("Страница пуста.");
                            }
                            for (EmployeeShort employee : employees) {
                                System.out.println("ID " + employee.getEmployeeId() + ": " + employee);
                            }
                        }
                        case "5" -> {
                            String direction = read(scanner, "1 — по возрастанию, 2 — по убыванию: ");
                            if (!direction.equals("1") && !direction.equals("2")) {
                                throw new IllegalArgumentException("Выберите 1 или 2.");
                            }
                            repository.sortBySalary(direction.equals("1"));
                            changed = true;
                            System.out.println("Список отсортирован. Без оклада — в конце.");
                            for (EmployeeShort employee : repository.getKNShortList(1, Integer.MAX_VALUE)) {
                                System.out.println(repository.getById(employee.getEmployeeId()).orElseThrow());
                            }
                        }
                        case "6" -> {
                            Employee input = readData(scanner);
                            Employee employee = repository.add(input);
                            changed = true;
                            System.out.println("Добавлен сотрудник: " + employee);
                        }
                        case "7" -> {
                            long id = readId(scanner);
                            if (repository.getById(id).isEmpty()) {
                                throw new NoSuchElementException("Сотрудник с ID " + id + " не найден.");
                            }
                            System.out.println("Введите все новые данные. ID останется прежним.");
                            Employee input = readData(scanner);
                            Employee employee = repository.replaceById(id, input);
                            changed = true;
                            System.out.println("Обновлён сотрудник: " + employee);
                        }
                        case "8" -> {
                            repository.deleteById(readId(scanner));
                            changed = true;
                            System.out.println("Сотрудник удалён из списка.");
                        }
                        case "9" -> System.out.println("Количество: " + repository.getCount());
                        case "0" -> {
                            if (changed && read(scanner, "Сохранить изменения перед выходом? да/нет: ")
                                    .equalsIgnoreCase("да")) {
                                repository.writeAll();
                                changed = false;
                            }
                            System.out.println(changed ? "Выход без сохранения изменений." : "Работа завершена.");
                            return;
                        }
                        default -> System.out.println("Введите номер команды от 0 до 9.");
                    }
                } catch (IOException | IllegalArgumentException | NoSuchElementException | IllegalStateException exception) {
                    System.out.println("Ошибка: " + exception.getMessage());
                }
            }
        } catch (NoSuchElementException exception) {
            System.out.println("Ввод завершён." + (changed ? " Изменения не сохранены." : ""));
        }
    }

    private static void runDatabaseMenu(Scanner scanner) {
        EmployeeRepDb repository;
        try {
            Properties settings = new Properties();
            try (Reader reader = Files.newBufferedReader(Path.of(".env"), StandardCharsets.UTF_8)) {
                settings.load(reader);
            }
            DatabaseConnectionManager databaseManager = DatabaseConnectionManager.getInstance();
            databaseManager.initialize(settings.getProperty("JDBC_URL"),
                    settings.getProperty("POSTGRES_USER"), settings.getProperty("POSTGRES_PASSWORD"));
            repository = new EmployeeRepDb(databaseManager);
            System.out.println("Подключение к PostgreSQL установлено. Сотрудников: " + repository.getCount());
        } catch (IOException exception) {
            System.out.println("Не удалось прочитать .env. Укажите настройки по образцу .env.example.");
            return;
        } catch (SQLException | IllegalArgumentException exception) {
            System.out.println("Ошибка подключения к БД: " + exception.getMessage());
            return;
        }
        while (true) {
            System.out.println("""

                    3 — найти по ID; 4 — страница краткого списка
                    6 — добавить; 7 — заменить по ID; 8 — удалить по ID
                    9 — количество сотрудников; 0 — выход

                    Изменения сохраняются в БД сразу после выполнения команды.
                    """);
            String choice = read(scanner, "Команда: ");
            try {
                switch (choice) {
                    case "3" -> System.out.println(repository.getById(readId(scanner))
                            .map(Employee::toString).orElse("Сотрудник не найден."));
                    case "4" -> {
                        int page = Integer.parseInt(read(scanner, "Номер страницы (с 1): "));
                        int size = Integer.parseInt(read(scanner, "Размер страницы: "));
                        List<EmployeeShort> employees = repository.getKNShortList(page, size);
                        if (employees.isEmpty()) {
                            System.out.println("Страница пуста.");
                        }
                        for (EmployeeShort employee : employees) {
                            System.out.println("ID " + employee.getEmployeeId() + ": " + employee);
                        }
                    }
                    case "6" -> System.out.println("Добавлен сотрудник: " + repository.add(readData(scanner)));
                    case "7" -> {
                        long id = readId(scanner);
                        if (repository.getById(id).isEmpty()) {
                            throw new NoSuchElementException("Сотрудник с ID " + id + " не найден.");
                        }
                        System.out.println("Введите все новые данные. ID останется прежним.");
                        System.out.println("Обновлён сотрудник: " + repository.replaceById(id, readData(scanner)));
                    }
                    case "8" -> {
                        repository.deleteById(readId(scanner));
                        System.out.println("Сотрудник удалён из БД.");
                    }
                    case "9" -> System.out.println("Количество: " + repository.getCount());
                    case "0" -> {
                        System.out.println("Работа завершена.");
                        return;
                    }
                    default -> System.out.println("Выберите команду 3, 4, 6, 7, 8, 9 или 0.");
                }
            } catch (SQLException | IllegalArgumentException | NoSuchElementException exception) {
                System.out.println("Ошибка: " + exception.getMessage());
            }
        }
    }

    private static Employee readData(Scanner scanner) {
        String lastName = read(scanner, "Фамилия: ");
        String firstName = read(scanner, "Имя: ");
        String patronymic = read(scanner, "Отчество (можно пропустить): ");
        String phone = read(scanner, "Телефон: ");
        String email = read(scanner, "Email: ");
        String salary = read(scanner, "Оклад (например, 50000.00; можно пропустить): ");
        return new Employee(lastName, firstName, patronymic.isEmpty() ? null : patronymic,
                phone, email, salary.isEmpty() ? null : new BigDecimal(salary));
    }

    private static long readId(Scanner scanner) {
        return Long.parseLong(read(scanner, "ID сотрудника: "));
    }

    private static String read(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().strip();
    }
}
