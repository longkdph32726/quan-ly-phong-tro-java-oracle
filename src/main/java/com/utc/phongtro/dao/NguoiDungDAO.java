package com.utc.phongtro.dao;

import com.utc.phongtro.config.DBConnection;
import com.utc.phongtro.model.NguoiDung;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Lớp DAO xử lý truy vấn và đăng ký tài khoản trên bảng NGUOI_DUNG.
 */
public class NguoiDungDAO {

    private static final String LOGIN_SQL =
            "SELECT MA_ND, TEN_DANG_NHAP, HO_TEN, VAI_TRO "
            + "FROM NGUOI_DUNG "
            + "WHERE TEN_DANG_NHAP = ? AND MAT_KHAU = ?";

    /**
     * Kiểm tra thông tin đăng nhập từ CSDL Oracle bằng PreparedStatement.
     * Trả về đối tượng NguoiDung nếu hợp lệ, ngược lại trả về null.
     */
    public NguoiDung dangNhap(String tenDangNhap, String matKhau) throws SQLException {
        if (tenDangNhap == null || tenDangNhap.isBlank() || matKhau == null || matKhau.isEmpty()) {
            return null;
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(LOGIN_SQL)) {

            ps.setString(1, tenDangNhap.trim());
            ps.setString(2, matKhau);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    NguoiDung nguoiDung = new NguoiDung();
                    nguoiDung.setMaNd(rs.getInt("MA_ND"));
                    nguoiDung.setTenDangNhap(rs.getString("TEN_DANG_NHAP"));
                    nguoiDung.setHoTen(rs.getNString("HO_TEN"));
                    nguoiDung.setVaiTro(rs.getString("VAI_TRO"));
                    return nguoiDung;
                }
            }
        }
        return null;
    }

    /**
     * Đăng ký tài khoản mới cho Khách thuê (VAI_TRO = 'KHACH_THUE'), kiểm tra trùng tên đăng nhập.
     */
    public NguoiDung dangKyKhachThue(String tenDangNhap, String matKhau, String hoTen) throws SQLException {
        if (tenDangNhap == null || tenDangNhap.isBlank()) {
            throw new SQLException("Tên đăng nhập không được để trống.");
        }
        if (matKhau == null || matKhau.isEmpty()) {
            throw new SQLException("Mật khẩu không được để trống.");
        }
        if (hoTen == null || hoTen.isBlank()) {
            throw new SQLException("Họ tên không được để trống.");
        }

        String user = tenDangNhap.trim();
        String fullName = hoTen.trim();

        try (Connection conn = DBConnection.getConnection()) {
            String checkSql = "SELECT COUNT(*) FROM NGUOI_DUNG WHERE LOWER(TEN_DANG_NHAP) = ?";
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setString(1, user.toLowerCase());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new SQLException("Tên đăng nhập '" + user + "' đã tồn tại. Vui lòng chọn tên khác.");
                    }
                }
            }

            String insertSql = "INSERT INTO NGUOI_DUNG (TEN_DANG_NHAP, MAT_KHAU, HO_TEN, VAI_TRO) "
                    + "VALUES (?, ?, ?, 'KHACH_THUE')";
            try (PreparedStatement ps = conn.prepareStatement(insertSql, new String[]{"MA_ND"})) {
                ps.setString(1, user);
                ps.setString(2, matKhau);
                ps.setNString(3, fullName);
                ps.executeUpdate();

                int maNd = 0;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        maNd = keys.getInt(1);
                    }
                }
                return new NguoiDung(maNd, user, null, fullName, "KHACH_THUE");
            } catch (SQLException ex) {
                if (ex.getErrorCode() == 1) {
                    throw new SQLException("Tên đăng nhập '" + user + "' đã tồn tại.", ex);
                }
                throw ex;
            }
        }
    }
}
