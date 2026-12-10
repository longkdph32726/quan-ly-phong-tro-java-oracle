package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.KhachThueDAO;
import com.utc.phongtro.dao.NguoiDungDAO;
import com.utc.phongtro.model.NguoiDung;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

/**
 * Cửa sổ đăng nhập hệ thống (Split-Screen), hỗ trợ đăng ký tài khoản khách thuê và phân luồng theo vai trò.
 */
public class LoginFrame extends JFrame {

    private static final int WINDOW_WIDTH = 820;
    private static final int WINDOW_HEIGHT = 490;
    private static final int LEFT_PANEL_WIDTH = 369; // 45% của 820px

    private final NguoiDungDAO nguoiDungDAO = new NguoiDungDAO();

    private JTextField txtTenDangNhap;
    private JPasswordField txtMatKhau;
    private JLabel lblThongBao;
    private JButton btnDangNhap;
    private JButton btnMoDangKy;

    public LoginFrame() {
        khoiTaoGiaoDien();
    }

    /**
     * Khởi tạo bố cục Split-Screen: 45% giới thiệu bên trái, 55% biểu mẫu đăng nhập bên phải.
     */
    private void khoiTaoGiaoDien() {
        setTitle("Đăng nhập - Quản lý Phòng trọ");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.add(taoPanelGioiThieu(), BorderLayout.WEST);
        rootPanel.add(taoPanelDangNhap(), BorderLayout.CENTER);

        setContentPane(rootPanel);
        getRootPane().setDefaultButton(btnDangNhap);
    }

