package com.library.ui;

import com.library.models.Book;
import com.library.models.Student;
import com.library.models.Transaction;
import com.library.storage.DatabaseManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.List;

public class LibrarySwingApp extends JFrame {

    private static final int MAX_ACTIVE_BOOKS_PER_STUDENT = 3;

    private final DatabaseManager db;
    private final JLabel booksCount = new JLabel("0");
    private final JLabel studentsCount = new JLabel("0");
    private final JLabel activeIssuesCount = new JLabel("0");
    private final JLabel overdueIssuesCount = new JLabel("0");
    private final JLabel pendingFine = new JLabel("Rs. 0");

    private final JTextField bookSearchField = new JTextField();
    private final JTextField studentSearchField = new JTextField();
    private final JTable booksTable = new JTable();
    private final JTable studentsTable = new JTable();
    private final JTable dashboardActiveIssuesTable = new JTable();
    private final JTable dashboardOverdueIssuesTable = new JTable();
    private final JTable activeIssuesTable = new JTable();
    private final JTable overdueIssuesTable = new JTable();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ignored) {
                // System look and feel is a polish layer; the app works without it.
            }
            new LibrarySwingApp().setVisible(true);
        });
    }

    public LibrarySwingApp() {
        super("Library Management System");
        db = new DatabaseManager();
        configureWindow();
        setContentPane(buildShell());
        refreshAll();
    }

    private void configureWindow() {
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 760));
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                db.close();
                dispose();
                System.exit(0);
            }
        });
    }

    private JComponent buildShell() {
        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(new Color(244, 247, 251));
        shell.add(buildHeader(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tabs.addTab("Dashboard", buildDashboardPanel());
        tabs.addTab("Books", buildBooksPanel());
        tabs.addTab("Students", buildStudentsPanel());
        tabs.addTab("Circulation", buildCirculationPanel());
        shell.add(tabs, BorderLayout.CENTER);
        return shell;
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(22, 37, 58));
        header.setBorder(new EmptyBorder(18, 24, 18, 24));

        JLabel title = new JLabel("Library Management System");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));

        JLabel subtitle = new JLabel("Catalog, members, circulation, and reports");
        subtitle.setForeground(new Color(204, 215, 230));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 2));
        titleStack.setOpaque(false);
        titleStack.add(title);
        titleStack.add(subtitle);

        JButton refresh = primaryButton("Refresh");
        refresh.addActionListener(e -> refreshAll());

        header.add(titleStack, BorderLayout.WEST);
        header.add(refresh, BorderLayout.EAST);
        return header;
    }

    private JComponent buildDashboardPanel() {
        JPanel panel = contentPanel(new BorderLayout(18, 18));

        JPanel cards = new JPanel(new GridLayout(1, 5, 14, 14));
        cards.setOpaque(false);
        cards.add(metricCard("Books", booksCount, new Color(20, 94, 142)));
        cards.add(metricCard("Students", studentsCount, new Color(23, 117, 88)));
        cards.add(metricCard("Active Issues", activeIssuesCount, new Color(153, 89, 18)));
        cards.add(metricCard("Overdue", overdueIssuesCount, new Color(179, 45, 45)));
        cards.add(metricCard("Pending Fine", pendingFine, new Color(86, 75, 160)));

        JPanel lower = new JPanel(new GridLayout(1, 2, 16, 16));
        lower.setOpaque(false);
        lower.add(tableSection("Active Issues", dashboardActiveIssuesTable, null));
        lower.add(tableSection("Overdue Issues", dashboardOverdueIssuesTable, null));

        panel.add(cards, BorderLayout.NORTH);
        panel.add(lower, BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildBooksPanel() {
        JPanel panel = contentPanel(new BorderLayout(12, 12));
        JPanel toolbar = toolbar();
        configureSearchField(bookSearchField, "Search books");
        JButton search = secondaryButton("Search");
        JButton reset = secondaryButton("Reset");
        JButton add = primaryButton("Add Book");
        JButton edit = secondaryButton("Edit");
        JButton delete = dangerButton("Delete");

        search.addActionListener(e -> refreshBooks(db.searchBooks(bookSearchField.getText().trim())));
        reset.addActionListener(e -> {
            bookSearchField.setText("");
            refreshBooks(db.getAllBooks());
        });
        add.addActionListener(e -> showBookDialog(null));
        edit.addActionListener(e -> editSelectedBook());
        delete.addActionListener(e -> deleteSelectedBook());

        toolbar.add(bookSearchField);
        toolbar.add(search);
        toolbar.add(reset);
        toolbar.add(Box.createHorizontalStrut(12));
        toolbar.add(add);
        toolbar.add(edit);
        toolbar.add(delete);

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(wrapTable(booksTable), BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildStudentsPanel() {
        JPanel panel = contentPanel(new BorderLayout(12, 12));
        JPanel toolbar = toolbar();
        configureSearchField(studentSearchField, "Search students");
        JButton search = secondaryButton("Search");
        JButton reset = secondaryButton("Reset");
        JButton add = primaryButton("Add Student");
        JButton edit = secondaryButton("Edit");
        JButton delete = dangerButton("Delete");

        search.addActionListener(e -> refreshStudents(db.searchStudents(studentSearchField.getText().trim())));
        reset.addActionListener(e -> {
            studentSearchField.setText("");
            refreshStudents(db.getAllStudents());
        });
        add.addActionListener(e -> showStudentDialog(null));
        edit.addActionListener(e -> editSelectedStudent());
        delete.addActionListener(e -> deleteSelectedStudent());

        toolbar.add(studentSearchField);
        toolbar.add(search);
        toolbar.add(reset);
        toolbar.add(Box.createHorizontalStrut(12));
        toolbar.add(add);
        toolbar.add(edit);
        toolbar.add(delete);

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(wrapTable(studentsTable), BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildCirculationPanel() {
        JPanel panel = contentPanel(new BorderLayout(16, 16));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);

        JButton issue = primaryButton("Issue Book");
        JButton returnBook = secondaryButton("Return");
        JButton renew = secondaryButton("Renew");
        JButton refresh = secondaryButton("Refresh");

        issue.addActionListener(e -> showIssueDialog());
        returnBook.addActionListener(e -> returnSelectedTransaction());
        renew.addActionListener(e -> renewSelectedTransaction());
        refresh.addActionListener(e -> refreshAll());

        actions.add(issue);
        actions.add(returnBook);
        actions.add(renew);
        actions.add(refresh);

        JPanel tables = new JPanel(new GridLayout(1, 2, 16, 16));
        tables.setOpaque(false);
        tables.add(tableSection("Active Issues", activeIssuesTable, null));
        tables.add(tableSection("Overdue Issues", overdueIssuesTable, null));

        panel.add(actions, BorderLayout.NORTH);
        panel.add(tables, BorderLayout.CENTER);
        return panel;
    }

    private JPanel contentPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(new Color(244, 247, 251));
        panel.setBorder(new EmptyBorder(20, 24, 24, 24));
        return panel;
    }

    private JPanel metricCard(String label, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(8, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, accent),
                new EmptyBorder(18, 18, 16, 18)
        ));
        JLabel name = new JLabel(label);
        name.setForeground(new Color(88, 99, 112));
        name.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        valueLabel.setForeground(new Color(25, 35, 45));
        card.add(name, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JComponent tableSection(String title, JTable table, JComponent toolbar) {
        JPanel section = new JPanel(new BorderLayout(0, 10));
        section.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(new Font("Segoe UI", Font.BOLD, 17));
        label.setForeground(new Color(33, 47, 61));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(label, BorderLayout.WEST);
        if (toolbar != null) top.add(toolbar, BorderLayout.EAST);
        section.add(top, BorderLayout.NORTH);
        section.add(wrapTable(table), BorderLayout.CENTER);
        return section;
    }

    private JScrollPane wrapTable(JTable table) {
        styleTable(table);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(218, 224, 232)));
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(30);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(232, 237, 244));
        table.getTableHeader().setForeground(new Color(34, 45, 60));
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setBorder(new EmptyBorder(0, 8, 0, 8));
        table.setDefaultRenderer(Object.class, renderer);
    }

    private JPanel toolbar() {
        JPanel toolbar = new JPanel();
        toolbar.setLayout(new BoxLayout(toolbar, BoxLayout.X_AXIS));
        toolbar.setOpaque(false);
        return toolbar;
    }

    private void configureSearchField(JTextField field, String tooltip) {
        field.setMaximumSize(new Dimension(320, 34));
        field.setPreferredSize(new Dimension(320, 34));
        field.setToolTipText(tooltip);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
    }

    private JButton primaryButton(String text) {
        JButton button = button(text);
        button.setBackground(new Color(34, 93, 148));
        button.setForeground(Color.WHITE);
        return button;
    }

    private JButton secondaryButton(String text) {
        JButton button = button(text);
        button.setBackground(new Color(235, 240, 246));
        button.setForeground(new Color(32, 45, 59));
        return button;
    }

    private JButton dangerButton(String text) {
        JButton button = button(text);
        button.setBackground(new Color(186, 61, 61));
        button.setForeground(Color.WHITE);
        return button;
    }

    private JButton button(String text) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setBorder(new EmptyBorder(8, 14, 8, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void refreshAll() {
        refreshDashboard();
        refreshBooks(db.getAllBooks());
        refreshStudents(db.getAllStudents());
        refreshTransactions();
    }

    private void refreshDashboard() {
        List<Transaction> overdue = db.getOverdueTransactions();
        int fine = overdue.stream().mapToInt(Transaction::calculateFine).sum();
        booksCount.setText(String.valueOf(db.countBooks()));
        studentsCount.setText(String.valueOf(db.countStudents()));
        activeIssuesCount.setText(String.valueOf(db.countActiveIssues()));
        overdueIssuesCount.setText(String.valueOf(db.countOverdueIssues()));
        pendingFine.setText("Rs. " + fine);
    }

    private void refreshBooks(List<Book> books) {
        DefaultTableModel model = model("ID", "Title", "Author", "Category", "Rack", "Year", "Available", "Total", "ISBN");
        for (Book b : books) {
            model.addRow(new Object[]{
                    b.getId(), b.getTitle(), b.getAuthor(), b.getCategory(), b.getRackLocation(),
                    b.getPublicationYear() == 0 ? "" : b.getPublicationYear(),
                    b.getAvailableCopies(), b.getTotalCopies(), b.getIsbn()
            });
        }
        booksTable.setModel(model);
    }

    private void refreshStudents(List<Student> students) {
        DefaultTableModel model = model("ID", "Name", "Student ID", "Department", "Phone", "Email", "Status");
        for (Student s : students) {
            model.addRow(new Object[]{
                    s.getId(), s.getName(), s.getStudentId(), s.getDepartment(), s.getPhone(),
                    s.getEmail(), s.isActive() ? "Active" : "Inactive"
            });
        }
        studentsTable.setModel(model);
    }

    private void refreshTransactions() {
        List<Transaction> active = db.getActiveTransactions();
        List<Transaction> overdue = db.getOverdueTransactions();
        refreshTransactionTable(activeIssuesTable, active);
        refreshTransactionTable(overdueIssuesTable, overdue);
        refreshTransactionTable(dashboardActiveIssuesTable, active);
        refreshTransactionTable(dashboardOverdueIssuesTable, overdue);
    }

    private void refreshTransactionTable(JTable table, List<Transaction> transactions) {
        DefaultTableModel model = model("TXN ID", "Book ID", "Student ID", "Issued", "Due", "Renewals", "Fine", "Status");
        for (Transaction t : transactions) {
            model.addRow(new Object[]{
                    t.getId(), t.getBookId(), t.getStudentId(), t.getIssueDate(), t.getDueDate(),
                    t.getRenewals(), "Rs. " + t.calculateFine(), t.isOverdue() ? "Overdue" : t.getStatus()
            });
        }
        table.setModel(model);
    }

    private DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void showBookDialog(Book existing) {
        JTextField title = text(existing == null ? "" : existing.getTitle());
        JTextField author = text(existing == null ? "" : existing.getAuthor());
        JTextField isbn = text(existing == null ? "" : existing.getIsbn());
        JTextField category = text(existing == null ? "General" : existing.getCategory());
        JTextField publisher = text(existing == null ? "" : existing.getPublisher());
        JSpinner year = new JSpinner(new SpinnerNumberModel(existing == null ? 0 : existing.getPublicationYear(), 0, 3000, 1));
        JTextField rack = text(existing == null ? "" : existing.getRackLocation());
        JSpinner copies = new JSpinner(new SpinnerNumberModel(existing == null ? 1 : existing.getTotalCopies(), 1, 999, 1));

        JPanel form = formPanel();
        addField(form, "Title", title);
        addField(form, "Author", author);
        addField(form, "ISBN", isbn);
        addField(form, "Category", category);
        addField(form, "Publisher", publisher);
        addField(form, "Publication Year", year);
        addField(form, "Rack Location", rack);
        addField(form, "Total Copies", copies);

        int result = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Add Book" : "Edit Book", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        if (title.getText().trim().isEmpty() || author.getText().trim().isEmpty()) {
            showError("Title and author are required.");
            return;
        }

        boolean success;
        if (existing == null) {
            Book book = new Book(title.getText().trim(), author.getText().trim(), isbn.getText().trim(),
                    defaultText(category.getText(), "General"), publisher.getText().trim(), (Integer) year.getValue(),
                    rack.getText().trim(), (Integer) copies.getValue());
            success = db.insertBook(book);
        } else {
            int issued = existing.getIssuedCopies();
            int total = (Integer) copies.getValue();
            if (total < issued) {
                showError("Total copies cannot be less than issued copies: " + issued);
                return;
            }
            existing.setTitle(title.getText().trim());
            existing.setAuthor(author.getText().trim());
            existing.setIsbn(isbn.getText().trim());
            existing.setCategory(defaultText(category.getText(), "General"));
            existing.setPublisher(publisher.getText().trim());
            existing.setPublicationYear((Integer) year.getValue());
            existing.setRackLocation(rack.getText().trim());
            existing.setTotalCopies(total);
            existing.setAvailableCopies(total - issued);
            success = db.updateBook(existing);
        }

        if (success) {
            showInfo(existing == null ? "Book added." : "Book updated.");
            refreshAll();
        } else {
            showError("Book could not be saved. Check duplicate ISBN or database rules.");
        }
    }

    private void editSelectedBook() {
        Integer id = selectedId(booksTable, 0);
        if (id == null) {
            showError("Select a book first.");
            return;
        }
        Book book = db.getBookById(id);
        if (book == null) {
            showError("Book not found.");
            refreshAll();
            return;
        }
        showBookDialog(book);
    }

    private void deleteSelectedBook() {
        Integer id = selectedId(booksTable, 0);
        if (id == null) {
            showError("Select a book first.");
            return;
        }
        if (db.countActiveIssuesForBook(id) > 0) {
            showError("This book has active issues and cannot be deleted.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected book?", "Delete Book",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION && db.deleteBook(id)) {
            refreshAll();
            showInfo("Book deleted.");
        } else if (confirm == JOptionPane.YES_OPTION) {
            showError("Book could not be deleted. Existing transaction history may still reference it.");
        }
    }

    private void showStudentDialog(Student existing) {
        JTextField name = text(existing == null ? "" : existing.getName());
        JTextField studentId = text(existing == null ? "" : existing.getStudentId());
        JTextField email = text(existing == null ? "" : existing.getEmail());
        JTextField phone = text(existing == null ? "" : existing.getPhone());
        JTextField department = text(existing == null ? "General" : existing.getDepartment());
        JCheckBox active = new JCheckBox("Active", existing == null || existing.isActive());

        JPanel form = formPanel();
        addField(form, "Full Name", name);
        addField(form, "Student ID", studentId);
        addField(form, "Email", email);
        addField(form, "Phone", phone);
        addField(form, "Department", department);
        addField(form, "Status", active);

        int result = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Add Student" : "Edit Student", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        if (name.getText().trim().isEmpty() || studentId.getText().trim().isEmpty()) {
            showError("Name and student ID are required.");
            return;
        }

        boolean success;
        if (existing == null) {
            Student student = new Student(name.getText().trim(), studentId.getText().trim().toUpperCase(),
                    email.getText().trim(), phone.getText().trim(), defaultText(department.getText(), "General"));
            success = db.insertStudent(student);
        } else {
            existing.setName(name.getText().trim());
            existing.setStudentId(studentId.getText().trim().toUpperCase());
            existing.setEmail(email.getText().trim());
            existing.setPhone(phone.getText().trim());
            existing.setDepartment(defaultText(department.getText(), "General"));
            existing.setActive(active.isSelected());
            success = db.updateStudent(existing);
        }

        if (success) {
            showInfo(existing == null ? "Student added." : "Student updated.");
            refreshAll();
        } else {
            showError("Student could not be saved. Check duplicate student ID or database rules.");
        }
    }

    private void editSelectedStudent() {
        Integer id = selectedId(studentsTable, 0);
        if (id == null) {
            showError("Select a student first.");
            return;
        }
        Student student = db.getStudentById(id);
        if (student == null) {
            showError("Student not found.");
            refreshAll();
            return;
        }
        showStudentDialog(student);
    }

    private void deleteSelectedStudent() {
        Integer id = selectedId(studentsTable, 0);
        if (id == null) {
            showError("Select a student first.");
            return;
        }
        if (db.countActiveIssuesForStudent(id) > 0) {
            showError("This student has active issues and cannot be deleted.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected student?", "Delete Student",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION && db.deleteStudent(id)) {
            refreshAll();
            showInfo("Student deleted.");
        } else if (confirm == JOptionPane.YES_OPTION) {
            showError("Student could not be deleted. Existing transaction history may still reference this record.");
        }
    }

    private void showIssueDialog() {
        JSpinner bookId = new JSpinner(new SpinnerNumberModel(1, 1, 999999, 1));
        JSpinner studentId = new JSpinner(new SpinnerNumberModel(1, 1, 999999, 1));
        JPanel form = formPanel();
        addField(form, "Book ID", bookId);
        addField(form, "Student DB ID", studentId);
        int result = JOptionPane.showConfirmDialog(this, form, "Issue Book",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;
        issueBook((Integer) bookId.getValue(), (Integer) studentId.getValue());
    }

    private void issueBook(int bookId, int studentId) {
        Book book = db.getBookById(bookId);
        if (book == null) {
            showError("Book not found.");
            return;
        }
        Student student = db.getStudentById(studentId);
        if (student == null) {
            showError("Student not found.");
            return;
        }
        if (!student.isActive()) {
            showError("This student account is inactive.");
            return;
        }
        if (!book.isAvailable()) {
            showError("No available copies for this book.");
            return;
        }
        if (db.hasActiveIssue(bookId, studentId)) {
            showError("This student already has this book issued.");
            return;
        }
        if (db.countActiveIssuesForStudent(studentId) >= MAX_ACTIVE_BOOKS_PER_STUDENT) {
            showError("Student has reached the active issue limit of " + MAX_ACTIVE_BOOKS_PER_STUDENT + " books.");
            return;
        }
        Transaction transaction = new Transaction(bookId, studentId, LocalDate.now());
        if (!db.insertTransaction(transaction)) {
            showError("Transaction could not be created.");
            return;
        }
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        db.updateBookAvailability(book);
        refreshAll();
        showInfo("Book issued. Due date: " + transaction.getDueDate());
    }

    private void returnSelectedTransaction() {
        Integer id = selectedTransactionId();
        if (id == null) {
            showError("Select an active transaction first.");
            return;
        }
        Transaction t = db.getTransactionById(id);
        if (t == null || "RETURNED".equals(t.getStatus())) {
            showError("Transaction is not active.");
            return;
        }
        t.setStatus("RETURNED");
        t.setReturnDate(LocalDate.now());
        if (!db.updateTransaction(t)) {
            showError("Transaction could not be updated.");
            return;
        }
        Book book = db.getBookById(t.getBookId());
        if (book != null) {
            book.setAvailableCopies(Math.min(book.getAvailableCopies() + 1, book.getTotalCopies()));
            db.updateBookAvailability(book);
        }
        refreshAll();
        showInfo(t.isOverdue() ? "Returned with fine: Rs. " + t.calculateFine() : "Returned on time.");
    }

    private void renewSelectedTransaction() {
        Integer id = selectedTransactionId();
        if (id == null) {
            showError("Select an active transaction first.");
            return;
        }
        Transaction t = db.getTransactionById(id);
        if (t == null || !t.canRenew()) {
            showError("This transaction cannot be renewed.");
            return;
        }
        t.renew();
        if (db.updateTransaction(t)) {
            refreshAll();
            showInfo("Renewed. New due date: " + t.getDueDate());
        }
    }

    private Integer selectedTransactionId() {
        Integer activeId = selectedId(activeIssuesTable, 0);
        if (activeId != null) return activeId;
        return selectedId(overdueIssuesTable, 0);
    }

    private Integer selectedId(JTable table, int column) {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        int modelRow = table.convertRowIndexToModel(row);
        Object value = table.getModel().getValueAt(modelRow, column);
        if (value instanceof Integer intValue) return intValue;
        return Integer.parseInt(String.valueOf(value));
    }

    private JTextField text(String value) {
        JTextField field = new JTextField(value);
        field.setPreferredSize(new Dimension(240, 30));
        return field;
    }

    private JPanel formPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(8, 8, 8, 8));
        return form;
    }

    private void addField(JPanel form, String label, JComponent component) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridx = 0;
        gbc.gridy = form.getComponentCount() / 2;
        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setPreferredSize(new Dimension(120, 26));
        form.add(fieldLabel, gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        form.add(component, gbc);
    }

    private String defaultText(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) return fallback;
        return value.trim();
    }

    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Library Management System", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Library Management System", JOptionPane.ERROR_MESSAGE);
    }
}
