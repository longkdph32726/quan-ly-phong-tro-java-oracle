package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.PhongDAO;
import com.utc.phongtro.model.Phong;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Giao diện Quản lý Phòng trọ kế thừa phong cách Modern SaaS từ UITheme.
 */
public class PhongPanel extends JPanel {

    private static final String[] TRANG_THAI_LOC = {"Tất cả", "Trống", "Chờ duyệt", "Đã thuê", "Đang sửa"};
    private static final String[] TRANG_THAI_PHONG = {"Trống", "Chờ duyệt", "Đã thuê", "Đang sửa"};
    private static final String[] LOAI_PHONG_GOI_Y = {"Khép kín", "Thường", "Full nội thất", "Chung cư mini", "Studio"};

    private static final Map<String, Color[]> STATUS_COLORS = Map.of(
            "Trống", new Color[]{UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT},
            "Chờ duyệt", new Color[]{new Color(0xEDE9FE), new Color(0x6D28D9)},
            "Đã thuê", new Color[]{UITheme.PRIMARY_SOFT, UITheme.PRIMARY_DARK},
            "Đang sửa", new Color[]{UITheme.WARNING_SOFT, UITheme.WARNING_TEXT}
    );

    private final PhongDAO phongDAO = new PhongDAO();
    private final NumberFormat currencyFormat = NumberFormat.getInstance(Locale.US);
    private final DecimalFormat areaFormat = new DecimalFormat("#,##0.##");
    private final boolean isAdmin;

    private JTextField txtTimKiem;
    private JComboBox<String> cboLocTrangThai;
    private JTable tblPhong;
    private DefaultTableModel tableModel;
    private JLabel lblTongSo;
    private List<Phong> danhSachHienTai = List.of();
    private Timer searchTimer;

    public PhongPanel() {
        this(true);
    }

    public PhongPanel(boolean isAdmin) {
        this.isAdmin = isAdmin;
        khoiTaoGiaoDien();
        taiDuLieu();
    }

    /**
     * Khởi tạo thanh công cụ tìm kiếm/thao tác và bảng danh sách phòng.
     */
    private void khoiTaoGiaoDien() {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        add(taoThanhCongCu(), BorderLayout.NORTH);
        add(taoBangDuLieu(), BorderLayout.CENTER);
    }

    /**
     * Tạo thanh công cụ phía trên gồm tìm kiếm, lọc trạng thái và các nút Thêm/Sửa/Xóa/Làm mới.
     */
    private JPanel taoThanhCongCu() {
        JPanel toolbarCard = UITheme.createCardPanel(new Insets(14, 18, 14, 18));

        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftGroup.setOpaque(false);

        txtTimKiem = new JTextField();
        txtTimKiem.setPreferredSize(new Dimension(212, 38));
        txtTimKiem.setFont(UITheme.FONT_BODY);
        txtTimKiem.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm mã, tên hoặc địa chỉ...");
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

        cboLocTrangThai = new JComboBox<>(TRANG_THAI_LOC);
        cboLocTrangThai.setPreferredSize(new Dimension(134, 38));
        cboLocTrangThai.setFont(UITheme.FONT_BODY);
        cboLocTrangThai.addActionListener(e -> taiDuLieu());

        leftGroup.add(txtTimKiem);
        leftGroup.add(cboLocTrangThai);

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightGroup.setOpaque(false);

        JButton btnThem = new JButton("+ Thêm phòng");
        UITheme.stylePrimaryButton(btnThem);
        btnThem.setMargin(new Insets(0, 12, 0, 12));
        btnThem.setPreferredSize(new Dimension(144, 38));
        btnThem.addActionListener(e -> moDialogPhong(null));

        JButton btnSua = new JButton("Sửa");
        UITheme.styleSecondaryButton(btnSua);
        btnSua.setPreferredSize(new Dimension(74, 38));
        btnSua.addActionListener(e -> xuLySua());

        JButton btnXoa = new JButton("Xóa");
        UITheme.styleDangerButton(btnXoa);
        btnXoa.setPreferredSize(new Dimension(72, 38));
        btnXoa.addActionListener(e -> xuLyXoa());
        if (!isAdmin) {
            btnXoa.setEnabled(false);
            btnXoa.setToolTipText("Chỉ ADMIN mới có quyền xóa phòng");
        }

        JButton btnLamMoi = new JButton("Làm mới");
        UITheme.styleSecondaryButton(btnLamMoi);
        btnLamMoi.setMargin(new Insets(0, 10, 0, 10));
        btnLamMoi.setPreferredSize(new Dimension(102, 38));
        btnLamMoi.addActionListener(e -> {
            txtTimKiem.setText("");
            cboLocTrangThai.setSelectedIndex(0);
            taiDuLieu();
        });

        rightGroup.add(btnThem);
        rightGroup.add(btnSua);
        rightGroup.add(btnXoa);
        rightGroup.add(btnLamMoi);

        toolbarCard.add(leftGroup, BorderLayout.WEST);
        toolbarCard.add(rightGroup, BorderLayout.EAST);
        return toolbarCard;
    }

