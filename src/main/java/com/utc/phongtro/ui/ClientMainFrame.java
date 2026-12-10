package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.DatPhongDAO;
import com.utc.phongtro.dao.KhachThueDAO;
import com.utc.phongtro.dao.KhachThueDAO.PhongThueCanhBao;
import com.utc.phongtro.model.DatPhong;
import com.utc.phongtro.model.NguoiDung;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cửa sổ Khách thuê theo phong cách Modern Rental Marketplace, tích hợp thanh cảnh báo hết hạn và nút gia hạn nhanh.
 */
public class ClientMainFrame extends JFrame {

    private static final String CARD_TIM_PHONG = "TIM_PHONG";
    private static final String CARD_DON_THUE = "DON_THUE";

    private static final int NAVBAR_HEIGHT = 64;
    private static final int EXPIRY_CHECK_INTERVAL_MS = 60_000;
    private static final Color PAGE_BG = new Color(0xF8FAFC);

    private static final Color WARN_BANNER_BG = new Color(0xFEF3C7);
    private static final Color WARN_BANNER_BORDER = new Color(0xF59E0B);
    private static final Color WARN_BANNER_TEXT = new Color(0x92400E);
    private static final Color RENEW_BTN_BG = new Color(0xD97706);
    private static final Color RENEW_BTN_HOVER = new Color(0xB45309);
    private static final Color RENEW_BTN_PRESSED = new Color(0x92400E);

    private static final Color EXPIRED_BANNER_BG = new Color(0xFEE2E2);
    private static final Color EXPIRED_BANNER_BORDER = new Color(0xEF4444);
    private static final Color EXPIRED_BANNER_TEXT = new Color(0xB91C1C);

    private static final String STYLE_PILL_NORMAL =
            "arc: 999; borderWidth: 0; focusWidth: 0; background: #F1F5F9; foreground: #475569; "
            + "hoverBackground: #E2E8F0; hoverForeground: #0F172A; pressedBackground: #CBD5E1";

    private static final String STYLE_PILL_ACTIVE =
            "arc: 999; borderWidth: 0; focusWidth: 0; background: #2563EB; foreground: #FFFFFF; "
            + "hoverBackground: #1D4ED8; pressedBackground: #1E40AF";

    private static final String STYLE_LOGOUT_PILL =
            "arc: 999; borderWidth: 0; focusWidth: 0; background: #FEE2E2; foreground: #DC2626; "
            + "hoverBackground: #FECACA; pressedBackground: #FCA5A5";

    private final NguoiDung nguoiDung;
    private final KhachThueDAO khachThueDAO = new KhachThueDAO();
    private final DatPhongDAO datPhongDAO = new DatPhongDAO();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private CardLayout cardLayout;
    private JPanel pnlCanhBaoHetHan;
    private JPanel pnlNoiDung;
    private TimPhongPanel timPhongPanel;
    private DonThueCuaToiPanel donThueCuaToiPanel;
    private Timer expiryScanTimer;
    private String trangDangMo;
    private boolean khoiTaoXong = false;
    private boolean daNhacNhoLucMo = false;

    public ClientMainFrame(NguoiDung nguoiDung) {
        this.nguoiDung = nguoiDung;
        khoiTaoGiaoDien();
        khoiDongTimerQuetHetHan();
    }

    /**
     * Khởi tạo Top Navigation Bar, vùng thanh cảnh báo hết hạn và CardLayout nền #F8FAFC.
     */
    private void khoiTaoGiaoDien() {
        setTitle("TRỌ XINH • Cổng Khách Thuê");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1220, 750);
        setMinimumSize(new Dimension(1120, 680));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(PAGE_BG);
        root.add(taoTopNavBar(), BorderLayout.NORTH);

        JPanel mainArea = new JPanel(new BorderLayout(0, 0));
        mainArea.setBackground(PAGE_BG);

        pnlCanhBaoHetHan = new JPanel();
        pnlCanhBaoHetHan.setLayout(new BoxLayout(pnlCanhBaoHetHan, BoxLayout.Y_AXIS));
        pnlCanhBaoHetHan.setBackground(PAGE_BG);
        pnlCanhBaoHetHan.setBorder(BorderFactory.createEmptyBorder(14, 24, 0, 24));
        pnlCanhBaoHetHan.setVisible(false);

        mainArea.add(pnlCanhBaoHetHan, BorderLayout.NORTH);
        mainArea.add(taoVungNoiDung(), BorderLayout.CENTER);
        root.add(mainArea, BorderLayout.CENTER);

        setContentPane(root);
        chuyenTrang(CARD_TIM_PHONG);
        capNhatCanhBaoHetHan(false);
        khoiTaoXong = true;

