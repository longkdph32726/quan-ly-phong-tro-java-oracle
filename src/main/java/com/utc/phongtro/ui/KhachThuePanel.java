package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.KhachThueDAO;
import com.utc.phongtro.dao.PhongDAO;
import com.utc.phongtro.model.KhachThue;
import com.utc.phongtro.model.Phong;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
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
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Date;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * Giao diện Quản lý Khách thuê đồng bộ phong cách Modern SaaS với PhongPanel.
 */
public class KhachThuePanel extends JPanel {

    private static final String[] TRANG_THAI_LOC = {"Tất cả", "Đang thuê", "Hết hạn", "Đã trả phòng"};
    private static final String[] TRANG_THAI_KHACH = {"Đang thuê", "Hết hạn", "Đã trả phòng"};

    private static final Color ROW_EXPIRED_BG = new Color(0xFEF2F2);
    private static final Color ROW_EXPIRING_BG = new Color(0xFFF7ED);

    private static final Map<String, Color[]> STATUS_COLORS = Map.of(
            "Đang thuê", new Color[]{UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT},
            "Hết hạn", new Color[]{UITheme.DANGER_SOFT, UITheme.DANGER_DARK},
            "Đã trả phòng", new Color[]{UITheme.CANVAS_BG, UITheme.TEXT_SECONDARY}
    );

    private final KhachThueDAO khachThueDAO = new KhachThueDAO();
    private final PhongDAO phongDAO = new PhongDAO();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");

    private JTextField txtTimKiem;
    private JComboBox<String> cboLocTrangThai;
    private JTable tblKhachThue;
    private DefaultTableModel tableModel;
    private JLabel lblTongSo;
    private List<KhachThue> danhSachHienTai = List.of();
    private Timer searchTimer;

    public KhachThuePanel() {
        dateFormat.setLenient(false);
        khoiTaoGiaoDien();
        taiDuLieu();
    }

    /**
     * Khởi tạo thanh công cụ và bảng danh sách khách thuê.
     */
    private void khoiTaoGiaoDien() {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        add(taoThanhCongCu(), BorderLayout.NORTH);
        add(taoBangDuLieu(), BorderLayout.CENTER);
    }

    /**
     * Tạo thanh công cụ tìm kiếm, lọc trạng thái và nút Thêm/Sửa/Trả phòng/Xóa/Làm mới.
     */
    private JPanel taoThanhCongCu() {
        JPanel toolbarCard = UITheme.createCardPanel(new Insets(14, 18, 14, 18));

        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftGroup.setOpaque(false);

        txtTimKiem = new JTextField();
        txtTimKiem.setPreferredSize(new Dimension(205, 38));
        txtTimKiem.setFont(UITheme.FONT_BODY);
        txtTimKiem.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm tên, CCCD, SĐT, phòng...");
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
        cboLocTrangThai.setPreferredSize(new Dimension(132, 38));
        cboLocTrangThai.setFont(UITheme.FONT_BODY);
        cboLocTrangThai.addActionListener(e -> taiDuLieu());

        leftGroup.add(txtTimKiem);
        leftGroup.add(cboLocTrangThai);

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightGroup.setOpaque(false);

        JButton btnThem = new JButton("+ Thêm khách");
        UITheme.stylePrimaryButton(btnThem);
        btnThem.setMargin(new Insets(0, 12, 0, 12));
        btnThem.setPreferredSize(new Dimension(142, 38));
        btnThem.addActionListener(e -> moDialogKhachThue(null));

        JButton btnSua = new JButton("Sửa");
        UITheme.styleSecondaryButton(btnSua);
        btnSua.setPreferredSize(new Dimension(74, 38));
        btnSua.addActionListener(e -> xuLySua());

        JButton btnTraPhong = new JButton("Trả phòng");
        UITheme.styleWarningButton(btnTraPhong);
        btnTraPhong.setMargin(new Insets(0, 10, 0, 10));
        btnTraPhong.setPreferredSize(new Dimension(112, 38));
        btnTraPhong.addActionListener(e -> xuLyTraPhong());

        JButton btnXoa = new JButton("Xóa");
        UITheme.styleDangerButton(btnXoa);
        btnXoa.setPreferredSize(new Dimension(72, 38));
        btnXoa.addActionListener(e -> xuLyXoa());

        JButton btnLamMoi = new JButton("Làm mới");
        UITheme.styleSecondaryButton(btnLamMoi);
        btnLamMoi.setMargin(new Insets(0, 10, 0, 10));
        btnLamMoi.setPreferredSize(new Dimension(102, 38));
        btnLamMoi.addActionListener(e -> {
            try {
                khachThueDAO.xuLyPhongHetHan();
            } catch (SQLException ignored) {
                // Giữ khả năng tải bảng nếu thủ tục quét tạm lỗi
            }
            txtTimKiem.setText("");
            cboLocTrangThai.setSelectedIndex(0);
            taiDuLieu();
        });

        rightGroup.add(btnThem);
        rightGroup.add(btnSua);
        rightGroup.add(btnTraPhong);
        rightGroup.add(btnXoa);
        rightGroup.add(btnLamMoi);

        toolbarCard.add(leftGroup, BorderLayout.WEST);
        toolbarCard.add(rightGroup, BorderLayout.EAST);
        return toolbarCard;
    }

