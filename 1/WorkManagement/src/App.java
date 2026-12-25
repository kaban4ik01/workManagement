import controller.HomeController;

import database.DatabaseConnectionManager;

import repository.EmployeeDbAdapter;
import repository.EmployeeDbDecorator;
import repository.EmployeeFileDecorator;
import repository.EmployeeRepDb;
import repository.EmployeeRepFile;
import repository.EmployeeRepository;
import repository.ObservableEmployeeRepository;

import serializer.EmployeeJsonSerializer;
import serializer.EmployeeSerializer;
import serializer.EmployeeYamlSerializer;

import view.HomeFrame;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

public final class App {
    private App() {}

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            ObservableEmployeeRepository repository =
                    new ObservableEmployeeRepository(openRepository(args));
            SwingUtilities.invokeLater(
                    () -> new HomeController(repository, new HomeFrame()).open());
        } catch (IOException
                | ReflectiveOperationException
                | UnsupportedLookAndFeelException
                | IllegalArgumentException
                | IllegalStateException exception) {
            SwingUtilities.invokeLater(
                    () ->
                            JOptionPane.showMessageDialog(
                                    null,
                                    "Не удалось открыть приложение.\n" + exception.getMessage(),
                                    "Ошибка",
                                    JOptionPane.ERROR_MESSAGE));
        }
    }

    private static EmployeeRepository openRepository(String[] args) throws IOException {
        if (args.length > 1) {
            throw new IllegalArgumentException("Укажите один файл данных или --db.");
        }
        if (args.length == 1 && args[0].equals("--db")) {
            return openDatabaseRepository();
        }
        Path file = Path.of(args.length == 0 ? "data/employees.json" : args[0]);
        if (file.getFileName() == null) {
            throw new IllegalArgumentException("Укажите путь к файлу JSON или YAML.");
        }
        String name = file.getFileName().toString();
        EmployeeSerializer serializer;
        if (name.endsWith(".json")) {
            serializer = new EmployeeJsonSerializer(file);
        } else if (name.endsWith(".yaml") || name.endsWith(".yml")) {
            serializer = new EmployeeYamlSerializer(file);
        } else {
            throw new IllegalArgumentException("Выберите файл JSON или YAML.");
        }
        EmployeeRepFile repository = new EmployeeRepFile(serializer);
        repository.readAll();
        return new EmployeeFileDecorator(repository);
    }

    private static EmployeeRepository openDatabaseRepository() throws IOException {
        Properties settings = new Properties();
        try (Reader reader = Files.newBufferedReader(Path.of(".env"), StandardCharsets.UTF_8)) {
            settings.load(reader);
        }
        DatabaseConnectionManager manager = DatabaseConnectionManager.getInstance();
        manager.initialize(
                settings.getProperty("JDBC_URL"),
                settings.getProperty("POSTGRES_USER"),
                settings.getProperty("POSTGRES_PASSWORD"));
        return new EmployeeDbDecorator(new EmployeeDbAdapter(new EmployeeRepDb(manager)));
    }
}
