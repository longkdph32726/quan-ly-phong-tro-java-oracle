package com.utc.phongtro.ui;

import com.utc.phongtro.dao.HoaDonDAO;
import com.utc.phongtro.model.HoaDon;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Màn hình Tổng quan – Thống kê với 4 KPI Cards, biểu đồ doanh thu 12 tháng và bảng công nợ.
 */
public class TongQuanPanel extends JPanel {

    private static final Map<String, Color[]> UNPAID_STATUS_COLORS = Map.of(
            "Chưa thanh toán", new Color[]{UITheme.WARNING_SOFT, UITheme.WARNING_TEXT}
    );

    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();
    private final NumberFormat currencyFormat = NumberFormat.getInstance(Locale.US);

    private KpiCard cardTongPhong;
    private KpiCard cardKhachThue;
    private KpiCard cardDoanhThu;
    private KpiCard cardChuaThanhToan;

    private JComboBox<Integer> cboNam;
    private DoanhThuBarChartPanel chartPanel;
    private JTable tblChuaThanhToan;
    private DefaultTableModel unpaidModel;
    private JLabel lblBadgeNo;
    private boolean dangCapNhatNam = false;

    public TongQuanPanel() {
        khoiTaoGiaoDien();
        taiDuLieu();
    }

    /**
     * Khởi tạo bố cục 2 tầng: 4 thẻ KPI ở trên, biểu đồ (60%) và bảng chưa thanh toán (40%) ở dưới.
     */
    private void khoiTaoGiaoDien() {
        setLayout(new BorderLayout(0, 18));
        setOpaque(false);

        add(taoHangKpi(), BorderLayout.NORTH);
        add(taoPhanDuoi(), BorderLayout.CENTER);
    }

