package com.utc.phongtro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.utc.phongtro.dao.DatPhongDAO;
import com.utc.phongtro.model.DatPhong;
import com.utc.phongtro.util.VietQRUtil;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Hộp thoại thanh toán chuyển khoản bằng mã VietQR bố cục 2 cột hiện đại.
 */
public class ThanhToanQRDialog extends JDialog {

    private static final String QR_CARD_IMAGE = "QR_IMAGE";
    private static final String QR_CARD_ERROR = "QR_ERROR";
    private static final Color PAGE_BG = UITheme.TABLE_HEADER_BG;
    private static final Color GREEN_PRIMARY = new Color(0x16A34A);
    private static final Color GREEN_HOVER = new Color(0x15803D);
    private static final Color GREEN_PRESSED = new Color(0x166534);
    private static final Color CK_BOX_BG = new Color(0xEFF6FF);
    private static final Color CK_BOX_BORDER = new Color(0x3B82F6);
    private static final Color NOTE_BG = new Color(0xFFFBEB);
    private static final Color NOTE_BORDER = new Color(0xFDE68A);
    private static final Color NOTE_TEXT = new Color(0x92400E);

    private final DatPhong datPhong;
    private final DatPhongDAO datPhongDAO = new DatPhongDAO();
    private final NumberFormat currencyFormat = NumberFormat.getInstance(Locale.US);

    private CardLayout qrStageLayout;
    private JPanel pnlQrStage;
    private JLabel lblQrImage;
    private JLabel lblQrError;
    private JButton btnCopy;
    private JButton btnDaChuyenKhoan;
    private Timer copyResetTimer;
    private boolean dataChanged = false;

    public ThanhToanQRDialog(Frame owner, DatPhong datPhong) {
        super(owner, "Thanh toán VietQR - Đơn #" + datPhong.getMaDat(), true);
        this.datPhong = datPhong;
        khoiTaoGiaoDien();
        taiAnhQRNoiBo();
    }

    /**
     * Khởi tạo bố cục 2 cột (~780x500) trên nền #F8FAFC.
     */
    private void khoiTaoGiaoDien() {
        setSize(780, 500);
        setResizable(false);
        setLocationRelativeTo(getOwner());

        JPanel root = new JPanel(new BorderLayout(18, 0));
        root.setBackground(PAGE_BG);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        root.add(taoCotMaQR(), BorderLayout.WEST);
        root.add(taoCotThongTin(), BorderLayout.CENTER);

        setContentPane(root);
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    /**
     * Cột trái: card trắng bo góc viền mảnh chứa khung QR 260x260 và thông tin tài khoản nhận.
     */
    private JPanel taoCotMaQR() {
        JPanel qrCard = UITheme.createCardPanel(new Insets(18, 18, 18, 18));
        qrCard.setPreferredSize(new Dimension(326, 0));

        JLabel lblScanTitle = new JLabel("Quét mã VietQR để chuyển khoản", SwingConstants.CENTER);
        lblScanTitle.setFont(UITheme.FONT_LABEL);
        lblScanTitle.setForeground(UITheme.TEXT_SECONDARY);

        // Khung cố định 260x260 (+2px viền) hiển thị ảnh QR rõ nét hoặc thông báo lỗi
        qrStageLayout = new CardLayout();
        pnlQrStage = new JPanel(qrStageLayout);
        pnlQrStage.setBackground(PAGE_BG);
        pnlQrStage.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_LIGHT, 1));
        pnlQrStage.setPreferredSize(new Dimension(262, 262));

        lblQrImage = new JLabel("Đang tải mã QR...", SwingConstants.CENTER);
        lblQrImage.setFont(UITheme.FONT_BODY);
        lblQrImage.setForeground(UITheme.TEXT_MUTED);
        lblQrImage.setPreferredSize(new Dimension(260, 260));
        pnlQrStage.add(lblQrImage, QR_CARD_IMAGE);

