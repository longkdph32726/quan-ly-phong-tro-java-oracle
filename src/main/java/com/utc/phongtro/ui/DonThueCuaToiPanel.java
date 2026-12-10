package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.DatPhongDAO;
import com.utc.phongtro.dao.KhachThueDAO;
import com.utc.phongtro.model.DatPhong;
import com.utc.phongtro.model.NguoiDung;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tab Đơn thuê của tôi gồm 3 thẻ thống kê tóm tắt, bảng trạng thái thoáng và các nút thao tác QR / hủy đơn.
 */
public class DonThueCuaToiPanel extends JPanel {

    private static final Color YELLOW_SOFT = new Color(0xFEF3C7);
    private static final Color YELLOW_TEXT = new Color(0xB45309);
    private static final Color SLATE_SOFT = new Color(0xE2E8F0);
    private static final Color SLATE_TEXT = new Color(0x475569);

    private static final Map<String, Color[]> LOAI_DON_COLORS = Map.of(
            "Thuê mới", new Color[]{new Color(0xF1F5F9), new Color(0x334155)},
            "Gia hạn", new Color[]{new Color(0xCCFBF1), new Color(0x0F766E)}
    );

    private static final Map<String, Color[]> STATUS_COLORS = Map.of(
            "Chờ chuyển khoản", new Color[]{YELLOW_SOFT, YELLOW_TEXT},
            "Chờ admin duyệt", new Color[]{UITheme.PRIMARY_SOFT, UITheme.PRIMARY_DARK},
            "Thanh toán thành công", new Color[]{UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT},
            "Đã hủy", new Color[]{SLATE_SOFT, SLATE_TEXT}
    );

    private final NguoiDung nguoiDung;
    private final DatPhongDAO datPhongDAO = new DatPhongDAO();
    private final KhachThueDAO khachThueDAO = new KhachThueDAO();
    private final Runnable onOrdersChanged;
    private final NumberFormat currencyFormat = NumberFormat.getInstance(Locale.US);
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");

    private JLabel lblStatTongDon;
    private JLabel lblStatChoDuyet;
    private JLabel lblStatHoanTat;

    private JTable tblDonThue;
    private DefaultTableModel tableModel;
    private JButton btnMoLaiQR;
    private JButton btnHuyDon;
    private JLabel lblTongSo;
    private List<DatPhong> danhSachHienTai = List.of();

    public DonThueCuaToiPanel(NguoiDung nguoiDung) {
        this(nguoiDung, null);
    }

    public DonThueCuaToiPanel(NguoiDung nguoiDung, Runnable onOrdersChanged) {
        this.nguoiDung = nguoiDung;
        this.onOrdersChanged = onOrdersChanged;
        khoiTaoGiaoDien();
        taiDuLieu();
    }

    /**
     * Khởi tạo 3 thẻ thống kê nhỏ phía trên và card bảng đơn thuê bên dưới.
     */
    private void khoiTaoGiaoDien() {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        add(taoHangTheThongKe(), BorderLayout.NORTH);
        add(taoCardBangDonThue(), BorderLayout.CENTER);
    }

    private JPanel taoHangTheThongKe() {
        JPanel row = new JPanel(new GridLayout(1, 3, 14, 0));
        row.setOpaque(false);

        lblStatTongDon = new JLabel("0");
        lblStatChoDuyet = new JLabel("0");
        lblStatHoanTat = new JLabel("0");

        row.add(taoTheThongKe(
                "Tổng đơn đã đặt",
                lblStatTongDon,
                "Tất cả lượt giữ phòng của bạn",
                UITheme.PRIMARY,
                UITheme.PRIMARY_SOFT,
                "TỔNG ĐƠN"
        ));
        row.add(taoTheThongKe(
                "Đang chờ duyệt",
                lblStatChoDuyet,
                "Đơn đã chuyển khoản chờ Admin xác nhận",
                UITheme.WARNING_TEXT,
                UITheme.WARNING_SOFT,
                "CHỜ DUYỆT"
        ));
        row.add(taoTheThongKe(
                "Đã hoàn tất",
                lblStatHoanTat,
                "Đơn thanh toán & xác nhận thành công",
                UITheme.SUCCESS_TEXT,
                UITheme.SUCCESS_SOFT,
                "HOÀN TẤT"
        ));
        return row;
    }

