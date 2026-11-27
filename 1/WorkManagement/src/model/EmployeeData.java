package model;

import java.math.BigDecimal;

/** Данные для добавления или замены сотрудника. ID задаёт репозиторий. */
public record EmployeeData(String lastName, String firstName, String patronymic,
                           String phone, String email, BigDecimal salary) {
    public EmployeeData {
        Employee.validateLastName(lastName);
        Employee.validateFirstName(firstName);
        Employee.validatePatronymic(patronymic);
        phone = EmployeeValidation.normalizePhone(phone);
        Employee.validateEmail(email);
        Employee.validateSalary(salary);
    }
}
