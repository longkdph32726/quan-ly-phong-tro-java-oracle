package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.DatPhongDAO;
import com.utc.phongtro.model.DatPhong;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Giao diện Duyệt đặt phòng & xác nhận thanh toán VietQR dành cho Admin.
 */
public class DuyetDatPhongPanel extends JPanel {

    private static final String[] TRANG_THAI_LOC = {
            "Tất cả", "Chờ admin duyệt", "Chờ chuyển khoản", "Thanh toán thành công", "Đã hủy"
    };

    private static final Map<String, Color[]> LOAI_DON_COLORS = Map.of(
            "Thuê mới", new Color[]{new Color(0xF1F5F9), new Color(0x334155)},
            "Gia hạn", new Color[]{new Color(0xCCFBF1), new Color(0x0F766E)}
    );

    private static final Map<String, Color[]> STATUS_COLORS = Map.of(
            "Chờ admin duyệt", new Color[]{UITheme.PRIMARY_SOFT, UITheme.PRIMARY_DARK},
            "Chờ chuyển khoản", new Color[]{UITheme.WARNING_SOFT, UITheme.WARNING_TEXT},
            "Thanh toán thành công", new Color[]{UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT},
            "Đã hủy", new Color[]{UITheme.DANGER_SOFT, UITheme.DANGER_DARK}
    );

    private final DatPhongDAO datPhongDAO = new DatPhongDAO();
    private final Runnable onDataChanged;
    private final NumberFormat currencyFormat = NumberFormat.getInstance(Locale.US);
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");

    private JTextField txtTimKiem;
    private JComboBox<String> cboLocTrangThai;
    private JButton btnXacNhan;
    private JButton btnTuChoi;
    private JTable tblDatPhong;
    private DefaultTableModel tableModel;
    private JLabel lblTongSo;
    private List<DatPhong> danhSachGoc = List.of();
    private List<DatPhong> danhSachHienThi = List.of();
    private Timer searchTimer;

    public DuyetDatPhongPanel() {
        this(null);
    }