    private JPanel taoTheThongKe(String title, JLabel lblValue, String sub,
                                 Color accentFg, Color accentBg, String tagText) {
        JPanel card = UITheme.createCardPanel(new Insets(16, 18, 16, 18));

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(UITheme.FONT_LABEL);
        lblTitle.setForeground(UITheme.TEXT_SECONDARY);

        JLabel lblTag = new JLabel(tagText, SwingConstants.CENTER);
        lblTag.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 10));
        lblTag.setForeground(accentFg);
        lblTag.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        lblTag.putClientProperty(FlatClientProperties.STYLE,
                "arc: 999; background: " + UITheme.toHex(accentBg));

        top.add(lblTitle, BorderLayout.CENTER);
        top.add(lblTag, BorderLayout.EAST);

        lblValue.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 26));
        lblValue.setForeground(UITheme.TEXT_PRIMARY);
        lblValue.setBorder(BorderFactory.createEmptyBorder(6, 0, 2, 0));

        JLabel lblSub = new JLabel(sub);
        lblSub.setFont(UITheme.FONT_SMALL);
        lblSub.setForeground(UITheme.TEXT_MUTED);

        card.add(top, BorderLayout.NORTH);
        card.add(lblValue, BorderLayout.CENTER);
        card.add(lblSub, BorderLayout.SOUTH);
        return card;
    }

    private JPanel taoCardBangDonThue() {
        JPanel tableCard = UITheme.createCardPanel(new Insets(0, 0, 0, 0));

        // Thanh đầu bảng gồm tiêu đề ngắn gọn và 3 nút thao tác
        JPanel headerBar = new JPanel(new BorderLayout(12, 0));
        headerBar.setBackground(UITheme.CARD_BG);
        headerBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)
        ));

        JPanel leftTitle = new JPanel(new BorderLayout(0, 2));
        leftTitle.setOpaque(false);

        JLabel lblTableTitle = new JLabel("Lịch sử đặt phòng & thanh toán");
        lblTableTitle.setFont(UITheme.FONT_TITLE_MD);
        lblTableTitle.setForeground(UITheme.TEXT_PRIMARY);

        JLabel lblHint = new JLabel("Chọn đơn trạng thái Chờ chuyển khoản để mở lại mã VietQR hoặc hủy giữ phòng");
        lblHint.setFont(UITheme.FONT_SMALL);
        lblHint.setForeground(UITheme.TEXT_MUTED);

        leftTitle.add(lblTableTitle, BorderLayout.NORTH);
        leftTitle.add(lblHint, BorderLayout.SOUTH);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightActions.setOpaque(false);

        btnMoLaiQR = new JButton("Mở lại mã QR");
        UITheme.stylePrimaryButton(btnMoLaiQR);
        btnMoLaiQR.setMargin(new Insets(0, 16, 0, 16));
        btnMoLaiQR.setPreferredSize(new Dimension(
                Math.max(146, btnMoLaiQR.getPreferredSize().width + 8), 38));
        btnMoLaiQR.setEnabled(false);
        btnMoLaiQR.addActionListener(e -> xuLyXemLaiQR());

        btnHuyDon = new JButton("Hủy đơn");
        UITheme.styleDangerButton(btnHuyDon);
        btnHuyDon.setMargin(new Insets(0, 16, 0, 16));
        btnHuyDon.setPreferredSize(new Dimension(
                Math.max(106, btnHuyDon.getPreferredSize().width + 8), 38));
        btnHuyDon.setEnabled(false);
        btnHuyDon.addActionListener(e -> xuLyHuyDon());

        JButton btnLamMoi = new JButton("Làm mới");
        UITheme.styleSecondaryButton(btnLamMoi);
        btnLamMoi.setMargin(new Insets(0, 16, 0, 16));
        btnLamMoi.setPreferredSize(new Dimension(
                Math.max(108, btnLamMoi.getPreferredSize().width + 8), 38));
        btnLamMoi.addActionListener(e -> {
            try {
                khachThueDAO.xuLyPhongHetHan();
            } catch (SQLException ignored) {
                // Giữ khả năng tải dữ liệu nếu quét tự động gặp sự cố thoáng qua
            }
            taiDuLieu();
            if (onOrdersChanged != null) {
                onOrdersChanged.run();
            }
        });

        rightActions.add(btnMoLaiQR);
        rightActions.add(btnHuyDon);
        rightActions.add(btnLamMoi);

        headerBar.add(leftTitle, BorderLayout.CENTER);
        headerBar.add(rightActions, BorderLayout.EAST);

        // Bảng danh sách đơn thuê thiết kế thoáng
        String[] columns = {
                "Mã đơn", "Phòng", "Loại đơn", "Địa chỉ", "Số tiền", "Nội dung CK", "Ngày tạo", "Trạng thái"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblDonThue = new JTable(tableModel);
        UITheme.styleTable(tblDonThue);
        tblDonThue.setRowHeight(44);
        tblDonThue.setIntercellSpacing(new Dimension(0, 1));

        TableColumnModel colModel = tblDonThue.getColumnModel();
        colModel.getColumn(0).setPreferredWidth(62);
        colModel.getColumn(1).setPreferredWidth(170);
        colModel.getColumn(2).setPreferredWidth(104);
        colModel.getColumn(3).setPreferredWidth(132);
        colModel.getColumn(4).setPreferredWidth(112);
        colModel.getColumn(5).setPreferredWidth(212);
        colModel.getColumn(6).setPreferredWidth(92);
        colModel.getColumn(7).setPreferredWidth(176);

        colModel.getColumn(0).setCellRenderer(taoRendererBoDem(SwingConstants.CENTER, UITheme.FONT_BODY_BOLD, UITheme.TEXT_SECONDARY));
        colModel.getColumn(1).setCellRenderer(taoRendererBoDem(SwingConstants.LEFT, UITheme.FONT_BODY_BOLD, UITheme.TEXT_PRIMARY));
        colModel.getColumn(2).setCellRenderer(UITheme.createStatusBadgeRenderer(LOAI_DON_COLORS));
        colModel.getColumn(3).setCellRenderer(taoRendererBoDem(SwingConstants.LEFT, UITheme.FONT_BODY, UITheme.TEXT_SECONDARY));
        colModel.getColumn(4).setCellRenderer(taoRendererBoDem(SwingConstants.RIGHT, UITheme.FONT_BODY_BOLD, UITheme.PRIMARY));
        colModel.getColumn(5).setCellRenderer(taoRendererBoDem(SwingConstants.CENTER, new Font(Font.MONOSPACED, Font.BOLD, 13), UITheme.TEXT_PRIMARY));
        colModel.getColumn(6).setCellRenderer(taoRendererBoDem(SwingConstants.CENTER, UITheme.FONT_BODY, UITheme.TEXT_SECONDARY));
        colModel.getColumn(7).setCellRenderer(UITheme.createStatusBadgeRenderer(STATUS_COLORS));

        tblDonThue.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                capNhatTrangThaiNut();
            }
        });

        tblDonThue.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    DatPhong dp = layDonDangChon();
                    if (dp != null && "Chờ chuyển khoản".equals(dp.getTrangThai())) {
                        xuLyXemLaiQR();
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(tblDonThue);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UITheme.CARD_BG);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 10));
        footer.setBackground(UITheme.TABLE_HEADER_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_LIGHT));

        lblTongSo = new JLabel("Tổng số: 0 đơn đặt phòng");
        lblTongSo.setFont(UITheme.FONT_SMALL);
        lblTongSo.setForeground(UITheme.TEXT_MUTED);
        footer.add(lblTongSo);

        tableCard.add(headerBar, BorderLayout.NORTH);
        tableCard.add(scrollPane, BorderLayout.CENTER);
        tableCard.add(footer, BorderLayout.SOUTH);
        return tableCard;
    }

    private TableCellRenderer taoRendererBoDem(int alignment, Font font, Color fgColor) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                setFont(font);
                setForeground(fgColor);
                setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                return this;
            }
        };
        renderer.setHorizontalAlignment(alignment);
        return renderer;
    }

    /**
     * Tải lại danh sách đơn đặt phòng của khách hàng hiện tại từ Oracle và cập nhật thống kê.
     */
    public void taiDuLieu() {
        if (nguoiDung == null) {
            return;
        }
        try {
            danhSachHienTai = datPhongDAO.getByNguoiDung(nguoiDung.getMaNd());
            tableModel.setRowCount(0);

            int choDuyetCount = 0;
            int hoanTatCount = 0;

            for (DatPhong dp : danhSachHienTai) {
                if ("Chờ admin duyệt".equals(dp.getTrangThai())) {
                    choDuyetCount++;
                } else if ("Thanh toán thành công".equals(dp.getTrangThai())) {
                    hoanTatCount++;
                }

                String phongHienThi = dp.getTenPhong() != null && !dp.getTenPhong().isBlank()
                        ? dp.getTenPhong() + " (" + dp.getMaPhong() + ")"
                        : dp.getMaPhong();
                String loaiDon = dp.getLoaiDon() != null && !dp.getLoaiDon().isBlank()
                        ? dp.getLoaiDon()
                        : "Thuê mới";
                tableModel.addRow(new Object[]{
                        "#" + dp.getMaDat(),
                        phongHienThi,
                        loaiDon,
                        dp.getDiaChiPhong() != null ? dp.getDiaChiPhong() : "",
                        currencyFormat.format(dp.getSoTien()) + " đ",
                        dp.getNoiDungCk(),
                        dp.getNgayTao() != null ? dateFormat.format(dp.getNgayTao()) : "",
                        dp.getTrangThai()
                });
            }

            lblStatTongDon.setText(String.valueOf(danhSachHienTai.size()));
            lblStatChoDuyet.setText(String.valueOf(choDuyetCount));
            lblStatHoanTat.setText(String.valueOf(hoanTatCount));
            lblTongSo.setText("Tổng số: " + danhSachHienTai.size() + " đơn đặt phòng");
            capNhatTrangThaiNut();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách đơn đặt phòng:\n" + ex.getMessage(),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private DatPhong layDonDangChon() {
        int row = tblDonThue.getSelectedRow();
        if (row < 0 || row >= danhSachHienTai.size()) {
            return null;
        }
        return danhSachHienTai.get(row);
    }

    private void capNhatTrangThaiNut() {
        DatPhong dp = layDonDangChon();
        if (dp == null) {
            btnMoLaiQR.setEnabled(false);
            btnHuyDon.setEnabled(false);
            return;
        }
        String tt = dp.getTrangThai();
        btnMoLaiQR.setEnabled("Chờ chuyển khoản".equals(tt));
        btnHuyDon.setEnabled("Chờ chuyển khoản".equals(tt) || "Chờ admin duyệt".equals(tt));
    }

    private void xuLyXemLaiQR() {
        DatPhong dp = layDonDangChon();
        if (dp == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một đơn đặt phòng.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"Chờ chuyển khoản".equals(dp.getTrangThai())) {
            JOptionPane.showMessageDialog(this,
                    "Chỉ có thể mở lại mã QR cho đơn đang ở trạng thái 'Chờ chuyển khoản'.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        ThanhToanQRDialog dialog = new ThanhToanQRDialog(owner, dp);
        dialog.setVisible(true);
        if (dialog.isDataChanged()) {
            taiDuLieu();
            if (onOrdersChanged != null) {
                onOrdersChanged.run();
            }
        }
    }

    private void xuLyHuyDon() {
        DatPhong dp = layDonDangChon();
        if (dp == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn đơn đặt phòng muốn hủy.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc chắn muốn hủy đơn #" + dp.getMaDat() + " (" + dp.getMaPhong() + ")?",
                "Xác nhận hủy đơn", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            datPhongDAO.huyDonDatPhong(dp.getMaDat());
            taiDuLieu();
            if (onOrdersChanged != null) {
                onOrdersChanged.run();
            }
            JOptionPane.showMessageDialog(this,
                    "Đã hủy đơn #" + dp.getMaDat() + " thành công.",
                    "Đã hủy đơn", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Không thể hủy đơn", JOptionPane.ERROR_MESSAGE);
        }
    }
}
