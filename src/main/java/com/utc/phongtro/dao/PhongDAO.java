package com.utc.phongtro.dao;

import com.utc.phongtro.config.DBConnection;
import com.utc.phongtro.model.Phong;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lớp DAO xử lý nghiệp vụ truy vấn và cập nhật bảng PHONG trên Oracle Database.
 */
public class PhongDAO {

    private static final String SELECT_BASE =
            "SELECT MA_PHONG, TEN_PHONG, LOAI_PHONG, DIEN_TICH, GIA_THUE, TRANG_THAI, MO_TA, DIA_CHI FROM PHONG";

    /**
     * Lấy toàn bộ danh sách phòng sắp xếp theo mã phòng.
     */
    public List<Phong> getAll() throws SQLException {
        return timKiem("", "Tất cả");
    }

    /**
     * Tìm kiếm phòng theo mã/tên/địa chỉ và lọc theo trạng thái.
     */
    public List<Phong> timKiem(String tuKhoa, String trangThai) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            sql.append(" AND (LOWER(MA_PHONG) LIKE ? OR LOWER(TEN_PHONG) LIKE ? OR LOWER(NVL(DIA_CHI, '')) LIKE ?)");
            String pattern = "%" + tuKhoa.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        if (trangThai != null && !trangThai.trim().isEmpty() && !"Tất cả".equalsIgnoreCase(trangThai.trim())) {
            sql.append(" AND TRANG_THAI = ?");
            params.add(trangThai.trim());
        }

        sql.append(" ORDER BY MA_PHONG ASC");