    /**
     * Tạo hàng trên cùng gồm 4 thẻ thống kê KPI có thanh nhấn màu bên trái.
     */
    private JPanel taoHangKpi() {
        JPanel row = new JPanel(new GridLayout(1, 4, 16, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(0, 126));

        cardTongPhong = new KpiCard("TỔNG SỐ PHÒNG", UITheme.PRIMARY, UITheme.TEXT_PRIMARY);
        cardKhachThue = new KpiCard("KHÁCH ĐANG THUÊ", UITheme.SUCCESS_TEXT, UITheme.SUCCESS_TEXT);
        cardDoanhThu = new KpiCard("DOANH THU ĐÃ THU", new Color(0x0284C7), UITheme.PRIMARY);
        cardChuaThanhToan = new KpiCard("CHƯA THANH TOÁN", UITheme.DANGER, UITheme.DANGER_DARK);

        row.add(cardTongPhong);
        row.add(cardKhachThue);
        row.add(cardDoanhThu);
        row.add(cardChuaThanhToan);
        return row;
    }

    /**
     * Tạo phần dưới chia tỷ lệ 60% biểu đồ doanh thu (trái) và 40% danh sách chưa thanh toán (phải).
     */
    private JPanel taoPhanDuoi() {
        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.56;
        gbc.insets = new Insets(0, 0, 0, 16);
        bottom.add(taoKhungBieuDo(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.44;
        gbc.insets = new Insets(0, 0, 0, 0);
        bottom.add(taoKhungChuaThanhToan(), gbc);

        return bottom;
    }

    /**
     * Tạo khung biểu đồ cột doanh thu 12 tháng kèm ComboBox chọn năm ở góc phải.
     */
    private JPanel taoKhungBieuDo() {
        JPanel card = UITheme.createCardPanel(new Insets(18, 20, 16, 20));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel lblTitle = new JLabel("Biểu đồ doanh thu 12 tháng");
        lblTitle.setFont(UITheme.FONT_TITLE_MD);
        lblTitle.setForeground(UITheme.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Tổng tiền các hóa đơn đã thanh toán theo từng tháng");
        lblSub.setFont(UITheme.FONT_SMALL);
        lblSub.setForeground(UITheme.TEXT_MUTED);

        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(lblSub);

        JPanel yearBox = new JPanel();
        yearBox.setLayout(new BoxLayout(yearBox, BoxLayout.X_AXIS));
        yearBox.setOpaque(false);

        JLabel lblNam = new JLabel("Năm: ");
        lblNam.setFont(UITheme.FONT_LABEL);
        lblNam.setForeground(UITheme.TEXT_SECONDARY);

        cboNam = new JComboBox<>(new Integer[]{LocalDate.now().getYear()});
        cboNam.setPreferredSize(new Dimension(96, 34));
        cboNam.setMaximumSize(new Dimension(96, 34));
        cboNam.setFont(UITheme.FONT_BODY_BOLD);
        cboNam.addActionListener(e -> {
            if (!dangCapNhatNam) {
                taiDuLieuTheoNam();
            }
        });

        yearBox.add(lblNam);
        yearBox.add(cboNam);

        header.add(titleBox, BorderLayout.WEST);
        header.add(yearBox, BorderLayout.EAST);

        chartPanel = new DoanhThuBarChartPanel();

        card.add(header, BorderLayout.NORTH);
        card.add(chartPanel, BorderLayout.CENTER);
        return card;
    }

    /**
     * Tạo khung bảng gọn bên phải liệt kê các hóa đơn Chưa thanh toán.
     */
    private JPanel taoKhungChuaThanhToan() {
        JPanel card = UITheme.createCardPanel(new Insets(18, 18, 16, 18));

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JLabel lblTitle = new JLabel("Hóa đơn chưa thanh toán");
        lblTitle.setFont(UITheme.FONT_TITLE_MD);
        lblTitle.setForeground(UITheme.TEXT_PRIMARY);

        lblBadgeNo = UITheme.createBadge("0 hóa đơn", UITheme.WARNING_SOFT, UITheme.WARNING_TEXT);

        header.add(lblTitle, BorderLayout.WEST);
        header.add(lblBadgeNo, BorderLayout.EAST);

        String[] columns = {"Phòng", "Kỳ", "Số tiền", "Trạng thái"};
        unpaidModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblChuaThanhToan = new JTable(unpaidModel);
        UITheme.styleTable(tblChuaThanhToan);
        tblChuaThanhToan.setRowHeight(40);

        TableColumnModel colModel = tblChuaThanhToan.getColumnModel();
        colModel.getColumn(0).setPreferredWidth(54);
        colModel.getColumn(1).setPreferredWidth(76);
        colModel.getColumn(2).setPreferredWidth(116);
        colModel.getColumn(3).setPreferredWidth(132);

        colModel.getColumn(0).setCellRenderer(taoRendererGon(SwingConstants.CENTER));
        colModel.getColumn(1).setCellRenderer(taoRendererGon(SwingConstants.CENTER));
        colModel.getColumn(2).setCellRenderer(taoRendererGon(SwingConstants.RIGHT));
        colModel.getColumn(3).setCellRenderer(UITheme.createStatusBadgeRenderer(UNPAID_STATUS_COLORS));

        JScrollPane scrollPane = new JScrollPane(tblChuaThanhToan);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UITheme.CARD_BG);

        card.add(header, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private javax.swing.table.TableCellRenderer taoRendererGon(int alignment) {
        javax.swing.table.DefaultTableCellRenderer renderer = new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                                                                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                return this;
            }
        };
        renderer.setHorizontalAlignment(alignment);
        return renderer;
    }

    /**
     * Tải toàn bộ số liệu thống kê, biểu đồ và danh sách hóa đơn chưa thanh toán từ Oracle.
     */
    public void taiDuLieu() {
        capNhatDanhSachNam();
        taiDuLieuTheoNam();
    }

    private void capNhatDanhSachNam() {
        dangCapNhatNam = true;
        try {
            Integer namCu = (Integer) cboNam.getSelectedItem();
            Set<Integer> namSet = new LinkedHashSet<>();
            namSet.add(LocalDate.now().getYear());
            namSet.addAll(hoaDonDAO.getDanhSachNam());

            cboNam.removeAllItems();
            for (Integer nam : namSet) {
                cboNam.addItem(nam);
            }
            if (namCu != null && namSet.contains(namCu)) {
                cboNam.setSelectedItem(namCu);
            } else if (!namSet.isEmpty()) {
                cboNam.setSelectedIndex(0);
            }
        } catch (SQLException ignored) {
            // Giữ năm hiện tại nếu truy vấn danh sách năm gặp sự cố
        } finally {
            dangCapNhatNam = false;
        }
    }

    private void taiDuLieuTheoNam() {
        int nam = cboNam.getSelectedItem() != null
                ? (Integer) cboNam.getSelectedItem()
                : LocalDate.now().getYear();

        try {
            HoaDonDAO.ThongKeTongQuan tk = hoaDonDAO.getThongKeTongQuan();
            long doanhThuNam = hoaDonDAO.getTongDoanhThuDaThanhToan(nam);
            long chuaThanhToanNam = hoaDonDAO.getTongTienChuaThanhToan(nam);
            long[] doanhThuThang = hoaDonDAO.getDoanhThuTheoThang(nam);
            List<HoaDon> dsChuaThanhToan = hoaDonDAO.getHoaDonChuaThanhToan();

            cardTongPhong.setValue(
                    String.valueOf(tk.getTongPhong()),
                    "Đã thuê: " + tk.getPhongDaThue()
                    + " • Trống: " + tk.getPhongTrong()
                    + " • Sửa: " + tk.getPhongDangSua()
            );
            cardKhachThue.setValue(
                    String.valueOf(tk.getKhachDangThue()),
                    "Khách hàng đang thuê phòng"
            );
            cardDoanhThu.setValue(
                    currencyFormat.format(doanhThuNam) + " VNĐ",
                    "Tổng thu đã thanh toán năm " + nam
            );
            cardChuaThanhToan.setValue(
                    currencyFormat.format(chuaThanhToanNam) + " VNĐ",
                    "Năm " + nam + " • Hiện còn " + dsChuaThanhToan.size() + " HĐ nợ"
            );

            chartPanel.setData(nam, doanhThuThang);

            unpaidModel.setRowCount(0);
            for (HoaDon hd : dsChuaThanhToan) {
                unpaidModel.addRow(new Object[]{
                        hd.getMaPhong(),
                        String.format("%02d/%d", hd.getThang(), hd.getNam()),
                        currencyFormat.format(hd.getTongTien()) + " VNĐ",
                        hd.getTrangThai()
                });
            }
            lblBadgeNo.setText(dsChuaThanhToan.size() + " hóa đơn");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải dữ liệu thống kê tổng quan:\n" + ex.getMessage(),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Thẻ KPI nền trắng bo góc với dải màu nhấn bo tròn ở cạnh trái.
     */
    private static class KpiCard extends JPanel {

        private final Color accentColor;
        private final JLabel lblValue;
        private final JLabel lblSub;

        KpiCard(String title, Color accentColor, Color valueColor) {
            this.accentColor = accentColor;
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 18));

            JPanel content = new JPanel();
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            content.setOpaque(false);

            JLabel lblTitle = new JLabel(title);
            lblTitle.setFont(UITheme.FONT_BADGE);
            lblTitle.setForeground(UITheme.TEXT_MUTED);

            lblValue = new JLabel("0");
            lblValue.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 22));
            lblValue.setForeground(valueColor);

            lblSub = new JLabel(" ");
            lblSub.setFont(UITheme.FONT_SMALL);
            lblSub.setForeground(UITheme.TEXT_SECONDARY);

            content.add(lblTitle);
            content.add(Box.createVerticalStrut(10));
            content.add(lblValue);
            content.add(Box.createVerticalGlue());
            content.add(lblSub);

            add(content, BorderLayout.CENTER);
        }

        void setValue(String valueText, String subText) {
            lblValue.setText(valueText);
            lblSub.setText(subText);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            Shape cardShape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 16f, 16f);

            g2.setColor(UITheme.CARD_BG);
            g2.fill(cardShape);

            // Cắt theo khung bo góc để dải màu nhấn bên trái không bị vuông góc thừa
            Shape oldClip = g2.getClip();
            g2.setClip(cardShape);
            g2.setColor(accentColor);
            g2.fillRect(0, 0, 5, h);
            g2.setClip(oldClip);

            g2.setColor(UITheme.BORDER_LIGHT);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(cardShape);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Biểu đồ cột doanh thu 12 tháng vẽ bằng Graphics2D (anti-aliasing, bo góc đầu cột, hover tooltip).
     */
    private class DoanhThuBarChartPanel extends JPanel {

        private long[] values = new long[12];
        private int selectedYear = LocalDate.now().getYear();
        private final Rectangle[] barBounds = new Rectangle[12];
        private int hoveredIndex = -1;

        DoanhThuBarChartPanel() {
            setOpaque(false);
            setToolTipText("");

            addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int newHover = -1;
                    for (int i = 0; i < 12; i++) {
                        if (barBounds[i] != null && barBounds[i].contains(e.getPoint())) {
                            newHover = i;
                            break;
                        }
                    }
                    if (newHover != hoveredIndex) {
                        hoveredIndex = newHover;
                        if (hoveredIndex >= 0) {
                            setToolTipText("Tháng " + (hoveredIndex + 1) + "/" + selectedYear
                                    + ": " + currencyFormat.format(values[hoveredIndex]) + " VNĐ");
                        } else {
                            setToolTipText(null);
                        }
                        repaint();
                    }
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent e) {
                    if (hoveredIndex != -1) {
                        hoveredIndex = -1;
                        setToolTipText(null);
                        repaint();
                    }
                }
            });
        }