    /**
     * Tạo panel bên trái (45%) nền gradient từ xanh đen sang xanh dương hiển thị tên hệ thống.
     */
    private JPanel taoPanelGioiThieu() {
        JPanel leftPanel = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                GradientPaint gradient = new GradientPaint(
                        0, 0, UITheme.SIDEBAR_BG,
                        getWidth(), getHeight(), UITheme.PRIMARY
                );
                g2.setPaint(gradient);
                g2.fillRect(0, 0, getWidth(), getHeight());

                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(-60, -50, 220, 220);
                g2.fillOval(getWidth() - 140, getHeight() - 130, 210, 210);
                g2.dispose();
            }
        };
        leftPanel.setPreferredSize(new Dimension(LEFT_PANEL_WIDTH, WINDOW_HEIGHT));
        leftPanel.setBorder(BorderFactory.createEmptyBorder(32, 28, 32, 28));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel lblEyebrow = new JLabel("HỆ THỐNG NỘI BỘ • UTC", SwingConstants.CENTER);
        lblEyebrow.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 11));
        lblEyebrow.setForeground(new Color(191, 219, 254));
        lblEyebrow.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblSystemName = new JLabel("QUẢN LÝ PHÒNG TRỌ", SwingConstants.CENTER);
        lblSystemName.setFont(UITheme.FONT_TITLE_XL);
        lblSystemName.setForeground(Color.WHITE);
        lblSystemName.setAlignmentX(CENTER_ALIGNMENT);

        JPanel divider = new JPanel();
        divider.setMaximumSize(new Dimension(56, 3));
        divider.setPreferredSize(new Dimension(56, 3));
        divider.setBackground(new Color(96, 165, 250));
        divider.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblDesc = new JLabel(
                "<html><div style='text-align:center; width:250px;'>"
                + "Tìm kiếm phòng trống, đặt phòng trực tuyến qua VietQR và quản lý khu trọ toàn diện."
                + "</div></html>",
                SwingConstants.CENTER
        );
        lblDesc.setFont(UITheme.FONT_SUBTITLE);
        lblDesc.setForeground(new Color(226, 232, 240));
        lblDesc.setAlignmentX(CENTER_ALIGNMENT);

        content.add(lblEyebrow);
        content.add(Box.createVerticalStrut(10));
        content.add(lblSystemName);
        content.add(Box.createVerticalStrut(14));
        content.add(divider);
        content.add(Box.createVerticalStrut(16));
        content.add(lblDesc);

        leftPanel.add(content);
        return leftPanel;
    }

    /**
     * Tạo panel bên phải (55%) nền trắng thoáng chứa biểu mẫu đăng nhập và link đăng ký khách thuê.
     */
    private JPanel taoPanelDangNhap() {
        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setBackground(UITheme.CARD_BG);
        rightPanel.setBorder(BorderFactory.createEmptyBorder(32, 48, 28, 48));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblHeading = new JLabel("Đăng nhập");
        lblHeading.setFont(UITheme.FONT_TITLE_XL);
        lblHeading.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        formPanel.add(lblHeading, gbc);

        JLabel lblSub = new JLabel("Vui lòng nhập tài khoản để vào hệ thống");
        lblSub.setFont(UITheme.FONT_SUBTITLE);
        lblSub.setForeground(UITheme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 24, 0);
        formPanel.add(lblSub, gbc);

        JLabel lblUser = new JLabel("Tên đăng nhập");
        lblUser.setFont(UITheme.FONT_LABEL);
        lblUser.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 6, 0);
        formPanel.add(lblUser, gbc);

        txtTenDangNhap = new JTextField();
        txtTenDangNhap.setFont(UITheme.FONT_BODY);
        txtTenDangNhap.setPreferredSize(new Dimension(0, 40));
        txtTenDangNhap.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập tên đăng nhập...");
        txtTenDangNhap.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 14, 0);
        formPanel.add(txtTenDangNhap, gbc);

        JLabel lblPass = new JLabel("Mật khẩu");
        lblPass.setFont(UITheme.FONT_LABEL);
        lblPass.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 6, 0);
        formPanel.add(lblPass, gbc);

        txtMatKhau = new JPasswordField();
        txtMatKhau.setFont(UITheme.FONT_BODY);
        txtMatKhau.setPreferredSize(new Dimension(0, 40));
        txtMatKhau.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập mật khẩu...");
        txtMatKhau.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 8, 0);
        formPanel.add(txtMatKhau, gbc);

        lblThongBao = new JLabel(" ");
        lblThongBao.setFont(UITheme.FONT_SMALL);
        lblThongBao.setForeground(UITheme.DANGER);
        lblThongBao.setPreferredSize(new Dimension(0, 20));
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 12, 0);
        formPanel.add(lblThongBao, gbc);

        btnDangNhap = new JButton("Đăng nhập");
        btnDangNhap.setPreferredSize(new Dimension(0, 42));
        UITheme.stylePrimaryButton(btnDangNhap);
        btnDangNhap.addActionListener(e -> xuLyDangNhap());
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 12, 0);
        formPanel.add(btnDangNhap, gbc);

        btnMoDangKy = new JButton("Chưa có tài khoản? Đăng ký ngay");
        btnMoDangKy.setFont(UITheme.FONT_LABEL);
        btnMoDangKy.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnMoDangKy.setFocusPainted(false);
        btnMoDangKy.setPreferredSize(new Dimension(0, 34));
        btnMoDangKy.putClientProperty(FlatClientProperties.STYLE,
                "borderWidth: 0; focusWidth: 0; background: #FFFFFF; foreground: " + UITheme.toHex(UITheme.PRIMARY)
                + "; hoverBackground: " + UITheme.toHex(UITheme.TABLE_SELECTION_BG)
                + "; pressedBackground: " + UITheme.toHex(UITheme.PRIMARY_SOFT));
        btnMoDangKy.addActionListener(e -> moDialogDangKy());
        gbc.gridy = 8;
        gbc.insets = new Insets(0, 0, 0, 0);
        formPanel.add(btnMoDangKy, gbc);

        GridBagConstraints containerGbc = new GridBagConstraints();
        containerGbc.gridx = 0;
        containerGbc.gridy = 0;
        containerGbc.fill = GridBagConstraints.HORIZONTAL;
        containerGbc.weightx = 1.0;
        rightPanel.add(formPanel, containerGbc);
        return rightPanel;
    }

    private void moDialogDangKy() {
        DangKyDialog dialog = new DangKyDialog(this);
        dialog.setVisible(true);
        if (dialog.getRegisteredUsername() != null) {
            txtTenDangNhap.setText(dialog.getRegisteredUsername());
            txtMatKhau.setText("");
            lblThongBao.setText(" ");
            txtMatKhau.requestFocusInWindow();
        }
    }

    /**
     * Xác thực dữ liệu đầu vào, đăng nhập qua NguoiDungDAO và điều hướng theo VAI_TRO.
     */
    private void xuLyDangNhap() {
        String tenDangNhap = txtTenDangNhap.getText().trim();
        String matKhau = new String(txtMatKhau.getPassword());

        if (tenDangNhap.isEmpty()) {
            lblThongBao.setText("Vui lòng nhập tên đăng nhập.");
            txtTenDangNhap.requestFocusInWindow();
            return;
        }
        if (matKhau.isEmpty()) {
            lblThongBao.setText("Vui lòng nhập mật khẩu.");
            txtMatKhau.requestFocusInWindow();
            return;
        }

        lblThongBao.setText(" ");
        datTrangThaiDangTai(true);

        SwingWorker<NguoiDung, Void> worker = new SwingWorker<>() {
            @Override
            protected NguoiDung doInBackground() throws SQLException {
                NguoiDung user = nguoiDungDAO.dangNhap(tenDangNhap, matKhau);
                if (user != null) {
                    try {
                        new KhachThueDAO().xuLyPhongHetHan();
                    } catch (SQLException ignored) {
                        // Không làm gián đoạn đăng nhập nếu thủ tục quét hết hạn gặp sự cố tạm thời
                    }
                }
                return user;
            }

            @Override
            protected void done() {
                datTrangThaiDangTai(false);
                try {
                    NguoiDung nguoiDung = get();
                    if (nguoiDung != null) {
                        dispose();
                        if ("KHACH_THUE".equalsIgnoreCase(nguoiDung.getVaiTro())) {
                            new ClientMainFrame(nguoiDung).setVisible(true);
                        } else {
                            new MainFrame(nguoiDung).setVisible(true);
                        }
                    } else {
                        lblThongBao.setText("Tên đăng nhập hoặc mật khẩu không đúng.");
                        txtMatKhau.selectAll();
                        txtMatKhau.requestFocusInWindow();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    String message = cause != null ? cause.getMessage() : ex.getMessage();
                    lblThongBao.setText("Lỗi kết nối cơ sở dữ liệu Oracle.");
                    JOptionPane.showMessageDialog(
                            LoginFrame.this,
                            "Không thể kết nối CSDL Oracle:\n" + message,
                            "Lỗi kết nối",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    /**
     * Khóa hoặc mở lại form trong lúc kiểm tra thông tin đăng nhập.
     */
    private void datTrangThaiDangTai(boolean dangTai) {
        txtTenDangNhap.setEnabled(!dangTai);
        txtMatKhau.setEnabled(!dangTai);
        btnDangNhap.setEnabled(!dangTai);
        btnMoDangKy.setEnabled(!dangTai);
        btnDangNhap.setText(dangTai ? "Đang đăng nhập..." : "Đăng nhập");
    }

    /**
     * Hộp thoại đăng ký tài khoản Khách thuê (VAI_TRO = 'KHACH_THUE').
     */
    private class DangKyDialog extends JDialog {

        private JTextField txtHoTen;
        private JTextField txtUser;
        private JPasswordField txtPass;
        private JPasswordField txtConfirmPass;
        private String registeredUsername;

        DangKyDialog(Frame owner) {
            super(owner, "Đăng ký tài khoản Khách thuê", true);
            khoiTaoDialog();
        }

        private void khoiTaoDialog() {
            setSize(470, 400);
            setResizable(false);
            setLocationRelativeTo(getOwner());

            JPanel container = new JPanel(new BorderLayout(0, 14));
            container.setBackground(UITheme.CARD_BG);
            container.setBorder(BorderFactory.createEmptyBorder(22, 26, 20, 26));

            JPanel header = new JPanel();
            header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
            header.setOpaque(false);

            JLabel lblTitle = new JLabel("Tạo tài khoản Khách thuê");
            lblTitle.setFont(UITheme.FONT_TITLE_MD);
            lblTitle.setForeground(UITheme.TEXT_PRIMARY);

            JLabel lblSub = new JLabel("Đăng ký để tìm phòng trống và đặt phòng trực tuyến");
            lblSub.setFont(UITheme.FONT_SMALL);
            lblSub.setForeground(UITheme.TEXT_MUTED);

            header.add(lblTitle);
            header.add(Box.createVerticalStrut(3));
            header.add(lblSub);

            JPanel form = new JPanel(new GridBagLayout());
            form.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.HORIZONTAL;

            txtHoTen = UITheme.createFormInput("Nhập họ và tên đầy đủ");
            txtUser = UITheme.createFormInput("Tên đăng nhập (không dấu cách)");

            txtPass = new JPasswordField();
            txtPass.setPreferredSize(new Dimension(0, 38));
            txtPass.setFont(UITheme.FONT_BODY);
            txtPass.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập mật khẩu...");
            txtPass.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");

            txtConfirmPass = new JPasswordField();
            txtConfirmPass.setPreferredSize(new Dimension(0, 38));
            txtConfirmPass.setFont(UITheme.FONT_BODY);
            txtConfirmPass.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập lại mật khẩu...");
            txtConfirmPass.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");

            UITheme.addFormRow(form, gbc, 0, "Họ tên *", txtHoTen);
            UITheme.addFormRow(form, gbc, 1, "Tên đăng nhập *", txtUser);
            UITheme.addFormRow(form, gbc, 2, "Mật khẩu *", txtPass);
            UITheme.addFormRow(form, gbc, 3, "Nhập lại mật khẩu *", txtConfirmPass);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            actions.setOpaque(false);

            JButton btnHuy = new JButton("Hủy");
            btnHuy.setPreferredSize(new Dimension(92, 38));
            UITheme.styleSecondaryButton(btnHuy);
            btnHuy.addActionListener(e -> dispose());

            JButton btnDangKy = new JButton("Đăng ký tài khoản");
            btnDangKy.setPreferredSize(new Dimension(164, 38));
            UITheme.stylePrimaryButton(btnDangKy);
            btnDangKy.addActionListener(e -> xuLyDangKy());

            actions.add(btnHuy);
            actions.add(btnDangKy);

            container.add(header, BorderLayout.NORTH);
            container.add(form, BorderLayout.CENTER);
            container.add(actions, BorderLayout.SOUTH);
            setContentPane(container);
            getRootPane().setDefaultButton(btnDangKy);
        }

        private void xuLyDangKy() {
            String hoTen = txtHoTen.getText().trim();
            String user = txtUser.getText().trim();
            String pass = new String(txtPass.getPassword());
            String confirm = new String(txtConfirmPass.getPassword());

            if (hoTen.isEmpty()) {
                hienLoi("Vui lòng nhập họ tên.", txtHoTen);
                return;
            }
            if (user.isEmpty() || user.contains(" ") || user.length() < 3) {
                hienLoi("Tên đăng nhập phải từ 3 ký tự trở lên và không chứa khoảng trắng.", txtUser);
                return;
            }
            if (pass.length() < 4) {
                hienLoi("Mật khẩu phải có ít nhất 4 ký tự.", txtPass);
                return;
            }
            if (!pass.equals(confirm)) {
                hienLoi("Mật khẩu nhập lại không khớp.", txtConfirmPass);
                return;
            }

            try {
                nguoiDungDAO.dangKyKhachThue(user, pass, hoTen);
                registeredUsername = user;
                JOptionPane.showMessageDialog(this,
                        "Đăng ký tài khoản thành công!\nBạn có thể đăng nhập bằng tài khoản '" + user + "'.",
                        "Đăng ký thành công", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Không thể đăng ký", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void hienLoi(String msg, JTextField field) {
            JOptionPane.showMessageDialog(this, msg, "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
            field.requestFocusInWindow();
            field.selectAll();
        }

        String getRegisteredUsername() {
            return registeredUsername;
        }
    }
}