        List<Phong> danhSach = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setNString(i + 1, params.get(i).toString());
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(mapRow(rs));
                }
            }
        }
        return danhSach;
    }

    /**
     * Lọc danh sách phòng đang Trống cho khách thuê theo khu vực/địa chỉ gần đúng và khoảng giá thuê.
     */
    public List<Phong> filterPhongTrong(String diaChi, Long giaMin, Long giaMax) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append(" WHERE TRANG_THAI = N'Trống'");
        List<Object> params = new ArrayList<>();

        if (diaChi != null && !diaChi.trim().isEmpty()
                && !"Tất cả".equalsIgnoreCase(diaChi.trim())
                && !"Tất cả khu vực".equalsIgnoreCase(diaChi.trim())) {
            sql.append(" AND LOWER(NVL(DIA_CHI, '')) LIKE ?");
            params.add("%" + diaChi.trim().toLowerCase() + "%");
        }

        if (giaMin != null && giaMin > 0) {
            sql.append(" AND GIA_THUE >= ?");
            params.add(giaMin);
        }

        if (giaMax != null && giaMax > 0) {
            sql.append(" AND GIA_THUE <= ?");
            params.add(giaMax);
        }

        sql.append(" ORDER BY GIA_THUE ASC, MA_PHONG ASC");

        List<Phong> danhSach = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object val = params.get(i);
                if (val instanceof Long longVal) {
                    ps.setLong(i + 1, longVal);
                } else {
                    ps.setNString(i + 1, val.toString());
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(mapRow(rs));
                }
            }
        }
        return danhSach;
    }

    /**
     * Lấy danh sách các khu vực/địa chỉ không trùng lặp từ bảng PHONG để hiển thị lên ComboBox.
     */
    public List<String> getDanhSachDiaChi() throws SQLException {
        String sql = "SELECT DISTINCT DIA_CHI FROM PHONG "
                + "WHERE DIA_CHI IS NOT NULL AND TRIM(DIA_CHI) IS NOT NULL "
                + "ORDER BY DIA_CHI ASC";
        List<String> dsDiaChi = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                dsDiaChi.add(rs.getNString("DIA_CHI"));
            }
        }
        return dsDiaChi;
    }

    /**
     * Lấy danh sách phòng cho hộp thoại Khách thuê, ưu tiên phòng Trống lên đầu.
     */
    public List<Phong> getPhongChoComboBox(String maPhongHienTai) throws SQLException {
        String sql = SELECT_BASE
                + " WHERE TRANG_THAI NOT IN (N'Đang sửa', N'Chờ duyệt') OR MA_PHONG = ?"
                + " ORDER BY CASE WHEN TRANG_THAI = N'Trống' THEN 0 "
                + "WHEN TRANG_THAI = N'Đã thuê' THEN 1 ELSE 2 END, MA_PHONG ASC";

        List<Phong> danhSach = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, maPhongHienTai != null ? maPhongHienTai : "");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(mapRow(rs));
                }
            }
        }
        return danhSach;
    }

    /**
     * Lấy danh sách phòng cho hộp thoại lập hóa đơn, ưu tiên phòng Đã thuê lên đầu.
     */
    public List<Phong> getPhongUuTienDaThue() throws SQLException {
        String sql = SELECT_BASE
                + " ORDER BY CASE WHEN TRANG_THAI = N'Đã thuê' THEN 0 "
                + "WHEN TRANG_THAI = N'Trống' THEN 1 ELSE 2 END, MA_PHONG ASC";

        List<Phong> danhSach = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                danhSach.add(mapRow(rs));
            }
        }
        return danhSach;
    }

    /**
     * Tìm thông tin một phòng theo mã phòng.
     */
    public Phong findByMa(String maPhong) throws SQLException {
        if (maPhong == null || maPhong.trim().isEmpty()) {
            return null;
        }
        String sql = SELECT_BASE + " WHERE MA_PHONG = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, maPhong.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Thêm phòng trọ mới vào CSDL, kiểm tra trùng mã phòng trước khi chèn.
     */
    public void insert(Phong phong) throws SQLException {
        String maPhong = phong.getMaPhong().trim().toUpperCase();
        if (findByMa(maPhong) != null) {
            throw new SQLException("Mã phòng '" + maPhong + "' đã tồn tại. Vui lòng nhập mã khác.");
        }

        String sql = "INSERT INTO PHONG (MA_PHONG, TEN_PHONG, LOAI_PHONG, DIEN_TICH, GIA_THUE, TRANG_THAI, MO_TA, DIA_CHI) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, maPhong);
            ps.setNString(2, phong.getTenPhong().trim());
            ps.setNString(3, phong.getLoaiPhong() != null ? phong.getLoaiPhong().trim() : null);
            ps.setDouble(4, phong.getDienTich());
            ps.setLong(5, phong.getGiaThue());
            ps.setNString(6, phong.getTrangThai());
            ps.setNString(7, phong.getMoTa() != null ? phong.getMoTa().trim() : null);
            ps.setNString(8, phong.getDiaChi() != null ? phong.getDiaChi().trim() : null);
            ps.executeUpdate();
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1) {
                throw new SQLException("Mã phòng '" + maPhong + "' đã tồn tại.", ex);
            }
            throw ex;
        }
    }

    /**
     * Cập nhật thông tin phòng trọ theo mã phòng.
     */
    public void update(Phong phong) throws SQLException {
        String sql = "UPDATE PHONG SET TEN_PHONG = ?, LOAI_PHONG = ?, DIEN_TICH = ?, "
                + "GIA_THUE = ?, TRANG_THAI = ?, MO_TA = ?, DIA_CHI = ? WHERE MA_PHONG = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setNString(1, phong.getTenPhong().trim());
            ps.setNString(2, phong.getLoaiPhong() != null ? phong.getLoaiPhong().trim() : null);
            ps.setDouble(3, phong.getDienTich());
            ps.setLong(4, phong.getGiaThue());
            ps.setNString(5, phong.getTrangThai());
            ps.setNString(6, phong.getMoTa() != null ? phong.getMoTa().trim() : null);
            ps.setNString(7, phong.getDiaChi() != null ? phong.getDiaChi().trim() : null);
            ps.setString(8, phong.getMaPhong().trim());

            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new SQLException("Không tìm thấy phòng '" + phong.getMaPhong() + "' để cập nhật.");
            }
        }
    }

    /**
     * Xóa phòng trọ, báo lỗi rõ ràng nếu phòng đang gắn khách thuê hoặc hóa đơn hoặc đơn đặt phòng.
     */
    public void delete(String maPhong) throws SQLException {
        String ma = maPhong != null ? maPhong.trim() : "";
        try (Connection conn = DBConnection.getConnection()) {
            if (demBanGhiLienQuan(conn, "SELECT COUNT(*) FROM KHACH_THUE WHERE MA_PHONG = ?", ma) > 0) {
                throw new SQLException("Không thể xóa phòng " + ma
                        + " vì đang có dữ liệu khách thuê gắn với phòng này.");
            }
            if (demBanGhiLienQuan(conn, "SELECT COUNT(*) FROM HOA_DON WHERE MA_PHONG = ?", ma) > 0) {
                throw new SQLException("Không thể xóa phòng " + ma
                        + " vì phòng đã có dữ liệu hóa đơn.");
            }
            if (demBanGhiLienQuan(conn, "SELECT COUNT(*) FROM DAT_PHONG WHERE MA_PHONG = ?", ma) > 0) {
                throw new SQLException("Không thể xóa phòng " + ma
                        + " vì phòng đang có lịch sử đơn đặt phòng.");
            }

            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM PHONG WHERE MA_PHONG = ?")) {
                ps.setString(1, ma);
                int deleted = ps.executeUpdate();
                if (deleted == 0) {
                    throw new SQLException("Không tìm thấy phòng '" + ma + "' để xóa.");
                }
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 2292) {
                throw new SQLException("Không thể xóa phòng " + ma
                        + " vì đang có khách thuê, hóa đơn hoặc đơn đặt phòng liên quan.", ex);
            }
            throw ex;
        }
    }

    /**
     * Cập nhật nhanh trạng thái phòng (mở kết nối riêng).
     */
    public void updateTrangThai(String maPhong, String trangThai) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            updateTrangThai(conn, maPhong, trangThai);
        }
    }

    /**
     * Cập nhật trạng thái phòng dùng chung Connection để tham gia transaction.
     */
    public void updateTrangThai(Connection conn, String maPhong, String trangThai) throws SQLException {
        if (maPhong == null || maPhong.trim().isEmpty()) {
            return;
        }
        String sql = "UPDATE PHONG SET TRANG_THAI = ? WHERE MA_PHONG = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, trangThai);
            ps.setString(2, maPhong.trim());
            ps.executeUpdate();
        }
    }

    private int demBanGhiLienQuan(Connection conn, String sql, String maPhong) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhong);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private Phong mapRow(ResultSet rs) throws SQLException {
        Phong phong = new Phong();
        phong.setMaPhong(rs.getString("MA_PHONG"));
        phong.setTenPhong(rs.getNString("TEN_PHONG"));
        phong.setLoaiPhong(rs.getNString("LOAI_PHONG"));
        phong.setDienTich(rs.getDouble("DIEN_TICH"));
        phong.setGiaThue(rs.getLong("GIA_THUE"));
        phong.setTrangThai(rs.getNString("TRANG_THAI"));
        phong.setMoTa(rs.getNString("MO_TA"));
        phong.setDiaChi(rs.getNString("DIA_CHI"));
        return phong;
    }
}
