package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.HoaDonDAO;
import com.utc.phongtro.dao.PhongDAO;
import com.utc.phongtro.model.HoaDon;
import com.utc.phongtro.model.Phong;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Date;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Giao diện Quản lý Hóa đơn điện nước hàng tháng đồng bộ phong cách Modern SaaS.
 */
public class HoaDonPanel extends JPanel {

    private static final String[] TRANG_THAI_LOC = {"Tất cả", "Chưa thanh toán", "Đã thanh toán"};
    private static final String[] TRANG_THAI_HD = {"Chưa thanh toán", "Đã thanh toán"};

    private static final Map<String, Color[]> STATUS_COLORS = Map.of(
            "Đã thanh toán", new Color[]{UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT},
            "Chưa thanh toán", new Color[]{UITheme.WARNING_SOFT, UITheme.WARNING_TEXT}
    );

    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();
    private final PhongDAO phongDAO = new PhongDAO();
    private final NumberFormat currencyFormat = NumberFormat.getInstance(Locale.US);
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
    private final boolean isAdmin;

    private JTextField txtTimKiem;
    private JComboBox<String> cboLocThang;
    private JComboBox<String> cboLocNam;
    private JComboBox<String> cboLocTrangThai;
    private JButton btnXoa;
    private JTable tblHoaDon;
    private DefaultTableModel tableModel;
    private JLabel lblTongSo;
    private List<HoaDon> danhSachHienTai = List.of();
    private Timer searchTimer;
    private boolean dangCapNhatNam = false;

    public HoaDonPanel(boolean isAdmin) {
        this.isAdmin = isAdmin;
        khoiTaoGiaoDien();
        napDanhSachNam();
        taiDuLieu();
    }

    /**
     * Khởi tạo thanh công cụ 2 hàng (lọc + nút thao tác) và bảng danh sách hóa đơn.
     */
    private void khoiTaoGiaoDien() {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        add(taoThanhCongCu(), BorderLayout.NORTH);
        add(taoBangDuLieu(), BorderLayout.CENTER);
    }

    /**
     * Tạo thanh công cụ gồm bộ lọc tìm mã phòng/tháng/năm/trạng thái và các nút thao tác.
     */
    private JPanel taoThanhCongCu() {
        JPanel toolbarCard = UITheme.createCardPanel(new Insets(14, 18, 14, 18));
        JPanel rows = new JPanel();
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setOpaque(false);

        // Hàng 1: Tìm kiếm và các bộ lọc
        JPanel filterRow = new JPanel(new BorderLayout());
        filterRow.setOpaque(false);

        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterLeft.setOpaque(false);

        txtTimKiem = new JTextField();
        txtTimKiem.setPreferredSize(new Dimension(210, 38));
        txtTimKiem.setFont(UITheme.FONT_BODY);
        txtTimKiem.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm theo mã phòng...");
        txtTimKiem.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        searchTimer = new Timer(250, e -> taiDuLieu());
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
        txtTimKiem.addActionListener(e -> taiDuLieu());

        String[] thangItems = new String[13];
        thangItems[0] = "Tất cả tháng";
        for (int i = 1; i <= 12; i++) {
            thangItems[i] = "Tháng " + i;
        }
        cboLocThang = new JComboBox<>(thangItems);
        cboLocThang.setPreferredSize(new Dimension(130, 38));
        cboLocThang.setFont(UITheme.FONT_BODY);
        cboLocThang.addActionListener(e -> taiDuLieu());

        cboLocNam = new JComboBox<>(new String[]{"Tất cả năm"});
        cboLocNam.setPreferredSize(new Dimension(120, 38));
        cboLocNam.setFont(UITheme.FONT_BODY);
        cboLocNam.addActionListener(e -> {
            if (!dangCapNhatNam) {
                taiDuLieu();
            }
        });

        cboLocTrangThai = new JComboBox<>(TRANG_THAI_LOC);
        cboLocTrangThai.setPreferredSize(new Dimension(165, 38));
        cboLocTrangThai.setFont(UITheme.FONT_BODY);
        cboLocTrangThai.addActionListener(e -> taiDuLieu());

        filterLeft.add(txtTimKiem);
        filterLeft.add(cboLocThang);
        filterLeft.add(cboLocNam);
        filterLeft.add(cboLocTrangThai);

        JButton btnLamMoi = new JButton("Làm mới");
        btnLamMoi.setPreferredSize(new Dimension(102, 38));
        UITheme.styleSecondaryButton(btnLamMoi);
        btnLamMoi.addActionListener(e -> {
            txtTimKiem.setText("");
            cboLocThang.setSelectedIndex(0);
            cboLocNam.setSelectedIndex(0);
            cboLocTrangThai.setSelectedIndex(0);
            napDanhSachNam();
            taiDuLieu();
        });

        JPanel filterRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        filterRight.setOpaque(false);
        filterRight.add(btnLamMoi);

        filterRow.add(filterLeft, BorderLayout.WEST);
        filterRow.add(filterRight, BorderLayout.EAST);

        // Hàng 2: Các nút nghiệp vụ hóa đơn
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionRow.setOpaque(false);

        JButton btnThem = new JButton("+ Lập hóa đơn");
        btnThem.setPreferredSize(new Dimension(142, 38));
        UITheme.stylePrimaryButton(btnThem);
        btnThem.addActionListener(e -> moDialogHoaDon(null));

        JButton btnXemPhieu = new JButton("Xem phiếu thu");
        btnXemPhieu.setPreferredSize(new Dimension(138, 38));
        UITheme.styleSecondaryButton(btnXemPhieu);
        btnXemPhieu.addActionListener(e -> xuLyXemPhieuThu());

        JButton btnThanhToan = new JButton("Xác nhận thanh toán");
        UITheme.styleSuccessButton(btnThanhToan);
        btnThanhToan.setMargin(new Insets(0, 14, 0, 14));
        btnThanhToan.setPreferredSize(new Dimension(204, 38));
        btnThanhToan.addActionListener(e -> xuLyThanhToan());

        JButton btnSua = new JButton("Sửa");
        btnSua.setPreferredSize(new Dimension(82, 38));
        UITheme.styleSecondaryButton(btnSua);
        btnSua.addActionListener(e -> xuLySua());

        btnXoa = new JButton("Xóa");
        btnXoa.setPreferredSize(new Dimension(82, 38));
        UITheme.styleDangerButton(btnXoa);
        btnXoa.addActionListener(e -> xuLyXoa());

        actionRow.add(btnThem);
        actionRow.add(btnXemPhieu);
        actionRow.add(btnThanhToan);
        actionRow.add(btnSua);
        actionRow.add(btnXoa);

        rows.add(filterRow);
        rows.add(Box.createVerticalStrut(10));
        rows.add(actionRow);
        toolbarCard.add(rows, BorderLayout.CENTER);
        return toolbarCard;
    }