    /**
     * Tạo card chứa bảng JTable hiển thị thông tin phòng trọ.
     */
    private JPanel taoBangDuLieu() {
        JPanel tableCard = UITheme.createCardPanel(new Insets(0, 0, 0, 0));

        String[] columns = {"Mã phòng", "Tên phòng", "Địa chỉ", "Loại phòng", "Diện tích", "Giá thuê", "Trạng thái", "Mô tả"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblPhong = new JTable(tableModel);
        UITheme.styleTable(tblPhong);

        TableColumnModel colModel = tblPhong.getColumnModel();
        colModel.getColumn(0).setPreferredWidth(80);
        colModel.getColumn(1).setPreferredWidth(120);
        colModel.getColumn(2).setPreferredWidth(160);
        colModel.getColumn(3).setPreferredWidth(110);
        colModel.getColumn(4).setPreferredWidth(90);
        colModel.getColumn(5).setPreferredWidth(135);
        colModel.getColumn(6).setPreferredWidth(120);
        colModel.getColumn(7).setPreferredWidth(210);

        colModel.getColumn(0).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        colModel.getColumn(1).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.LEFT));
        colModel.getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.LEFT));
        colModel.getColumn(3).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.LEFT));
        colModel.getColumn(4).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        colModel.getColumn(5).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        colModel.getColumn(6).setCellRenderer(UITheme.createStatusBadgeRenderer(STATUS_COLORS));
        colModel.getColumn(7).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.LEFT));

        tblPhong.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblPhong.getSelectedRow() >= 0) {
                    xuLySua();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(tblPhong);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UITheme.CARD_BG);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
        footer.setBackground(UITheme.TABLE_HEADER_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_LIGHT));

        lblTongSo = new JLabel("Tổng số: 0 phòng");
        lblTongSo.setFont(UITheme.FONT_SMALL);
        lblTongSo.setForeground(UITheme.TEXT_MUTED);
        footer.add(lblTongSo);

        tableCard.add(scrollPane, BorderLayout.CENTER);
        tableCard.add(footer, BorderLayout.SOUTH);
        return tableCard;
    }

    /**
     * Tải lại danh sách phòng từ CSDL theo từ khóa và trạng thái đang chọn.
     */
    public void taiDuLieu() {
        String tuKhoa = txtTimKiem != null ? txtTimKiem.getText() : "";
        String trangThai = cboLocTrangThai != null && cboLocTrangThai.getSelectedItem() != null
                ? cboLocTrangThai.getSelectedItem().toString()
                : "Tất cả";

        try {
            danhSachHienTai = phongDAO.timKiem(tuKhoa, trangThai);
            tableModel.setRowCount(0);
            for (Phong p : danhSachHienTai) {
                String dienTichStr = p.getDienTich() > 0 ? areaFormat.format(p.getDienTich()) + " m²" : "";
                String giaThueStr = currencyFormat.format(p.getGiaThue()) + " VNĐ";
                tableModel.addRow(new Object[]{
                        p.getMaPhong(),
                        p.getTenPhong(),
                        p.getDiaChi() != null ? p.getDiaChi() : "",
                        p.getLoaiPhong() != null ? p.getLoaiPhong() : "",
                        dienTichStr,
                        giaThueStr,
                        p.getTrangThai(),
                        p.getMoTa() != null ? p.getMoTa() : ""
                });
            }
            lblTongSo.setText("Tổng số: " + danhSachHienTai.size() + " phòng");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách phòng:\n" + ex.getMessage(),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Phong layPhongDangChon() {
        int row = tblPhong.getSelectedRow();
        if (row < 0 || row >= danhSachHienTai.size()) {
            return null;
        }
        return danhSachHienTai.get(row);
    }

    private void xuLySua() {
        Phong phong = layPhongDangChon();
        if (phong == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một phòng trên bảng để sửa.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        moDialogPhong(phong);
    }

    /**
     * Xác nhận và xóa phòng đang chọn, bắt lỗi khóa ngoại rõ ràng.
     */
    private void xuLyXoa() {
        if (!isAdmin) {
            JOptionPane.showMessageDialog(this,
                    "Nhân viên không có quyền xóa phòng.",
                    "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Phong phong = layPhongDangChon();
        if (phong == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một phòng trên bảng để xóa.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc chắn muốn xóa phòng " + phong.getMaPhong() + " (" + phong.getTenPhong() + ")?",
                "Xác nhận xóa phòng", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            phongDAO.delete(phong.getMaPhong());
            taiDuLieu();
            JOptionPane.showMessageDialog(this,
                    "Đã xóa phòng " + phong.getMaPhong() + " thành công.",
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Không thể xóa phòng", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void moDialogPhong(Phong phongCanSua) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        PhongDialog dialog = new PhongDialog(owner, phongCanSua);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            taiDuLieu();
        }
    }

    /**
     * Hộp thoại Thêm / Sửa thông tin phòng trọ.
     */
    private class PhongDialog extends JDialog {

        private final Phong phongCu;
        private boolean saved = false;

        private JTextField txtMaPhong;
        private JTextField txtTenPhong;
        private JTextField txtDiaChi;
        private JComboBox<String> cboLoaiPhong;
        private JTextField txtDienTich;
        private JTextField txtGiaThue;
        private JComboBox<String> cboTrangThai;
        private JTextArea txtMoTa;

        PhongDialog(Frame owner, Phong phongCu) {
            super(owner, phongCu == null ? "Thêm phòng trọ mới" : "Cập nhật phòng " + phongCu.getMaPhong(), true);
            this.phongCu = phongCu;
            khoiTaoDialog();
            if (phongCu != null) {
                dienDuLieu(phongCu);
            }
        }

        private void khoiTaoDialog() {
            setSize(490, 585);
            setResizable(false);
            setLocationRelativeTo(getOwner());

            JPanel container = new JPanel(new BorderLayout(0, 16));
            container.setBackground(UITheme.CARD_BG);
            container.setBorder(BorderFactory.createEmptyBorder(22, 26, 20, 26));

            JPanel form = new JPanel(new GridBagLayout());
            form.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(6, 0, 6, 0);

            txtMaPhong = UITheme.createFormInput("Ví dụ: P301");
            if (phongCu != null) {
                txtMaPhong.setEditable(false);
                txtMaPhong.setBackground(UITheme.CANVAS_BG);
            }
            txtTenPhong = UITheme.createFormInput("Ví dụ: Phòng 301");
            txtDiaChi = UITheme.createFormInput("Ví dụ: Cầu Giấy, Hà Nội");

            cboLoaiPhong = new JComboBox<>(LOAI_PHONG_GOI_Y);
            cboLoaiPhong.setEditable(true);
            cboLoaiPhong.setPreferredSize(new Dimension(0, 38));
            cboLoaiPhong.setFont(UITheme.FONT_BODY);

            txtDienTich = UITheme.createFormInput("Ví dụ: 22.5");
            txtGiaThue = UITheme.createFormInput("Ví dụ: 3000000");

            cboTrangThai = new JComboBox<>(TRANG_THAI_PHONG);
            cboTrangThai.setPreferredSize(new Dimension(0, 38));
            cboTrangThai.setFont(UITheme.FONT_BODY);

            txtMoTa = new JTextArea(3, 20);
            txtMoTa.setFont(UITheme.FONT_BODY);
            txtMoTa.setLineWrap(true);
            txtMoTa.setWrapStyleWord(true);
            JScrollPane scrollMoTa = new JScrollPane(txtMoTa);
            scrollMoTa.setPreferredSize(new Dimension(0, 76));

            UITheme.addFormRow(form, gbc, 0, "Mã phòng *", txtMaPhong);
            UITheme.addFormRow(form, gbc, 1, "Tên phòng *", txtTenPhong);
            UITheme.addFormRow(form, gbc, 2, "Địa chỉ", txtDiaChi);
            UITheme.addFormRow(form, gbc, 3, "Loại phòng", cboLoaiPhong);
            UITheme.addFormRow(form, gbc, 4, "Diện tích (m²) *", txtDienTich);
            UITheme.addFormRow(form, gbc, 5, "Giá thuê (VNĐ) *", txtGiaThue);
            UITheme.addFormRow(form, gbc, 6, "Trạng thái", cboTrangThai);
            UITheme.addFormRow(form, gbc, 7, "Mô tả", scrollMoTa);

            JPanel actions = new JPanel();
            actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
            actions.setOpaque(false);

            JButton btnHuy = new JButton("Hủy");
            btnHuy.setPreferredSize(new Dimension(96, 38));
            UITheme.styleSecondaryButton(btnHuy);
            btnHuy.addActionListener(e -> dispose());

            JButton btnLuu = new JButton(phongCu == null ? "Thêm mới" : "Lưu thay đổi");
            btnLuu.setPreferredSize(new Dimension(130, 38));
            UITheme.stylePrimaryButton(btnLuu);
            btnLuu.addActionListener(e -> luuThongTin());

            actions.add(Box.createHorizontalGlue());
            actions.add(btnHuy);
            actions.add(Box.createHorizontalStrut(10));
            actions.add(btnLuu);

            container.add(form, BorderLayout.CENTER);
            container.add(actions, BorderLayout.SOUTH);
            setContentPane(container);
            getRootPane().setDefaultButton(btnLuu);
        }

        private void dienDuLieu(Phong p) {
            txtMaPhong.setText(p.getMaPhong());
            txtTenPhong.setText(p.getTenPhong());
            txtDiaChi.setText(p.getDiaChi() != null ? p.getDiaChi() : "");
            cboLoaiPhong.setSelectedItem(p.getLoaiPhong() != null ? p.getLoaiPhong() : "Khép kín");
            txtDienTich.setText(p.getDienTich() > 0 ? areaFormat.format(p.getDienTich()).replace(",", "") : "");
            txtGiaThue.setText(String.valueOf(p.getGiaThue()));
            cboTrangThai.setSelectedItem(p.getTrangThai());
            txtMoTa.setText(p.getMoTa() != null ? p.getMoTa() : "");
        }

        /**
         * Kiểm tra dữ liệu hợp lệ (không rỗng, diện tích và giá thuê > 0) trước khi lưu xuống Oracle.
         */
        private void luuThongTin() {
            String maPhong = txtMaPhong.getText().trim().toUpperCase();
            String tenPhong = txtTenPhong.getText().trim();
            String diaChi = txtDiaChi.getText().trim();
            String loaiPhong = cboLoaiPhong.getEditor().getItem() != null
                    ? cboLoaiPhong.getEditor().getItem().toString().trim()
                    : "";
            String dienTichRaw = txtDienTich.getText().trim().replace(",", ".");
            String giaThueRaw = txtGiaThue.getText().trim().replace(",", "").replace(".", "");
            String trangThai = cboTrangThai.getSelectedItem() != null
                    ? cboTrangThai.getSelectedItem().toString()
                    : "Trống";
            String moTa = txtMoTa.getText().trim();

            if (maPhong.isEmpty() || maPhong.length() > 10) {
                hienLoi("Mã phòng không được rỗng và tối đa 10 ký tự.", txtMaPhong);
                return;
            }
            if (tenPhong.isEmpty()) {
                hienLoi("Tên phòng không được để trống.", txtTenPhong);
                return;
            }

            double dienTich;
            try {
                dienTich = Double.parseDouble(dienTichRaw);
                if (dienTich <= 0 || dienTich >= 1000) {
                    hienLoi("Diện tích phải là số dương nhỏ hơn 1000 m².", txtDienTich);
                    return;
                }
            } catch (NumberFormatException ex) {
                hienLoi("Diện tích không hợp lệ, vui lòng nhập số dương (ví dụ: 20 hoặc 22.5).", txtDienTich);
                return;
            }

            long giaThue;
            try {
                giaThue = Long.parseLong(giaThueRaw);
                if (giaThue <= 0) {
                    hienLoi("Giá thuê phải là số nguyên dương lớn hơn 0.", txtGiaThue);
                    return;
                }
            } catch (NumberFormatException ex) {
                hienLoi("Giá thuê không hợp lệ, vui lòng nhập số dương (ví dụ: 2800000).", txtGiaThue);
                return;
            }

            Phong phong = new Phong(maPhong, tenPhong, loaiPhong, dienTich, giaThue, trangThai, moTa, diaChi);
            try {
                if (phongCu == null) {
                    phongDAO.insert(phong);
                } else {
                    phongDAO.update(phong);
                }
                saved = true;
                dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Lỗi lưu thông tin phòng", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void hienLoi(String message, JTextField focusField) {
            JOptionPane.showMessageDialog(this, message, "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
            focusField.requestFocusInWindow();
            focusField.selectAll();
        }

        boolean isSaved() {
            return saved;
        }
    }
}
