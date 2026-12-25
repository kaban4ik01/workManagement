package repository;

import database.DatabaseConnectionManager;

import mapper.EmployeeMapper;

import model.Employee;
import model.EmployeeShort;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

public final class EmployeeRepDb {
    private final DatabaseConnectionManager databaseManager;

    public EmployeeRepDb(DatabaseConnectionManager databaseManager) {
        this.databaseManager =
                Objects.requireNonNull(databaseManager, "Менеджер подключения обязателен.");
    }

    public Optional<Employee> getById(long employeeId) throws SQLException {
        Employee.validateEmployeeId(employeeId);
        String sql =
                "SELECT employee_id, last_name, first_name, patronymic, phone, email, salary "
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
        return getKNShortList(k, n, EmployeeQuery.all());
    }

    public List<EmployeeShort> getKNShortList(int k, int n, EmployeeQuery query)
            throws SQLException {
        if (k < 1 || n < 1) {
            throw new IllegalArgumentException(
                    "Номер страницы и размер страницы должны быть больше нуля.");
        }
        Objects.requireNonNull(query, "Параметры выборки обязательны.");
        String sql =
                "SELECT employee_id, last_name, first_name, patronymic, phone, email, salary "
                        + "FROM employees"
                        + filterSql(query)
                        + " ORDER BY "
                        + sortSql(query.sort())
                        + " LIMIT ? OFFSET ?";
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            int parameter = bindFilter(statement, query);
            statement.setInt(parameter, n);
            statement.setLong(parameter + 1, (long) (k - 1) * n);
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
        String sql =
                "INSERT INTO employees (last_name, first_name, patronymic, phone, email, salary) "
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
        String sql =
                "UPDATE employees SET last_name = ?, first_name = ?, patronymic = ?, "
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
        return getCount(EmployeeQuery.all());
    }

    public long getCount(EmployeeQuery query) throws SQLException {
        Objects.requireNonNull(query, "Параметры выборки обязательны.");
        String sql = "SELECT COUNT(*) FROM employees" + filterSql(query);
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            bindFilter(statement, query);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        }
    }

    private static String filterSql(EmployeeQuery query) {
        StringBuilder sql = new StringBuilder(" WHERE TRUE");
        if (!query.lastName().isEmpty()) {
            sql.append(" AND last_name ILIKE ? ESCAPE '!'");
        }
        if (query.minSalary() != null) {
            sql.append(" AND salary >= ?");
        }
        if (query.maxSalary() != null) {
            sql.append(" AND salary <= ?");
        }
        return sql.toString();
    }

    private static int bindFilter(PreparedStatement statement, EmployeeQuery query)
            throws SQLException {
        int parameter = 1;
        if (!query.lastName().isEmpty()) {
            String name = query.lastName().replace("!", "!!").replace("%", "!%").replace("_", "!_");
            statement.setString(parameter++, "%" + name + "%");
        }
        if (query.minSalary() != null) {
            statement.setBigDecimal(parameter++, query.minSalary());
        }
        if (query.maxSalary() != null) {
            statement.setBigDecimal(parameter++, query.maxSalary());
        }
        return parameter;
    }

    private static String sortSql(EmployeeQuery.Sort sort) {
        return switch (sort) {
            case ID_ASC -> "employee_id ASC";
            case ID_DESC -> "employee_id DESC";
            case LAST_NAME_ASC -> "last_name ASC, employee_id ASC";
            case LAST_NAME_DESC -> "last_name DESC, employee_id ASC";
            case SALARY_ASC -> "salary ASC NULLS LAST, employee_id ASC";
            case SALARY_DESC -> "salary DESC NULLS LAST, employee_id ASC";
        };
    }

    private Connection getConnection() throws SQLException {
        return databaseManager.getConnection();
    }

    private static Employee readEmployee(ResultSet rows) throws SQLException {
        return new Employee(
                rows.getLong("employee_id"),
                rows.getString("last_name"),
                rows.getString("first_name"),
                rows.getString("patronymic"),
                rows.getString("phone"),
                rows.getString("email"),
                rows.getBigDecimal("salary"));
    }

    private static void bindEmployee(PreparedStatement statement, Employee employee)
            throws SQLException {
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
