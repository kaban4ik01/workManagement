package repository;

import model.EmployeeShort;

import java.util.List;

public interface QueryableEmployeeRepository extends EmployeeRepository {
    List<EmployeeShort> getKNShortList(int k, int n, EmployeeQuery query);

    long getCount(EmployeeQuery query);
}
