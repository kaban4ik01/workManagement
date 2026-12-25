package repository;

import model.Employee;
import model.EmployeeShort;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository {
    Optional<Employee> getById(long employeeId);

    List<EmployeeShort> getKNShortList(int k, int n);

    Employee add(Employee employee);

    Employee replaceById(long employeeId, Employee employee);

    void deleteById(long employeeId);

    long getCount();
}