    /**
     * Tạo card chứa bảng JTable hiển thị thông tin khách thuê.
     */
    private JPanel taoBangDuLieu() {
        JPanel tableCard = UITheme.createCardPanel(new Insets(0, 0, 0, 0));

        String[] columns = {
                "Mã KH", "Họ tên", "CCCD", "SĐT", "Quê quán",
                "Ngày vào", "Ngày hết hạn", "Phòng", "Trạng thái"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblKhachThue = new JTable(tableModel);
        UITheme.styleTable(tblKhachThue);

        TableColumnModel colModel = tblKhachThue.getColumnModel();
        colModel.getColumn(0).setPreferredWidth(64);
        colModel.getColumn(1).setPreferredWidth(145);
        colModel.getColumn(2).setPreferredWidth(116);
        colModel.getColumn(3).setPreferredWidth(104);
        colModel.getColumn(4).setPreferredWidth(96);
        colModel.getColumn(5).setPreferredWidth(102);
        colModel.getColumn(6).setPreferredWidth(104);
        colModel.getColumn(7).setPreferredWidth(68);
        colModel.getColumn(8).setPreferredWidth(122);

        colModel.getColumn(0).setCellRenderer(taoRendererCanhBao(SwingConstants.CENTER, false));
        colModel.getColumn(1).setCellRenderer(taoRendererCanhBao(SwingConstants.LEFT, false));
        colModel.getColumn(2).setCellRenderer(taoRendererCanhBao(SwingConstants.CENTER, false));
        colModel.getColumn(3).setCellRenderer(taoRendererCanhBao(SwingConstants.CENTER, false));
        colModel.getColumn(4).setCellRenderer(taoRendererCanhBao(SwingConstants.LEFT, false));
        colModel.getColumn(5).setCellRenderer(taoRendererCanhBao(SwingConstants.CENTER, false));
        colModel.getColumn(6).setCellRenderer(taoRendererCanhBao(SwingConstants.CENTER, true));
        colModel.getColumn(7).setCellRenderer(taoRendererCanhBao(SwingConstants.CENTER, false));
        colModel.getColumn(8).setCellRenderer(taoRendererBadgeCoNenDong());

        tblKhachThue.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblKhachThue.getSelectedRow() >= 0) {
                    xuLySua();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(tblKhachThue);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UITheme.CARD_BG);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(UITheme.TABLE_HEADER_BG);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        lblTongSo = new JLabel("Tổng số: 0 khách thuê");
        lblTongSo.setFont(UITheme.FONT_SMALL);
        lblTongSo.setForeground(UITheme.TEXT_MUTED);
        footer.add(lblTongSo, BorderLayout.CENTER);

        tableCard.add(scrollPane, BorderLayout.CENTER);
        tableCard.add(footer, BorderLayout.SOUTH);
        return tableCard;
    }

