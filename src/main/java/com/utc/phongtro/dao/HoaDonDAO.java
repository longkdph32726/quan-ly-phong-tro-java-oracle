package com.utc.phongtro.dao;

import com.utc.phongtro.config.DBConnection;
import com.utc.phongtro.model.HoaDon;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lớp DAO xử lý nghiệp vụ hóa đơn điện nước và thống kê tổng quan trên Oracle Database.
 */
public class HoaDonDAO {

    private static final String SELECT_BASE =
            "SELECT MA_HD, MA_PHONG, THANG, NAM, TIEN_PHONG, SO_DIEN_CU, SO_DIEN_MOI, "
            + "DON_GIA_DIEN, SO_NUOC_CU, SO_NUOC_MOI, DON_GIA_NUOC, PHI_DICH_VU, "
            + "TONG_TIEN, NGAY_LAP, TRANG_THAI FROM HOA_DON";

    /**
     * Đối tượng chứa số liệu thống kê tổng quan phòng trọ và khách thuê.
     */
    public static class ThongKeTongQuan {
        private final int tongPhong;
        private final int phongDaThue;
        private final int phongTrong;
        private final int phongDangSua;
        private final int khachDangThue;

        public ThongKeTongQuan(int tongPhong, int phongDaThue, int phongTrong, int phongDangSua, int khachDangThue) {
            this.tongPhong = tongPhong;
            this.phongDaThue = phongDaThue;
            this.phongTrong = phongTrong;
            this.phongDangSua = phongDangSua;
            this.khachDangThue = khachDangThue;
        }

        public int getTongPhong() {
            return tongPhong;
        }

        public int getPhongDaThue() {
            return phongDaThue;
        }

        public int getPhongTrong() {
            return phongTrong;
        }

        public int getPhongDangSua() {
            return phongDangSua;
        }

        public int getKhachDangThue() {
            return khachDangThue;
        }
    }

    /**
     * Tìm kiếm hóa đơn theo mã phòng và lọc theo Tháng, Năm, Trạng thái.
     */
    public List<HoaDon> timKiem(String maPhong, Integer thang, Integer nam, String trangThai) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (maPhong != null && !maPhong.trim().isEmpty()) {
            sql.append(" AND LOWER(MA_PHONG) LIKE ?");
            params.add("%" + maPhong.trim().toLowerCase() + "%");
        }
        if (thang != null && thang >= 1 && thang <= 12) {
            sql.append(" AND THANG = ?");
            params.add(thang);
        }
        if (nam != null && nam > 0) {
            sql.append(" AND NAM = ?");
            params.add(nam);
        }
        if (trangThai != null && !trangThai.trim().isEmpty() && !"Tất cả".equalsIgnoreCase(trangThai.trim())) {
            sql.append(" AND TRANG_THAI = ?");
            params.add(trangThai.trim());
        }

        sql.append(" ORDER BY NAM DESC, THANG DESC, MA_HD DESC");

