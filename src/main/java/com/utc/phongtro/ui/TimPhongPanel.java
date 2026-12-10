package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.DatPhongDAO;
import com.utc.phongtro.dao.PhongDAO;
import com.utc.phongtro.model.DatPhong;
import com.utc.phongtro.model.NguoiDung;
import com.utc.phongtro.model.Phong;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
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
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * Tab Khám phá phòng trống thiết kế theo phong cách Modern Rental Marketplace.
 */
public class TimPhongPanel extends JPanel {

    private static final String[] KHOANG_GIA_ITEMS = {
            "Tất cả", "Dưới 2 triệu", "2 - 3.5 triệu", "Trên 3.5 triệu"
    };

    private final NguoiDung nguoiDung;
    private final Runnable onBookingChanged;
    private final PhongDAO phongDAO = new PhongDAO();
    private final DatPhongDAO datPhongDAO = new DatPhongDAO();
    private final NumberFormat currencyFormat = NumberFormat.getInstance(Locale.US);
    private final DecimalFormat areaFormat = new DecimalFormat("#,##0.##");

    private JComboBox<String> cboDiaChi;
    private JComboBox<String> cboKhoangGia;
    private JTextField txtGiaTu;
    private JTextField txtGiaDen;
    private JLabel lblKetQuaBadge;
    private JPanel gridWrapper;
    private boolean dangCapNhatGia = false;

    public TimPhongPanel(NguoiDung nguoiDung, Runnable onBookingChanged) {
        this.nguoiDung = nguoiDung;
        this.onBookingChanged = onBookingChanged;
        khoiTaoGiaoDien();
        taiDuLieu();
    }

    /**
     * Khởi tạo Hero Banner, thanh bộ lọc và lưới thẻ phòng 3 cột trong JScrollPane.
     */
    private void khoiTaoGiaoDien() {
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setOpaque(false);
        topStack.add(taoHeroBanner());
        topStack.add(Box.createVerticalStrut(14));
        topStack.add(taoThanhBoLoc());

        add(topStack, BorderLayout.NORTH);
        add(taoVungDanhSachThe(), BorderLayout.CENTER);
    }

