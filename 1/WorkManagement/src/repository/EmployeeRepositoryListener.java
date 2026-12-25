package repository;

@FunctionalInterface
public interface EmployeeRepositoryListener {
    void onEmployeesChanged();
}
