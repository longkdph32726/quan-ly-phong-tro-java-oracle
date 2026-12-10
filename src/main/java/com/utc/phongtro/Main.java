package com.utc.phongtro;

import java.awt.Insets;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLightLaf;
import com.utc.phongtro.ui.LoginFrame;
import com.utc.phongtro.ui.UITheme;

/**
 * Điểm khởi chạy ứng dụng Quản lý Phòng trọ.
 */
public class Main {

    /**
     * Kích hoạt FlatLightLaf, cấu hình bo góc/thanh cuộn toàn cục và mở LoginFrame.
     */
    public static void main(String[] args) {
        FlatLightLaf.setup();

        // Cấu hình font chữ, bo góc và thanh cuộn mảnh dùng chung toàn ứng dụng
        UIManager.put("defaultFont", UITheme.FONT_BODY);
        UIManager.put("Button.arc", UITheme.ARC_DEFAULT);
        UIManager.put("Component.arc", UITheme.ARC_DEFAULT);
        UIManager.put("TextComponent.arc", UITheme.ARC_DEFAULT);
        UIManager.put("ScrollBar.width", UITheme.SCROLLBAR_WIDTH);
        UIManager.put("ScrollBar.thumbArc", UITheme.SCROLLBAR_ARC);
        UIManager.put("ScrollBar.trackArc", UITheme.SCROLLBAR_ARC);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.showButtons", false);

        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}