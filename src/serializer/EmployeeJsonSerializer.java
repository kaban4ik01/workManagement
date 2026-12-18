package serializer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

import model.Employee;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class EmployeeJsonSerializer implements EmployeeSerializer {
    private final Path file;
    private final Gson gson =
            new GsonBuilder()
                    .setStrictness(Strictness.STRICT)
                    .setPrettyPrinting()
                    .serializeNulls()
                    .create();

    public EmployeeJsonSerializer(Path file) {
        this.file = Objects.requireNonNull(file, "Путь к JSON-файлу обязателен.").toAbsolutePath();
    }

    @Override
    public List<Employee> readAll() throws IOException {
        List<Employee> loaded = new ArrayList<>();
        if (Files.notExists(file) || Files.size(file) == 0) {
            return loaded;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement root = gson.fromJson(reader, JsonElement.class);
            if (root == null || !root.isJsonArray()) {
                throw new IllegalArgumentException("Ожидался JSON-массив сотрудников [...].");
            }
            int position = 0;
            for (JsonElement element : root.getAsJsonArray()) {
                position++;
                if (!element.isJsonObject()) {
                    throw new IllegalArgumentException(
                            "Запись №" + position + " должна быть объектом.");
                }
                Employee employee;
                try {
                    employee = new Employee(element.getAsJsonObject());
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException(
                            "Запись №" + position + ": " + exception.getMessage(), exception);
                }
                loaded.add(employee);
            }
        } catch (JsonParseException | IllegalArgumentException exception) {
            throw new IOException(
                    "Не удалось прочитать " + file + ": " + exception.getMessage(), exception);
        }
        return loaded;
    }

    @Override
    public void writeAll(List<Employee> employees) throws IOException {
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
            Files.move(
                    temporary,
                    file,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