    /**
     * Tạo bảng hiển thị danh sách hóa đơn định dạng số tiền và badge trạng thái.
     */
    private JPanel taoBangDuLieu() {
        JPanel tableCard = UITheme.createCardPanel(new Insets(0, 0, 0, 0));

        String[] columns = {
                "Mã HĐ", "Phòng", "Kỳ", "Tiền phòng", "Điện (kWh)",
                "Nước (m³)", "Phí DV", "Tổng tiền", "Ngày lập", "Trạng thái"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblHoaDon = new JTable(tableModel);
        UITheme.styleTable(tblHoaDon);
        tblHoaDon.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        TableColumnModel colModel = tblHoaDon.getColumnModel();
        colModel.getColumn(0).setPreferredWidth(62);
        colModel.getColumn(1).setPreferredWidth(72);
        colModel.getColumn(2).setPreferredWidth(84);
        colModel.getColumn(3).setPreferredWidth(124);
        colModel.getColumn(4).setPreferredWidth(124);
        colModel.getColumn(5).setPreferredWidth(114);
        colModel.getColumn(6).setPreferredWidth(112);
        colModel.getColumn(7).setPreferredWidth(132);
        colModel.getColumn(8).setPreferredWidth(102);
        colModel.getColumn(9).setPreferredWidth(144);

        colModel.getColumn(0).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(1).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(3).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        colModel.getColumn(4).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(5).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(6).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        colModel.getColumn(7).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        colModel.getColumn(8).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(9).setCellRenderer(UITheme.createStatusBadgeRenderer(STATUS_COLORS));

        // Cập nhật trạng thái nút Xóa theo phân quyền khi chọn dòng
        tblHoaDon.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                capNhatQuyenNutXoa();
            }
        });

        tblHoaDon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblHoaDon.getSelectedRow() >= 0) {
                    xuLyXemPhieuThu();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(tblHoaDon);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UITheme.CARD_BG);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
        footer.setBackground(UITheme.TABLE_HEADER_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_LIGHT));

        lblTongSo = new JLabel("Tổng số: 0 hóa đơn");
        lblTongSo.setFont(UITheme.FONT_SMALL);
        lblTongSo.setForeground(UITheme.TEXT_MUTED);
        footer.add(lblTongSo);

        tableCard.add(scrollPane, BorderLayout.CENTER);
        tableCard.add(footer, BorderLayout.SOUTH);
        return tableCard;
    }

    /**
     * Nạp danh sách các năm có hóa đơn vào ComboBox lọc năm.
     */
    private void napDanhSachNam() {
        dangCapNhatNam = true;
        try {
            Object dangChon = cboLocNam.getSelectedItem();
            Set<Integer> namSet = new LinkedHashSet<>();
            namSet.add(LocalDate.now().getYear());
            namSet.addAll(hoaDonDAO.getDanhSachNam());

            cboLocNam.removeAllItems();
            cboLocNam.addItem("Tất cả năm");
            for (Integer nam : namSet) {
                cboLocNam.addItem(String.valueOf(nam));
            }
            if (dangChon != null) {
                cboLocNam.setSelectedItem(dangChon);
            }
        } catch (SQLException ignored) {
            // Giữ nguyên danh sách mặc định nếu truy vấn năm lỗi
        } finally {
            dangCapNhatNam = false;
        }
    }

    /**
     * Tải lại danh sách hóa đơn từ Oracle theo các bộ lọc hiện tại.
     */
    public void taiDuLieu() {
        napDanhSachNam();

        String maPhong = txtTimKiem != null ? txtTimKiem.getText() : "";
        Integer thang = cboLocThang != null && cboLocThang.getSelectedIndex() > 0
                ? cboLocThang.getSelectedIndex()
                : null;

        Integer nam = null;
        if (cboLocNam != null && cboLocNam.getSelectedIndex() > 0 && cboLocNam.getSelectedItem() != null) {
            try {
                nam = Integer.parseInt(cboLocNam.getSelectedItem().toString());
            } catch (NumberFormatException ignored) {
                nam = null;
            }
        }

        String trangThai = cboLocTrangThai != null && cboLocTrangThai.getSelectedItem() != null
                ? cboLocTrangThai.getSelectedItem().toString()
                : "Tất cả";

        try {
            danhSachHienTai = hoaDonDAO.timKiem(maPhong, thang, nam, trangThai);
            tableModel.setRowCount(0);
            for (HoaDon hd : danhSachHienTai) {
                int soDien = Math.max(0, hd.getSoDienMoi() - hd.getSoDienCu());
                int soNuoc = Math.max(0, hd.getSoNuocMoi() - hd.getSoNuocCu());
                tableModel.addRow(new Object[]{
                        hd.getMaHd(),
                        hd.getMaPhong(),
                        String.format("%02d/%d", hd.getThang(), hd.getNam()),
                        dinhDangTien(hd.getTienPhong()),
                        soDien + " (" + hd.getSoDienCu() + "→" + hd.getSoDienMoi() + ")",
                        soNuoc + " (" + hd.getSoNuocCu() + "→" + hd.getSoNuocMoi() + ")",
                        dinhDangTien(hd.getPhiDichVu()),
                        dinhDangTien(hd.getTongTien()),
                        hd.getNgayLap() != null ? dateFormat.format(hd.getNgayLap()) : "",
                        hd.getTrangThai()
                });
            }
            lblTongSo.setText("Tổng số: " + danhSachHienTai.size() + " hóa đơn");
            capNhatQuyenNutXoa();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách hóa đơn:\n" + ex.getMessage(),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Khóa nút Xóa nếu tài khoản NHAN_VIEN chọn hóa đơn Đã thanh toán.
     */
    private void capNhatQuyenNutXoa() {
        HoaDon hd = layHoaDonDangChon();
        if (!isAdmin && hd != null && "Đã thanh toán".equals(hd.getTrangThai())) {
            btnXoa.setEnabled(false);
            btnXoa.setToolTipText("Chỉ ADMIN mới có quyền xóa hóa đơn đã thanh toán");
        } else {
            btnXoa.setEnabled(true);
            btnXoa.setToolTipText(null);
        }
    }

    private HoaDon layHoaDonDangChon() {
        int row = tblHoaDon.getSelectedRow();
        if (row < 0 || row >= danhSachHienTai.size()) {
            return null;
        }
        return danhSachHienTai.get(row);
    }

    private void xuLyXemPhieuThu() {
        HoaDon hd = layHoaDonDangChon();
        if (hd == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một hóa đơn để xem phiếu thu.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        new PhieuThuDialog(owner, hd).setVisible(true);
    }

    private void xuLyThanhToan() {
        HoaDon hd = layHoaDonDangChon();
        if (hd == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn hóa đơn cần xác nhận thanh toán.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if ("Đã thanh toán".equals(hd.getTrangThai())) {
            JOptionPane.showMessageDialog(this,
                    "Hóa đơn phòng " + hd.getMaPhong() + " (" + hd.getThang() + "/" + hd.getNam() + ") đã thanh toán rồi.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Xác nhận đã thu đủ " + dinhDangTien(hd.getTongTien())
                + " cho hóa đơn phòng " + hd.getMaPhong() + " (Tháng " + hd.getThang() + "/" + hd.getNam() + ")?",
                "Xác nhận thanh toán", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            hoaDonDAO.xacNhanThanhToan(hd.getMaHd());
            taiDuLieu();
            JOptionPane.showMessageDialog(this,
                    "Xác nhận thanh toán hóa đơn thành công.",
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Lỗi thanh toán", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void xuLySua() {
        HoaDon hd = layHoaDonDangChon();
        if (hd == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một hóa đơn trên bảng để sửa.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        moDialogHoaDon(hd);
    }

    private void xuLyXoa() {
        HoaDon hd = layHoaDonDangChon();
        if (hd == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một hóa đơn trên bảng để xóa.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!isAdmin && "Đã thanh toán".equals(hd.getTrangThai())) {
            JOptionPane.showMessageDialog(this,
                    "Nhân viên không có quyền xóa hóa đơn đã thanh toán.",
                    "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc chắn muốn xóa hóa đơn #" + hd.getMaHd() + " (Phòng "
                + hd.getMaPhong() + " - " + hd.getThang() + "/" + hd.getNam() + ")?",
                "Xác nhận xóa hóa đơn", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            hoaDonDAO.delete(hd.getMaHd());
            taiDuLieu();
            JOptionPane.showMessageDialog(this,
                    "Đã xóa hóa đơn thành công.",
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Lỗi xóa hóa đơn", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void moDialogHoaDon(HoaDon hdCanSua) {
        List<Phong> dsPhong;
        try {
            dsPhong = phongDAO.getPhongUuTienDaThue();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách phòng:\n" + ex.getMessage(),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (dsPhong.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Chưa có phòng nào trong hệ thống để lập hóa đơn.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        HoaDonDialog dialog = new HoaDonDialog(owner, hdCanSua, dsPhong);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            taiDuLieu();
        }
    }

    private String dinhDangTien(long soTien) {
        return currencyFormat.format(soTien) + " VNĐ";
    }

    /**
     * Hộp thoại Lập / Sửa hóa đơn tự điền tiền phòng, gợi ý chỉ số cũ và tự động tính Tổng tiền.
     */
    private class HoaDonDialog extends JDialog {

        private final HoaDon hdCu;
        private boolean saved = false;
        private boolean dangKhoiTao = true;

        private JComboBox<Phong> cboPhong;
        private JComboBox<Integer> cboThang;
        private JTextField txtNam;
        private JTextField txtTienPhong;
        private JTextField txtDienCu;
        private JTextField txtDienMoi;
        private JTextField txtDonGiaDien;
        private JTextField txtNuocCu;
        private JTextField txtNuocMoi;
        private JTextField txtDonGiaNuoc;
        private JTextField txtPhiDichVu;
        private JComboBox<String> cboTrangThai;
        private JLabel lblTongTienLive;

        HoaDonDialog(Frame owner, HoaDon hdCu, List<Phong> dsPhong) {
            super(owner, hdCu == null ? "Lập hóa đơn mới" : "Cập nhật hóa đơn #" + hdCu.getMaHd(), true);
            this.hdCu = hdCu;
            khoiTaoDialog(dsPhong);
            if (hdCu != null) {
                dienDuLieuCu(hdCu, dsPhong);
            } else {
                capNhatGoiYTheoPhong();
            }
            dangKhoiTao = false;
            capNhatTongTienLive();
        }

        private void khoiTaoDialog(List<Phong> dsPhong) {
            setSize(540, 670);
            setResizable(false);
            setLocationRelativeTo(getOwner());

            JPanel container = new JPanel(new BorderLayout(0, 14));
            container.setBackground(UITheme.CARD_BG);
            container.setBorder(BorderFactory.createEmptyBorder(20, 26, 18, 26));

            JPanel form = new JPanel(new GridBagLayout());
            form.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.HORIZONTAL;

            cboPhong = new JComboBox<>(dsPhong.toArray(new Phong[0]));
            cboPhong.setPreferredSize(new Dimension(0, 38));
            cboPhong.setFont(UITheme.FONT_BODY);
            cboPhong.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                              boolean isSelected, boolean cellHasFocus) {
                    super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                    if (value instanceof Phong p) {
                        setText(p.getMaPhong() + " - " + p.getTenPhong() + " (" + p.getTrangThai() + ")");
                    }
                    return this;
                }
            });
            cboPhong.addActionListener(e -> {
                if (!dangKhoiTao && hdCu == null) {
                    capNhatGoiYTheoPhong();
                }
            });

            Integer[] thangs = new Integer[12];
            for (int i = 0; i < 12; i++) {
                thangs[i] = i + 1;
            }
            cboThang = new JComboBox<>(thangs);
            cboThang.setPreferredSize(new Dimension(0, 38));
            cboThang.setFont(UITheme.FONT_BODY);
            cboThang.setSelectedItem(LocalDate.now().getMonthValue());

            txtNam = UITheme.createFormInput("Ví dụ: 2026");
            txtNam.setText(String.valueOf(LocalDate.now().getYear()));

            txtTienPhong = UITheme.createFormInput("Tiền thuê phòng");
            txtDienCu = UITheme.createFormInput("Chỉ số điện cũ");
            txtDienMoi = UITheme.createFormInput("Nhập chỉ số điện mới");
            txtDonGiaDien = UITheme.createFormInput("Đơn giá điện");
            txtDonGiaDien.setText("3500");

            txtNuocCu = UITheme.createFormInput("Chỉ số nước cũ");
            txtNuocMoi = UITheme.createFormInput("Nhập chỉ số nước mới");
            txtDonGiaNuoc = UITheme.createFormInput("Đơn giá nước");
            txtDonGiaNuoc.setText("25000");

            txtPhiDichVu = UITheme.createFormInput("Phí dịch vụ chung");
            txtPhiDichVu.setText("100000");

            cboTrangThai = new JComboBox<>(TRANG_THAI_HD);
            cboTrangThai.setPreferredSize(new Dimension(0, 38));
            cboTrangThai.setFont(UITheme.FONT_BODY);
            if (hdCu == null) {
                cboTrangThai.setSelectedItem("Chưa thanh toán");
            }

            // Tự động tính tổng tiền ngay khi người dùng gõ số
            DocumentListener calcListener = new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    capNhatTongTienLive();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    capNhatTongTienLive();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    capNhatTongTienLive();
                }
            };
            for (JTextField f : List.of(txtTienPhong, txtDienCu, txtDienMoi, txtDonGiaDien,
                    txtNuocCu, txtNuocMoi, txtDonGiaNuoc, txtPhiDichVu)) {
                f.getDocument().addDocumentListener(calcListener);
            }

            JPanel kyPanel = new JPanel(new GridBagLayout());
            kyPanel.setOpaque(false);
            GridBagConstraints kgbc = new GridBagConstraints();
            kgbc.fill = GridBagConstraints.HORIZONTAL;
            kgbc.gridy = 0;
            kgbc.gridx = 0;
            kgbc.weightx = 0.5;
            kgbc.insets = new Insets(0, 0, 0, 8);
            kyPanel.add(cboThang, kgbc);
            kgbc.gridx = 1;
            kgbc.weightx = 0.5;
            kgbc.insets = new Insets(0, 0, 0, 0);
            kyPanel.add(txtNam, kgbc);

            UITheme.addFormRow(form, gbc, 0, "Phòng *", cboPhong);
            UITheme.addFormRow(form, gbc, 1, "Tháng / Năm *", kyPanel);
            UITheme.addFormRow(form, gbc, 2, "Tiền phòng (VNĐ) *", txtTienPhong);
            UITheme.addFormRow(form, gbc, 3, "Chỉ số điện cũ *", txtDienCu);
            UITheme.addFormRow(form, gbc, 4, "Chỉ số điện mới *", txtDienMoi);
            UITheme.addFormRow(form, gbc, 5, "Đơn giá điện *", txtDonGiaDien);
            UITheme.addFormRow(form, gbc, 6, "Chỉ số nước cũ *", txtNuocCu);
            UITheme.addFormRow(form, gbc, 7, "Chỉ số nước mới *", txtNuocMoi);
            UITheme.addFormRow(form, gbc, 8, "Đơn giá nước *", txtDonGiaNuoc);
            UITheme.addFormRow(form, gbc, 9, "Phí dịch vụ *", txtPhiDichVu);
            UITheme.addFormRow(form, gbc, 10, "Trạng thái", cboTrangThai);

            // Khung hiển thị Tổng tiền tự động tính
            JPanel pnlTong = new JPanel(new BorderLayout());
            pnlTong.setBackground(UITheme.PRIMARY_SOFT);
            pnlTong.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
            pnlTong.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

            JLabel lblTongCaption = new JLabel("TỔNG TIỀN HÓA ĐƠN");
            lblTongCaption.setFont(UITheme.FONT_LABEL);
            lblTongCaption.setForeground(UITheme.PRIMARY_DARK);

            lblTongTienLive = new JLabel("0 VNĐ", SwingConstants.RIGHT);
            lblTongTienLive.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 18));
            lblTongTienLive.setForeground(UITheme.PRIMARY_DARK);

            pnlTong.add(lblTongCaption, BorderLayout.WEST);
            pnlTong.add(lblTongTienLive, BorderLayout.EAST);

            JPanel actions = new JPanel();
            actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
            actions.setOpaque(false);

            JButton btnHuy = new JButton("Hủy");
            btnHuy.setPreferredSize(new Dimension(96, 38));
            UITheme.styleSecondaryButton(btnHuy);
            btnHuy.addActionListener(e -> dispose());

            JButton btnLuu = new JButton(hdCu == null ? "Lưu hóa đơn" : "Lưu thay đổi");
            btnLuu.setPreferredSize(new Dimension(136, 38));
            UITheme.stylePrimaryButton(btnLuu);
            btnLuu.addActionListener(e -> luuHoaDon());

            actions.add(Box.createHorizontalGlue());
            actions.add(btnHuy);
            actions.add(Box.createHorizontalStrut(10));
            actions.add(btnLuu);

            JPanel bottomWrapper = new JPanel(new BorderLayout(0, 12));
            bottomWrapper.setOpaque(false);
            bottomWrapper.add(pnlTong, BorderLayout.NORTH);
            bottomWrapper.add(actions, BorderLayout.SOUTH);

            container.add(form, BorderLayout.CENTER);
            container.add(bottomWrapper, BorderLayout.SOUTH);
            setContentPane(container);
            getRootPane().setDefaultButton(btnLuu);
        }

        /**
         * Tự động điền tiền phòng và gợi ý chỉ số điện/nước cũ từ hóa đơn gần nhất của phòng.
         */
        private void capNhatGoiYTheoPhong() {
            Phong p = (Phong) cboPhong.getSelectedItem();
            if (p == null) {
                return;
            }
            txtTienPhong.setText(String.valueOf(p.getGiaThue()));
            try {
                int[] chiSoCu = hoaDonDAO.getChiSoMoiNhat(p.getMaPhong());
                txtDienCu.setText(String.valueOf(chiSoCu[0]));
                txtNuocCu.setText(String.valueOf(chiSoCu[1]));
            } catch (SQLException ignored) {
                txtDienCu.setText("0");
                txtNuocCu.setText("0");
            }
            capNhatTongTienLive();
        }

        private void dienDuLieuCu(HoaDon hd, List<Phong> dsPhong) {
            for (Phong p : dsPhong) {
                if (p.getMaPhong().equals(hd.getMaPhong())) {
                    cboPhong.setSelectedItem(p);
                    break;
                }
            }
            cboThang.setSelectedItem(hd.getThang());
            txtNam.setText(String.valueOf(hd.getNam()));
            txtTienPhong.setText(String.valueOf(hd.getTienPhong()));
            txtDienCu.setText(String.valueOf(hd.getSoDienCu()));
            txtDienMoi.setText(String.valueOf(hd.getSoDienMoi()));
            txtDonGiaDien.setText(String.valueOf(hd.getDonGiaDien()));
            txtNuocCu.setText(String.valueOf(hd.getSoNuocCu()));
            txtNuocMoi.setText(String.valueOf(hd.getSoNuocMoi()));
            txtDonGiaNuoc.setText(String.valueOf(hd.getDonGiaNuoc()));
            txtPhiDichVu.setText(String.valueOf(hd.getPhiDichVu()));
            cboTrangThai.setSelectedItem(hd.getTrangThai());
        }

        private void capNhatTongTienLive() {
            long tienPhong = parseLongSafe(txtTienPhong.getText());
            int dienCu = parseIntSafe(txtDienCu.getText());
            int dienMoi = parseIntSafe(txtDienMoi.getText());
            long giaDien = parseLongSafe(txtDonGiaDien.getText());
            int nuocCu = parseIntSafe(txtNuocCu.getText());
            int nuocMoi = parseIntSafe(txtNuocMoi.getText());
            long giaNuoc = parseLongSafe(txtDonGiaNuoc.getText());
            long phiDv = parseLongSafe(txtPhiDichVu.getText());

            long soDien = Math.max(0, dienMoi - dienCu);
            long soNuoc = Math.max(0, nuocMoi - nuocCu);
            long tong = tienPhong + soDien * giaDien + soNuoc * giaNuoc + phiDv;

            if ((txtDienMoi.getText().trim().length() > 0 && dienMoi < dienCu)
                    || (txtNuocMoi.getText().trim().length() > 0 && nuocMoi < nuocCu)) {
                lblTongTienLive.setForeground(UITheme.DANGER_DARK);
                lblTongTienLive.setText("Chỉ số mới < cũ (" + dinhDangTien(tong) + ")");
            } else {
                lblTongTienLive.setForeground(UITheme.PRIMARY_DARK);
                lblTongTienLive.setText(dinhDangTien(tong));
            }
        }

        private long parseLongSafe(String raw) {
            try {
                String clean = raw.trim().replace(",", "").replace(".", "");
                return clean.isEmpty() ? 0L : Math.max(0L, Long.parseLong(clean));
            } catch (NumberFormatException ex) {
                return 0L;
            }
        }

        private int parseIntSafe(String raw) {
            try {
                String clean = raw.trim().replace(",", "");
                return clean.isEmpty() ? 0 : Math.max(0, Integer.parseInt(clean));
            } catch (NumberFormatException ex) {
                return 0;
            }
        }

        /**
         * Kiểm tra đầy đủ ràng buộc số liệu trước khi lưu hóa đơn xuống Oracle.
         */
        private void luuHoaDon() {
            Phong phongChon = (Phong) cboPhong.getSelectedItem();
            if (phongChon == null) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn phòng.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int thang = cboThang.getSelectedItem() != null ? (Integer) cboThang.getSelectedItem() : 1;
            if (thang < 1 || thang > 12) {
                JOptionPane.showMessageDialog(this, "Tháng phải nằm trong khoảng từ 1 đến 12.",
                        "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int nam;
            try {
                nam = Integer.parseInt(txtNam.getText().trim());
                if (nam < 2000 || nam > 9999) {
                    hienLoi("Năm không hợp lệ (4 chữ số).", txtNam);
                    return;
                }
            } catch (NumberFormatException ex) {
                hienLoi("Năm phải là số nguyên 4 chữ số.", txtNam);
                return;
            }

            Long tienPhong = docSoKhongAm(txtTienPhong, "Tiền phòng");
            Integer dienCu = docChiSoKhongAm(txtDienCu, "Chỉ số điện cũ");
            Integer dienMoi = docChiSoKhongAm(txtDienMoi, "Chỉ số điện mới");
            Long giaDien = docSoKhongAm(txtDonGiaDien, "Đơn giá điện");
            Integer nuocCu = docChiSoKhongAm(txtNuocCu, "Chỉ số nước cũ");
            Integer nuocMoi = docChiSoKhongAm(txtNuocMoi, "Chỉ số nước mới");
            Long giaNuoc = docSoKhongAm(txtDonGiaNuoc, "Đơn giá nước");
            Long phiDv = docSoKhongAm(txtPhiDichVu, "Phí dịch vụ");

            if (tienPhong == null || dienCu == null || dienMoi == null || giaDien == null
                    || nuocCu == null || nuocMoi == null || giaNuoc == null || phiDv == null) {
                return;
            }
            if (dienMoi < dienCu) {
                hienLoi("Chỉ số điện mới phải lớn hơn hoặc bằng chỉ số điện cũ.", txtDienMoi);
                return;
            }
            if (nuocMoi < nuocCu) {
                hienLoi("Chỉ số nước mới phải lớn hơn hoặc bằng chỉ số nước cũ.", txtNuocMoi);
                return;
            }

            long tongTien = tienPhong
                    + (long) (dienMoi - dienCu) * giaDien
                    + (long) (nuocMoi - nuocCu) * giaNuoc
                    + phiDv;

            String trangThai = cboTrangThai.getSelectedItem() != null
                    ? cboTrangThai.getSelectedItem().toString()
                    : "Chưa thanh toán";

            HoaDon hd = new HoaDon(
                    hdCu != null ? hdCu.getMaHd() : 0,
                    phongChon.getMaPhong(),
                    thang, nam, tienPhong,
                    dienCu, dienMoi, giaDien,
                    nuocCu, nuocMoi, giaNuoc,
                    phiDv, tongTien,
                    hdCu != null ? hdCu.getNgayLap() : new Date(System.currentTimeMillis()),
                    trangThai
            );

            try {
                if (hdCu == null) {
                    hoaDonDAO.insert(hd);
                } else {
                    hoaDonDAO.update(hd);
                }
                saved = true;
                dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Lỗi lưu hóa đơn", JOptionPane.ERROR_MESSAGE);
            }
        }

        private Long docSoKhongAm(JTextField field, String label) {
            try {
                long val = Long.parseLong(field.getText().trim().replace(",", "").replace(".", ""));
                if (val < 0) {
                    hienLoi(label + " không được là số âm.", field);
                    return null;
                }
                return val;
            } catch (NumberFormatException ex) {
                hienLoi(label + " không hợp lệ, vui lòng nhập số.", field);
                return null;
            }
        }

        private Integer docChiSoKhongAm(JTextField field, String label) {
            try {
                int val = Integer.parseInt(field.getText().trim());
                if (val < 0) {
                    hienLoi(label + " không được là số âm.", field);
                    return null;
                }
                return val;
            } catch (NumberFormatException ex) {
                hienLoi(label + " không hợp lệ, vui lòng nhập số nguyên.", field);
                return null;
            }
        }

        private void hienLoi(String msg, JTextField field) {
            JOptionPane.showMessageDialog(this, msg, "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
            field.requestFocusInWindow();
            field.selectAll();
        }

        boolean isSaved() {
            return saved;
        }
    }

    /**
     * Hộp thoại Xem phiếu thu trình bày chi tiết từng khoản và hỗ trợ xuất file .txt.
     */
    private class PhieuThuDialog extends JDialog {

        private final HoaDon hd;

        PhieuThuDialog(Frame owner, HoaDon hd) {
            super(owner, "Phiếu thu tiền phòng - " + hd.getMaPhong(), true);
            this.hd = hd;
            khoiTaoPhieuThu();
        }

        private void khoiTaoPhieuThu() {
            setSize(480, 520);
            setResizable(false);
            setLocationRelativeTo(getOwner());

            JPanel root = new JPanel(new BorderLayout(0, 16));
            root.setBackground(UITheme.CANVAS_BG);
            root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

            JPanel paper = UITheme.createCardPanel(new Insets(22, 24, 22, 24));
            JPanel body = new JPanel();
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            body.setOpaque(false);

            JLabel lblHeader = new JLabel("PHIẾU THU TIỀN PHÒNG TRỌ", SwingConstants.CENTER);
            lblHeader.setFont(UITheme.FONT_TITLE_MD);
            lblHeader.setForeground(UITheme.PRIMARY);
            lblHeader.setAlignmentX(CENTER_ALIGNMENT);

            JLabel lblSub = new JLabel("Kỳ thanh toán: Tháng " + hd.getThang() + "/" + hd.getNam()
                    + "  •  Mã HĐ #" + hd.getMaHd(), SwingConstants.CENTER);
            lblSub.setFont(UITheme.FONT_SMALL);
            lblSub.setForeground(UITheme.TEXT_MUTED);
            lblSub.setAlignmentX(CENTER_ALIGNMENT);

            body.add(lblHeader);
            body.add(Box.createVerticalStrut(4));
            body.add(lblSub);
            body.add(Box.createVerticalStrut(16));

            int soDien = Math.max(0, hd.getSoDienMoi() - hd.getSoDienCu());
            int soNuoc = Math.max(0, hd.getSoNuocMoi() - hd.getSoNuocCu());
            long tienDien = (long) soDien * hd.getDonGiaDien();
            long tienNuoc = (long) soNuoc * hd.getDonGiaNuoc();

            body.add(taoDongPhieu("Phòng trọ", hd.getMaPhong(), true));
            body.add(taoDongPhieu("Ngày lập",
                    hd.getNgayLap() != null ? dateFormat.format(hd.getNgayLap()) : "-", false));
            body.add(taoDongPhieu("Trạng thái", hd.getTrangThai(), true));
            body.add(Box.createVerticalStrut(8));
            body.add(taoDuongKe());
            body.add(Box.createVerticalStrut(8));
            body.add(taoDongPhieu("Tiền thuê phòng", dinhDangTien(hd.getTienPhong()), false));
            body.add(taoDongPhieu("Tiền điện (" + hd.getSoDienCu() + "→" + hd.getSoDienMoi()
                    + " = " + soDien + " kWh × " + currencyFormat.format(hd.getDonGiaDien()) + ")",
                    dinhDangTien(tienDien), false));
            body.add(taoDongPhieu("Tiền nước (" + hd.getSoNuocCu() + "→" + hd.getSoNuocMoi()
                    + " = " + soNuoc + " m³ × " + currencyFormat.format(hd.getDonGiaNuoc()) + ")",
                    dinhDangTien(tienNuoc), false));
            body.add(taoDongPhieu("Phí dịch vụ", dinhDangTien(hd.getPhiDichVu()), false));
            body.add(Box.createVerticalStrut(8));
            body.add(taoDuongKe());
            body.add(Box.createVerticalStrut(10));

            JPanel totalRow = new JPanel(new BorderLayout());
            totalRow.setOpaque(false);
            JLabel lblTong = new JLabel("TỔNG CỘNG");
            lblTong.setFont(UITheme.FONT_TITLE_MD);
            lblTong.setForeground(UITheme.TEXT_PRIMARY);
            JLabel lblGiaTri = new JLabel(dinhDangTien(hd.getTongTien()));
            lblGiaTri.setFont(UITheme.FONT_TITLE_MD);
            lblGiaTri.setForeground(UITheme.PRIMARY);
            totalRow.add(lblTong, BorderLayout.WEST);
            totalRow.add(lblGiaTri, BorderLayout.EAST);
            body.add(totalRow);

            paper.add(body, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            actions.setOpaque(false);

            JButton btnXuatTxt = new JButton("Xuất file .txt");
            btnXuatTxt.setPreferredSize(new Dimension(130, 38));
            UITheme.stylePrimaryButton(btnXuatTxt);
            btnXuatTxt.addActionListener(e -> xuatPhieuThuTxt(soDien, tienDien, soNuoc, tienNuoc));

            JButton btnDong = new JButton("Đóng");
            btnDong.setPreferredSize(new Dimension(88, 38));
            UITheme.styleSecondaryButton(btnDong);
            btnDong.addActionListener(e -> dispose());

            actions.add(btnXuatTxt);
            actions.add(btnDong);

            root.add(paper, BorderLayout.CENTER);
            root.add(actions, BorderLayout.SOUTH);
            setContentPane(root);
        }

        private JPanel taoDongPhieu(String label, String value, boolean boldValue) {
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));

            JLabel lblLeft = new JLabel(label);
            lblLeft.setFont(UITheme.FONT_BODY);
            lblLeft.setForeground(UITheme.TEXT_SECONDARY);

            JLabel lblRight = new JLabel(value);
            lblRight.setFont(boldValue ? UITheme.FONT_BODY_BOLD : UITheme.FONT_BODY);
            lblRight.setForeground(UITheme.TEXT_PRIMARY);

            row.add(lblLeft, BorderLayout.WEST);
            row.add(lblRight, BorderLayout.EAST);
            return row;
        }

        private JPanel taoDuongKe() {
            JPanel line = new JPanel();
            line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            line.setPreferredSize(new Dimension(0, 1));
            line.setBackground(UITheme.BORDER_LIGHT);
            return line;
        }

        /**
         * Xuất nội dung phiếu thu chi tiết ra tệp văn bản .txt chuẩn UTF-8.
         */
        private void xuatPhieuThuTxt(int soDien, long tienDien, int soNuoc, long tienNuoc) {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Lưu phiếu thu hóa đơn");
            chooser.setFileFilter(new FileNameExtensionFilter("Tệp văn bản (*.txt)", "txt"));
            chooser.setSelectedFile(new File(
                    String.format("PhieuThu_%s_T%02d_%d.txt", hd.getMaPhong(), hd.getThang(), hd.getNam())));

            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }

            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".txt")) {
                file = new File(file.getParentFile(), file.getName() + ".txt");
            }

            String noiDung = String.join(System.lineSeparator(),
                    "================================================",
                    "           PHIẾU THU TIỀN PHÒNG TRỌ UTC         ",
                    "================================================",
                    "Mã hóa đơn : #" + hd.getMaHd(),
                    "Phòng      : " + hd.getMaPhong(),
                    "Kỳ hóa đơn : Tháng " + hd.getThang() + "/" + hd.getNam(),
                    "Ngày lập   : " + (hd.getNgayLap() != null ? dateFormat.format(hd.getNgayLap()) : "-"),
                    "Trạng thái : " + hd.getTrangThai(),
                    "------------------------------------------------",
                    String.format("Tiền phòng : %s", dinhDangTien(hd.getTienPhong())),
                    String.format("Tiền điện  : %s (%d -> %d = %d kWh x %s)",
                            dinhDangTien(tienDien), hd.getSoDienCu(), hd.getSoDienMoi(),
                            soDien, currencyFormat.format(hd.getDonGiaDien())),
                    String.format("Tiền nước  : %s (%d -> %d = %d m3 x %s)",
                            dinhDangTien(tienNuoc), hd.getSoNuocCu(), hd.getSoNuocMoi(),
                            soNuoc, currencyFormat.format(hd.getDonGiaNuoc())),
                    String.format("Phí dịch vụ: %s", dinhDangTien(hd.getPhiDichVu())),
                    "------------------------------------------------",
                    String.format("TỔNG CỘNG  : %s", dinhDangTien(hd.getTongTien())),
                    "================================================"
            );

            try {
                Files.writeString(file.toPath(), noiDung, StandardCharsets.UTF_8);
                JOptionPane.showMessageDialog(this,
                        "Đã xuất phiếu thu ra tệp:\n" + file.getAbsolutePath(),
                        "Xuất phiếu thu thành công", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "Không thể ghi tệp:\n" + ex.getMessage(),
                        "Lỗi xuất tệp", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
