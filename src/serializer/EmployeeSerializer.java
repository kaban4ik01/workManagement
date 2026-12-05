package serializer;

import model.Employee;

import java.io.IOException;
import java.util.List;

public interface EmployeeSerializer {
    List<Employee> readAll() throws IOException;

    void writeAll(List<Employee> employees) throws IOException;
}