        void setData(int year, long[] monthlyRevenue) {
            this.selectedYear = year;
            this.values = monthlyRevenue != null && monthlyRevenue.length == 12
                    ? monthlyRevenue.clone()
                    : new long[12];
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int padLeft = 64;
            int padRight = 18;
            int padTop = 26;
            int padBottom = 34;

            int plotW = Math.max(100, width - padLeft - padRight);
            int plotH = Math.max(80, height - padTop - padBottom);

            long maxRaw = 0;
            for (long v : values) {
                if (v > maxRaw) {
                    maxRaw = v;
                }
            }
            long maxAxis = tinhTranTrucY(maxRaw);

            // Vẽ 5 đường lưới ngang và nhãn trục Y
            int ticks = 4;
            g2.setFont(UITheme.FONT_SMALL);
            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i <= ticks; i++) {
                int y = padTop + plotH - (int) Math.round((double) i / ticks * plotH);
                long tickVal = Math.round((double) i / ticks * maxAxis);

                g2.setColor(i == 0 ? UITheme.BORDER_LIGHT : new Color(0xEEF2F7));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(padLeft, y, padLeft + plotW, y);

                String yLabel = dinhDangNganGon(tickVal);
                int labelW = fm.stringWidth(yLabel);
                g2.setColor(UITheme.TEXT_MUTED);
                g2.drawString(yLabel, padLeft - labelW - 10, y + fm.getAscent() / 2 - 1);
            }

