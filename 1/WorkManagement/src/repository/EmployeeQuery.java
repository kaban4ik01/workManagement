package repository;

import java.math.BigDecimal;

public record EmployeeQuery(
        String lastName, BigDecimal minSalary, BigDecimal maxSalary, Sort sort) {
    public enum Sort {
        ID_ASC,
        ID_DESC,
        LAST_NAME_ASC,
        LAST_NAME_DESC,
        SALARY_ASC,
        SALARY_DESC
    }

    public EmployeeQuery {
        lastName = lastName == null ? "" : lastName.strip();
        sort = sort == null ? Sort.ID_ASC : sort;
        validateSalaryBound(minSalary);
        validateSalaryBound(maxSalary);
        if (minSalary != null && maxSalary != null && minSalary.compareTo(maxSalary) > 0) {
            throw new IllegalArgumentException(
                    "Минимальный оклад не должен превышать максимальный.");
        }
    }

    public static EmployeeQuery all() {
        return new EmployeeQuery("", null, null, Sort.ID_ASC);
    }

    private static void validateSalaryBound(BigDecimal salary) {
        if (salary != null && (salary.signum() < 0 || salary.stripTrailingZeros().scale() > 2)) {
            throw new IllegalArgumentException(
                    "Граница оклада должна быть неотрицательной и с точностью до копеек.");
        }
    }
}
