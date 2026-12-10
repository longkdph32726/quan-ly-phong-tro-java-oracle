package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.KhachThueDAO;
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
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.Window;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cửa sổ chính theo phong cách Modern SaaS Dashboard dành cho Admin / Nhân viên.
 */
public class MainFrame extends JFrame {

    private static final String CARD_TONG_QUAN = "TONG_QUAN";
    private static final String CARD_PHONG = "PHONG";
    private static final String CARD_KHACH_THUE = "KHACH_THUE";
    private static final String CARD_HOA_DON = "HOA_DON";
    private static final String CARD_DUYET_DAT_PHONG = "DUYET_DAT_PHONG";

    private static final int SIDEBAR_WIDTH = 240;
    private static final int HEADER_HEIGHT = 64;
    private static final int EXPIRY_CHECK_INTERVAL_MS = 60_000;

    private final NguoiDung nguoiDung;
    private final KhachThueDAO khachThueDAO = new KhachThueDAO();
    private final boolean isAdmin;
    private final Map<String, JButton> menuButtons = new LinkedHashMap<>();

    private CardLayout cardLayout;
    private JPanel pnlNoiDung;
    private JLabel lblTieuDeTrang;
    private TongQuanPanel tongQuanPanel;
    private PhongPanel phongPanel;
    private KhachThuePanel khachThuePanel;
    private HoaDonPanel hoaDonPanel;
    private DuyetDatPhongPanel duyetDatPhongPanel;
    private Timer expiryScanTimer;
    private String trangDangMo;
    private boolean khoiTaoXong = false;

    public MainFrame(NguoiDung nguoiDung) {
        this.nguoiDung = nguoiDung;
        this.isAdmin = nguoiDung != null && "ADMIN".equalsIgnoreCase(nguoiDung.getVaiTro());
        khoiTaoGiaoDien();
        khoiDongTimerQuetHetHan();
    }

    /**
     * Khởi tạo bố cục chính tối thiểu 1200x720 căn giữa màn hình, mặc định mở Tổng quan.
     */
    private void khoiTaoGiaoDien() {
        setTitle("Hệ thống Quản lý Phòng trọ - UTC");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 740);
        setMinimumSize(new Dimension(1200, 720));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(taoThanhMenuTrai(), BorderLayout.WEST);
        root.add(taoVungBenPhai(), BorderLayout.CENTER);

