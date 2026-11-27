import model.Employee;
import model.EmployeeData;
import model.EmployeeShort;
import repository.EmployeeRepJson;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Консольная демонстрация первого пункта ЛР2. Main остаётся демонстрацией ЛР1. */
public final class RepositoryMain {
    private RepositoryMain() {
    }

    public static void main(String[] args) {
        Path file = Path.of(args.length == 0 ? "data/employees.json" : args[0]);
        EmployeeRepJson repository = new EmployeeRepJson(file);
        try {
            repository.readAll();
        } catch (IOException exception) {
            System.out.println("Ошибка загрузки: " + exception.getMessage());
            return;
        }
        System.out.println("Файл: " + file.toAbsolutePath());
        System.out.println("Загружено сотрудников: " + repository.getCount());
        boolean changed = false;
        try (Scanner scanner = new Scanner(System.in)) {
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
                        case "5" -> {
                            String direction = read(scanner, "1 — по возрастанию, 2 — по убыванию: ");
                            if (!direction.equals("1") && !direction.equals("2")) {
                                throw new IllegalArgumentException("Выберите 1 или 2.");
                            }
                            repository.sortBySalary(direction.equals("1"));
                            changed = true;
                            System.out.println("Список отсортирован. Без оклада — в конце.");
                            // В краткой модели оклада нет, поэтому здесь показываем полные объекты.
                            for (EmployeeShort employee : repository.getKNShortList(1, Integer.MAX_VALUE)) {
                                System.out.println(repository.getById(employee.getEmployeeId()).orElseThrow());
                            }
                        }
                        case "6" -> {
                            Employee employee = repository.add(readData(scanner));
                            changed = true;
                            System.out.println("Добавлен сотрудник: " + employee);
                        }
                        case "7" -> {
                            long id = readId(scanner);
                            if (repository.getById(id).isEmpty()) {
                                throw new NoSuchElementException("Сотрудник с ID " + id + " не найден.");
                            }
                            System.out.println("Введите все новые данные. ID останется прежним.");
                            Employee employee = repository.replaceById(id, readData(scanner));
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

    private static EmployeeData readData(Scanner scanner) {
        String lastName = read(scanner, "Фамилия: ");
        String firstName = read(scanner, "Имя: ");
        String patronymic = read(scanner, "Отчество (можно пропустить): ");
        String phone = read(scanner, "Телефон: ");
        String email = read(scanner, "Email: ");
        String salary = read(scanner, "Оклад (например, 50000.00; можно пропустить): ");
        return new EmployeeData(lastName, firstName, patronymic.isEmpty() ? null : patronymic,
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
