package view;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;

public final class EmployeeFormFrame extends JDialog {
    private static final long serialVersionUID = 1L;

    private final JTextField lastNameField = new JTextField(25);
    private final JTextField firstNameField = new JTextField(25);
    private final JTextField patronymicField = new JTextField(25);
    private final JTextField phoneField = new JTextField(25);
    private final JTextField emailField = new JTextField(25);
    private final JTextField salaryField = new JTextField(25);
    private final JTextField[] fields = {
        lastNameField, firstNameField, patronymicField, phoneField, emailField, salaryField
    };
    private String saveButtonText = "Сохранить";
    private final JButton saveButton = new JButton(saveButtonText);
    private final JButton cancelButton = new JButton("Отмена");

    public EmployeeFormFrame(JFrame owner) {
        super(owner, "Сотрудник", ModalityType.DOCUMENT_MODAL);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));
        JPanel form = new JPanel(new GridBagLayout());
        String[] labels = {"Фамилия", "Имя", "Отчество", "Телефон", "Email", "Оклад, ₽"};
        String[] names = {"lastName", "firstName", "patronymic", "phone", "email", "salary"};
        for (int row = 0; row < fields.length; row++) {
            JLabel label = new JLabel(labels[row]);
            label.setLabelFor(fields[row]);
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = 0;
            labelConstraints.gridy = row;
            labelConstraints.anchor = GridBagConstraints.LINE_START;
            labelConstraints.insets = new Insets(6, 0, 6, 20);
            form.add(label, labelConstraints);

            fields[row].setName(names[row]);
            GridBagConstraints fieldConstraints = new GridBagConstraints();
            fieldConstraints.gridx = 1;
            fieldConstraints.gridy = row;
            fieldConstraints.weightx = 1;
            fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
            fieldConstraints.insets = new Insets(4, 0, 4, 0);
            form.add(fields[row], fieldConstraints);
        }
        content.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(cancelButton);
        buttons.add(saveButton);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(saveButton);
        setMinimumSize(new Dimension(480, 360));
        pack();
        setLocationRelativeTo(owner);
    }

    public String getLastName() {
        return lastNameField.getText();
    }

    public String getFirstName() {
        return firstNameField.getText();
    }

    public String getPatronymic() {
        return patronymicField.getText();
    }

    public String getPhone() {
        return phoneField.getText();
    }

    public String getEmail() {
        return emailField.getText();
    }

    public String getSalary() {
        return salaryField.getText();
    }

    public void setSaveButtonText(String text) {
        saveButtonText = text;
        saveButton.setText(text);
    }

    public void setFields(String[] values) {
        for (int index = 0; index < fields.length; index++) {
            fields[index].setText(values[index]);
            fields[index].setCaretPosition(0);
        }
    }

    public void setLoading(boolean loading) {
        for (JTextField field : fields) {
            field.setEnabled(!loading);
        }
        saveButton.setEnabled(!loading);
        setCursor(Cursor.getPredefinedCursor(loading ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    public void setSaving(boolean saving) {
        for (JTextField field : fields) {
            field.setEnabled(!saving);
        }
        saveButton.setEnabled(!saving);
        cancelButton.setEnabled(!saving);
        saveButton.setText(saving ? "Сохранение…" : saveButtonText);
        setCursor(Cursor.getPredefinedCursor(saving ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    public void setOnSave(Runnable action) {
        saveButton.addActionListener(event -> action.run());
    }

    public void setOnClose(Runnable action) {
        cancelButton.addActionListener(event -> action.run());
        getRootPane()
                .getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "close");
        getRootPane()
                .getActionMap()
                .put(
                        "close",
                        new AbstractAction() {
                            private static final long serialVersionUID = 1L;

                            @Override
                            public void actionPerformed(ActionEvent event) {
                                action.run();
                            }
                        });
        addWindowListener(
                new WindowAdapter() {
                    @Override
                    public void windowClosing(WindowEvent event) {
                        action.run();
                    }
                });
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }
}
