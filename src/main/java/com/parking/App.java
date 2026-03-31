package com.parking;

import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class App extends JFrame {
    private static final String URL = "jdbc:mysql://localhost:3306/parking_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true";
    private static final String USER = "root", PASS = "parthappb890";

    // Created fixed size textboxes (20 columns)
    private JTextField txtVNo = makeField("e.g. MH-12-AB-1234");
    private JTextField txtContact = makeField("e.g. 9876543210");
    private JTextField txtTicketId = makeField("e.g. 1");
    private JComboBox<String> cbType = new JComboBox<>(new String[] { "TWO_WHEELER", "FOUR_WHEELER" });
    private JTextArea out = new JTextArea(10, 50);

    public App() {
        super("Parking System App");
        setupDB();

        JPanel p = new JPanel(new GridLayout(6, 2, 15, 12));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        p.add(new JLabel("Vehicle No:"));
        p.add(txtVNo);
        p.add(new JLabel("Type:"));
        p.add(cbType);
        p.add(new JLabel("Contact:"));
        p.add(txtContact);
        JButton btnPark = new JButton("Park Vehicle");
        p.add(new JLabel(""));
        p.add(btnPark);

        p.add(new JLabel("Ticket ID:"));
        p.add(txtTicketId);
        JButton btnRelease = new JButton("Release Vehicle");
        p.add(new JLabel(""));
        p.add(btnRelease);

        out.setEditable(false);
        out.setMargin(new Insets(10, 10, 10, 10));

        // Wrap the form in a FlowLayout to prevent it from stretching fullscreen
        JPanel topWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 30));
        topWrapper.add(p);

        // Wrap the output in a FlowLayout so it doesn't stretch to the edges either
        JPanel bottomWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 10));
        bottomWrapper.add(new JScrollPane(out));

        setLayout(new BorderLayout());
        add(topWrapper, BorderLayout.NORTH);
        add(bottomWrapper, BorderLayout.CENTER);

        btnPark.addActionListener(e -> park());
        btnRelease.addActionListener(e -> release());

        pack();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
    }

    private JTextField makeField(String hint) {
        JTextField f = new JTextField(15) { // Enforces a minimum structural size
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    g.setColor(Color.GRAY);
                    g.drawString(hint, getInsets().left, g.getFontMetrics().getMaxAscent() + getInsets().top);
                }
            }
        };
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) {
                f.repaint();
            }

            public void focusLost(java.awt.event.FocusEvent e) {
                f.repaint();
            }
        });
        return f;
    }

    private void setupDB() {
        try (Connection c = DriverManager.getConnection(URL, USER, PASS); Statement s = c.createStatement()) {
            s.execute(
                    "CREATE TABLE IF NOT EXISTS Vehicles (VehicleNo VARCHAR(20) PRIMARY KEY, VehicleType VARCHAR(20), OwnerContact VARCHAR(20))");
            s.execute(
                    "CREATE TABLE IF NOT EXISTS ParkingSlots (SlotID VARCHAR(10) PRIMARY KEY, VehicleType VARCHAR(20), IsAvailable BOOLEAN DEFAULT TRUE)");
            s.execute(
                    "CREATE TABLE IF NOT EXISTS Tickets (TicketID INT AUTO_INCREMENT PRIMARY KEY, VehicleNo VARCHAR(20), SlotID VARCHAR(10), EntryTime DATETIME DEFAULT CURRENT_TIMESTAMP, ExitTime DATETIME, TotalFee DECIMAL(10,2))");
            for (int i = 1; i <= 5; i++) {
                s.execute("INSERT IGNORE INTO ParkingSlots VALUES ('TW-" + i + "', 'TWO_WHEELER', 1)");
                s.execute("INSERT IGNORE INTO ParkingSlots VALUES ('FW-" + i + "', 'FOUR_WHEELER', 1)");
            }
        } catch (Exception e) {
        }
    }

    private void park() {
        if (txtVNo.getText().trim().isEmpty()) {
            out.setText("No vehicle number!");
            return;
        }
        try (Connection c = DriverManager.getConnection(URL, USER, PASS)) {
            PreparedStatement s1 = c
                    .prepareStatement("SELECT SlotID FROM ParkingSlots WHERE VehicleType=? AND IsAvailable=1 LIMIT 1");
            s1.setString(1, cbType.getSelectedItem().toString());
            ResultSet rs = s1.executeQuery();
            if (!rs.next()) {
                out.setText("Parking Full!");
                return;
            }
            String slot = rs.getString(1);

            PreparedStatement s2 = c.prepareStatement(
                    "INSERT INTO Vehicles VALUES (?,?,?) ON DUPLICATE KEY UPDATE OwnerContact=VALUES(OwnerContact)");
            s2.setString(1, txtVNo.getText());
            s2.setString(2, cbType.getSelectedItem().toString());
            s2.setString(3, txtContact.getText());
            s2.executeUpdate();

            PreparedStatement s3 = c.prepareStatement("UPDATE ParkingSlots SET IsAvailable=0 WHERE SlotID=?");
            s3.setString(1, slot);
            s3.executeUpdate();

            PreparedStatement s4 = c.prepareStatement("INSERT INTO Tickets (VehicleNo, SlotID) VALUES (?,?)",
                    Statement.RETURN_GENERATED_KEYS);
            s4.setString(1, txtVNo.getText());
            s4.setString(2, slot);
            s4.executeUpdate();
            ResultSet keys = s4.getGeneratedKeys();
            if (keys.next())
                out.setText("Parked at " + slot + " | Ticket: " + keys.getInt(1));

            txtVNo.setText("");
            txtContact.setText("");
            txtVNo.repaint();
            txtContact.repaint();
        } catch (Exception e) {
            out.setText("Error: " + e.getMessage());
        }
    }

    private void release() {
        try (Connection c = DriverManager.getConnection(URL, USER, PASS)) {
            if (txtTicketId.getText().trim().isEmpty()) {
                out.setText("No ticket ID!");
                return;
            }
            int tId = Integer.parseInt(txtTicketId.getText().trim());

            PreparedStatement s1 = c.prepareStatement(
                    "SELECT t.SlotID, v.VehicleType, TIMESTAMPDIFF(MINUTE, t.EntryTime, CURRENT_TIMESTAMP) FROM Tickets t JOIN Vehicles v ON t.VehicleNo=v.VehicleNo WHERE t.TicketID=? AND t.ExitTime IS NULL");
            s1.setInt(1, tId);
            ResultSet rs = s1.executeQuery();
            if (!rs.next()) {
                out.setText("Invalid or Expired Ticket!");
                return;
            }

            String slot = rs.getString(1);
            long mins = rs.getLong(3);
            double fee = (rs.getString(2).equals("TWO_WHEELER") ? 10.0 : 30.0) * Math.max(1, Math.ceil(mins / 60.0));

            PreparedStatement s2 = c
                    .prepareStatement("UPDATE Tickets SET ExitTime=CURRENT_TIMESTAMP, TotalFee=? WHERE TicketID=?");
            s2.setDouble(1, fee);
            s2.setInt(2, tId);
            s2.executeUpdate();

            PreparedStatement s3 = c.prepareStatement("UPDATE ParkingSlots SET IsAvailable=1 WHERE SlotID=?");
            s3.setString(1, slot);
            s3.executeUpdate();

            out.setText("Released Ticket " + tId + " | Time: " + mins + "m | Fee: Rs. " + fee);
            txtTicketId.setText("");
            txtTicketId.repaint();
        } catch (Exception e) {
            out.setText("Error: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new App().setVisible(true));
    }
}