    /**
     * Tạo Hero Banner bo góc 16px, nền gradient #1E293B -> #2563EB vẽ bằng Graphics2D.
     */
    private JPanel taoHeroBanner() {
        JPanel banner = new JPanel(new BorderLayout(16, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                Shape clip = new RoundRectangle2D.Float(0, 0, w, h, 16f, 16f);
                g2.setClip(clip);

                g2.setPaint(new GradientPaint(0, 0, UITheme.SIDEBAR_BG, w, h, UITheme.PRIMARY));
                g2.fillRect(0, 0, w, h);

                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(w - 220, -45, 200, 200);
                g2.fillOval(w - 110, 40, 150, 150);
                g2.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setPreferredSize(new Dimension(0, 120));
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        banner.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));

        JPanel textCol = new JPanel(new BorderLayout(0, 8));
        textCol.setOpaque(false);

        JLabel lblTitle = new JLabel("Tìm không gian sống lý tưởng của bạn");
        lblTitle.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));
        lblTitle.setForeground(Color.WHITE);

        JLabel lblSub = new JLabel("Xem phòng trống thực tế • Đặt giữ chỗ nhanh • Thanh toán VietQR tự động");
        lblSub.setFont(UITheme.FONT_SUBTITLE);
        lblSub.setForeground(new Color(219, 234, 254));
        lblSub.setVerticalAlignment(SwingConstants.TOP);

        textCol.add(lblTitle, BorderLayout.NORTH);
        textCol.add(lblSub, BorderLayout.CENTER);

        lblKetQuaBadge = new JLabel("0 phòng đang trống", SwingConstants.CENTER);
        lblKetQuaBadge.setFont(UITheme.FONT_LABEL);
        lblKetQuaBadge.setForeground(Color.WHITE);
        lblKetQuaBadge.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        lblKetQuaBadge.putClientProperty(FlatClientProperties.STYLE,
                "arc: 999; background: #1E40AF");

        JPanel badgeWrap = new JPanel(new GridBagLayout());
        badgeWrap.setOpaque(false);
        badgeWrap.add(lblKetQuaBadge);

        banner.add(textCol, BorderLayout.CENTER);
        banner.add(badgeWrap, BorderLayout.EAST);
        return banner;
    }

    /**
     * Tạo thanh bộ lọc trong khung card trắng bo góc dưới Hero Banner.
     */
    private JPanel taoThanhBoLoc() {
        JPanel filterCard = UITheme.createCardPanel(new Insets(12, 18, 12, 18));
        filterCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));

        JPanel leftControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftControls.setOpaque(false);

        JLabel lblDiaChi = new JLabel("Địa chỉ");
        lblDiaChi.setFont(UITheme.FONT_LABEL);
        lblDiaChi.setForeground(UITheme.TEXT_PRIMARY);

        cboDiaChi = new JComboBox<>(new String[]{"Tất cả khu vực"});
        cboDiaChi.setEditable(true);
        cboDiaChi.setPreferredSize(new Dimension(190, 38));
        cboDiaChi.setFont(UITheme.FONT_BODY);
        if (cboDiaChi.getEditor().getEditorComponent() instanceof JTextField editorField) {
            editorField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Chọn hoặc nhập địa chỉ...");
            editorField.addActionListener(e -> taiDanhSachPhong());
        }

        JLabel lblGia = new JLabel("Khoảng giá");
        lblGia.setFont(UITheme.FONT_LABEL);
        lblGia.setForeground(UITheme.TEXT_PRIMARY);

        cboKhoangGia = new JComboBox<>(KHOANG_GIA_ITEMS);
        cboKhoangGia.setPreferredSize(new Dimension(138, 38));
        cboKhoangGia.setFont(UITheme.FONT_BODY);
        cboKhoangGia.addActionListener(e -> apDungPresetGia());

        txtGiaTu = UITheme.createFormInput("Giá từ (đ)");
        txtGiaTu.setPreferredSize(new Dimension(108, 38));
        txtGiaTu.addActionListener(e -> taiDanhSachPhong());

        JLabel lblDen = new JLabel("–");
        lblDen.setFont(UITheme.FONT_BODY_BOLD);
        lblDen.setForeground(UITheme.TEXT_MUTED);

        txtGiaDen = UITheme.createFormInput("Giá đến (đ)");
        txtGiaDen.setPreferredSize(new Dimension(108, 38));
        txtGiaDen.addActionListener(e -> taiDanhSachPhong());

        leftControls.add(lblDiaChi);
        leftControls.add(cboDiaChi);
        leftControls.add(lblGia);
        leftControls.add(cboKhoangGia);
        leftControls.add(txtGiaTu);
        leftControls.add(lblDen);
        leftControls.add(txtGiaDen);

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightButtons.setOpaque(false);

        JButton btnTimPhong = new JButton("Tìm phòng");
        UITheme.stylePrimaryButton(btnTimPhong);
        btnTimPhong.setMargin(new Insets(0, 16, 0, 16));
        btnTimPhong.setPreferredSize(new Dimension(
                Math.max(122, btnTimPhong.getPreferredSize().width + 6), 38));
        btnTimPhong.addActionListener(e -> taiDanhSachPhong());

        JButton btnDatLai = new JButton("Đặt lại");
        UITheme.styleSecondaryButton(btnDatLai);
        btnDatLai.setMargin(new Insets(0, 14, 0, 14));
        btnDatLai.setPreferredSize(new Dimension(
                Math.max(92, btnDatLai.getPreferredSize().width + 6), 38));
        btnDatLai.addActionListener(e -> datLaiBoLoc());

        rightButtons.add(btnTimPhong);
        rightButtons.add(btnDatLai);

        filterCard.add(leftControls, BorderLayout.WEST);
        filterCard.add(rightButtons, BorderLayout.EAST);
        return filterCard;
    }

    private JScrollPane taoVungDanhSachThe() {
        gridWrapper = new ScrollablePanel(new BorderLayout());
        gridWrapper.setOpaque(false);

        JScrollPane scrollPane = new JScrollPane(gridWrapper);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        return scrollPane;
    }

    private void apDungPresetGia() {
        dangCapNhatGia = true;
        try {
            int idx = cboKhoangGia.getSelectedIndex();
            switch (idx) {
                case 1 -> {
                    txtGiaTu.setText("");
                    txtGiaDen.setText("2000000");
                }
                case 2 -> {
                    txtGiaTu.setText("2000000");
                    txtGiaDen.setText("3500000");
                }
                case 3 -> {
                    txtGiaTu.setText("3500000");
                    txtGiaDen.setText("");
                }
                default -> {
                    txtGiaTu.setText("");
                    txtGiaDen.setText("");
                }
            }
        } finally {
            dangCapNhatGia = false;
        }
        taiDanhSachPhong();
    }

    private void datLaiBoLoc() {
        cboDiaChi.setSelectedItem("Tất cả khu vực");
        cboKhoangGia.setSelectedIndex(0);
        txtGiaTu.setText("");
        txtGiaDen.setText("");
        taiDuLieu();
    }

    /**
     * Nạp lại danh sách địa chỉ và lưới thẻ phòng trống từ Oracle.
     */
    public void taiDuLieu() {
        napDanhSachDiaChi();
        taiDanhSachPhong();
    }

    private void napDanhSachDiaChi() {
        Object current = cboDiaChi.getEditor().getItem();
        try {
            List<String> dsDiaChi = phongDAO.getDanhSachDiaChi();
            cboDiaChi.removeAllItems();
            cboDiaChi.addItem("Tất cả khu vực");
            for (String dc : dsDiaChi) {
                cboDiaChi.addItem(dc);
            }
            if (current != null && !current.toString().isBlank()) {
                cboDiaChi.setSelectedItem(current.toString());
            } else {
                cboDiaChi.setSelectedIndex(0);
            }
        } catch (SQLException ignored) {
            // Giữ danh sách địa chỉ hiện có nếu truy vấn lỗi
        }
    }

    /**
     * Lọc và vẽ lại lưới thẻ phòng trống (3 cột đều nhau).
     */
    private void taiDanhSachPhong() {
        if (dangCapNhatGia) {
            return;
        }

        String diaChi = cboDiaChi.getEditor().getItem() != null
                ? cboDiaChi.getEditor().getItem().toString().trim()
                : "";
        Long giaMin = docGiaTuyChon(txtGiaTu, "Giá từ");
        if (giaMin != null && giaMin < 0) {
            return;
        }
        Long giaMax = docGiaTuyChon(txtGiaDen, "Giá đến");
        if (giaMax != null && giaMax < 0) {
            return;
        }
        if (giaMin != null && giaMax != null && giaMin > giaMax) {
            JOptionPane.showMessageDialog(this,
                    "Giá từ không được lớn hơn Giá đến.",
                    "Bộ lọc chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            List<Phong> dsPhongTrong = phongDAO.filterPhongTrong(diaChi, giaMin, giaMax);
            gridWrapper.removeAll();

            if (dsPhongTrong.isEmpty()) {
                JPanel emptyCard = UITheme.createCardPanel(new Insets(54, 24, 54, 24));
                JLabel lblEmpty = new JLabel(
                        "Hiện không tìm thấy phòng trống nào phù hợp với bộ lọc của bạn.",
                        SwingConstants.CENTER);
                lblEmpty.setFont(UITheme.FONT_SUBTITLE);
                lblEmpty.setForeground(UITheme.TEXT_MUTED);
                emptyCard.add(lblEmpty, BorderLayout.CENTER);
                gridWrapper.add(emptyCard, BorderLayout.NORTH);
            } else {
                JPanel grid = new JPanel(new GridLayout(0, 3, 18, 18));
                grid.setOpaque(false);
                for (Phong p : dsPhongTrong) {
                    grid.add(new RoomMarketplaceCard(p));
                }
                gridWrapper.add(grid, BorderLayout.NORTH);
            }

            lblKetQuaBadge.setText(dsPhongTrong.size() + " phòng đang trống");
            gridWrapper.revalidate();
            gridWrapper.repaint();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách phòng trống:\n" + ex.getMessage(),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Long docGiaTuyChon(JTextField field, String label) {
        String raw = field.getText().trim().replace(",", "").replace(".", "");
        if (raw.isEmpty()) {
            return null;
        }
        try {
            long val = Long.parseLong(raw);
            if (val < 0) {
                JOptionPane.showMessageDialog(this, label + " không được là số âm.",
                        "Bộ lọc chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
                field.requestFocusInWindow();
                return -1L;
            }
            return val;
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, label + " phải là số nguyên hợp lệ (ví dụ: 2500000).",
                    "Bộ lọc chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
            field.requestFocusInWindow();
            return -1L;
        }
    }

    private void moDialogDatPhong(Phong phong) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        ChiTietDatPhongDialog dialog = new ChiTietDatPhongDialog(owner, phong);
        dialog.setVisible(true);

        DatPhong donMoi = dialog.getDonDaTao();
        if (donMoi != null) {
            donMoi.setTenPhong(phong.getTenPhong());
            donMoi.setDiaChiPhong(phong.getDiaChi());
            taiDuLieu();

            ThanhToanQRDialog qrDialog = new ThanhToanQRDialog(owner, donMoi);
            qrDialog.setVisible(true);
            taiDuLieu();
            if (onBookingChanged != null) {
                onBookingChanged.run();
            }
        }
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Thẻ phòng Marketplace với header gradient 110px, tag diện tích, giá nổi bật và hiệu ứng hover viền xanh.
     */
    private class RoomMarketplaceCard extends JPanel {

        private final Phong phong;
        private boolean hovered = false;

        RoomMarketplaceCard(Phong phong) {
            this.phong = phong;
            setOpaque(false);
            setLayout(new BorderLayout());
            setPreferredSize(new Dimension(280, 326));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            add(taoPhanDauThe(), BorderLayout.NORTH);
            add(taoPhanThanThe(), BorderLayout.CENTER);
            add(taoPhanChanThe(), BorderLayout.SOUTH);

            // Gắn hiệu ứng hover mượt không nhấp nháy trên toàn bộ thẻ
            MouseAdapter hoverListener = new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (!hovered) {
                        hovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    Point pt = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), RoomMarketplaceCard.this);
                    if (!RoomMarketplaceCard.this.contains(pt) && hovered) {
                        hovered = false;
                        repaint();
                    }
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!(e.getComponent() instanceof JButton)) {
                        moDialogDatPhong(phong);
                    }
                }
            };
            ganHoverListener(this, hoverListener);
        }

        private void ganHoverListener(Component comp, MouseAdapter listener) {
            comp.addMouseListener(listener);
            if (comp instanceof java.awt.Container container) {
                for (Component child : container.getComponents()) {
                    ganHoverListener(child, listener);
                }
            }
        }

        /**
         * Phần đầu thẻ cao 110px vẽ gradient bằng Graphics2D theo loại phòng + mã phòng lớn + badges.
         */
        private JPanel taoPhanDauThe() {
            String loai = phong.getLoaiPhong() != null && !phong.getLoaiPhong().isBlank()
                    ? phong.getLoaiPhong()
                    : "Phòng trọ";
            Color[] gradColors = chonMauGradient(loai);

            JPanel header = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    int w = getWidth();
                    int h = getHeight();
                    g2.setPaint(new GradientPaint(0, 0, gradColors[0], w, h, gradColors[1]));
                    g2.fillRect(0, 0, w, h);

                    g2.setColor(new Color(255, 255, 255, 22));
                    g2.fillOval(w - 95, -25, 120, 120);
                    g2.dispose();
                }
            };
            header.setOpaque(false);
            header.setPreferredSize(new Dimension(0, 110));
            header.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

            JPanel topBadges = new JPanel(new BorderLayout(8, 0));
            topBadges.setOpaque(false);

            JLabel lblLoaiBadge = new JLabel(loai, SwingConstants.CENTER);
            lblLoaiBadge.setFont(UITheme.FONT_BADGE);
            lblLoaiBadge.setForeground(Color.WHITE);
            lblLoaiBadge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            lblLoaiBadge.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 999; background: #0F172A");

            JLabel lblTrangThaiBadge = UITheme.createBadge("● Đang trống",
                    UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT);

            topBadges.add(lblLoaiBadge, BorderLayout.WEST);
            topBadges.add(lblTrangThaiBadge, BorderLayout.EAST);

            JLabel lblMaPhong = new JLabel(phong.getMaPhong());
            lblMaPhong.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 28));
            lblMaPhong.setForeground(Color.WHITE);

            header.add(topBadges, BorderLayout.NORTH);
            header.add(lblMaPhong, BorderLayout.SOUTH);
            return header;
        }

        private Color[] chonMauGradient(String loaiPhong) {
            String lower = loaiPhong.toLowerCase();
            if (lower.contains("studio")) {
                return new Color[]{new Color(0x2563EB), new Color(0x7C3AED)};
            }
            if (lower.contains("thường")) {
                return new Color[]{new Color(0x0D9488), new Color(0x10B981)};
            }
            return new Color[]{new Color(0x1E293B), new Color(0x2563EB)};
        }

        /**
         * Phần thân thẻ: Tên phòng, Địa chỉ, tag diện tích và mô tả ngắn tối đa 2 dòng.
         */
        private JPanel taoPhanThanThe() {
            JPanel body = new JPanel();
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            body.setOpaque(false);
            body.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

            JLabel lblTen = new JLabel(phong.getTenPhong());
            lblTen.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 16));
            lblTen.setForeground(UITheme.TEXT_PRIMARY);
            lblTen.setAlignmentX(LEFT_ALIGNMENT);

            String diaChi = phong.getDiaChi() != null && !phong.getDiaChi().isBlank()
                    ? phong.getDiaChi()
                    : "Đang cập nhật";
            JLabel lblDiaChi = new JLabel("Địa chỉ: " + diaChi);
            lblDiaChi.setFont(UITheme.FONT_SMALL);
            lblDiaChi.setForeground(UITheme.TEXT_SECONDARY);
            lblDiaChi.setAlignmentX(LEFT_ALIGNMENT);

            JPanel tagRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            tagRow.setOpaque(false);
            tagRow.setAlignmentX(LEFT_ALIGNMENT);
            tagRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

            String dienTich = phong.getDienTich() > 0 ? areaFormat.format(phong.getDienTich()) + " m²" : "Chưa rõ";
            JLabel tagDienTich = taoTagNho(dienTich);
            JLabel tagTienIch = taoTagNho("Sẵn sàng dọn vào");
            tagRow.add(tagDienTich);
            tagRow.add(tagTienIch);

            String moTaText = phong.getMoTa() != null && !phong.getMoTa().isBlank()
                    ? phong.getMoTa().trim()
                    : "Phòng sạch sẽ, thoáng mát, an ninh đảm bảo.";
            if (moTaText.length() > 86) {
                moTaText = moTaText.substring(0, 83) + "...";
            }
            JLabel lblMoTa = new JLabel("<html><div style='width:240px;'>" + escapeHtml(moTaText) + "</div></html>");
            lblMoTa.setFont(UITheme.FONT_SMALL);
            lblMoTa.setForeground(UITheme.TEXT_MUTED);
            lblMoTa.setAlignmentX(LEFT_ALIGNMENT);
            lblMoTa.setPreferredSize(new Dimension(0, 36));

            body.add(lblTen);
            body.add(Box.createVerticalStrut(4));
            body.add(lblDiaChi);
            body.add(Box.createVerticalStrut(10));
            body.add(tagRow);
            body.add(Box.createVerticalStrut(8));
            body.add(lblMoTa);
            return body;
        }

        private JLabel taoTagNho(String text) {
            JLabel tag = new JLabel(text);
            tag.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 11));
            tag.setForeground(UITheme.TEXT_SECONDARY);
            tag.setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
            tag.putClientProperty(FlatClientProperties.STYLE, "arc: 8; background: #F1F5F9");
            return tag;
        }

        /**
         * Phần chân thẻ: đường kẻ mảnh, giá thuê nổi bật bên trái và nút bo tròn "Xem & Thuê" bên phải.
         */
        private JPanel taoPhanChanThe() {
            JPanel footer = new JPanel(new BorderLayout(8, 0));
            footer.setOpaque(false);
            footer.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_LIGHT),
                    BorderFactory.createEmptyBorder(12, 16, 14, 16)
            ));

            JLabel lblGia = new JLabel(currencyFormat.format(phong.getGiaThue()) + " đ/tháng");
            lblGia.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 16));
            lblGia.setForeground(UITheme.PRIMARY);

            JButton btnXemThue = new JButton("Xem & Thuê");
            UITheme.stylePrimaryButton(btnXemThue);
            btnXemThue.setMargin(new Insets(0, 16, 0, 16));
            btnXemThue.setPreferredSize(new Dimension(
                    Math.max(132, btnXemThue.getPreferredSize().width + 6), 36));
            btnXemThue.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 999; borderWidth: 0; focusWidth: 0; background: #2563EB; foreground: #FFFFFF; "
                    + "hoverBackground: #1D4ED8; pressedBackground: #1E40AF");
            btnXemThue.addActionListener(e -> moDialogDatPhong(phong));

            footer.add(lblGia, BorderLayout.WEST);
            footer.add(btnXemThue, BorderLayout.EAST);
            return footer;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Shape cardShape = new RoundRectangle2D.Float(1f, 1f, getWidth() - 2f, getHeight() - 2f, 16f, 16f);
            g2.setColor(Color.WHITE);
            g2.fill(cardShape);
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public void paint(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Shape cardShape = new RoundRectangle2D.Float(1f, 1f, getWidth() - 2f, getHeight() - 2f, 16f, 16f);
            Shape oldClip = g2.getClip();
            g2.clip(cardShape);
            super.paint(g2);
            g2.setClip(oldClip);

            // Vẽ viền thẻ mượt: dày 2px màu #2563EB khi rê chuột, bình thường 1px màu #E2E8F0
            if (hovered) {
                g2.setColor(UITheme.PRIMARY);
                g2.setStroke(new BasicStroke(2f));
            } else {
                g2.setColor(UITheme.BORDER_LIGHT);
                g2.setStroke(new BasicStroke(1f));
            }
            g2.draw(cardShape);
            g2.dispose();
        }
    }

    /**
     * JPanel triển khai Scrollable để lưới thẻ tự co giãn vừa chiều ngang JScrollPane.
     */
    private static class ScrollablePanel extends JPanel implements Scrollable {
        ScrollablePanel(BorderLayout layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 120;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /**
     * Hộp thoại xem chi tiết phòng và nhập thông tin cá nhân để đặt phòng & xuất mã QR.
     */
    private class ChiTietDatPhongDialog extends JDialog {

        private final Phong phong;
        private DatPhong donDaTao;

        private JTextField txtHoTen;
        private JTextField txtCccd;
        private JTextField txtSdt;
        private JTextField txtQueQuan;

        ChiTietDatPhongDialog(Frame owner, Phong phong) {
            super(owner, "Chi tiết & Đặt thuê phòng " + phong.getMaPhong(), true);
            this.phong = phong;
            khoiTaoDialog();
        }

        private void khoiTaoDialog() {
            setSize(540, 620);
            setResizable(false);
            setLocationRelativeTo(getOwner());

            JPanel container = new JPanel(new BorderLayout(0, 14));
            container.setBackground(UITheme.TABLE_HEADER_BG);
            container.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

            container.add(taoCardTomTatPhong(), BorderLayout.NORTH);
            container.add(taoCardThongTinNguoiThue(), BorderLayout.CENTER);

            setContentPane(container);
            getRootPane().registerKeyboardAction(
                    e -> dispose(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW
            );
        }

        private JPanel taoCardTomTatPhong() {
            JPanel card = UITheme.createCardPanel(new Insets(16, 18, 16, 18));

            JPanel topHeader = new JPanel(new BorderLayout(10, 0));
            topHeader.setOpaque(false);
            topHeader.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_LIGHT),
                    BorderFactory.createEmptyBorder(0, 0, 10, 0)
            ));

            String tenPhong = phong.getTenPhong() != null && !phong.getTenPhong().isBlank()
                    ? phong.getTenPhong() + " (" + phong.getMaPhong() + ")"
                    : phong.getMaPhong();
            JLabel lblTenPhong = new JLabel(tenPhong);
            lblTenPhong.setFont(UITheme.FONT_TITLE_MD);
            lblTenPhong.setForeground(UITheme.TEXT_PRIMARY);

            JLabel lblBadgeTrangThai = UITheme.createBadge("● Đang trống",
                    UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT);

            topHeader.add(lblTenPhong, BorderLayout.WEST);
            topHeader.add(lblBadgeTrangThai, BorderLayout.EAST);

            JPanel detailGrid = new JPanel(new GridBagLayout());
            detailGrid.setOpaque(false);
            detailGrid.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

            String loaiPhong = phong.getLoaiPhong() != null && !phong.getLoaiPhong().isBlank()
                    ? phong.getLoaiPhong()
                    : "Phòng trọ";
            String dienTich = phong.getDienTich() > 0
                    ? areaFormat.format(phong.getDienTich()) + " m²"
                    : "Chưa cập nhật";
            String diaChi = phong.getDiaChi() != null && !phong.getDiaChi().isBlank()
                    ? phong.getDiaChi()
                    : "Chưa cập nhật";
            String giaThue = currencyFormat.format(phong.getGiaThue()) + " đ/tháng";

            themDongTomTat(detailGrid, 0, "Tên phòng", tenPhong, UITheme.TEXT_PRIMARY, UITheme.FONT_BODY_BOLD);
            themDongTomTat(detailGrid, 1, "Loại phòng", loaiPhong, UITheme.TEXT_PRIMARY, UITheme.FONT_BODY_BOLD);
            themDongTomTat(detailGrid, 2, "Diện tích", dienTich, UITheme.TEXT_PRIMARY, UITheme.FONT_BODY_BOLD);
            themDongTomTat(detailGrid, 3, "Địa chỉ", diaChi, UITheme.TEXT_PRIMARY, UITheme.FONT_BODY);
            themDongTomTat(detailGrid, 4, "Giá thuê", giaThue, UITheme.PRIMARY, new Font(UITheme.FONT_FAMILY, Font.BOLD, 16));

            card.add(topHeader, BorderLayout.NORTH);
            card.add(detailGrid, BorderLayout.CENTER);
            return card;
        }

        private void themDongTomTat(JPanel grid, int row, String label, String value, Color valueColor, Font valueFont) {
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridy = row;
            gbc.anchor = GridBagConstraints.WEST;
            gbc.insets = new Insets(3, 0, 3, 12);

            gbc.gridx = 0;
            gbc.weightx = 0.0;
            JLabel lblKey = new JLabel(label);
            lblKey.setFont(UITheme.FONT_LABEL);
            lblKey.setForeground(UITheme.TEXT_MUTED);
            lblKey.setPreferredSize(new Dimension(92, 22));
            grid.add(lblKey, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(3, 0, 3, 0);
            JLabel lblVal = new JLabel(value);
            lblVal.setFont(valueFont);
            lblVal.setForeground(valueColor);
            grid.add(lblVal, gbc);
        }

        private JPanel taoCardThongTinNguoiThue() {
            JPanel card = UITheme.createCardPanel(new Insets(18, 20, 18, 20));

            JPanel header = new JPanel(new BorderLayout(0, 3));
            header.setOpaque(false);

            JLabel lblFormTitle = new JLabel("Thông tin người thuê");
            lblFormTitle.setFont(UITheme.FONT_TITLE_MD);
            lblFormTitle.setForeground(UITheme.TEXT_PRIMARY);

            JLabel lblFormSub = new JLabel("Điền thông tin cá nhân để giữ phòng và tạo mã thanh toán VietQR");
            lblFormSub.setFont(UITheme.FONT_SMALL);
            lblFormSub.setForeground(UITheme.TEXT_MUTED);

            header.add(lblFormTitle, BorderLayout.NORTH);
            header.add(lblFormSub, BorderLayout.SOUTH);

            JPanel form = new JPanel(new GridBagLayout());
            form.setOpaque(false);
            form.setBorder(BorderFactory.createEmptyBorder(12, 0, 14, 0));

            txtHoTen = UITheme.createFormInput("Nhập họ và tên đầy đủ");
            if (nguoiDung != null && nguoiDung.getHoTen() != null) {
                txtHoTen.setText(nguoiDung.getHoTen());
            }
            txtCccd = UITheme.createFormInput("12 số CCCD / 9 số CMND");
            txtSdt = UITheme.createFormInput("Ví dụ: 0912345678");
            txtQueQuan = UITheme.createFormInput("Nhập quê quán / tỉnh thành");

            txtHoTen.addActionListener(e -> xacNhanDatPhong());
            txtCccd.addActionListener(e -> xacNhanDatPhong());
            txtSdt.addActionListener(e -> xacNhanDatPhong());
            txtQueQuan.addActionListener(e -> xacNhanDatPhong());

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 1.0;
            gbc.gridx = 0;

            gbc.gridy = 0;
            gbc.gridwidth = 2;
            gbc.insets = new Insets(0, 0, 12, 0);
            form.add(taoTruongNhap("Họ tên *", txtHoTen), gbc);

            gbc.gridy = 1;
            gbc.gridwidth = 1;
            gbc.weightx = 0.5;
            gbc.insets = new Insets(0, 0, 12, 10);
            form.add(taoTruongNhap("CCCD *", txtCccd), gbc);

            gbc.gridx = 1;
            gbc.insets = new Insets(0, 10, 12, 0);
            form.add(taoTruongNhap("Số điện thoại *", txtSdt), gbc);

            gbc.gridx = 0;
            gbc.gridy = 2;
            gbc.gridwidth = 2;
            gbc.weightx = 1.0;
            gbc.insets = new Insets(0, 0, 0, 0);
            form.add(taoTruongNhap("Quê quán *", txtQueQuan), gbc);

            JButton btnXacNhan = new JButton("Tiếp tục & Xuất mã VietQR");
            UITheme.stylePrimaryButton(btnXacNhan);
            btnXacNhan.setPreferredSize(new Dimension(0, 44));
            btnXacNhan.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 10; borderWidth: 0; focusWidth: 0; background: #2563EB; foreground: #FFFFFF; "
                    + "hoverBackground: #1D4ED8; pressedBackground: #1E40AF");
            btnXacNhan.addActionListener(e -> xacNhanDatPhong());

            card.add(header, BorderLayout.NORTH);
            card.add(form, BorderLayout.CENTER);
            card.add(btnXacNhan, BorderLayout.SOUTH);
            return card;
        }

        private JPanel taoTruongNhap(String label, JTextField field) {
            JPanel group = new JPanel(new BorderLayout(0, 6));
            group.setOpaque(false);

            JLabel lbl = new JLabel(label);
            lbl.setFont(UITheme.FONT_LABEL);
            lbl.setForeground(UITheme.TEXT_PRIMARY);

            field.setPreferredSize(new Dimension(0, 38));
            group.add(lbl, BorderLayout.NORTH);
            group.add(field, BorderLayout.CENTER);
            return group;
        }

        private void xacNhanDatPhong() {
            String hoTen = txtHoTen.getText().trim();
            String cccd = txtCccd.getText().trim();
            String sdt = txtSdt.getText().trim();
            String queQuan = txtQueQuan.getText().trim();

            if (hoTen.isEmpty()) {
                hienLoi("Họ tên không được để trống.", txtHoTen);
                return;
            }
            if (!cccd.matches("^(\\d{9}|\\d{12})$")) {
                hienLoi("CCCD không hợp lệ (cần đúng 12 chữ số, hoặc 9 chữ số CMND).", txtCccd);
                return;
            }
            if (!sdt.matches("^0\\d{9,10}$")) {
                hienLoi("Số điện thoại không hợp lệ (bắt đầu bằng số 0 và gồm 10-11 chữ số).", txtSdt);
                return;
            }
            if (queQuan.isEmpty()) {
                hienLoi("Quê quán không được để trống.", txtQueQuan);
                return;
            }

            DatPhong dp = new DatPhong();
            dp.setMaNd(nguoiDung != null ? nguoiDung.getMaNd() : 0);
            dp.setMaPhong(phong.getMaPhong());
            dp.setHoTen(hoTen);
            dp.setCccd(cccd);
            dp.setSoDienThoai(sdt);
            dp.setQueQuan(queQuan);
            dp.setSoTien(phong.getGiaThue());

            try {
                donDaTao = datPhongDAO.taoDonDatPhong(dp);
                dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Không thể tạo đơn đặt phòng", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void hienLoi(String msg, JTextField field) {
            JOptionPane.showMessageDialog(this, msg, "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
            field.requestFocusInWindow();
            field.selectAll();
        }

        DatPhong getDonDaTao() {
            return donDaTao;
        }
    }
}