    public DuyetDatPhongPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        khoiTaoGiaoDien();
        taiDuLieu();
    }

    /**
     * Khởi tạo thanh lọc, nút duyệt/hủy đơn và bảng đối chiếu sao kê đặt phòng.
     */
    private void khoiTaoGiaoDien() {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        add(taoThanhCongCu(), BorderLayout.NORTH);
        add(taoBangDuLieu(), BorderLayout.CENTER);
    }

    private JPanel taoThanhCongCu() {
        JPanel toolbarCard = UITheme.createCardPanel(new Insets(14, 18, 14, 18));
        JPanel rows = new JPanel();
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setOpaque(false);

        // Hàng 1: Tìm theo nội dung CK / mã phòng và lọc trạng thái
        JPanel filterRow = new JPanel(new BorderLayout());
        filterRow.setOpaque(false);

        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterLeft.setOpaque(false);

        txtTimKiem = new JTextField();
        txtTimKiem.setPreferredSize(new Dimension(280, 38));
        txtTimKiem.setFont(UITheme.FONT_BODY);
        txtTimKiem.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm nội dung CK hoặc mã phòng...");
        txtTimKiem.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        searchTimer = new Timer(220, e -> apDungTimKiem());
        searchTimer.setRepeats(false);
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                searchTimer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                searchTimer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                searchTimer.restart();
            }
        });
        txtTimKiem.addActionListener(e -> apDungTimKiem());

        cboLocTrangThai = new JComboBox<>(TRANG_THAI_LOC);
        cboLocTrangThai.setPreferredSize(new Dimension(200, 38));
        cboLocTrangThai.setFont(UITheme.FONT_BODY);
        cboLocTrangThai.addActionListener(e -> taiDuLieu());

        filterLeft.add(txtTimKiem);
        filterLeft.add(cboLocTrangThai);

        JButton btnLamMoi = new JButton("Làm mới");
        btnLamMoi.setPreferredSize(new Dimension(102, 38));
        UITheme.styleSecondaryButton(btnLamMoi);
        btnLamMoi.addActionListener(e -> {
            txtTimKiem.setText("");
            cboLocTrangThai.setSelectedIndex(0);
            taiDuLieu();
        });

        JPanel filterRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        filterRight.setOpaque(false);
        filterRight.add(btnLamMoi);

        filterRow.add(filterLeft, BorderLayout.WEST);
        filterRow.add(filterRight, BorderLayout.EAST);

        // Hàng 2: Các nút duyệt / từ chối
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionRow.setOpaque(false);

        btnXacNhan = new JButton("Xác nhận thanh toán thành công");
        UITheme.styleSuccessButton(btnXacNhan);
        btnXacNhan.setMargin(new Insets(0, 16, 0, 16));
        btnXacNhan.setPreferredSize(new Dimension(282, 38));
        btnXacNhan.setEnabled(false);
        btnXacNhan.addActionListener(e -> xuLyXacNhanThanhToan());

        btnTuChoi = new JButton("Từ chối / Hủy đơn");
        UITheme.styleDangerButton(btnTuChoi);
        btnTuChoi.setMargin(new Insets(0, 16, 0, 16));
        btnTuChoi.setPreferredSize(new Dimension(178, 38));
        btnTuChoi.setEnabled(false);
        btnTuChoi.addActionListener(e -> xuLyTuChoiHuyDon());

        actionRow.add(btnXacNhan);
        actionRow.add(btnTuChoi);

        rows.add(filterRow);
        rows.add(Box.createVerticalStrut(10));
        rows.add(actionRow);
        toolbarCard.add(rows, BorderLayout.CENTER);
        return toolbarCard;
    }

    private JPanel taoBangDuLieu() {
        JPanel tableCard = UITheme.createCardPanel(new Insets(0, 0, 0, 0));

        String[] columns = {
                "Mã đơn", "Phòng", "Loại đơn", "Địa chỉ", "Khách thuê", "CCCD", "SĐT",
                "Số tiền", "Nội dung chuyển khoản", "Ngày tạo", "Trạng thái"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblDatPhong = new JTable(tableModel);
        UITheme.styleTable(tblDatPhong);
        tblDatPhong.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        TableColumnModel colModel = tblDatPhong.getColumnModel();
        colModel.getColumn(0).setPreferredWidth(68);
        colModel.getColumn(1).setPreferredWidth(155);
        colModel.getColumn(2).setPreferredWidth(104);
        colModel.getColumn(3).setPreferredWidth(140);
        colModel.getColumn(4).setPreferredWidth(145);
        colModel.getColumn(5).setPreferredWidth(120);
        colModel.getColumn(6).setPreferredWidth(110);
        colModel.getColumn(7).setPreferredWidth(120);
        colModel.getColumn(8).setPreferredWidth(212);
        colModel.getColumn(9).setPreferredWidth(102);
        colModel.getColumn(10).setPreferredWidth(182);

        colModel.getColumn(0).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(1).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.LEFT));
        colModel.getColumn(2).setCellRenderer(UITheme.createStatusBadgeRenderer(LOAI_DON_COLORS));
        colModel.getColumn(3).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.LEFT));
        colModel.getColumn(4).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.LEFT));
        colModel.getColumn(5).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(6).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(7).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        colModel.getColumn(8).setCellRenderer(taoRendererNoiDungCk());
        colModel.getColumn(9).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(10).setCellRenderer(UITheme.createStatusBadgeRenderer(STATUS_COLORS));

        tblDatPhong.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                capNhatTrangThaiNut();
            }
        });

        JScrollPane scrollPane = new JScrollPane(tblDatPhong);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UITheme.CARD_BG);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
        footer.setBackground(UITheme.TABLE_HEADER_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_LIGHT));

        lblTongSo = new JLabel("Tổng số: 0 đơn đặt phòng");
        lblTongSo.setFont(UITheme.FONT_SMALL);
        lblTongSo.setForeground(UITheme.TEXT_MUTED);
        footer.add(lblTongSo);

        tableCard.add(scrollPane, BorderLayout.CENTER);
        tableCard.add(footer, BorderLayout.SOUTH);
        return tableCard;
    }

    /**
     * Tô đậm nổi bật cột Nội dung chuyển khoản để Admin đối chiếu nhanh sao kê ngân hàng.
     */
    private DefaultTableCellRenderer taoRendererNoiDungCk() {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                setFont(UITheme.FONT_BODY_BOLD);
                setForeground(UITheme.PRIMARY_DARK);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return this;
            }
        };
        renderer.setHorizontalAlignment(SwingConstants.CENTER);
        return renderer;
    }

    /**
     * Tải lại toàn bộ đơn đặt phòng từ Oracle theo trạng thái đang chọn.
     */
    public void taiDuLieu() {
        String trangThai = cboLocTrangThai != null && cboLocTrangThai.getSelectedItem() != null
                ? cboLocTrangThai.getSelectedItem().toString()
                : "Tất cả";
        try {
            danhSachGoc = datPhongDAO.getAll(trangThai);
            apDungTimKiem();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách đặt phòng:\n" + ex.getMessage(),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void apDungTimKiem() {
        String kw = txtTimKiem != null ? txtTimKiem.getText().trim().toLowerCase() : "";
        if (kw.isEmpty()) {
            danhSachHienThi = danhSachGoc;
        } else {
            List<DatPhong> filtered = new ArrayList<>();
            for (DatPhong dp : danhSachGoc) {
                String ck = dp.getNoiDungCk() != null ? dp.getNoiDungCk().toLowerCase() : "";
                String mp = dp.getMaPhong() != null ? dp.getMaPhong().toLowerCase() : "";
                String ht = dp.getHoTen() != null ? dp.getHoTen().toLowerCase() : "";
                if (ck.contains(kw) || mp.contains(kw) || ht.contains(kw)) {
                    filtered.add(dp);
                }
            }
            danhSachHienThi = filtered;
        }

        tableModel.setRowCount(0);
        for (DatPhong dp : danhSachHienThi) {
            String phongText = dp.getTenPhong() != null && !dp.getTenPhong().isBlank()
                    ? dp.getTenPhong() + " (" + dp.getMaPhong() + ")"
                    : dp.getMaPhong();
            String loaiDon = dp.getLoaiDon() != null && !dp.getLoaiDon().isBlank()
                    ? dp.getLoaiDon()
                    : "Thuê mới";
            tableModel.addRow(new Object[]{
                    dp.getMaDat(),
                    phongText,
                    loaiDon,
                    dp.getDiaChiPhong() != null ? dp.getDiaChiPhong() : "",
                    dp.getHoTen(),
                    dp.getCccd(),
                    dp.getSoDienThoai(),
                    currencyFormat.format(dp.getSoTien()) + " VNĐ",
                    dp.getNoiDungCk(),
                    dp.getNgayTao() != null ? dateFormat.format(dp.getNgayTao()) : "",
                    dp.getTrangThai()
            });
        }
        lblTongSo.setText("Tổng số: " + danhSachHienThi.size() + " đơn đặt phòng");
        capNhatTrangThaiNut();
    }

    private DatPhong layDonDangChon() {
        int row = tblDatPhong.getSelectedRow();
        if (row < 0 || row >= danhSachHienThi.size()) {
            return null;
        }
        return danhSachHienThi.get(row);
    }

    private void capNhatTrangThaiNut() {
        DatPhong dp = layDonDangChon();
        boolean choPhepDuyet = dp != null && ("Chờ chuyển khoản".equals(dp.getTrangThai())
                || "Chờ admin duyệt".equals(dp.getTrangThai()));
        btnXacNhan.setEnabled(choPhepDuyet);
        btnTuChoi.setEnabled(choPhepDuyet);
    }

    /**
     * Xác nhận đã nhận tiền chuyển khoản, chốt phòng Đã thuê và tự động thêm khách vào KHACH_THUE.
     */
    private void xuLyXacNhanThanhToan() {
        DatPhong dp = layDonDangChon();
        if (dp == null) {
            return;
        }
        String soTienStr = currencyFormat.format(dp.getSoTien()) + " VNĐ";
        boolean laGiaHan = "Gia hạn".equals(dp.getLoaiDon());
        String moTaHanhDong = laGiaHan
                ? "Hợp đồng của khách \"" + dp.getHoTen() + "\" tại phòng " + dp.getMaPhong()
                + " sẽ được gia hạn thêm 1 tháng và chốt hóa đơn Đã thanh toán."
                : "Phòng " + dp.getMaPhong() + " sẽ chuyển sang trạng thái Đã thuê "
                + "và tự động tạo khách thuê \"" + dp.getHoTen() + "\".";
        int confirm = JOptionPane.showConfirmDialog(this,
                "Xác nhận đã nhận đủ " + soTienStr
                + "\nvới nội dung chuyển khoản: \"" + dp.getNoiDungCk() + "\"?\n\n"
                + moTaHanhDong,
                "Xác nhận thanh toán thành công",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            datPhongDAO.adminXacNhanThanhToan(dp.getMaDat());
            taiDuLieu();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this,
                    laGiaHan
                            ? "Đã duyệt đơn gia hạn #" + dp.getMaDat() + " thành công!\n"
                            + "Đã cộng thêm 1 tháng hạn thuê cho phòng " + dp.getMaPhong() + " và chốt hóa đơn Đã thanh toán."
                            : "Đã duyệt đơn #" + dp.getMaDat() + " thành công!\n"
                            + "Phòng " + dp.getMaPhong() + " đã chuyển sang Đã thuê, tạo khách thuê mới và cập nhật hóa đơn Đã thanh toán.",
                    "Hoàn tất duyệt đơn", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Không thể duyệt đơn", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Từ chối / hủy đơn đặt phòng; giữ nguyên trạng thái phòng nếu là đơn Gia hạn.
     */
    private void xuLyTuChoiHuyDon() {
        DatPhong dp = layDonDangChon();
        if (dp == null) {
            return;
        }
        boolean laGiaHan = "Gia hạn".equals(dp.getLoaiDon());
        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc chắn muốn từ chối / hủy đơn #" + dp.getMaDat()
                + " (Phòng " + dp.getMaPhong() + ", Nội dung CK: " + dp.getNoiDungCk() + ")?\n"
                + (laGiaHan
                ? "Trạng thái Đã thuê của phòng " + dp.getMaPhong() + " sẽ được giữ nguyên."
                : "Phòng " + dp.getMaPhong() + " sẽ được trả về trạng thái Trống."),
                "Xác nhận từ chối / hủy đơn",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            datPhongDAO.huyDonDatPhong(dp.getMaDat());
            taiDuLieu();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this,
                    laGiaHan
                            ? "Đã hủy đơn gia hạn #" + dp.getMaDat() + " và giữ nguyên trạng thái phòng " + dp.getMaPhong() + "."
                            : "Đã hủy đơn #" + dp.getMaDat() + ", mở lại phòng " + dp.getMaPhong()
                            + " và xóa hóa đơn chờ thanh toán tương ứng (nếu có).",
                    "Đã hủy đơn", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Không thể hủy đơn", JOptionPane.ERROR_MESSAGE);
        }
    }
}