        setContentPane(root);
        chuyenTrang(CARD_TONG_QUAN, "Tổng quan");
        khoiTaoXong = true;
    }

    /**
     * Tạo thanh Sidebar bên trái rộng 240px nền #1E293B, nút Đăng xuất ghim dưới cùng.
     */
    private JPanel taoThanhMenuTrai() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));
        sidebar.setBackground(UITheme.SIDEBAR_BG);
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 18, 14));

        JPanel pnlBrand = new JPanel(new BorderLayout(0, 4));
        pnlBrand.setOpaque(false);
        pnlBrand.setBorder(BorderFactory.createEmptyBorder(2, 10, 18, 10));

        JLabel lblApp = new JLabel("PHÒNG TRỌ UTC");
        lblApp.setFont(UITheme.FONT_TITLE_MD);
        lblApp.setForeground(Color.WHITE);

        JLabel lblDesc = new JLabel("Quản lý nhà trọ thông minh");
        lblDesc.setFont(UITheme.FONT_SMALL);
        lblDesc.setForeground(UITheme.SIDEBAR_MUTED);

        pnlBrand.add(lblApp, BorderLayout.NORTH);
        pnlBrand.add(lblDesc, BorderLayout.CENTER);

        JPanel pnlMenu = new JPanel();
        pnlMenu.setLayout(new BoxLayout(pnlMenu, BoxLayout.Y_AXIS));
        pnlMenu.setOpaque(false);
        pnlMenu.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.SIDEBAR_HOVER));
        pnlMenu.add(Box.createVerticalStrut(16));

        themNutMenu(pnlMenu, CARD_TONG_QUAN, "Tổng quan");
        themNutMenu(pnlMenu, CARD_PHONG, "Quản lý Phòng");
        themNutMenu(pnlMenu, CARD_KHACH_THUE, "Quản lý Khách thuê");
        themNutMenu(pnlMenu, CARD_HOA_DON, "Quản lý Hóa đơn");
        if (isAdmin) {
            themNutMenu(pnlMenu, CARD_DUYET_DAT_PHONG, "Duyệt đặt phòng");
        }

        JButton btnDangXuat = UITheme.createSidebarButton("Đăng xuất", UITheme.STYLE_SIDEBAR_LOGOUT);
        btnDangXuat.setFont(UITheme.FONT_BODY_BOLD);
        btnDangXuat.setHorizontalAlignment(SwingConstants.CENTER);
        btnDangXuat.addActionListener(e -> xuLyDangXuat());

        JPanel pnlBottom = new JPanel(new BorderLayout());
        pnlBottom.setOpaque(false);
        pnlBottom.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        pnlBottom.add(btnDangXuat, BorderLayout.CENTER);

        sidebar.add(pnlBrand, BorderLayout.NORTH);
        sidebar.add(pnlMenu, BorderLayout.CENTER);
        sidebar.add(pnlBottom, BorderLayout.SOUTH);
        return sidebar;
    }

    private void themNutMenu(JPanel container, String cardKey, String tieuDe) {
        JButton btn = UITheme.createSidebarButton(tieuDe, UITheme.STYLE_SIDEBAR_NORMAL);
        btn.addActionListener(e -> chuyenTrang(cardKey, tieuDe));
        menuButtons.put(cardKey, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(8));
    }

    /**
     * Tạo vùng bên phải gồm Header phía trên và các màn hình chức năng trong CardLayout.
     */
    private JPanel taoVungBenPhai() {
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(UITheme.CANVAS_BG);

        rightPanel.add(taoThanhHeader(), BorderLayout.NORTH);

        cardLayout = new CardLayout();
        pnlNoiDung = new JPanel(cardLayout);
        pnlNoiDung.setBackground(UITheme.CANVAS_BG);
        pnlNoiDung.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        tongQuanPanel = new TongQuanPanel();
        phongPanel = new PhongPanel(isAdmin);
        khachThuePanel = new KhachThuePanel();
        hoaDonPanel = new HoaDonPanel(isAdmin);

        pnlNoiDung.add(tongQuanPanel, CARD_TONG_QUAN);
        pnlNoiDung.add(phongPanel, CARD_PHONG);
        pnlNoiDung.add(khachThuePanel, CARD_KHACH_THUE);
        pnlNoiDung.add(hoaDonPanel, CARD_HOA_DON);
        if (isAdmin) {
            duyetDatPhongPanel = new DuyetDatPhongPanel(this::dongBoDuLieuSauDuyetDon);
            pnlNoiDung.add(duyetDatPhongPanel, CARD_DUYET_DAT_PHONG);
        }

        rightPanel.add(pnlNoiDung, BorderLayout.CENTER);
        return rightPanel;
    }

    /**
     * Tạo thanh Header cao 64px nền trắng: bên trái là tiêu đề trang, bên phải là tên và badge vai trò.
     */
    private JPanel taoThanhHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.CARD_BG);
        header.setPreferredSize(new Dimension(0, HEADER_HEIGHT));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(0, 24, 0, 24)
        ));

        lblTieuDeTrang = new JLabel("Tổng quan");
        lblTieuDeTrang.setFont(UITheme.FONT_TITLE_LG);
        lblTieuDeTrang.setForeground(UITheme.TEXT_PRIMARY);
        header.add(lblTieuDeTrang, BorderLayout.CENTER);

        String hoTen = nguoiDung != null && nguoiDung.getHoTen() != null ? nguoiDung.getHoTen() : "Chưa xác định";
        String vaiTro = nguoiDung != null ? nguoiDung.getVaiTro() : "NHAN_VIEN";

        JPanel pnlUser = new JPanel();
        pnlUser.setLayout(new BoxLayout(pnlUser, BoxLayout.X_AXIS));
        pnlUser.setOpaque(false);

        JLabel lblHoTen = new JLabel(hoTen);
        lblHoTen.setFont(UITheme.FONT_BODY_BOLD);
        lblHoTen.setForeground(UITheme.TEXT_PRIMARY);

        JLabel lblRoleBadge = taoBadgeVaiTro(vaiTro);

        pnlUser.add(lblHoTen);
        pnlUser.add(Box.createHorizontalStrut(10));
        pnlUser.add(lblRoleBadge);

        header.add(pnlUser, BorderLayout.EAST);
        return header;
    }

    private JLabel taoBadgeVaiTro(String vaiTro) {
        if ("ADMIN".equalsIgnoreCase(vaiTro)) {
            return UITheme.createBadge("ADMIN", UITheme.PRIMARY_SOFT, UITheme.PRIMARY_DARK);
        }
        if ("NHAN_VIEN".equalsIgnoreCase(vaiTro)) {
            return UITheme.createBadge("NHÂN VIÊN", UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT);
        }
        String label = vaiTro != null && !vaiTro.isBlank() ? vaiTro : "KHÁC";
        return UITheme.createBadge(label, UITheme.CANVAS_BG, UITheme.TEXT_SECONDARY);
    }

    /**
     * Chuyển tab CardLayout, cập nhật trạng thái nút đang chọn và tự động reload dữ liệu mới nhất.
     */
    private void chuyenTrang(String cardKey, String tieuDe) {
        if (cardKey.equals(trangDangMo)) {
            return;
        }
        trangDangMo = cardKey;
        cardLayout.show(pnlNoiDung, cardKey);
        lblTieuDeTrang.setText(tieuDe);

        for (Map.Entry<String, JButton> entry : menuButtons.entrySet()) {
            boolean isActive = entry.getKey().equals(cardKey);
            JButton btn = entry.getValue();
            btn.setFont(isActive ? UITheme.FONT_BODY_BOLD : UITheme.FONT_BODY);
            btn.putClientProperty(FlatClientProperties.STYLE,
                    isActive ? UITheme.STYLE_SIDEBAR_ACTIVE : UITheme.STYLE_SIDEBAR_NORMAL);
        }

        if (!khoiTaoXong) {
            return;
        }
        if (CARD_TONG_QUAN.equals(cardKey) && tongQuanPanel != null) {
            tongQuanPanel.taiDuLieu();
        } else if (CARD_PHONG.equals(cardKey) && phongPanel != null) {
            phongPanel.taiDuLieu();
        } else if (CARD_KHACH_THUE.equals(cardKey) && khachThuePanel != null) {
            khachThuePanel.taiDuLieu();
        } else if (CARD_HOA_DON.equals(cardKey) && hoaDonPanel != null) {
            hoaDonPanel.taiDuLieu();
        } else if (CARD_DUYET_DAT_PHONG.equals(cardKey) && duyetDatPhongPanel != null) {
            duyetDatPhongPanel.taiDuLieu();
        }
    }

    private void dongBoDuLieuSauDuyetDon() {
        if (tongQuanPanel != null) {
            tongQuanPanel.taiDuLieu();
        }
        if (phongPanel != null) {
            phongPanel.taiDuLieu();
        }
        if (khachThuePanel != null) {
            khachThuePanel.taiDuLieu();
        }
        if (hoaDonPanel != null) {
            hoaDonPanel.taiDuLieu();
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
                if (tongQuanPanel != null) {
                    tongQuanPanel.taiDuLieu();
                }
                if (phongPanel != null) {
                    phongPanel.taiDuLieu();
                }
                if (khachThuePanel != null) {
                    khachThuePanel.taiDuLieu();
                }
                if (duyetDatPhongPanel != null) {
                    duyetDatPhongPanel.taiDuLieu();
                }
            }
        };
        worker.execute();
    }

    @Override
    public void dispose() {
        if (expiryScanTimer != null && expiryScanTimer.isRunning()) {
            expiryScanTimer.stop();
        }
        super.dispose();
    }
}