        SwingUtilities.invokeLater(this::hienThiNhacNhoLucMoiVao);
    }

    private void khoiDongTimerQuetHetHan() {
        expiryScanTimer = new Timer(EXPIRY_CHECK_INTERVAL_MS, e -> chayQuetHetHanDinhKy());
        expiryScanTimer.setRepeats(true);
        expiryScanTimer.start();
    }

    private void chayQuetHetHanDinhKy() {
        for (Window w : getOwnedWindows()) {
            if (w.isShowing()) {
                return;
            }
        }
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                try {
                    khachThueDAO.xuLyPhongHetHan();
                } catch (SQLException ignored) {
                    // Bỏ qua lỗi thoáng qua ở chu kỳ nền
                }
                return null;
            }

            @Override
            protected void done() {
                capNhatCanhBaoHetHan(false);
                if (timPhongPanel != null) {
                    timPhongPanel.taiDuLieu();
                }
                if (donThueCuaToiPanel != null) {
                    donThueCuaToiPanel.taiDuLieu();
                }
            }
        };
        worker.execute();
    }

    /**
     * Nạp danh sách phòng đang thuê / vừa hết hạn của khách và hiển thị thanh cảnh báo tương ứng.
     */
    public void capNhatCanhBaoHetHan(boolean showDialog) {
        if (nguoiDung == null || pnlCanhBaoHetHan == null) {
            return;
        }
        try {
            List<PhongThueCanhBao> danhSach = khachThueDAO.getPhongDangThueVaCanhBao(nguoiDung.getMaNd());
            pnlCanhBaoHetHan.removeAll();

            List<String> thongBaoNhac = new ArrayList<>();
            boolean coCanhBao = false;

            for (PhongThueCanhBao w : danhSach) {
                String ngayStr = w.getNgayHetHan() != null ? dateFormat.format(w.getNgayHetHan()) : "chưa rõ";
                if (w.isHetHan()) {
                    String msg = "Phòng " + w.getMaPhong() + " đã hết hạn vào ngày " + ngayStr
                            + " và tự động trả về trạng thái Trống.";
                    pnlCanhBaoHetHan.add(taoThanhThongBao(msg, EXPIRED_BANNER_BG, EXPIRED_BANNER_BORDER,
                            EXPIRED_BANNER_TEXT, null));
                    pnlCanhBaoHetHan.add(Box.createVerticalStrut(8));
                    thongBaoNhac.add("• " + msg);
                    coCanhBao = true;
                } else if (w.isSapHetHan(5)) {
                    long conNgay = w.getSoNgayConLai();
                    String trangThaiDon = w.isDangCoDonGiaHan()
                            ? " (Đã có đơn gia hạn đang chờ xử lý)."
                            : " Vui lòng bấm Gia hạn để thanh toán tháng tiếp theo!";
                    String msg = "Phòng " + w.getMaPhong() + " sắp hết hạn vào ngày " + ngayStr
                            + " (còn " + conNgay + " ngày)." + trangThaiDon;
                    JButton btnGiaHan = taoNutGiaHanNgay(w);
                    pnlCanhBaoHetHan.add(taoThanhThongBao(msg, WARN_BANNER_BG, WARN_BANNER_BORDER,
                            WARN_BANNER_TEXT, btnGiaHan));
                    pnlCanhBaoHetHan.add(Box.createVerticalStrut(8));
                    thongBaoNhac.add("• " + msg);
                    coCanhBao = true;
                } else if ("Đang thuê".equals(w.getTrangThai()) && w.getSoNgayConLai() < 0 && w.isDangCoDonGiaHan()) {
                    String msg = "Phòng " + w.getMaPhong() + " đã quá hạn ngày " + ngayStr
                            + " nhưng đang được giữ trạng thái Đang thuê để chờ Admin duyệt đơn gia hạn.";
                    pnlCanhBaoHetHan.add(taoThanhThongBao(msg, WARN_BANNER_BG, WARN_BANNER_BORDER,
                            WARN_BANNER_TEXT, null));
                    pnlCanhBaoHetHan.add(Box.createVerticalStrut(8));
                    thongBaoNhac.add("• " + msg);
                    coCanhBao = true;
                }
            }

            if (coCanhBao && pnlCanhBaoHetHan.getComponentCount() > 0) {
                // Bỏ strut thừa cuối cùng để khoảng cách với phần nội dung bên dưới gọn gàng
                pnlCanhBaoHetHan.remove(pnlCanhBaoHetHan.getComponentCount() - 1);
            }
            pnlCanhBaoHetHan.setVisible(coCanhBao);
            pnlCanhBaoHetHan.revalidate();
            pnlCanhBaoHetHan.repaint();

            if (showDialog && coCanhBao && isShowing()) {
                JOptionPane.showMessageDialog(
                        this,
                        String.join("\n", thongBaoNhac),
                        "Nhắc nhở hạn thuê phòng",
                        JOptionPane.WARNING_MESSAGE
                );
            }
        } catch (SQLException ignored) {
            // Giữ trạng thái hiện tại nếu truy vấn cảnh báo tạm lỗi
        }
    }

    private void hienThiNhacNhoLucMoiVao() {
        if (daNhacNhoLucMo || !isShowing()) {
            return;
        }
        daNhacNhoLucMo = true;
        capNhatCanhBaoHetHan(true);
    }

    private JPanel taoThanhThongBao(String message, Color bg, Color border, Color fg, JButton actionBtn) {
        JPanel bar = new JPanel(new BorderLayout(14, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Shape shape = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 12f, 12f);
                g2.setColor(bg);
                g2.fill(shape);
                g2.setColor(border);
                g2.draw(shape);
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JLabel lblText = new JLabel(message);
        lblText.setFont(UITheme.FONT_BODY_BOLD);
        lblText.setForeground(fg);
        bar.add(lblText, BorderLayout.CENTER);

        if (actionBtn != null) {
            JPanel rightWrap = new JPanel(new GridBagLayout());
            rightWrap.setOpaque(false);
            rightWrap.add(actionBtn);
            bar.add(rightWrap, BorderLayout.EAST);
        }
        return bar;
    }

    private JButton taoNutGiaHanNgay(PhongThueCanhBao phongCanhBao) {
        JButton btn = new JButton("Gia hạn");
        btn.setFont(UITheme.FONT_LABEL);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFocusPainted(false);
        btn.setMargin(new Insets(0, 16, 0, 16));
        btn.setPreferredSize(new Dimension(112, 34));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 999; borderWidth: 0; focusWidth: 0; background: " + UITheme.toHex(RENEW_BTN_BG)
                + "; foreground: #FFFFFF; hoverBackground: " + UITheme.toHex(RENEW_BTN_HOVER)
                + "; pressedBackground: " + UITheme.toHex(RENEW_BTN_PRESSED));
        btn.addActionListener(e -> xuLyGiaHanNgay(phongCanhBao));
        return btn;
    }

    /**
     * Tạo hoặc mở lại đơn gia hạn tháng tiếp theo qua ThanhToanQRDialog.
     */
    private void xuLyGiaHanNgay(PhongThueCanhBao phongCanhBao) {
        if (nguoiDung == null) {
            return;
        }
        try {
            DatPhong donGiaHan = datPhongDAO.getDonGiaHanDangCho(nguoiDung.getMaNd(), phongCanhBao.getMaPhong());
            if (donGiaHan != null && "Chờ admin duyệt".equals(donGiaHan.getTrangThai())) {
                JOptionPane.showMessageDialog(
                        this,
                        "Đơn gia hạn phòng " + phongCanhBao.getMaPhong()
                        + " (Nội dung CK: " + donGiaHan.getNoiDungCk() + ") đã được gửi và đang chờ Admin duyệt.",
                        "Đơn gia hạn đang chờ duyệt",
                        JOptionPane.INFORMATION_MESSAGE
                );
                chuyenTrang(CARD_DON_THUE);
                return;
            }
            if (donGiaHan == null) {
                donGiaHan = datPhongDAO.taoDonGiaHan(nguoiDung.getMaNd(), phongCanhBao.getMaPhong());
            }

            if (donThueCuaToiPanel != null) {
                donThueCuaToiPanel.taiDuLieu();
            }

            ThanhToanQRDialog qrDialog = new ThanhToanQRDialog(this, donGiaHan);
            qrDialog.setVisible(true);

            capNhatCanhBaoHetHan(false);
            if (donThueCuaToiPanel != null) {
                donThueCuaToiPanel.taiDuLieu();
            }
            if (timPhongPanel != null) {
                timPhongPanel.taiDuLieu();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Không thể tạo đơn gia hạn",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Tạo thanh điều hướng phía trên cao 64px nền trắng, viền mảnh bên dưới.
     */
    private JPanel taoTopNavBar() {
        JPanel navbar = new JPanel(new BorderLayout(16, 0));
        navbar.setBackground(Color.WHITE);
        navbar.setPreferredSize(new Dimension(0, NAVBAR_HEIGHT));
        navbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(0, 28, 0, 28)
        ));

        JLabel lblLogo = new JLabel("TRỌ XINH • CỔNG KHÁCH THUÊ");
        lblLogo.setFont(UITheme.FONT_TITLE_MD);
        lblLogo.setForeground(UITheme.SIDEBAR_BG);

        JPanel centerTabs = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 13));
        centerTabs.setOpaque(false);
        themNutTab(centerTabs, CARD_TIM_PHONG, "Khám phá phòng trống");
        themNutTab(centerTabs, CARD_DON_THUE, "Đơn thuê của tôi");

        String hoTen = nguoiDung != null && nguoiDung.getHoTen() != null
                ? nguoiDung.getHoTen()
                : "Khách thuê";

        JPanel rightUser = new JPanel();
        rightUser.setLayout(new BoxLayout(rightUser, BoxLayout.X_AXIS));
        rightUser.setOpaque(false);

        JLabel lblHoTen = new JLabel(hoTen);
        lblHoTen.setFont(UITheme.FONT_BODY_BOLD);
        lblHoTen.setForeground(UITheme.TEXT_PRIMARY);

        JLabel lblBadge = UITheme.createBadge("KHÁCH THUÊ",
                new Color(0xEDE9FE), new Color(0x6D28D9));

        JButton btnDangXuat = new JButton("Đăng xuất");
        btnDangXuat.setFont(UITheme.FONT_LABEL);
        btnDangXuat.setMargin(new Insets(0, 16, 0, 16));
        btnDangXuat.setPreferredSize(new Dimension(112, 34));
        btnDangXuat.setMaximumSize(new Dimension(112, 34));
        btnDangXuat.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnDangXuat.setFocusPainted(false);
        btnDangXuat.putClientProperty(FlatClientProperties.STYLE, STYLE_LOGOUT_PILL);
        btnDangXuat.addActionListener(e -> xuLyDangXuat());

        rightUser.add(lblHoTen);
        rightUser.add(Box.createHorizontalStrut(8));
        rightUser.add(lblBadge);
        rightUser.add(Box.createHorizontalStrut(12));
        rightUser.add(btnDangXuat);

        navbar.add(lblLogo, BorderLayout.WEST);
        navbar.add(centerTabs, BorderLayout.CENTER);
        navbar.add(rightUser, BorderLayout.EAST);
        return navbar;
    }

    private void themNutTab(JPanel container, String cardKey, String text) {
        JButton btn = new JButton(text);
        btn.setFont(UITheme.FONT_BODY_BOLD);
        btn.setMargin(new Insets(0, 20, 0, 20));
        Dimension natural = btn.getPreferredSize();
        btn.setPreferredSize(new Dimension(Math.max(180, natural.width + 8), 38));
        btn.setFont(UITheme.FONT_BODY);
        btn.setHorizontalAlignment(SwingConstants.CENTER);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFocusPainted(false);
        btn.putClientProperty(FlatClientProperties.STYLE, STYLE_PILL_NORMAL);
        btn.addActionListener(e -> chuyenTrang(cardKey));
        navButtons.put(cardKey, btn);
        container.add(btn);
    }

    private JPanel taoVungNoiDung() {
        cardLayout = new CardLayout();
        pnlNoiDung = new JPanel(cardLayout);
        pnlNoiDung.setBackground(PAGE_BG);
        pnlNoiDung.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        donThueCuaToiPanel = new DonThueCuaToiPanel(nguoiDung, () -> {
            capNhatCanhBaoHetHan(false);
            if (timPhongPanel != null) {
                timPhongPanel.taiDuLieu();
            }
        });
        timPhongPanel = new TimPhongPanel(nguoiDung, () -> donThueCuaToiPanel.taiDuLieu());

        pnlNoiDung.add(timPhongPanel, CARD_TIM_PHONG);
        pnlNoiDung.add(donThueCuaToiPanel, CARD_DON_THUE);
        return pnlNoiDung;
    }

    /**
     * Chuyển tab CardLayout, cập nhật pill button đang chọn và đồng bộ reload dữ liệu.
     */
    private void chuyenTrang(String cardKey) {
        if (cardKey.equals(trangDangMo)) {
            return;
        }
        trangDangMo = cardKey;
        cardLayout.show(pnlNoiDung, cardKey);

        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean isActive = entry.getKey().equals(cardKey);
            JButton btn = entry.getValue();
            btn.setFont(isActive ? UITheme.FONT_BODY_BOLD : UITheme.FONT_BODY);
            btn.putClientProperty(FlatClientProperties.STYLE,
                    isActive ? STYLE_PILL_ACTIVE : STYLE_PILL_NORMAL);
        }

        if (!khoiTaoXong) {
            return;
        }
        capNhatCanhBaoHetHan(false);
        if (CARD_TIM_PHONG.equals(cardKey) && timPhongPanel != null) {
            timPhongPanel.taiDuLieu();
        } else if (CARD_DON_THUE.equals(cardKey) && donThueCuaToiPanel != null) {
            donThueCuaToiPanel.taiDuLieu();
        }
    }

    private void xuLyDangXuat() {
        int luaChon = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn đăng xuất khỏi hệ thống?",
                "Xác nhận đăng xuất",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (luaChon == JOptionPane.YES_OPTION) {
            dispose();
            new LoginFrame().setVisible(true);
        }
    }

    @Override
    public void dispose() {
        if (expiryScanTimer != null && expiryScanTimer.isRunning()) {
            expiryScanTimer.stop();
        }
        super.dispose();
    }
}
