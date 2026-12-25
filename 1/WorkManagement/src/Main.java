import database.DatabaseConnectionManager;

import model.Employee;
import model.EmployeeShort;

import repository.EmployeeDbAdapter;
import repository.EmployeeDbDecorator;
import repository.EmployeeFileDecorator;
import repository.EmployeeQuery;
import repository.EmployeeRepDb;
import repository.EmployeeRepFile;
import repository.EmployeeRepository;

import serializer.EmployeeJsonSerializer;
import serializer.EmployeeSerializer;
import serializer.EmployeeYamlSerializer;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Properties;
import java.util.Scanner;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            String format =
                    args.length == 0
                            ? read(scanner, "Хранение: 1 — JSON, 2 — YAML, 3 — БД: ")
                            : (args[0].equals("--db")
                                    ? "3"
                                    : (args[0].endsWith(".yaml") || args[0].endsWith(".yml")
                                            ? "2"
                                            : "1"));
            EmployeeRepository repository;
            EmployeeRepFile fileRepository = null;
            if (format.equals("3")) {
                repository = createDatabaseRepository();
                System.out.println(
                        "Подключение к PostgreSQL установлено. Сотрудников: "
                                + repository.getCount());
            } else if (format.equals("1") || format.equals("2")) {
                boolean useYaml = format.equals("2");
                Path file =
                        Path.of(
                                args.length == 0
                                        ? "data/employees." + (useYaml ? "yaml" : "json")
                                        : args[0]);
                EmployeeSerializer serializer =
                        useYaml
                                ? new EmployeeYamlSerializer(file)
                                : new EmployeeJsonSerializer(file);
                fileRepository = new EmployeeRepFile(serializer);
                fileRepository.readAll();
                repository = new EmployeeFileDecorator(fileRepository);
                System.out.println("Файл: " + file.toAbsolutePath());
                System.out.println("Загружено сотрудников: " + repository.getCount());
            } else {
                System.out.println("Выберите 1, 2 или 3.");
                return;
            }
            runMenu(scanner, repository, fileRepository);
        } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
            System.out.println("Ошибка: " + exception.getMessage());
        } catch (NoSuchElementException exception) {
            System.out.println("Ввод завершён.");
        }
    }

    private static EmployeeRepository createDatabaseRepository() throws IOException {
        Properties settings = new Properties();
        Path file = Path.of(".env");
        if (Files.notExists(file)) {
            throw new IOException("Не найден .env. Укажите настройки по образцу .env.example.");
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            settings.load(reader);
        }
        DatabaseConnectionManager databaseManager = DatabaseConnectionManager.getInstance();
        databaseManager.initialize(
                settings.getProperty("JDBC_URL"),
                settings.getProperty("POSTGRES_USER"),
                settings.getProperty("POSTGRES_PASSWORD"));
        return new EmployeeDbDecorator(new EmployeeDbAdapter(new EmployeeRepDb(databaseManager)));
    }

    private static void runMenu(
            Scanner scanner, EmployeeRepository repository, EmployeeRepFile fileRepository) {
        boolean changed = false;
        EmployeeQuery query = EmployeeQuery.all();
        try {
            while (true) {
                if (fileRepository != null) {
                    System.out.println(
                            """

                            1 — прочитать файл заново; 2 — сохранить в файл
                            12 — сменить формат и файл
                            """);
                    System.out.println(
                            "Состояние: "
                                    + (changed ? "есть несохранённые изменения" : "изменений нет"));
                } else {
                    System.out.println(
                            "\nИзменения сохраняются в БД сразу после выполнения команды.");
                }
                System.out.println(
                        """
                        5 — сортировка; 10 — фильтр; 11 — сбросить фильтр и сортировку
                        3 — найти по ID; 4 — страница краткого списка
                        6 — добавить; 7 — заменить по ID; 8 — удалить по ID
                        9 — количество сотрудников; 0 — выход
                        """);
                String choice = read(scanner, "Команда: ");
                if (fileRepository == null
                        && (choice.equals("1") || choice.equals("2") || choice.equals("12"))) {
                    System.out.println("Эта команда доступна только при работе с файлом.");
                    continue;
                }
                try {
                    switch (choice) {
                        case "1" -> {
                            if (changed
                                    && !read(
                                                    scanner,
                                                    "Отменить изменения и перечитать файл? да/нет:"
                                                            + " ")
                                            .equalsIgnoreCase("да")) {
                                continue;
                            }
                            fileRepository.readAll();
                            changed = false;
                            System.out.println("Прочитано сотрудников: " + repository.getCount());
                        }
                        case "2" -> {
                            fileRepository.writeAll();
                            changed = false;
                            System.out.println("Список сохранён.");
                        }
                        case "3" ->
                                System.out.println(
                                        repository
                                                .getById(readId(scanner))
                                                .map(Employee::toString)
                                                .orElse("Сотрудник не найден."));
                        case "4" -> {
                            int page = Integer.parseInt(read(scanner, "Номер страницы (с 1): "));
                            int size = Integer.parseInt(read(scanner, "Размер страницы: "));
                            List<EmployeeShort> employees = repository.getKNShortList(page, size);
                            if (employees.isEmpty()) {
                                System.out.println("Страница пуста.");
                            }
                            for (EmployeeShort employee : employees) {
                                System.out.println(
                                        "ID " + employee.getEmployeeId() + ": " + employee);
                            }
                        }
                        case "5" -> {
                            EmployeeQuery.Sort sort = readSort(scanner);
                            query =
                                    new EmployeeQuery(
                                            query.lastName(),
                                            query.minSalary(),
                                            query.maxSalary(),
                                            sort);
                            setQuery(repository, query);
                            System.out.println(
                                    "Сортировка установлена. Для просмотра выберите команду 4.");
                        }
                        case "6" -> {
                            System.out.println(
                                    "Добавлен сотрудник: " + repository.add(readData(scanner)));
                            changed = fileRepository != null;
                        }
                        case "7" -> {
                            long id = readId(scanner);
                            if (repository.getById(id).isEmpty()) {
                                throw new NoSuchElementException(
                                        "Сотрудник с ID " + id + " не найден.");
                            }
                            System.out.println("Введите все новые данные. ID останется прежним.");
                            System.out.println(
                                    "Обновлён сотрудник: "
                                            + repository.replaceById(id, readData(scanner)));
                            changed = fileRepository != null;
                        }
                        case "8" -> {
                            repository.deleteById(readId(scanner));
                            changed = fileRepository != null;
                            System.out.println("Сотрудник удалён.");
                        }
                        case "9" -> System.out.println("Количество: " + repository.getCount());
                        case "10" -> {
                            String lastName = read(scanner, "Часть фамилии (пусто — любая): ");
                            String minimum =
                                    read(scanner, "Минимальный оклад (пусто — без ограничения): ");
                            String maximum =
                                    read(scanner, "Максимальный оклад (пусто — без ограничения): ");
                            query =
                                    new EmployeeQuery(
                                            lastName,
                                            minimum.isEmpty() ? null : new BigDecimal(minimum),
                                            maximum.isEmpty() ? null : new BigDecimal(maximum),
                                            query.sort());
                            setQuery(repository, query);
                            System.out.println(
                                    "Фильтр установлен. Найдено сотрудников: "
                                            + repository.getCount());
                        }
                        case "11" -> {
                            query = EmployeeQuery.all();
                            setQuery(repository, query);
                            System.out.println(
                                    "Фильтр сброшен, сортировка — по ID по возрастанию.");
                        }
                        case "12" -> {
                            String format = read(scanner, "Формат: 1 — JSON, 2 — YAML: ");
                            if (!format.equals("1") && !format.equals("2")) {
                                throw new IllegalArgumentException("Выберите 1 или 2.");
                            }
                            boolean useYaml = format.equals("2");
                            String destination = read(scanner, "Путь к файлу: ");
                            if (destination.isEmpty()) {
                                throw new IllegalArgumentException("Укажите путь к файлу.");
                            }
                            if (useYaml
                                    ? !(destination.endsWith(".yaml")
                                            || destination.endsWith(".yml"))
                                    : !destination.endsWith(".json")) {
                                throw new IllegalArgumentException(
                                        useYaml
                                                ? "Для YAML укажите файл с расширением .yaml или"
                                                        + " .yml."
                                                : "Для JSON укажите файл с расширением .json.");
                            }
                            Path file = Path.of(destination);
                            EmployeeSerializer serializer =
                                    useYaml
                                            ? new EmployeeYamlSerializer(file)
                                            : new EmployeeJsonSerializer(file);
                            fileRepository.setSerializer(serializer);
                            changed = true;
                            System.out.println("Выбран файл: " + file.toAbsolutePath());
                            System.out.println(
                                    "Для записи текущего списка в выбранный файл используйте"
                                            + " команду 2.");
                        }
                        case "0" -> {
                            if (changed
                                    && read(scanner, "Сохранить изменения перед выходом? да/нет: ")
                                            .equalsIgnoreCase("да")) {
                                fileRepository.writeAll();
                                changed = false;
                            }
                            System.out.println(
                                    changed
                                            ? "Выход без сохранения изменений."
                                            : "Работа завершена.");
                            return;
                        }
                        default -> System.out.println("Выберите команду из меню.");
                    }
                } catch (IOException
                        | IllegalArgumentException
                        | NoSuchElementException
                        | IllegalStateException exception) {
                    System.out.println("Ошибка: " + exception.getMessage());
                }
            }
        } catch (NoSuchElementException exception) {
            System.out.println("Ввод завершён." + (changed ? " Изменения не сохранены." : ""));
        }
    }

    private static void setQuery(EmployeeRepository repository, EmployeeQuery query) {
        if (repository instanceof EmployeeDbDecorator decorator) {
            decorator.setQuery(query);
        } else if (repository instanceof EmployeeFileDecorator decorator) {
            decorator.setQuery(query);
        } else {
            throw new IllegalArgumentException("Репозиторий не поддерживает параметры выборки.");
        }
    }

    private static EmployeeQuery.Sort readSort(Scanner scanner) {
        System.out.println(
                """
                1 — ID по возрастанию; 2 — ID по убыванию
                3 — фамилия по возрастанию; 4 — фамилия по убыванию
                5 — оклад по возрастанию; 6 — оклад по убыванию
                """);
        return switch (read(scanner, "Сортировка: ")) {
            case "1" -> EmployeeQuery.Sort.ID_ASC;
            case "2" -> EmployeeQuery.Sort.ID_DESC;
            case "3" -> EmployeeQuery.Sort.LAST_NAME_ASC;
            case "4" -> EmployeeQuery.Sort.LAST_NAME_DESC;
            case "5" -> EmployeeQuery.Sort.SALARY_ASC;
            case "6" -> EmployeeQuery.Sort.SALARY_DESC;
            default -> throw new IllegalArgumentException("Выберите сортировку от 1 до 6.");
        };
    }

    private static Employee readData(Scanner scanner) {
        String lastName = read(scanner, "Фамилия: ");
        String firstName = read(scanner, "Имя: ");
        String patronymic = read(scanner, "Отчество (можно пропустить): ");
        String phone = read(scanner, "Телефон: ");
        String email = read(scanner, "Email: ");
        String salary = read(scanner, "Оклад (например, 50000.00; можно пропустить): ");
        return new Employee(
                lastName,
                firstName,
                patronymic.isEmpty() ? null : patronymic,
                phone,
                email,
                salary.isEmpty() ? null : new BigDecimal(salary));
    }

    private static long readId(Scanner scanner) {
        return Long.parseLong(read(scanner, "ID сотрудника: "));
    }

    private static String read(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().strip();
    }
}