            // Vẽ 12 cột tháng
            double slotW = (double) plotW / 12.0;
            int barW = Math.max(14, Math.min(34, (int) Math.round(slotW * 0.56)));

            for (int i = 0; i < 12; i++) {
                int centerX = (int) Math.round(padLeft + slotW * (i + 0.5));
                int barX = centerX - barW / 2;
                long val = values[i];

                int barH = val > 0 ? Math.max(6, (int) Math.round((double) val / maxAxis * plotH)) : 0;
                int barY = padTop + plotH - barH;
                barBounds[i] = new Rectangle(barX - 4, padTop, barW + 8, plotH);

                if (barH > 0) {
                    int arc = Math.min(10, barH);
                    Shape barClip = new RoundRectangle2D.Float(barX, barY, barW, barH + arc, arc, arc);
                    Shape prevClip = g2.getClip();
                    g2.clipRect(barX, barY, barW, barH);
                    if (i == hoveredIndex) {
                        g2.setColor(UITheme.PRIMARY_DARK);
                    } else {
                        g2.setPaint(new GradientPaint(
                                barX, barY, new Color(0x3B82F6),
                                barX, barY + barH, UITheme.PRIMARY
                        ));
                    }
                    g2.fill(barClip);
                    g2.setClip(prevClip);

                    // Giá trị gọn phía trên cột có doanh thu
                    String valLabel = dinhDangNganGon(val);
                    int vw = fm.stringWidth(valLabel);
                    g2.setColor(i == hoveredIndex ? UITheme.PRIMARY_DARK : UITheme.TEXT_SECONDARY);
                    g2.drawString(valLabel, centerX - vw / 2, Math.max(14, barY - 6));
                } else {
                    // Cột trống mờ giúp nhận biết 12 tháng
                    g2.setColor(i == hoveredIndex ? UITheme.BORDER_LIGHT : new Color(0xF1F5F9));
                    g2.fillRoundRect(barX, padTop + plotH - 4, barW, 4, 4, 4);
                }

                // Nhãn tháng T1 .. T12
                String monthLabel = "T" + (i + 1);
                int mw = fm.stringWidth(monthLabel);
                g2.setColor(i == hoveredIndex ? UITheme.TEXT_PRIMARY : UITheme.TEXT_MUTED);
                g2.drawString(monthLabel, centerX - mw / 2, padTop + plotH + 20);
            }

            if (maxRaw == 0) {
                String emptyText = "Chưa có doanh thu đã thanh toán trong năm " + selectedYear;
                int ew = fm.stringWidth(emptyText);
                g2.setColor(UITheme.TEXT_MUTED);
                g2.drawString(emptyText, padLeft + (plotW - ew) / 2, padTop + plotH / 2);
            }

            g2.dispose();
        }

        private long tinhTranTrucY(long maxVal) {
            if (maxVal <= 0) {
                return 4_000_000L;
            }
            long padded = (long) Math.ceil(maxVal * 1.15);
            long step = 1_000_000L;
            if (padded <= 1_000_000L) {
                step = 200_000L;
            } else if (padded <= 10_000_000L) {
                step = 1_000_000L;
            } else {
                step = 5_000_000L;
            }
            return ((padded + step - 1) / step) * step;
        }

        private String dinhDangNganGon(long value) {
            if (value == 0) {
                return "0";
            }
            if (value >= 1_000_000L) {
                double m = value / 1_000_000.0;
                if (Math.abs(m - Math.round(m)) < 0.05) {
                    return Math.round(m) + "tr";
                }
                return String.format(Locale.US, "%.1ftr", m);
            }
            if (value >= 1_000L) {
                return (value / 1_000L) + "k";
            }
            return String.valueOf(value);
        }
    }
}