        JPanel errorStage = new JPanel(new GridBagLayout());
        errorStage.setBackground(PAGE_BG);
        JPanel errorInner = new JPanel();
        errorInner.setLayout(new BoxLayout(errorInner, BoxLayout.Y_AXIS));
        errorInner.setOpaque(false);

        lblQrError = new JLabel(
                "<html><div style='text-align:center; width:195px;'>"
                + "<b>Không tải được mã QR</b><br/><br/>"
                + "Vui lòng kiểm tra kết nối mạng hoặc thử lại."
                + "</div></html>",
                SwingConstants.CENTER
        );
        lblQrError.setFont(UITheme.FONT_SMALL);
        lblQrError.setForeground(UITheme.DANGER_DARK);
        lblQrError.setAlignmentX(CENTER_ALIGNMENT);

        JButton btnTaiLaiQr = new JButton("Thử tải lại QR");
        UITheme.styleSecondaryButton(btnTaiLaiQr);
        btnTaiLaiQr.setMargin(new Insets(0, 14, 0, 14));
        btnTaiLaiQr.setPreferredSize(new Dimension(152, 34));
        btnTaiLaiQr.setMaximumSize(new Dimension(152, 34));
        btnTaiLaiQr.setAlignmentX(CENTER_ALIGNMENT);
        btnTaiLaiQr.addActionListener(e -> taiAnhQRNoiBo());

        errorInner.add(lblQrError);
        errorInner.add(Box.createVerticalStrut(12));
        errorInner.add(btnTaiLaiQr);
        errorStage.add(errorInner);
        pnlQrStage.add(errorStage, QR_CARD_ERROR);

        JPanel stageWrap = new JPanel(new GridBagLayout());
        stageWrap.setOpaque(false);
        stageWrap.add(pnlQrStage);

        JPanel bankBox = new JPanel(new BorderLayout(0, 3));
        bankBox.setOpaque(false);