    /**
     * Tải lại danh sách khách thuê từ Oracle Database theo bộ lọc hiện tại.
     */
    public void taiDuLieu() {
        String tuKhoa = txtTimKiem != null ? txtTimKiem.getText() : "";
        String trangThai = cboLocTrangThai != null && cboLocTrangThai.getSelectedItem() != null
                ? cboLocTrangThai.getSelectedItem().toString()
                : "Tất cả";

        try {
            danhSachHienTai = khachThueDAO.timKiem(tuKhoa, trangThai);
            tableModel.setRowCount(0);
            for (KhachThue k : danhSachHienTai) {
                String ngayVaoStr = k.getNgayVao() != null ? dateFormat.format(k.getNgayVao()) : "";
                String ngayHetHanStr = k.getNgayHetHan() != null ? dateFormat.format(k.getNgayHetHan()) : "";
                tableModel.addRow(new Object[]{
                        k.getMaKhach(),
                        k.getHoTen(),
                        k.getCccd(),
                        k.getSoDienThoai(),
                        k.getQueQuan() != null ? k.getQueQuan() : "",
                        ngayVaoStr,
                        ngayHetHanStr,
                        k.getMaPhong() != null ? k.getMaPhong() : "",
                        k.getTrangThai()
                });
            }
            lblTongSo.setText("Tổng số: " + danhSachHienTai.size() + " khách thuê");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải danh sách khách thuê:\n" + ex.getMessage(),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Color layMauNenTheoHan(int row) {
        if (row < 0 || row >= danhSachHienTai.size()) {
            return UITheme.CARD_BG;
        }
        KhachThue k = danhSachHienTai.get(row);
        if ("Hết hạn".equals(k.getTrangThai())) {
            return ROW_EXPIRED_BG;
        }
        if ("Đang thuê".equals(k.getTrangThai()) && k.getNgayHetHan() != null) {
            long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), k.getNgayHetHan().toLocalDate());
            if (daysLeft < 0) {
                return ROW_EXPIRED_BG;
            }
            if (daysLeft <= 5) {
                return ROW_EXPIRING_BG;
            }
        }
        return UITheme.CARD_BG;
    }

    private Color layMauChuHanThue(int row) {
        if (row < 0 || row >= danhSachHienTai.size()) {
            return UITheme.TEXT_PRIMARY;
        }
        KhachThue k = danhSachHienTai.get(row);
        if ("Hết hạn".equals(k.getTrangThai())) {
            return UITheme.DANGER_DARK;
        }
        if ("Đang thuê".equals(k.getTrangThai()) && k.getNgayHetHan() != null) {
            long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), k.getNgayHetHan().toLocalDate());
            if (daysLeft < 0) {
                return UITheme.DANGER_DARK;
            }
            if (daysLeft <= 5) {
                return UITheme.WARNING_TEXT;
            }
        }
        return UITheme.TEXT_PRIMARY;
    }

    private TableCellRenderer taoRendererCanhBao(int alignment, boolean highlightDateColumn) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

                Color rowBg = layMauNenTheoHan(row);
                setBackground(isSelected ? table.getSelectionBackground() : rowBg);

                Color fg = layMauChuHanThue(row);
                if (highlightDateColumn && fg != UITheme.TEXT_PRIMARY) {
                    setFont(UITheme.FONT_BODY_BOLD);
                    setForeground(fg);
                } else if (rowBg != UITheme.CARD_BG && !isSelected) {
                    setFont(UITheme.FONT_BODY);
                    setForeground(fg);
                } else {
                    setFont(UITheme.FONT_BODY);
                    setForeground(UITheme.TEXT_PRIMARY);
                }
                return this;
            }
        };
        renderer.setHorizontalAlignment(alignment);
        return renderer;
    }

    private TableCellRenderer taoRendererBadgeCoNenDong() {
        return (table, value, isSelected, hasFocus, row, column) -> {
            JPanel wrapper = new JPanel(new GridBagLayout());
            wrapper.setOpaque(true);
            wrapper.setBackground(isSelected ? table.getSelectionBackground() : layMauNenTheoHan(row));
            wrapper.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_LIGHT));

            String text = value != null ? value.toString() : "";
            Color[] colors = STATUS_COLORS.getOrDefault(text, new Color[]{UITheme.CANVAS_BG, UITheme.TEXT_SECONDARY});
            wrapper.add(UITheme.createBadge(text, colors[0], colors[1]));
            return wrapper;
        };
    }

    private KhachThue layKhachDangChon() {
        int row = tblKhachThue.getSelectedRow();
        if (row < 0 || row >= danhSachHienTai.size()) {
            return null;
        }
        return danhSachHienTai.get(row);
    }

    private void xuLySua() {
        KhachThue khach = layKhachDangChon();
        if (khach == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một khách thuê trên bảng để sửa.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        moDialogKhachThue(khach);
    }

    /**
     * Thực hiện trả phòng cho khách đang chọn và tự động đồng bộ trạng thái phòng về Trống nếu hết người thuê.
     */
    private void xuLyTraPhong() {
        KhachThue khach = layKhachDangChon();
        if (khach == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn khách thuê cần trả phòng.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if ("Đã trả phòng".equals(khach.getTrangThai())) {
            JOptionPane.showMessageDialog(this,
                    "Khách thuê \"" + khach.getHoTen() + "\" đã trả phòng trước đó.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Xác nhận trả phòng cho khách \"" + khach.getHoTen() + "\" (Phòng " + khach.getMaPhong() + ")?\n"
                + "Nếu phòng không còn ai đang thuê, trạng thái phòng sẽ tự động đổi về Trống.",
                "Xác nhận trả phòng", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            khachThueDAO.traPhong(khach.getMaKhach());
            taiDuLieu();
            JOptionPane.showMessageDialog(this,
                    "Đã xử lý trả phòng cho \"" + khach.getHoTen() + "\" thành công.",
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Lỗi trả phòng", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Xác nhận và xóa khách thuê đang chọn, đồng bộ lại trạng thái phòng nếu cần.
     */
    private void xuLyXoa() {
        KhachThue khach = layKhachDangChon();
        if (khach == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một khách thuê trên bảng để xóa.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc chắn muốn xóa khách thuê \"" + khach.getHoTen() + "\" (" + khach.getCccd() + ")?",
                "Xác nhận xóa khách thuê", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            khachThueDAO.delete(khach.getMaKhach());
            taiDuLieu();
            JOptionPane.showMessageDialog(this,
                    "Đã xóa khách thuê thành công.",
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Lỗi xóa khách thuê", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void moDialogKhachThue(KhachThue khachCanSua) {
        List<Phong> dsPhong;
        try {
            String maPhongHienTai = khachCanSua != null ? khachCanSua.getMaPhong() : null;
            dsPhong = phongDAO.getPhongChoComboBox(maPhongHienTai);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Không thể tải danh sách phòng từ CSDL:\n" + ex.getMessage(),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (dsPhong.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Hiện chưa có phòng khả dụng (không ở trạng thái Đang sửa). Vui lòng thêm phòng trước.",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        KhachThueDialog dialog = new KhachThueDialog(owner, khachCanSua, dsPhong);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            taiDuLieu();
        }
    }

    /**
     * Hộp thoại Thêm / Sửa khách thuê có chọn phòng ưu tiên phòng Trống và kiểm tra CCCD/SĐT.
     */
    private class KhachThueDialog extends JDialog {

        private final KhachThue khachCu;
        private boolean saved = false;

        private JTextField txtHoTen;
        private JTextField txtCccd;
        private JTextField txtSoDienThoai;
        private JTextField txtQueQuan;
        private JTextField txtNgayVao;
        private JTextField txtNgayHetHan;
        private JComboBox<Phong> cboPhong;
        private JComboBox<String> cboTrangThai;

        KhachThueDialog(Frame owner, KhachThue khachCu, List<Phong> dsPhong) {
            super(owner, khachCu == null ? "Thêm khách thuê mới" : "Cập nhật thông tin khách thuê", true);
            this.khachCu = khachCu;
            khoiTaoDialog(dsPhong);
            if (khachCu != null) {
                dienDuLieu(khachCu, dsPhong);
            }
        }

        private void khoiTaoDialog(List<Phong> dsPhong) {
            setSize(500, 545);
            setResizable(false);
            setLocationRelativeTo(getOwner());

            JPanel container = new JPanel(new BorderLayout(0, 16));
            container.setBackground(UITheme.CARD_BG);
            container.setBorder(BorderFactory.createEmptyBorder(22, 26, 20, 26));

            JPanel form = new JPanel(new GridBagLayout());
            form.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.HORIZONTAL;

            txtHoTen = UITheme.createFormInput("Ví dụ: Nguyễn Văn Bình");
            txtCccd = UITheme.createFormInput("Nhập 12 chữ số CCCD (hoặc 9 số CMND)");
            txtSoDienThoai = UITheme.createFormInput("Ví dụ: 0912345678");
            txtQueQuan = UITheme.createFormInput("Ví dụ: Hà Nội");
            txtNgayVao = UITheme.createFormInput("dd/MM/yyyy");
            txtNgayVao.setText(dateFormat.format(new Date(System.currentTimeMillis())));
            txtNgayHetHan = UITheme.createFormInput("dd/MM/yyyy (để trống = +1 tháng)");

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

            cboTrangThai = new JComboBox<>(TRANG_THAI_KHACH);
            cboTrangThai.setPreferredSize(new Dimension(0, 38));
            cboTrangThai.setFont(UITheme.FONT_BODY);
            if (khachCu == null) {
                cboTrangThai.setSelectedItem("Đang thuê");
                cboTrangThai.setEnabled(false);
            }

            UITheme.addFormRow(form, gbc, 0, "Họ tên *", txtHoTen);
            UITheme.addFormRow(form, gbc, 1, "CCCD *", txtCccd);
            UITheme.addFormRow(form, gbc, 2, "Số điện thoại *", txtSoDienThoai);
            UITheme.addFormRow(form, gbc, 3, "Quê quán", txtQueQuan);
            UITheme.addFormRow(form, gbc, 4, "Ngày vào *", txtNgayVao);
            UITheme.addFormRow(form, gbc, 5, "Ngày hết hạn", txtNgayHetHan);
            UITheme.addFormRow(form, gbc, 6, "Phòng thuê *", cboPhong);
            UITheme.addFormRow(form, gbc, 7, "Trạng thái", cboTrangThai);

            JPanel actions = new JPanel();
            actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
            actions.setOpaque(false);

            JButton btnHuy = new JButton("Hủy");
            btnHuy.setPreferredSize(new Dimension(96, 38));
            UITheme.styleSecondaryButton(btnHuy);
            btnHuy.addActionListener(e -> dispose());

            JButton btnLuu = new JButton(khachCu == null ? "Thêm mới" : "Lưu thay đổi");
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

        private void dienDuLieu(KhachThue k, List<Phong> dsPhong) {
            txtHoTen.setText(k.getHoTen());
            txtCccd.setText(k.getCccd());
            txtSoDienThoai.setText(k.getSoDienThoai());
            txtQueQuan.setText(k.getQueQuan() != null ? k.getQueQuan() : "");
            if (k.getNgayVao() != null) {
                txtNgayVao.setText(dateFormat.format(k.getNgayVao()));
            }
            if (k.getNgayHetHan() != null) {
                txtNgayHetHan.setText(dateFormat.format(k.getNgayHetHan()));
            }
            for (Phong p : dsPhong) {
                if (p.getMaPhong().equals(k.getMaPhong())) {
                    cboPhong.setSelectedItem(p);
                    break;
                }
            }
            cboTrangThai.setSelectedItem(k.getTrangThai());
        }

        /**
         * Kiểm tra họ tên, CCCD, SĐT, ngày vào và lưu xuống CSDL Oracle.
         */
        private void luuThongTin() {
            String hoTen = txtHoTen.getText().trim();
            String cccd = txtCccd.getText().trim();
            String sdt = txtSoDienThoai.getText().trim();
            String queQuan = txtQueQuan.getText().trim();
            String ngayVaoStr = txtNgayVao.getText().trim();
            String ngayHetHanStr = txtNgayHetHan.getText().trim();
            Phong phongChon = (Phong) cboPhong.getSelectedItem();
            String trangThai = cboTrangThai.getSelectedItem() != null
                    ? cboTrangThai.getSelectedItem().toString()
                    : "Đang thuê";

            if (hoTen.isEmpty()) {
                hienLoi("Họ tên khách thuê không được để trống.", txtHoTen);
                return;
            }
            if (!cccd.matches("^(\\d{9}|\\d{12})$")) {
                hienLoi("CCCD không hợp lệ (cần đúng 12 chữ số, hoặc 9 chữ số CMND).", txtCccd);
                return;
            }
            if (!sdt.matches("^0\\d{9,10}$")) {
                hienLoi("Số điện thoại không hợp lệ (phải bắt đầu bằng số 0 và gồm 10-11 chữ số).", txtSoDienThoai);
                return;
            }

            Date ngayVao = parseNgayHopLe(ngayVaoStr, "Ngày vào", txtNgayVao);
            if (ngayVao == null) {
                return;
            }

            Date ngayHetHan = null;
            if (!ngayHetHanStr.isEmpty()) {
                ngayHetHan = parseNgayHopLe(ngayHetHanStr, "Ngày hết hạn", txtNgayHetHan);
                if (ngayHetHan == null) {
                    return;
                }
            }

            // Nếu Admin gia hạn/sửa ngày hết hạn của hợp đồng đang ở trạng thái Hết hạn lên >= hôm nay, tự khôi phục Đang thuê
            if (khachCu != null
                    && "Hết hạn".equals(khachCu.getTrangThai())
                    && "Hết hạn".equals(trangThai)
                    && ngayHetHan != null
                    && !ngayHetHan.toLocalDate().isBefore(LocalDate.now())) {
                trangThai = "Đang thuê";
            }

            if (phongChon == null) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn phòng cho khách thuê.",
                        "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }

            KhachThue khach = new KhachThue(
                    khachCu != null ? khachCu.getMaKhach() : 0,
                    hoTen, cccd, sdt, queQuan, ngayVao, ngayHetHan,
                    phongChon.getMaPhong(), trangThai,
                    khachCu != null ? khachCu.getMaNd() : null
            );

            try {
                if (khachCu == null) {
                    khachThueDAO.insert(khach);
                } else {
                    khachThueDAO.update(khach);
                }
                saved = true;
                dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Lỗi lưu khách thuê", JOptionPane.ERROR_MESSAGE);
            }
        }

        private Date parseNgayHopLe(String value, String label, JTextField focusField) {
            if (!value.matches("^\\d{1,2}/\\d{1,2}/\\d{4}$")) {
                hienLoi(label + " phải nhập đủ 4 chữ số năm theo định dạng dd/MM/yyyy (ví dụ: 11/12/2026).", focusField);
                return null;
            }
            try {
                java.util.Date parsed = dateFormat.parse(value);
                Date sqlDate = new Date(parsed.getTime());
                int year = sqlDate.toLocalDate().getYear();
                if (year < 1900 || year > 2100) {
                    hienLoi("Năm của " + label.toLowerCase() + " không hợp lệ (cần từ 1900 đến 2100).", focusField);
                    return null;
                }
                return sqlDate;
            } catch (ParseException ex) {
                hienLoi(label + " không đúng định dạng dd/MM/yyyy (ví dụ: 11/12/2026).", focusField);
                return null;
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