        List<HoaDon> danhSach = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object val = params.get(i);
                if (val instanceof Integer intVal) {
                    ps.setInt(i + 1, intVal);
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
     * Lấy danh sách các năm có dữ liệu hóa đơn để hiển thị trong bộ lọc.
     */
    public List<Integer> getDanhSachNam() throws SQLException {
        String sql = "SELECT DISTINCT NAM FROM HOA_DON ORDER BY NAM DESC";
        List<Integer> dsNam = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                dsNam.add(rs.getInt("NAM"));
            }
        }
        return dsNam;
    }

    /**
     * Thêm hóa đơn mới, bắt lỗi trùng ràng buộc UQ_HD_PHONG_THANG và báo thông báo dễ hiểu.
     */
    public void insert(HoaDon hd) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            kiemTraTrungHoaDonThang(conn, hd.getMaPhong(), hd.getThang(), hd.getNam(), null);

            String sql = "INSERT INTO HOA_DON (MA_PHONG, THANG, NAM, TIEN_PHONG, SO_DIEN_CU, SO_DIEN_MOI, "
                    + "DON_GIA_DIEN, SO_NUOC_CU, SO_NUOC_MOI, DON_GIA_NUOC, PHI_DICH_VU, TONG_TIEN, NGAY_LAP, TRANG_THAI) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ganThamSoHoaDon(ps, hd);
                ps.setDate(13, hd.getNgayLap() != null ? hd.getNgayLap() : new Date(System.currentTimeMillis()));
                ps.setNString(14, hd.getTrangThai());
                ps.executeUpdate();
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1) {
                throw new SQLException("Phòng " + hd.getMaPhong() + " đã có hóa đơn cho tháng "
                        + hd.getThang() + "/" + hd.getNam() + ".", ex);
            }
            throw ex;
        }
    }

    /**
     * Cập nhật hóa đơn, kiểm tra trùng phòng/tháng/năm (UQ_HD_PHONG_THANG).
     */
    public void update(HoaDon hd) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            kiemTraTrungHoaDonThang(conn, hd.getMaPhong(), hd.getThang(), hd.getNam(), hd.getMaHd());

            String sql = "UPDATE HOA_DON SET MA_PHONG = ?, THANG = ?, NAM = ?, TIEN_PHONG = ?, "
                    + "SO_DIEN_CU = ?, SO_DIEN_MOI = ?, DON_GIA_DIEN = ?, SO_NUOC_CU = ?, SO_NUOC_MOI = ?, "
                    + "DON_GIA_NUOC = ?, PHI_DICH_VU = ?, TONG_TIEN = ?, TRANG_THAI = ? WHERE MA_HD = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ganThamSoHoaDon(ps, hd);
                ps.setNString(13, hd.getTrangThai());
                ps.setInt(14, hd.getMaHd());

                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Không tìm thấy hóa đơn mã " + hd.getMaHd() + " để cập nhật.");
                }
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1) {
                throw new SQLException("Phòng " + hd.getMaPhong() + " đã có hóa đơn cho tháng "
                        + hd.getThang() + "/" + hd.getNam() + ".", ex);
            }
            throw ex;
        }
    }

    /**
     * Xóa hóa đơn theo mã hóa đơn.
     */
    public void delete(int maHd) throws SQLException {
        String sql = "DELETE FROM HOA_DON WHERE MA_HD = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maHd);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Không tìm thấy hóa đơn mã " + maHd + " để xóa.");
            }
        }
    }

    /**
     * Xác nhận thanh toán hóa đơn (chuyển trạng thái sang Đã thanh toán).
     */
    public void xacNhanThanhToan(int maHd) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            String checkSql = "SELECT TRANG_THAI FROM HOA_DON WHERE MA_HD = ?";
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setInt(1, maHd);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Không tìm thấy hóa đơn mã " + maHd + ".");
                    }
                    if ("Đã thanh toán".equals(rs.getNString("TRANG_THAI"))) {
                        throw new SQLException("Hóa đơn này đã được thanh toán trước đó.");
                    }
                }
            }

            String updateSql = "UPDATE HOA_DON SET TRANG_THAI = N'Đã thanh toán' WHERE MA_HD = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setInt(1, maHd);
                ps.executeUpdate();
            }
        }
    }

    /**
     * Lấy chỉ số điện mới và nước mới từ hóa đơn gần nhất của phòng (chuẩn Oracle FETCH FIRST 1 ROWS ONLY).
     */
    public int[] getChiSoMoiNhat(String maPhong) throws SQLException {
        if (maPhong == null || maPhong.trim().isEmpty()) {
            return new int[]{0, 0};
        }
        String sql = "SELECT SO_DIEN_MOI, SO_NUOC_MOI FROM HOA_DON "
                + "WHERE MA_PHONG = ? "
                + "ORDER BY NAM DESC, THANG DESC, MA_HD DESC "
                + "FETCH FIRST 1 ROWS ONLY";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhong.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new int[]{rs.getInt("SO_DIEN_MOI"), rs.getInt("SO_NUOC_MOI")};
                }
            }
        }
        return new int[]{0, 0};
    }

    /**
     * Thống kê tổng số phòng, phòng Đã thuê/Trống/Đang sửa và số khách Đang thuê.
     */
    public ThongKeTongQuan getThongKeTongQuan() throws SQLException {
        String sqlPhong = "SELECT COUNT(*) AS TONG, "
                + "NVL(SUM(CASE WHEN TRANG_THAI = N'Đã thuê' THEN 1 ELSE 0 END), 0) AS DA_THUE, "
                + "NVL(SUM(CASE WHEN TRANG_THAI = N'Trống' THEN 1 ELSE 0 END), 0) AS TRONG, "
                + "NVL(SUM(CASE WHEN TRANG_THAI = N'Đang sửa' THEN 1 ELSE 0 END), 0) AS DANG_SUA "
                + "FROM PHONG";
        String sqlKhach = "SELECT COUNT(*) AS KHACH_THUE FROM KHACH_THUE WHERE TRANG_THAI = N'Đang thuê'";

        int tong = 0;
        int daThue = 0;
        int trong = 0;
        int dangSua = 0;
        int khachDangThue = 0;

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlPhong);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    tong = rs.getInt("TONG");
                    daThue = rs.getInt("DA_THUE");
                    trong = rs.getInt("TRONG");
                    dangSua = rs.getInt("DANG_SUA");
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlKhach);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    khachDangThue = rs.getInt("KHACH_THUE");
                }
            }
        }
        return new ThongKeTongQuan(tong, daThue, trong, dangSua, khachDangThue);
    }

    /**
     * Tính tổng doanh thu Đã thanh toán theo năm.
     */
    public long getTongDoanhThuDaThanhToan(int nam) throws SQLException {
        return getTongTienTheoTrangThaiVaNam(nam, "Đã thanh toán");
    }

    /**
     * Tính tổng tiền Chưa thanh toán theo năm.
     */
    public long getTongTienChuaThanhToan(int nam) throws SQLException {
        return getTongTienTheoTrangThaiVaNam(nam, "Chưa thanh toán");
    }

    /**
     * Lấy doanh thu (Đã thanh toán) theo từng tháng từ 1 đến 12 trong năm để vẽ biểu đồ.
     */
    public long[] getDoanhThuTheoThang(int nam) throws SQLException {
        long[] doanhThuThang = new long[12];
        String sql = "SELECT THANG, NVL(SUM(TONG_TIEN), 0) AS DOANH_THU "
                + "FROM HOA_DON "
                + "WHERE NAM = ? AND TRANG_THAI = N'Đã thanh toán' "
                + "GROUP BY THANG ORDER BY THANG ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nam);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int thang = rs.getInt("THANG");
                    if (thang >= 1 && thang <= 12) {
                        doanhThuThang[thang - 1] = rs.getLong("DOANH_THU");
                    }
                }
            }
        }
        return doanhThuThang;
    }

    /**
     * Lấy danh sách các hóa đơn Chưa thanh toán để hiển thị trên màn hình Tổng quan.
     */
    public List<HoaDon> getHoaDonChuaThanhToan() throws SQLException {
        return timKiem("", null, null, "Chưa thanh toán");
    }

    private long getTongTienTheoTrangThaiVaNam(int nam, String trangThai) throws SQLException {
        String sql = "SELECT NVL(SUM(TONG_TIEN), 0) AS TONG FROM HOA_DON WHERE NAM = ? AND TRANG_THAI = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nam);
            ps.setNString(2, trangThai);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("TONG") : 0L;
            }
        }
    }

    private void kiemTraTrungHoaDonThang(Connection conn, String maPhong, int thang, int nam, Integer excludeMaHd)
            throws SQLException {
        String sql = excludeMaHd == null
                ? "SELECT COUNT(*) FROM HOA_DON WHERE MA_PHONG = ? AND THANG = ? AND NAM = ?"
                : "SELECT COUNT(*) FROM HOA_DON WHERE MA_PHONG = ? AND THANG = ? AND NAM = ? AND MA_HD <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhong.trim());
            ps.setInt(2, thang);
            ps.setInt(3, nam);
            if (excludeMaHd != null) {
                ps.setInt(4, excludeMaHd);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new SQLException("Phòng " + maPhong.trim() + " đã có hóa đơn cho tháng "
                            + thang + "/" + nam + ". Mỗi phòng chỉ lập một hóa đơn mỗi tháng.");
                }
            }
        }
    }

    private void ganThamSoHoaDon(PreparedStatement ps, HoaDon hd) throws SQLException {
        ps.setString(1, hd.getMaPhong().trim());
        ps.setInt(2, hd.getThang());
        ps.setInt(3, hd.getNam());
        ps.setLong(4, hd.getTienPhong());
        ps.setInt(5, hd.getSoDienCu());
        ps.setInt(6, hd.getSoDienMoi());
        ps.setLong(7, hd.getDonGiaDien());
        ps.setInt(8, hd.getSoNuocCu());
        ps.setInt(9, hd.getSoNuocMoi());
        ps.setLong(10, hd.getDonGiaNuoc());
        ps.setLong(11, hd.getPhiDichVu());
        ps.setLong(12, hd.getTongTien());
    }

    private HoaDon mapRow(ResultSet rs) throws SQLException {
        HoaDon hd = new HoaDon();
        hd.setMaHd(rs.getInt("MA_HD"));
        hd.setMaPhong(rs.getString("MA_PHONG"));
        hd.setThang(rs.getInt("THANG"));
        hd.setNam(rs.getInt("NAM"));
        hd.setTienPhong(rs.getLong("TIEN_PHONG"));
        hd.setSoDienCu(rs.getInt("SO_DIEN_CU"));
        hd.setSoDienMoi(rs.getInt("SO_DIEN_MOI"));
        hd.setDonGiaDien(rs.getLong("DON_GIA_DIEN"));
        hd.setSoNuocCu(rs.getInt("SO_NUOC_CU"));
        hd.setSoNuocMoi(rs.getInt("SO_NUOC_MOI"));
        hd.setDonGiaNuoc(rs.getLong("DON_GIA_NUOC"));
        hd.setPhiDichVu(rs.getLong("PHI_DICH_VU"));
        hd.setTongTien(rs.getLong("TONG_TIEN"));
        hd.setNgayLap(rs.getDate("NGAY_LAP"));
        hd.setTrangThai(rs.getNString("TRANG_THAI"));
        return hd;
    }
}
