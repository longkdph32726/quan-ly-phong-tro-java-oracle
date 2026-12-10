package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatLineBorder;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Map;

/**
 * Bộ màu sắc, font chữ và hàm tạo thành phần giao diện dùng chung theo phong cách Modern SaaS.
 */
public final class UITheme {

    // Font chữ chính
    public static final String FONT_FAMILY = "Segoe UI";
    public static final Font FONT_TITLE_XL = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_TITLE_LG = new Font(FONT_FAMILY, Font.BOLD, 20);
    public static final Font FONT_TITLE_MD = new Font(FONT_FAMILY, Font.BOLD, 18);
    public static final Font FONT_SUBTITLE = new Font(FONT_FAMILY, Font.PLAIN, 14);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 14);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_LABEL = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_BADGE = new Font(FONT_FAMILY, Font.BOLD, 12);

    // Bo góc & thanh cuộn toàn cục
    public static final int ARC_DEFAULT = 10;
    public static final int ARC_CARD = 16;
    public static final int SCROLLBAR_WIDTH = 8;
    public static final int SCROLLBAR_ARC = 999;

    // Bảng màu giao diện
    public static final Color SIDEBAR_BG = new Color(0x1E293B);
    public static final Color SIDEBAR_HOVER = new Color(0x334155);
    public static final Color SIDEBAR_PRESSED = new Color(0x475569);
    public static final Color SIDEBAR_TEXT = new Color(0xCBD5E1);
    public static final Color SIDEBAR_MUTED = new Color(0x94A3B8);

    public static final Color CANVAS_BG = new Color(0xF1F5F9);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER_LIGHT = new Color(0xE2E8F0);

    public static final Color PRIMARY = new Color(0x2563EB);
    public static final Color PRIMARY_DARK = new Color(0x1D4ED8);
    public static final Color PRIMARY_PRESSED = new Color(0x1E40AF);
    public static final Color PRIMARY_SOFT = new Color(0xDBEAFE);

    public static final Color DANGER = new Color(0xEF4444);
    public static final Color DANGER_DARK = new Color(0xDC2626);
    public static final Color DANGER_PRESSED = new Color(0xB91C1C);
    public static final Color DANGER_SOFT = new Color(0xFEE2E2);
    public static final Color DANGER_HOVER_SOFT = new Color(0xFECACA);

    public static final Color WARNING_TEXT = new Color(0xC2410C);
    public static final Color WARNING_SOFT = new Color(0xFFEDD5);
    public static final Color WARNING_HOVER_SOFT = new Color(0xFED7AA);

    public static final Color SUCCESS_TEXT = new Color(0x15803D);
    public static final Color SUCCESS_SOFT = new Color(0xDCFCE7);
    public static final Color SUCCESS_HOVER_SOFT = new Color(0xBBF7D0);

    public static final Color TABLE_HEADER_BG = new Color(0xF8FAFC);
    public static final Color TABLE_SELECTION_BG = new Color(0xEFF6FF);

    public static final Color TEXT_PRIMARY = new Color(0x0F172A);
    public static final Color TEXT_SECONDARY = new Color(0x475569);
    public static final Color TEXT_MUTED = new Color(0x64748B);

    public static final String STYLE_SIDEBAR_NORMAL =
            "arc: 10; borderWidth: 0; focusWidth: 0; background: " + toHex(SIDEBAR_BG)
            + "; foreground: " + toHex(SIDEBAR_TEXT)
            + "; hoverBackground: " + toHex(SIDEBAR_HOVER)
            + "; hoverForeground: #FFFFFF"
            + "; pressedBackground: " + toHex(SIDEBAR_PRESSED);

    public static final String STYLE_SIDEBAR_ACTIVE =
            "arc: 10; borderWidth: 0; focusWidth: 0; background: " + toHex(PRIMARY)
            + "; foreground: #FFFFFF"
            + "; hoverBackground: " + toHex(PRIMARY_DARK)
            + "; pressedBackground: " + toHex(PRIMARY_PRESSED);

    public static final String STYLE_SIDEBAR_LOGOUT =
            "arc: 10; borderWidth: 0; focusWidth: 0; background: " + toHex(DANGER)
            + "; foreground: #FFFFFF"
            + "; hoverBackground: " + toHex(DANGER_DARK)
            + "; pressedBackground: " + toHex(DANGER_PRESSED);

    private UITheme() {
    }

    /**
     * Tạo khung card màu trắng bo góc có viền mảnh dùng chung cho các màn hình.
     */
    public static JPanel createCardPanel(Insets padding) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBorder(new FlatLineBorder(padding, BORDER_LIGHT, 1f, ARC_CARD));
        card.putClientProperty(FlatClientProperties.STYLE,
                "arc: " + ARC_CARD + "; background: " + toHex(CARD_BG));
        return card;
    }

    /**
     * Áp dụng style nút chính màu xanh dương và con trỏ chuột bàn tay.
     */
    public static void stylePrimaryButton(JButton button) {
        button.setFont(FONT_BODY_BOLD);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFocusPainted(false);
        button.putClientProperty(FlatClientProperties.STYLE,
                "borderWidth: 0; focusWidth: 0; background: " + toHex(PRIMARY)
                + "; foreground: #FFFFFF; hoverBackground: " + toHex(PRIMARY_DARK)
                + "; pressedBackground: " + toHex(PRIMARY_PRESSED)
                + "; default.borderWidth: 0; default.background: " + toHex(PRIMARY)
                + "; default.foreground: #FFFFFF; default.focusedBackground: " + toHex(PRIMARY)
                + "; default.hoverBackground: " + toHex(PRIMARY_DARK)
                + "; default.pressedBackground: " + toHex(PRIMARY_PRESSED));
    }

    /**
     * Áp dụng style nút phụ viền mảnh màu trung tính.
     */
    public static void styleSecondaryButton(JButton button) {
        button.setFont(FONT_BODY_BOLD);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFocusPainted(false);
        button.putClientProperty(FlatClientProperties.STYLE,
                "borderWidth: 1; focusWidth: 0; borderColor: " + toHex(BORDER_LIGHT)
                + "; background: #FFFFFF; foreground: " + toHex(TEXT_PRIMARY)
                + "; hoverBackground: " + toHex(CANVAS_BG)
                + "; pressedBackground: " + toHex(BORDER_LIGHT));
    }

    /**
     * Áp dụng style nút xóa / cảnh báo đỏ dịu.
     */
    public static void styleDangerButton(JButton button) {
        button.setFont(FONT_BODY_BOLD);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFocusPainted(false);
        button.putClientProperty(FlatClientProperties.STYLE,
                "borderWidth: 0; focusWidth: 0; background: " + toHex(DANGER_SOFT)
                + "; foreground: " + toHex(DANGER_DARK)
                + "; hoverBackground: " + toHex(DANGER_HOVER_SOFT)
                + "; pressedBackground: " + toHex(DANGER_HOVER_SOFT));
    }

    /**
     * Áp dụng style nút thao tác nổi bật màu cam dịu (ví dụ: Trả phòng).
     */
    public static void styleWarningButton(JButton button) {
        button.setFont(FONT_BODY_BOLD);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFocusPainted(false);
        button.putClientProperty(FlatClientProperties.STYLE,
                "borderWidth: 0; focusWidth: 0; background: " + toHex(WARNING_SOFT)
                + "; foreground: " + toHex(WARNING_TEXT)
                + "; hoverBackground: " + toHex(WARNING_HOVER_SOFT)
                + "; pressedBackground: " + toHex(WARNING_HOVER_SOFT));
    }

    /**
     * Áp dụng style nút xác nhận màu xanh lá dịu (ví dụ: Xác nhận thanh toán).
     */
    public static void styleSuccessButton(JButton button) {
        button.setFont(FONT_BODY_BOLD);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFocusPainted(false);
        button.putClientProperty(FlatClientProperties.STYLE,
                "borderWidth: 0; focusWidth: 0; background: " + toHex(SUCCESS_SOFT)
                + "; foreground: " + toHex(SUCCESS_TEXT)
                + "; hoverBackground: " + toHex(SUCCESS_HOVER_SOFT)
                + "; pressedBackground: " + toHex(SUCCESS_HOVER_SOFT));
    }

    /**
     * Định dạng chuẩn Modern SaaS cho JTable dùng chung trong các panel.
     */
    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(CARD_BG);
        table.setRowHeight(44);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER_LIGHT);
        table.setSelectionBackground(TABLE_SELECTION_BG);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_LABEL);
        header.setBackground(TABLE_HEADER_BG);
        header.setForeground(TEXT_SECONDARY);
        header.setReorderingAllowed(false);
        header.putClientProperty(FlatClientProperties.STYLE,
                "height: 42; separatorColor: " + toHex(BORDER_LIGHT)
                + "; bottomSeparatorColor: " + toHex(BORDER_LIGHT));
    }

    /**
     * Tạo renderer căn lề trái/phải/giữa với khoảng đệm thoáng cho ô bảng.
     */
    public static TableCellRenderer createAlignedRenderer(int horizontalAlignment) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return this;
            }
        };
        renderer.setHorizontalAlignment(horizontalAlignment);
        return renderer;
    }

    /**
     * Tạo renderer hiển thị cột trạng thái dạng badge bo tròn dịu mắt.
     */
    public static TableCellRenderer createStatusBadgeRenderer(Map<String, Color[]> statusColors) {
        return (table, value, isSelected, hasFocus, row, column) -> {
            JPanel wrapper = new JPanel(new GridBagLayout());
            wrapper.setOpaque(true);
            wrapper.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            wrapper.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_LIGHT));

            String text = value != null ? value.toString() : "";
            Color[] colors = statusColors.getOrDefault(text, new Color[]{CANVAS_BG, TEXT_SECONDARY});
            JLabel badge = createBadge(text, colors[0], colors[1]);
            wrapper.add(badge);
            return wrapper;
        };
    }

    /**
     * Tạo nhãn badge bo tròn hiển thị vai trò hoặc trạng thái.
     */
    public static JLabel createBadge(String text, Color bgColor, Color fgColor) {
        JLabel badge = new JLabel(text, SwingConstants.CENTER);
        badge.setFont(FONT_BADGE);
        badge.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        badge.putClientProperty(FlatClientProperties.STYLE,
                "arc: 999; background: " + toHex(bgColor) + "; foreground: " + toHex(fgColor));
        return badge;
    }

    /**
     * Tạo ô nhập liệu chuẩn cao 38px có placeholder dùng trong các form dialog.
     */
    public static JTextField createFormInput(String placeholder) {
        JTextField field = new JTextField();
        field.setPreferredSize(new Dimension(0, 38));
        field.setFont(FONT_BODY);
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        return field;
    }

    /**
     * Thêm một dòng nhãn + control vào GridBagLayout form.
     */
    public static void addFormRow(JPanel form, GridBagConstraints gbc, int row, String label, Component comp) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0.34;
        gbc.insets = new Insets(6, 0, 6, 12);
        JLabel lbl = new JLabel(label);
        lbl.setFont(FONT_LABEL);
        lbl.setForeground(TEXT_PRIMARY);
        form.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.66;
        gbc.insets = new Insets(6, 0, 6, 0);
        form.add(comp, gbc);
    }

    /**
     * Khởi tạo nút điều hướng chuẩn cho thanh menu dọc bên trái.
     */
    public static JButton createSidebarButton(String text, String flatStyle) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BODY);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setPreferredSize(new Dimension(212, 44));
        btn.setMargin(new Insets(0, 14, 0, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFocusPainted(false);
        btn.putClientProperty(FlatClientProperties.STYLE, flatStyle);
        return btn;
    }

    /**
     * Chuyển đối tượng Color sang chuỗi hex #RRGGBB cho FlatLaf style.
     */
    public static String toHex(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }
}
