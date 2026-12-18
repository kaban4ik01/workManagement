package repository;

import mapper.EmployeeMapper;
import model.Employee;
import model.EmployeeShort;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

public final class EmployeeRepDb {
    private final String url;
    private final String user;
    private final String password;

    public EmployeeRepDb(String url, String user, String password) {
        if (url == null || url.isBlank() || user == null || user.isBlank()
                || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Укажите адрес БД, пользователя и пароль в .env.");
        }
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public Optional<Employee> getById(long employeeId) throws SQLException {
        Employee.validateEmployeeId(employeeId);
        String sql = "SELECT employee_id, last_name, first_name, patronymic, phone, email, salary "
                + "FROM employees WHERE employee_id = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, employeeId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readEmployee(rows)) : Optional.empty();
            }
        }
    }

    public List<EmployeeShort> getKNShortList(int k, int n) throws SQLException {
        if (k < 1 || n < 1) {
            throw new IllegalArgumentException("Номер страницы и размер страницы должны быть больше нуля.");
        }
        String sql = "SELECT employee_id, last_name, first_name, patronymic, phone, email, salary "
                + "FROM employees ORDER BY employee_id LIMIT ? OFFSET ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, n);
            statement.setLong(2, (long) (k - 1) * n);
            try (ResultSet rows = statement.executeQuery()) {
                List<EmployeeShort> employees = new ArrayList<>();
                while (rows.next()) {
                    employees.add(EmployeeMapper.toShort(readEmployee(rows)));
                }
                return employees;
            }
        }
    }

    public Employee add(Employee employee) throws SQLException {
        Objects.requireNonNull(employee, "Сотрудник обязателен.");
        String sql = "INSERT INTO employees (last_name, first_name, patronymic, phone, email, salary) "
                + "VALUES (?, ?, ?, ?, ?, ?) RETURNING employee_id";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindEmployee(statement, employee);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("БД не вернула ID добавленного сотрудника.");
                }
                return EmployeeMapper.copyWithId(employee, rows.getLong("employee_id"));
            }
        }
    }

    public Employee replaceById(long employeeId, Employee employee) throws SQLException {
        Employee.validateEmployeeId(employeeId);
        Objects.requireNonNull(employee, "Сотрудник обязателен.");
        String sql = "UPDATE employees SET last_name = ?, first_name = ?, patronymic = ?, "
                + "phone = ?, email = ?, salary = ? WHERE employee_id = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindEmployee(statement, employee);
            statement.setLong(7, employeeId);
            if (statement.executeUpdate() == 0) {
                throw notFound(employeeId);
            }
        }
        return EmployeeMapper.copyWithId(employee, employeeId);
    }

    public void deleteById(long employeeId) throws SQLException {
        Employee.validateEmployeeId(employeeId);
        String sql = "DELETE FROM employees WHERE employee_id = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, employeeId);
            if (statement.executeUpdate() == 0) {
                throw notFound(employeeId);
            }
        }
    }

    public long getCount() throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM employees");
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getLong(1);
        }
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private static Employee readEmployee(ResultSet rows) throws SQLException {
        return new Employee(rows.getLong("employee_id"), rows.getString("last_name"),
                rows.getString("first_name"), rows.getString("patronymic"), rows.getString("phone"),
                rows.getString("email"), rows.getBigDecimal("salary"));
    }

    private static void bindEmployee(PreparedStatement statement, Employee employee) throws SQLException {
        statement.setString(1, employee.getLastName());
        statement.setString(2, employee.getFirstName());
        statement.setString(3, employee.getPatronymic());
        statement.setString(4, employee.getPhone());
        statement.setString(5, employee.getEmail());
        statement.setBigDecimal(6, employee.getSalary());
    }

    private static NoSuchElementException notFound(long employeeId) {
        return new NoSuchElementException("Сотрудник с ID " + employeeId + " не найден.");
    }
}