        JLabel lblBankInfo = new JLabel(
                "MB BANK • " + VietQRUtil.ACCOUNT_NO + " • " + VietQRUtil.ACCOUNT_NAME,
                SwingConstants.CENTER
        );
        lblBankInfo.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 11));
        lblBankInfo.setForeground(UITheme.TEXT_PRIMARY);

        JLabel lblBankSub = new JLabel("Quét mã và nhập đúng số tiền, nội dung bên phải", SwingConstants.CENTER);
        lblBankSub.setFont(UITheme.FONT_SMALL);
        lblBankSub.setForeground(UITheme.TEXT_MUTED);

        bankBox.add(lblBankInfo, BorderLayout.NORTH);
        bankBox.add(lblBankSub, BorderLayout.SOUTH);

        qrCard.add(lblScanTitle, BorderLayout.NORTH);
        qrCard.add(stageWrap, BorderLayout.CENTER);
        qrCard.add(bankBox, BorderLayout.SOUTH);
        return qrCard;
    }

    /**
     * Cột phải: tiêu đề + badge trạng thái, số tiền lớn, khung nội dung CK nổi bật, hộp lưu ý và nút xác nhận.
     */
    private JPanel taoCotThongTin() {
        JPanel infoCard = UITheme.createCardPanel(new Insets(20, 22, 18, 22));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        // 1. Tiêu đề "Chuyển khoản giữ phòng" + badge trạng thái màu cam
        JPanel headerRow = new JPanel(new BorderLayout(10, 0));
        headerRow.setOpaque(false);
        headerRow.setAlignmentX(LEFT_ALIGNMENT);
        headerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JLabel lblTitle = new JLabel("Chuyển khoản giữ phòng");
        lblTitle.setFont(UITheme.FONT_TITLE_MD);
        lblTitle.setForeground(UITheme.TEXT_PRIMARY);

        JLabel lblTrangThaiBadge = taoBadgeTrangThai();
        headerRow.add(lblTitle, BorderLayout.WEST);
        headerRow.add(lblTrangThaiBadge, BorderLayout.EAST);

        String tenPhong = datPhong.getTenPhong() != null && !datPhong.getTenPhong().isBlank()
                ? datPhong.getTenPhong() + " (" + datPhong.getMaPhong() + ")"
                : datPhong.getMaPhong();
        JLabel lblSub = new JLabel("Đơn #" + datPhong.getMaDat() + "  •  " + tenPhong);
        lblSub.setFont(UITheme.FONT_SMALL);
        lblSub.setForeground(UITheme.TEXT_MUTED);
        lblSub.setAlignmentX(LEFT_ALIGNMENT);

        content.add(headerRow);
        content.add(Box.createVerticalStrut(4));
        content.add(lblSub);
        content.add(Box.createVerticalStrut(16));

        // 2. Số tiền cần chuyển cỡ lớn màu #2563EB
        JPanel amountBox = new JPanel();
        amountBox.setLayout(new BoxLayout(amountBox, BoxLayout.Y_AXIS));
        amountBox.setOpaque(false);
        amountBox.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblAmountCaption = new JLabel("Số tiền cần chuyển");
        lblAmountCaption.setFont(UITheme.FONT_LABEL);
        lblAmountCaption.setForeground(UITheme.TEXT_MUTED);

        JLabel lblAmountValue = new JLabel(currencyFormat.format(datPhong.getSoTien()) + " đ");
        lblAmountValue.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 28));
        lblAmountValue.setForeground(UITheme.PRIMARY);

        amountBox.add(lblAmountCaption);
        amountBox.add(Box.createVerticalStrut(2));
        amountBox.add(lblAmountValue);

        content.add(amountBox);
        content.add(Box.createVerticalStrut(16));

        // 3. Ô đóng khung màu xanh nhạt (#EFF6FF, viền nét đứt xanh dương) cho Nội dung chuyển khoản
        content.add(taoHopNoiDungChuyenKhoan());
        content.add(Box.createVerticalStrut(14));

        // 4. Hộp lưu ý nhỏ nhắc chuyển đúng nội dung
        content.add(taoHopLuuY());
        content.add(Box.createVerticalGlue());

        // 5. Hàng nút phía dưới
        infoCard.add(content, BorderLayout.CENTER);
        infoCard.add(taoHangNut(), BorderLayout.SOUTH);
        return infoCard;
    }

    private JLabel taoBadgeTrangThai() {
        String status = datPhong.getTrangThai();
        if ("Chờ chuyển khoản".equals(status) || status == null || status.isBlank()) {
            return UITheme.createBadge("● Chờ thanh toán", UITheme.WARNING_SOFT, UITheme.WARNING_TEXT);
        }
        if ("Chờ admin duyệt".equals(status)) {
            return UITheme.createBadge("● Chờ admin duyệt", UITheme.PRIMARY_SOFT, UITheme.PRIMARY_DARK);
        }
        if ("Thanh toán thành công".equals(status)) {
            return UITheme.createBadge("● Đã thanh toán", UITheme.SUCCESS_SOFT, UITheme.SUCCESS_TEXT);
        }
        return UITheme.createBadge("● " + status, UITheme.DANGER_SOFT, UITheme.DANGER_DARK);
    }

    private JPanel taoHopNoiDungChuyenKhoan() {
        JPanel box = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Shape shape = new RoundRectangle2D.Float(1f, 1f, getWidth() - 2f, getHeight() - 2f, 12f, 12f);
                g2.setColor(CK_BOX_BG);
                g2.fill(shape);

                g2.setColor(CK_BOX_BORDER);
                g2.setStroke(new BasicStroke(
                        1.5f,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND,
                        10f,
                        new float[]{6f, 4f},
                        0f
                ));
                g2.draw(shape);
                g2.dispose();
            }
        };
        box.setOpaque(false);
        box.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 14));
        box.setAlignmentX(LEFT_ALIGNMENT);
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));

        JPanel leftText = new JPanel();
        leftText.setLayout(new BoxLayout(leftText, BoxLayout.Y_AXIS));
        leftText.setOpaque(false);

        JLabel lblCkLabel = new JLabel("NỘI DUNG CHUYỂN KHOẢN");
        lblCkLabel.setFont(UITheme.FONT_BADGE);
        lblCkLabel.setForeground(UITheme.PRIMARY_DARK);

        JLabel lblCkValue = new JLabel(datPhong.getNoiDungCk());
        lblCkValue.setFont(new Font(Font.MONOSPACED, Font.BOLD, 17));
        lblCkValue.setForeground(UITheme.TEXT_PRIMARY);

        leftText.add(lblCkLabel);
        leftText.add(Box.createVerticalStrut(4));
        leftText.add(lblCkValue);

        btnCopy = new JButton("Copy");
        UITheme.styleSecondaryButton(btnCopy);
        btnCopy.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        btnCopy.setMargin(new Insets(0, 12, 0, 12));
        btnCopy.setPreferredSize(new Dimension(112, 36));
        btnCopy.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; borderWidth: 1; focusWidth: 0; borderColor: #93C5FD; "
                + "background: #FFFFFF; foreground: #1D4ED8; "
                + "hoverBackground: #DBEAFE; pressedBackground: #BFDBFE");
        btnCopy.addActionListener(e -> copyNoiDungCk());

        JPanel copyWrap = new JPanel(new GridBagLayout());
        copyWrap.setOpaque(false);
        copyWrap.add(btnCopy);

        box.add(leftText, BorderLayout.CENTER);
        box.add(copyWrap, BorderLayout.EAST);
        return box;
    }

    private JPanel taoHopLuuY() {
        JPanel note = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Shape shape = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 10f, 10f);
                g2.setColor(NOTE_BG);
                g2.fill(shape);
                g2.setColor(NOTE_BORDER);
                g2.draw(shape);
                g2.dispose();
            }
        };
        note.setOpaque(false);
        note.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        note.setAlignmentX(LEFT_ALIGNMENT);
        note.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));

        JLabel lblNote = new JLabel(
                "<html><div style='width:276px;'>"
                + "<b>Lưu ý:</b> Vui lòng chuyển khoản đúng số tiền và nội dung trên, sau đó bấm "
                + "<b>\"Tôi đã chuyển khoản\"</b> để Admin kiểm tra và duyệt phòng."
                + "</div></html>"
        );
        lblNote.setFont(UITheme.FONT_SMALL);
        lblNote.setForeground(NOTE_TEXT);
        note.add(lblNote, BorderLayout.CENTER);
        return note;
    }

    private JPanel taoHangNut() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        JButton btnDong = new JButton("Đóng");
        UITheme.styleSecondaryButton(btnDong);
        btnDong.setPreferredSize(new Dimension(96, 40));
        btnDong.addActionListener(e -> dispose());

        btnDaChuyenKhoan = new JButton("Tôi đã chuyển khoản");
        btnDaChuyenKhoan.setFont(UITheme.FONT_BODY_BOLD);
        btnDaChuyenKhoan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnDaChuyenKhoan.setFocusPainted(false);
        btnDaChuyenKhoan.setMargin(new Insets(0, 18, 0, 18));
        btnDaChuyenKhoan.setPreferredSize(new Dimension(196, 40));
        btnDaChuyenKhoan.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderWidth: 0; focusWidth: 0; background: " + UITheme.toHex(GREEN_PRIMARY)
                + "; foreground: #FFFFFF; hoverBackground: " + UITheme.toHex(GREEN_HOVER)
                + "; pressedBackground: " + UITheme.toHex(GREEN_PRESSED));
        btnDaChuyenKhoan.setEnabled("Chờ chuyển khoản".equals(datPhong.getTrangThai()));
        btnDaChuyenKhoan.addActionListener(e -> xuLyBaoDaChuyenKhoan());

        actions.add(btnDong);
        actions.add(btnDaChuyenKhoan);
        return actions;
    }

    /**
     * Đọc ảnh QR trực tiếp từ classpath (/images/qr_mb.png), scale sắc nét vừa khít khung 260x260.
     */
    private void taiAnhQRNoiBo() {
        try (InputStream is = moLuongAnhQR()) {
            if (is == null) {
                throw new IllegalStateException("Không tìm thấy file ảnh /images/qr_mb.png trong classpath.");
            }
            BufferedImage raw = ImageIO.read(is);
            if (raw == null) {
                throw new IllegalStateException("Không thể giải mã file ảnh /images/qr_mb.png.");
            }
            BufferedImage scaled = scaleImageFit(raw, 260, 260);
            lblQrImage.setText("");
            lblQrImage.setIcon(new ImageIcon(scaled));
            qrStageLayout.show(pnlQrStage, QR_CARD_IMAGE);
            lblQrImage.revalidate();
            lblQrImage.repaint();
            pnlQrStage.revalidate();
            pnlQrStage.repaint();
        } catch (IOException | RuntimeException ex) {
            ex.printStackTrace();
            String detail = ex.getMessage() != null && !ex.getMessage().isBlank()
                    ? ex.getMessage()
                    : ex.getClass().getSimpleName();
            lblQrError.setText("<html><div style='text-align:center; width:195px;'>"
                    + "<b>Không hiển thị được mã QR</b><br/><br/>"
                    + escapeHtml(detail)
                    + "</div></html>");
            qrStageLayout.show(pnlQrStage, QR_CARD_ERROR);
            pnlQrStage.revalidate();
            pnlQrStage.repaint();
        }
    }

    private InputStream moLuongAnhQR() {
        InputStream primary = getClass().getResourceAsStream("/images/qr_mb.png");
        if (primary != null) {
            return primary;
        }
        return getClass().getResourceAsStream("/image/image.png");
    }

    /**
     * Thu phóng ảnh đa bước bằng Graphics2D anti-aliasing để ảnh QR sắc nét và giữ đúng tỉ lệ trong khung maxW x maxH.
     */
    private BufferedImage scaleImageFit(BufferedImage src, int maxW, int maxH) {
        double scale = Math.min((double) maxW / src.getWidth(), (double) maxH / src.getHeight());
        int targetW = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int targetH = Math.max(1, (int) Math.round(src.getHeight() * scale));

        BufferedImage current = src;
        int curW = src.getWidth();
        int curH = src.getHeight();

        // Thu nhỏ từng bước tối đa 50% mỗi lần giúp cạnh mã QR không bị răng cưa khi giảm kích thước nhiều
        while (curW / 2 >= targetW && curH / 2 >= targetH) {
            curW = Math.max(targetW, curW / 2);
            curH = Math.max(targetH, curH / 2);
            BufferedImage step = new BufferedImage(curW, curH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = step.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.drawImage(current, 0, 0, curW, curH, null);
            g2.dispose();
            current = step;
        }

        if (curW == targetW && curH == targetH && current != src) {
            return current;
        }

        BufferedImage output = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = output.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(current, 0, 0, targetW, targetH, null);
        g2.dispose();
        return output;
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Sao chép nội dung chuyển khoản vào Clipboard và đổi nhãn nút thành "Đã copy ✓" trong 2 giây.
     */
    private void copyNoiDungCk() {
        StringSelection selection = new StringSelection(datPhong.getNoiDungCk());
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
        btnCopy.setText("Đã copy ✓");

        if (copyResetTimer != null && copyResetTimer.isRunning()) {
            copyResetTimer.stop();
        }
        copyResetTimer = new Timer(2000, e -> btnCopy.setText("Copy"));
        copyResetTimer.setRepeats(false);
        copyResetTimer.start();
    }

    /**
     * Báo đã chuyển khoản để chuyển đơn sang trạng thái Chờ admin duyệt.
     */
    private void xuLyBaoDaChuyenKhoan() {
        try {
            datPhongDAO.baoDaChuyenKhoan(datPhong.getMaDat());
            datPhong.setTrangThai("Chờ admin duyệt");
            dataChanged = true;
            JOptionPane.showMessageDialog(this,
                    "Đã ghi nhận thông báo chuyển khoản thành công!\n"
                    + "Đơn thuê đang ở trạng thái 'Chờ admin duyệt'.",
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Lỗi cập nhật đơn", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isDataChanged() {
        return dataChanged;
    }
}
