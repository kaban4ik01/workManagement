package mapper;

import model.Employee;
import model.EmployeeData;
import model.EmployeeShort;

public final class EmployeeMapper {
    private EmployeeMapper() {
    }

    public static EmployeeShort toShort(Employee employee) {
        if (employee == null) {
            throw new IllegalArgumentException("Сотрудник для преобразования не должен быть null.");
        }

        String shortName = employee.getLastName().strip() + " " + getInitial(employee.getFirstName());
        String patronymic = employee.getPatronymic();
        if (patronymic != null && !patronymic.isEmpty()) {
            shortName += " " + getInitial(patronymic);
        }
        return new EmployeeShort(employee.getEmployeeId(), shortName, employee.getPhone());
    }

    public static Employee toEmployee(long employeeId, EmployeeData data) {
        if (data == null) {
            throw new IllegalArgumentException("Данные сотрудника не должны быть null.");
        }
        return new Employee(employeeId, data.lastName(), data.firstName(), data.patronymic(),
                data.phone(), data.email(), data.salary());
    }

    public static Employee copy(Employee employee) {
        return new Employee(employee.getEmployeeId(), employee.getLastName(), employee.getFirstName(),
                employee.getPatronymic(), employee.getPhone(), employee.getEmail(), employee.getSalary());
    }

    private static String getInitial(String name) {
        String stripped = name.strip();
        return stripped.substring(0, stripped.offsetByCodePoints(0, 1)) + ".";
    }
}
