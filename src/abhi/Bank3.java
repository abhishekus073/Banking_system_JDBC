package abhi;

import javax.swing.*;
import javax.swing.table.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.time.LocalDate;
import java.util.Arrays;


public class Bank3 {
 
    private static final String DB_URL  = "jdbc:mysql://localhost:3306/bankdb?serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "abhi";
    // -----------------------------------

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    // ----------------- Utilities -----------------
    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    private Double getBalance(Connection c, String accno) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT balance FROM accounts WHERE accno = ?")) {
            ps.setString(1, accno);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble("balance") : null;
            }
        }
    }

    private String getAccountName(Connection c, String accno) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT name FROM accounts WHERE accno = ?")) {
            ps.setString(1, accno);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("name") : null;
            }
        }
    }

    private void updateBalance(Connection c, String accno, double newBal) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE accounts SET balance = ? WHERE accno = ?")) {
            ps.setDouble(1, newBal);
            ps.setString(2, accno);
            ps.executeUpdate();
        }
    }

    private void insertTransaction(Connection c, String accno, LocalDate date, double amount, double balance, String type) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO transactions(accno, tx_date, amount, balance, tx_type) VALUES(?,?,?,?,?)")) {
            ps.setString(1, accno);
            ps.setDate(2, Date.valueOf(date));
            ps.setDouble(3, amount);
            ps.setDouble(4, balance);
            ps.setString(5, type);
            ps.executeUpdate();
        }
    }

    // DocumentFilter that allows only digits and optional dot
    static class NumericFilter extends DocumentFilter {
        @Override
        public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr) throws BadLocationException {
            if (isNumeric(string)) super.insertString(fb, offset, string, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) throws BadLocationException {
            if (isNumeric(text)) super.replace(fb, offset, length, text, attrs);
        }

        private boolean isNumeric(String s) {
            return s == null || s.isEmpty() || s.matches("[0-9.]*");
        }
    }

    // ----------------- Login / Signup -----------------
    public void logsign() {
        JFrame J24 = new JFrame("Bank");
        J24.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        J24.setSize(1000,600);
        J24.setLocationRelativeTo(null);
        JPanel P24 = new JPanel(null);
        P24.setBackground(Color.WHITE);
        J24.setContentPane(P24);

        JLabel L1 = new JLabel("BANKING SYSTEM", SwingConstants.CENTER);
        L1.setBounds(200,30,600,80);
        L1.setFont(new Font("SansSerif", Font.BOLD, 44));
        P24.add(L1);

        JButton B1 = new JButton("Signup");
        B1.setBounds(340,220,320,60);
        B1.setFont(new Font("Arial", Font.PLAIN, 28));
        P24.add(B1);

        JButton B2 = new JButton("Login");
        B2.setBounds(340,320,320,60);
        B2.setFont(new Font("Arial", Font.PLAIN, 28));
        P24.add(B2);

        B1.addActionListener(e -> signup(J24));
        B2.addActionListener(e -> login(J24));

        J24.setVisible(true);
    }

    public void signup(JFrame parent) {
        JFrame J = new JFrame("Signup");
        J.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        J.setSize(900,600);
        J.setLocationRelativeTo(parent);
        JPanel P = new JPanel(null);

        JLabel L = new JLabel("Account Signup", SwingConstants.CENTER);
        L.setBounds(200,30,500,80);
        L.setFont(new Font("SansSerif", Font.BOLD, 36));
        P.add(L);

        JLabel lu = new JLabel("User Name");
        lu.setBounds(230,160,200,30);
        lu.setFont(new Font("Arial", Font.PLAIN, 24));
        P.add(lu);

        JTextField tu = new JTextField();
        tu.setBounds(420,160,300,30);
        P.add(tu);

        JLabel lp = new JLabel("Password");
        lp.setBounds(230,220,200,30);
        lp.setFont(new Font("Arial", Font.PLAIN, 24));
        P.add(lp);

        JPasswordField pp = new JPasswordField();
        pp.setBounds(420,220,300,30);
        P.add(pp);

        JButton ok = new JButton("OK");
        ok.setBounds(420,300,100,35);
        ok.setFont(new Font("Arial", Font.PLAIN, 18));
        P.add(ok);

        JButton close = new JButton("Close");
        close.setBounds(540,300,120,35);
        close.setFont(new Font("Arial", Font.PLAIN, 18));
        P.add(close);

        ok.addActionListener(ae -> {
            String user = tu.getText().trim();
            String pass = new String(pp.getPassword());
            if (user.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(J, "Enter username & password");
                return;
            }
            String hash = sha256(pass);
            try (Connection c = getConnection();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO users(username,password) VALUES(?,?)")) {
                ps.setString(1, user);
                ps.setString(2, hash);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(J, "Signed Up Successfully");
                J.dispose();
            } catch (SQLIntegrityConstraintViolationException ex) {
                JOptionPane.showMessageDialog(J, "Username already exists");
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(J, "Error: "+ex.getMessage());
            }
            // clear password from memory
            Arrays.fill(pass.toCharArray(), '\0');
        });

        close.addActionListener(e -> J.dispose());

        J.setContentPane(P);
        J.setVisible(true);
    }

    public void login(JFrame parent) {
        JFrame J1 = new JFrame("Bank - Login");
        J1.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        J1.setSize(1000,600);
        J1.setLocationRelativeTo(parent);
        JPanel P1 = new JPanel(null);

        JLabel L1 = new JLabel("Account Login", SwingConstants.CENTER);
        L1.setBounds(250,30,500,80);
        L1.setFont(new Font("SansSerif",Font.BOLD,44));
        P1.add(L1);

        JLabel L2 = new JLabel("User Name ");
        L2.setBounds(230,180,200,30);
        L2.setFont(new Font("Arial",Font.PLAIN,30));
        P1.add(L2);

        JTextField T1 = new JTextField();
        T1.setBounds(450,180,300,30);
        P1.add(T1);

        JLabel L3 = new JLabel("Password  ");
        L3.setBounds(230,250,200,30);
        L3.setFont(new Font("Arial",Font.PLAIN,30));
        P1.add(L3);

        JPasswordField PF = new JPasswordField();
        PF.setBounds(450,250,300,30);
        P1.add(PF);

        JButton B1 = new JButton("OK");
        B1.setBounds(420,340,100,35);
        B1.setFont(new Font("Arial",Font.PLAIN,22));
        P1.add(B1);

        JButton B2 = new JButton("Close");
        B2.setBounds(550,340,100,35);
        B2.setFont(new Font("Arial",Font.PLAIN,22));
        P1.add(B2);

        B1.addActionListener(e -> {
            String UN = T1.getText().trim();
            char[] pwd = PF.getPassword();
            String P = new String(pwd);
            if (UN.isEmpty() || P.isEmpty()) {
                JOptionPane.showMessageDialog(J1, "Enter username & password");
                return;
            }
            String hash = sha256(P);
            try (Connection c = getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT username FROM users WHERE username=? AND password=?")) {
                ps.setString(1, UN);
                ps.setString(2, hash);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        JOptionPane.showMessageDialog(J1, "Login Successful");
                        J1.dispose();
                        Menu(null);
                    } else {
                        JOptionPane.showMessageDialog(J1, "Invalid Username or password");
                    }
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(J1, "DB Error: " + ex.getMessage());
            } finally {
                // clear sensitive data
                Arrays.fill(pwd, '\0');
            }
        });

        B2.addActionListener(e -> J1.dispose());

        J1.setContentPane(P1);
        J1.setVisible(true);
    }

    // ----------------- Menu -----------------
    public void Menu(JFrame F) {
        JFrame J2 = new JFrame("BANK");
        J2.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        J2.setSize(1000,600);
        J2.setLocationRelativeTo(F);
        JPanel P2 = new JPanel(null);

        JLabel LB1 = new JLabel("MENU", SwingConstants.CENTER);
        LB1.setBounds(250,30,500,80);
        LB1.setFont(new Font("SansSerif",Font.BOLD,44));
        P2.add(LB1);

        JButton B2 = new JButton(" New Account ");
        B2.setBounds(330,150,320,40);
        B2.setFont(new Font("Arial",Font.PLAIN,25));
        P2.add(B2);

        JButton B3 = new JButton(" Deposit ");
        B3.setBounds(330,210,320,40);
        B3.setFont(new Font("Arial",Font.PLAIN,25));
        P2.add(B3);

        JButton B4 = new JButton(" Withdraw ");
        B4.setBounds(330,270,320,40);
        B4.setFont(new Font("Arial",Font.PLAIN,25));
        P2.add(B4);

        JButton B5 = new JButton(" List ");
        B5.setBounds(330,330,320,40);
        B5.setFont(new Font("Arial",Font.PLAIN,25));
        P2.add(B5);

        JButton B22 = new JButton("  MiniStatement ");
        B22.setBounds(330,390,320,40);
        B22.setFont(new Font("Arial",Font.PLAIN,25));
        P2.add(B22);

        JButton B15 = new JButton(" Close ");
        B15.setBounds(680,450,110,30);
        B15.setFont(new Font("Arial",Font.PLAIN,25));
        B15.setBackground(Color.RED);
        B15.setForeground(Color.WHITE);
        P2.add(B15);

        B15.addActionListener(e -> J2.dispose());
        B2.addActionListener(e -> Accopen(J2));
        B3.addActionListener(e -> Deposite(J2));
        B4.addActionListener(e -> Withdraw(J2));
        B5.addActionListener(e -> List(J2));
        B22.addActionListener(e -> MiniStatement(J2));

        J2.setContentPane(P2);
        J2.setVisible(true);
    }

    // ----------------- New Account -----------------
    public void Accopen(JFrame G) {
        JFrame J3 = new JFrame("ACCOUNT OPENING");
        J3.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        J3.setSize(900,600);
        J3.setLocationRelativeTo(G);
        JPanel P3 = new JPanel(null);

        JLabel LB1 = new JLabel("ACCOUNT OPENING", SwingConstants.CENTER);
        LB1.setBounds(150,30,600,60);
        LB1.setFont(new Font("SansSerif",Font.BOLD,34));
        P3.add(LB1);

        JLabel LB2 = new JLabel("Account No. ");
        LB2.setBounds(200,140,200,30);
        LB2.setFont(new Font("Arial",Font.PLAIN,24));
        P3.add(LB2);
        JTextField T2 = new JTextField();
        T2.setBounds(420,140,300,30);
        P3.add(T2);

        JLabel L3 = new JLabel("Name  ");
        L3.setBounds(200,200,200,30);
        L3.setFont(new Font("Arial",Font.PLAIN,24));
        P3.add(L3);
        JTextField T5 = new JTextField();
        T5.setBounds(420,200,300,30);
        P3.add(T5);

        JLabel L4 = new JLabel("Amount  ");
        L4.setBounds(200,260,200,30);
        L4.setFont(new Font("Arial",Font.PLAIN,24));
        P3.add(L4);
        JTextField T4 = new JTextField();
        T4.setBounds(420,260,300,30);
        ((AbstractDocument)T4.getDocument()).setDocumentFilter(new NumericFilter());
        P3.add(T4);

        JLabel L5 = new JLabel("Type ");
        L5.setBounds(200,320,200,30);
        L5.setFont(new Font("Arial",Font.PLAIN,24));
        P3.add(L5);
        JTextField T3 = new JTextField();
        T3.setBounds(420,320,300,30);
        P3.add(T3);

        JButton B6 = new JButton(" OK ");
        B6.setBounds(420,400,95,35);
        B6.setFont(new Font("Arial",Font.PLAIN,20));
        P3.add(B6);

        JButton B16 = new JButton(" Close ");
        B16.setBounds(540,400,110,35);
        B16.setFont(new Font("Arial",Font.PLAIN,20));
        P3.add(B16);

        B16.addActionListener(e -> J3.dispose());

        B6.addActionListener(e -> {
            String Accno = T2.getText().trim();
            String Name = T5.getText().trim();
            String Amount = T4.getText().trim();
            String TYPE = T3.getText().trim();
            if (Accno.isEmpty() || Name.isEmpty() || Amount.isEmpty()) {
                JOptionPane.showMessageDialog(J3, "Fill required fields");
                return;
            }
            try (Connection c = getConnection();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO accounts(accno,name,balance,type) VALUES(?,?,?,?)")) {
                ps.setString(1, Accno);
                ps.setString(2, Name);
                ps.setDouble(3, Double.parseDouble(Amount));
                ps.setString(4, TYPE);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(J3, "Account created successfully");
                J3.dispose();
            } catch (SQLIntegrityConstraintViolationException ex) {
                JOptionPane.showMessageDialog(J3, "Account number already exists");
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(J3, "DB Error: " + ex.getMessage());
            }
        });

        J3.setContentPane(P3);
        J3.setVisible(true);
    }

    // ----------------- Deposit -----------------
    public void Deposite(JFrame H) {
        JFrame J4 = new JFrame("Deposit");
        J4.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        J4.setSize(1000,600);
        J4.setLocationRelativeTo(H);
        JPanel P4 = new JPanel(null);

        JLabel LB6 = new JLabel("Deposit", SwingConstants.CENTER);
        LB6.setBounds(300,30,400,60);
        LB6.setFont(new Font("SansSerif",Font.BOLD,36));
        P4.add(LB6);

        JLabel LB7 = new JLabel("Account No. ");
        LB7.setBounds(180,120,200,30);
        LB7.setFont(new Font("Arial",Font.PLAIN,24));
        P4.add(LB7);
        JTextField T2 = new JTextField();
        T2.setBounds(360,120,300,30);
        P4.add(T2);

        JLabel nameLabel = new JLabel(" ");
        nameLabel.setBounds(670,120,260,30);
        nameLabel.setFont(new Font("Arial", Font.PLAIN, 18));
        P4.add(nameLabel);

        JLabel LB8 = new JLabel("Date  ");
        LB8.setBounds(180,180,200,30);
        LB8.setFont(new Font("Arial",Font.PLAIN,24));
        P4.add(LB8);
        JTextField T5 = new JTextField((LocalDate.now()).toString());
        T5.setBounds(360,180,300,30);
        T5.setEditable(false);
        P4.add(T5);

        JLabel LB9 = new JLabel("Deposit Amount  ");
        LB9.setBounds(180,240,200,30);
        LB9.setFont(new Font("Arial",Font.PLAIN,24));
        P4.add(LB9);
        JTextField T4 = new JTextField();
        T4.setBounds(360,240,300,30);
        ((AbstractDocument)T4.getDocument()).setDocumentFilter(new NumericFilter());
        P4.add(T4);

        JLabel LB10 = new JLabel("Balance ");
        LB10.setBounds(180,300,200,30);
        LB10.setFont(new Font("Arial",Font.PLAIN,24));
        P4.add(LB10);
        JTextField T3 = new JTextField();
        T3.setBounds(360,300,300,30);
        T3.setEditable(false);
        P4.add(T3);

        JButton B7 = new JButton(" OK ");
        B7.setBounds(420,380,95,35);
        B7.setFont(new Font("Arial",Font.PLAIN,20));
        P4.add(B7);

        JButton B17 = new JButton(" Close ");
        B17.setBounds(540,380,110,35);
        B17.setFont(new Font("Arial",Font.PLAIN,20));
        P4.add(B17);

        B17.addActionListener(e -> J4.dispose());

        // fetch balance and name when account loses focus
        T2.addFocusListener(new FocusAdapter() {
            public void focusLost(FocusEvent e) {
                String ano = T2.getText().trim();
                if (ano.isEmpty()) return;
                try (Connection c = getConnection()) {
                    Double bal = getBalance(c, ano);
                    String nm = getAccountName(c, ano);
                    if (bal != null) {
                        T3.setText(String.valueOf(bal));
                        nameLabel.setText("Name: " + nm);
                    } else {
                        T3.setText("");
                        nameLabel.setText(" ");
                        JOptionPane.showMessageDialog(J4, "Account Not Found: " + ano);
                    }
                } catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(J4, "DB Error: " + ex.getMessage());
                }
            }
        });

        // preview new balance
        T4.addFocusListener(new FocusAdapter() {
            public void focusLost(FocusEvent e) {
                try {
                    if (!T3.getText().isEmpty() && !T4.getText().trim().isEmpty()) {
                        double newBal = Double.parseDouble(T3.getText()) + Double.parseDouble(T4.getText().trim());
                        T3.setText(String.valueOf(newBal));
                    }
                } catch (NumberFormatException ex) {
                    // ignore
                }
            }
        });

        B7.addActionListener(ev -> {
            String Acno = T2.getText().trim();
            LocalDate date = LocalDate.parse(T5.getText().trim());
            String dAmount = T4.getText().trim();

            if (Acno.isEmpty() || dAmount.isEmpty()) {
                JOptionPane.showMessageDialog(J4, "Enter account no and amount");
                return;
            }
            try {
                double deposit = Double.parseDouble(dAmount);
                if (deposit <= 0) { JOptionPane.showMessageDialog(J4, "Amount must be positive"); return; }
                try (Connection c = getConnection()) {
                    c.setAutoCommit(false);
                    try {
                        // read + lock
                        try (PreparedStatement ps = c.prepareStatement("SELECT balance FROM accounts WHERE accno = ? FOR UPDATE")) {
                            ps.setString(1, Acno);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) { JOptionPane.showMessageDialog(J4, "Account not found"); c.rollback(); return; }
                            }
                        }
                        double oldBal = getBalance(c, Acno);
                        double newBal = oldBal + deposit;
                        updateBalance(c, Acno, newBal);
                        insertTransaction(c, Acno, date, deposit, newBal, "DEPOSIT");
                        c.commit();
                        JOptionPane.showMessageDialog(J4, "Deposit successful. New balance: " + newBal);
                        J4.dispose();
                    } catch (SQLException ex) {
                        c.rollback();
                        throw ex;
                    }
                }
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(J4, "Invalid amount");
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(J4, "DB Error: " + ex.getMessage());
            }
        });

        J4.setContentPane(P4);
        J4.setVisible(true);
    }

    // ----------------- Withdraw -----------------
    public void Withdraw(JFrame J) {
        JFrame J6 = new JFrame("Withdraw");
        J6.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        J6.setSize(1000,600);
        J6.setLocationRelativeTo(J);
        JPanel P6 = new JPanel(null);

        JLabel LB6 = new JLabel("Withdraw", SwingConstants.CENTER);
        LB6.setBounds(300,30,400,60);
        LB6.setFont(new Font("SansSerif",Font.BOLD,36));
        P6.add(LB6);

        JLabel LB7 = new JLabel("Account No. ");
        LB7.setBounds(180,120,200,30);
        LB7.setFont(new Font("Arial",Font.PLAIN,24));
        P6.add(LB7);
        JTextField T2 = new JTextField();
        T2.setBounds(360,120,300,30);
        P6.add(T2);

        JLabel nameLabel = new JLabel(" ");
        nameLabel.setBounds(670,120,260,30);
        nameLabel.setFont(new Font("Arial", Font.PLAIN, 18));
        P6.add(nameLabel);

        JLabel LB9 = new JLabel("Date  ");
        LB9.setBounds(180,180,200,30);
        LB9.setFont(new Font("Arial",Font.PLAIN,24));
        P6.add(LB9);
        JTextField T5 = new JTextField((LocalDate.now()).toString());
        T5.setBounds(360,180,300,30);
        T5.setEditable(false);
        P6.add(T5);

        JLabel LB8 = new JLabel("Withdraw Amount  ");
        LB8.setBounds(180,240,200,30);
        LB8.setFont(new Font("Arial",Font.PLAIN,24));
        P6.add(LB8);
        JTextField T4 = new JTextField();
        T4.setBounds(360,240,300,30);
        ((AbstractDocument)T4.getDocument()).setDocumentFilter(new NumericFilter());
        P6.add(T4);

        JLabel LB10 = new JLabel("Balance ");
        LB10.setBounds(180,300,200,30);
        LB10.setFont(new Font("Arial",Font.PLAIN,24));
        P6.add(LB10);
        JTextField T3 = new JTextField();
        T3.setBounds(360,300,300,30);
        T3.setEditable(false);
        P6.add(T3);

        JButton B8 = new JButton(" OK ");
        B8.setBounds(420,380,95,35);
        B8.setFont(new Font("Arial",Font.PLAIN,20));
        P6.add(B8);

        JButton B18 = new JButton(" Close ");
        B18.setBounds(540,380,110,35);
        B18.setFont(new Font("Arial",Font.PLAIN,20));
        P6.add(B18);

        B18.addActionListener(e -> J6.dispose());

        T2.addFocusListener(new FocusAdapter() {
            public void focusLost(FocusEvent e) {
                String ano = T2.getText().trim();
                if (ano.isEmpty()) return;
                try (Connection c = getConnection()) {
                    Double bal = getBalance(c, ano);
                    String nm = getAccountName(c, ano);
                    if (bal != null) {
                        T3.setText(String.valueOf(bal));
                        nameLabel.setText("Name: " + nm);
                    } else {
                        T3.setText("");
                        nameLabel.setText(" ");
                        JOptionPane.showMessageDialog(J6, "Account Not Found: " + ano);
                    }
                } catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(J6, "DB Error: " + ex.getMessage());
                }
            }
        });

        T4.addFocusListener(new FocusAdapter() {
            public void focusLost(FocusEvent e) {
                try {
                    if (!T3.getText().isEmpty() && !T4.getText().trim().isEmpty()) {
                        double newBal = Double.parseDouble(T3.getText()) - Double.parseDouble(T4.getText().trim());
                        T3.setText(String.valueOf(newBal));
                    }
                } catch (NumberFormatException ex) {
                    // ignore
                }
            }
        });

        B8.addActionListener(ev -> {
            String Acno = T2.getText().trim();
            LocalDate date = LocalDate.parse(T5.getText().trim());
            String wAmount = T4.getText().trim();
            if (Acno.isEmpty() || wAmount.isEmpty()) {
                JOptionPane.showMessageDialog(J6, "Enter account no and amount");
                return;
            }
            try {
                double withdraw = Double.parseDouble(wAmount);
                if (withdraw <= 0) { JOptionPane.showMessageDialog(J6, "Amount must be positive"); return; }
                try (Connection c = getConnection()) {
                    c.setAutoCommit(false);
                    try {
                        // lock + check
                        try (PreparedStatement ps = c.prepareStatement("SELECT balance FROM accounts WHERE accno = ? FOR UPDATE")) {
                            ps.setString(1, Acno);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) { JOptionPane.showMessageDialog(J6, "Account not found"); c.rollback(); return; }
                            }
                        }
                        double oldBal = getBalance(c, Acno);
                        if (withdraw > oldBal) { JOptionPane.showMessageDialog(J6, "Insufficient funds"); c.rollback(); return; }
                        double newBal = oldBal - withdraw;
                        updateBalance(c, Acno, newBal);
                        insertTransaction(c, Acno, date, withdraw, newBal, "WITHDRAW");
                        c.commit();
                        JOptionPane.showMessageDialog(J6, "Withdraw successful. New balance: " + newBal);
                        J6.dispose();
                    } catch (SQLException ex) {
                        c.rollback();
                        throw ex;
                    }
                }
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(J6, "Invalid amount");
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(J6, "DB Error: " + ex.getMessage());
            }
        });

        J6.setContentPane(P6);
        J6.setVisible(true);
    }

    // ----------------- List accounts -----------------
    public void List(JFrame I) {
        JFrame J5 = new JFrame("Accounts List");
        J5.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        J5.setSize(1000,600);
        J5.setLocationRelativeTo(I);
        JPanel P5 = new JPanel(null);

        JLabel LB1 = new JLabel("Accounts List", SwingConstants.CENTER);
        LB1.setBounds(200,20,600,60);
        LB1.setFont(new Font("SansSerif",Font.BOLD,36));
        P5.add(LB1);

        String[] Heading = {"Account No.","Name","Amount","Account Type"};
        DefaultTableModel TM = new DefaultTableModel(Heading,0) {
            /**
			 * 
			 */
			private static final long serialVersionUID = 1L;

			@Override public boolean isCellEditable(int row, int column) { return true; }
        };
        JTable TB = new JTable(TM);
        TB.setRowHeight(25);
        JScrollPane SP = new JScrollPane(TB);
        SP.setBounds(50,120,880,320);
        P5.add(SP);

        JButton B13 = new JButton("Save Changes");
        B13.setBounds(300,460,150,35);
        P5.add(B13);

        JButton B18 = new JButton("Delete");
        B18.setBounds(470,460,110,35);
        P5.add(B18);

        JButton B19 = new JButton("Close");
        B19.setBounds(600,460,110,35);
        P5.add(B19);

        // load from DB
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT accno,name,balance,type FROM accounts");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                TM.addRow(new Object[]{rs.getString("accno"), rs.getString("name"), rs.getDouble("balance"), rs.getString("type")});
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(J5, "DB Error: " + ex.getMessage());
        }

        B13.addActionListener(e -> {
            // Persist table changes back to DB (overwrite)
            try (Connection c = getConnection()) {
                c.setAutoCommit(false);
                try {
                    for (int i = 0; i < TM.getRowCount(); i++) {
                        String an = TM.getValueAt(i,0).toString().trim();
                        String nam = TM.getValueAt(i,1).toString().trim();
                        String amtStr = TM.getValueAt(i,2).toString().trim();
                        String typ = TM.getValueAt(i,3).toString().trim();
                        if (an.isEmpty() || nam.isEmpty() || amtStr.isEmpty()) {
                            throw new SQLException("Row " + (i+1) + " has empty required fields");
                        }
                        double amt;
                        try { amt = Double.parseDouble(amtStr); } catch (NumberFormatException nfe) { throw new SQLException("Invalid amount at row " + (i+1)); }

                        try (PreparedStatement ps = c.prepareStatement("UPDATE accounts SET name=?, balance=?, type=? WHERE accno=?")) {
                            ps.setString(1, nam);
                            ps.setDouble(2, amt);
                            ps.setString(3, typ);
                            ps.setString(4, an);
                            int updated = ps.executeUpdate();
                            if (updated == 0) {
                                try (PreparedStatement ps2 = c.prepareStatement("INSERT INTO accounts(accno,name,balance,type) VALUES(?,?,?,?)")) {
                                    ps2.setString(1, an);
                                    ps2.setString(2, nam);
                                    ps2.setDouble(3, amt);
                                    ps2.setString(4, typ);
                                    ps2.executeUpdate();
                                }
                            }
                        }
                    }
                    c.commit();
                    JOptionPane.showMessageDialog(J5, "Changes Saved");
                } catch (SQLException ex) {
                    c.rollback();
                    throw ex;
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(J5, "DB Error: " + ex.getMessage());
            }
        });

        B18.addActionListener(e -> {
            int sel = TB.getSelectedRow();
            if (sel == -1) {
                JOptionPane.showMessageDialog(J5, "No Row Selected");
                return;
            }
            String accno = TM.getValueAt(sel,0).toString();
            int confirm = JOptionPane.showConfirmDialog(J5, "Delete account " + accno + "? This cannot be undone.", "Confirm Delete", JOptionPane.OK_CANCEL_OPTION);
            if (confirm != JOptionPane.OK_OPTION) return;
            try (Connection c = getConnection();
                 PreparedStatement ps = c.prepareStatement("DELETE FROM accounts WHERE accno=?")) {
                ps.setString(1, accno);
                ps.executeUpdate();
                TM.removeRow(sel);
                JOptionPane.showMessageDialog(J5, "Deleted");
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(J5, "DB Error: " + ex.getMessage());
            }
        });

        B19.addActionListener(e -> J5.dispose());

        J5.setContentPane(P5);
        J5.setVisible(true);
    }

    // ----------------- MiniStatement -----------------
    public void MiniStatement(JFrame P) {
        JFrame J22 = new JFrame("MiniStatement");
        J22.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        J22.setSize(1000,600);
        J22.setLocationRelativeTo(P);
        JPanel P7 = new JPanel(null);

        JLabel LB1 = new JLabel("MiniStatement", SwingConstants.CENTER);
        LB1.setBounds(250,20,500,50);
        LB1.setFont(new Font("SansSerif",Font.BOLD,36));
        P7.add(LB1);

        JLabel LB2 = new JLabel("Account No. ");
        LB2.setBounds(180,100,200,30);
        LB2.setFont(new Font("Arial",Font.PLAIN,24));
        P7.add(LB2);

        JTextField T2 = new JTextField();
        T2.setBounds(360,100,300,30);
        P7.add(T2);

        JButton B7 = new JButton(" Search ");
        B7.setBounds(680,100,120,30);
        P7.add(B7);

        String[] Heading = {"Date","Type","Amount","Balance"};
        DefaultTableModel TM = new DefaultTableModel(Heading,0);
        JTable TB = new JTable(TM);
        TB.setRowHeight(25);
        JScrollPane SP = new JScrollPane(TB);
        SP.setBounds(100,180,800,320);
        P7.add(SP);

        B7.addActionListener(e -> {
            String ano = T2.getText().trim();
            if (ano.isEmpty()) {
                JOptionPane.showMessageDialog(J22, "Enter account no");
                return;
            }
            TM.setRowCount(0);
            try (Connection c = getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT tx_date, tx_type, amount, balance FROM transactions WHERE accno = ? ORDER BY tx_date DESC")) {
                ps.setString(1, ano);
                try (ResultSet rs = ps.executeQuery()) {
                    boolean any = false;
                    while (rs.next()) {
                        any = true;
                        TM.addRow(new Object[]{ rs.getDate("tx_date").toString(), rs.getString("tx_type"), rs.getDouble("amount"), rs.getDouble("balance") });
                    }
                    if (!any) JOptionPane.showMessageDialog(J22, "No transactions found");
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(J22, "DB Error: " + ex.getMessage());
            }
        });

        J22.setContentPane(P7);
        J22.setVisible(true);
    }

    // ----------------- main -----------------
    public static void main(String[] args) {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); } catch (ClassNotFoundException e) { /* ignore */ }
        SwingUtilities.invokeLater(() -> new Bank3().logsign());
    }
}
