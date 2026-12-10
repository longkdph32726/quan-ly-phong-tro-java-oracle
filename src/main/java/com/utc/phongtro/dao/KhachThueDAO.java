package com.utc.phongtro.dao;

import com.utc.phongtro.config.DBConnection;
import com.utc.phongtro.model.KhachThue;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Lớp DAO xử lý nghiệp vụ bảng KHACH_THUE và tự động đồng bộ trạng thái phòng qua transaction.
 */
public class KhachThueDAO {

    private static final String SELECT_BASE =
            "SELECT MA_KHACH, HO_TEN, CCCD, SO_DIEN_THOAI, QUE_QUAN, NGAY_VAO, NGAY_HET_HAN, "
            + "MA_PHONG, TRANG_THAI, MA_ND FROM KHACH_THUE";

    private final PhongDAO phongDAO = new PhongDAO();

    /**
     * DTO thông tin phòng đang thuê / vừa hết hạn kèm số ngày còn lại để cảnh báo trên Cổng khách thuê.
     */
    public static class PhongThueCanhBao {
        private final int maKhach;
        private final String maPhong;
        private final String tenPhong;
        private final String diaChi;
        private final long giaThue;
        private final Date ngayVao;
        private final Date ngayHetHan;
        private final String trangThai;
        private final String trangThaiPhong;
        private final long soNgayConLai;
        private final boolean dangCoDonGiaHan;

        public PhongThueCanhBao(int maKhach, String maPhong, String tenPhong, String diaChi,
                                long giaThue, Date ngayVao, Date ngayHetHan, String trangThai,
                                String trangThaiPhong, long soNgayConLai, boolean dangCoDonGiaHan) {
            this.maKhach = maKhach;
            this.maPhong = maPhong;
            this.tenPhong = tenPhong;
            this.diaChi = diaChi;
            this.giaThue = giaThue;
            this.ngayVao = ngayVao;
            this.ngayHetHan = ngayHetHan;
            this.trangThai = trangThai;
            this.trangThaiPhong = trangThaiPhong;
            this.soNgayConLai = soNgayConLai;
            this.dangCoDonGiaHan = dangCoDonGiaHan;
        }

        public int getMaKhach() {
            return maKhach;
        }

        public String getMaPhong() {
            return maPhong;
        }

        public String getTenPhong() {
            return tenPhong;
        }

        public String getDiaChi() {
            return diaChi;
        }

        public long getGiaThue() {
            return giaThue;
        }

        public Date getNgayVao() {
            return ngayVao;
        }

        public Date getNgayHetHan() {
            return ngayHetHan;
        }

        public String getTrangThai() {
            return trangThai;
        }

        public String getTrangThaiPhong() {
            return trangThaiPhong;
        }

        public long getSoNgayConLai() {
            return soNgayConLai;
        }

        public boolean isDangCoDonGiaHan() {
            return dangCoDonGiaHan;
        }

        public boolean isHetHan() {
            return "Hết hạn".equals(trangThai);
        }

        public boolean isSapHetHan(int nguongNgay) {
            return "Đang thuê".equals(trangThai)
                    && ngayHetHan != null
                    && soNgayConLai >= 0
                    && soNgayConLai <= nguongNgay;
        }
    }

    @FunctionalInterface
    private interface SqlWork {
        void run(Connection conn) throws SQLException;
    }

    /**
     * Lấy toàn bộ danh sách khách thuê.
     */
    public List<KhachThue> getAll() throws SQLException {
        return timKiem("", "Tất cả");
    }

    /**
     * Tìm kiếm khách thuê theo họ tên/CCCD/SĐT/mã phòng và lọc theo trạng thái.
     */
    public List<KhachThue> timKiem(String tuKhoa, String trangThai) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append(" WHERE 1=1");
        List<String> params = new ArrayList<>();

        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            sql.append(" AND (LOWER(HO_TEN) LIKE ? OR LOWER(CCCD) LIKE ? "
                    + "OR LOWER(SO_DIEN_THOAI) LIKE ? OR LOWER(NVL(MA_PHONG, '')) LIKE ?)");
            String pattern = "%" + tuKhoa.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        if (trangThai != null && !trangThai.trim().isEmpty() && !"Tất cả".equalsIgnoreCase(trangThai.trim())) {
            sql.append(" AND TRANG_THAI = ?");
            params.add(trangThai.trim());
        }

        sql.append(" ORDER BY CASE WHEN TRANG_THAI = N'Đang thuê' THEN 0 "
                + "WHEN TRANG_THAI = N'Hết hạn' THEN 1 ELSE 2 END, MA_KHACH DESC");

        List<KhachThue> danhSach = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setNString(i + 1, params.get(i));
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
     * Thêm khách thuê mới, kiểm tra trùng CCCD, tự động gán NGAY_HET_HAN = ADD_MONTHS(NGAY_VAO, 1) nếu để trống
     * và chuyển phòng được chọn sang Đã thuê.
     */
    public void insert(KhachThue khach) throws SQLException {
        String cccd = khach.getCccd().trim();
        Date ngayVao = khach.getNgayVao() != null ? khach.getNgayVao() : new Date(System.currentTimeMillis());
        Date ngayHetHan = khach.getNgayHetHan();

        runInTransaction(conn -> {
            kiemTraTrungCccd(conn, cccd, null);

            String sql = ngayHetHan != null
                    ? "INSERT INTO KHACH_THUE (HO_TEN, CCCD, SO_DIEN_THOAI, QUE_QUAN, NGAY_VAO, NGAY_HET_HAN, "
                    + "MA_PHONG, TRANG_THAI, MA_ND) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    : "INSERT INTO KHACH_THUE (HO_TEN, CCCD, SO_DIEN_THOAI, QUE_QUAN, NGAY_VAO, NGAY_HET_HAN, "
                    + "MA_PHONG, TRANG_THAI, MA_ND) VALUES (?, ?, ?, ?, ?, ADD_MONTHS(?, 1), ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setNString(1, khach.getHoTen().trim());
                ps.setString(2, cccd);
                ps.setString(3, khach.getSoDienThoai().trim());
                ps.setNString(4, khach.getQueQuan() != null ? khach.getQueQuan().trim() : null);
                ps.setDate(5, ngayVao);
                ps.setDate(6, ngayHetHan != null ? ngayHetHan : ngayVao);
                ps.setString(7, khach.getMaPhong());
                ps.setNString(8, khach.getTrangThai());
                if (khach.getMaNd() != null) {
                    ps.setInt(9, khach.getMaNd());
                } else {
                    ps.setNull(9, Types.INTEGER);
                }
                ps.executeUpdate();
            } catch (SQLException ex) {
                if (ex.getErrorCode() == 1) {
                    throw new SQLException("Số CCCD '" + cccd + "' đã tồn tại trong hệ thống.", ex);
                }
                throw ex;
            }

            if ("Đang thuê".equals(khach.getTrangThai()) && khach.getMaPhong() != null && !khach.getMaPhong().isBlank()) {
                phongDAO.updateTrangThai(conn, khach.getMaPhong(), "Đã thuê");
            }
        });
    }

    /**
     * Cập nhật thông tin khách thuê (cho phép cập nhật NGAY_HET_HAN) và đồng bộ trạng thái phòng cũ/mới.
     */
    public void update(KhachThue khach) throws SQLException {
        String cccd = khach.getCccd().trim();
        Date ngayVao = khach.getNgayVao() != null ? khach.getNgayVao() : new Date(System.currentTimeMillis());
        Date ngayHetHan = khach.getNgayHetHan();

        runInTransaction(conn -> {
            String oldMaPhong = layMaPhongCuaKhach(conn, khach.getMaKhach());
            kiemTraTrungCccd(conn, cccd, khach.getMaKhach());

            String sql = ngayHetHan != null
                    ? "UPDATE KHACH_THUE SET HO_TEN = ?, CCCD = ?, SO_DIEN_THOAI = ?, "
                    + "QUE_QUAN = ?, NGAY_VAO = ?, NGAY_HET_HAN = ?, MA_PHONG = ?, TRANG_THAI = ? WHERE MA_KHACH = ?"
                    : "UPDATE KHACH_THUE SET HO_TEN = ?, CCCD = ?, SO_DIEN_THOAI = ?, "
                    + "QUE_QUAN = ?, NGAY_VAO = ?, NGAY_HET_HAN = NVL(NGAY_HET_HAN, ADD_MONTHS(?, 1)), "
                    + "MA_PHONG = ?, TRANG_THAI = ? WHERE MA_KHACH = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setNString(1, khach.getHoTen().trim());
                ps.setString(2, cccd);
                ps.setString(3, khach.getSoDienThoai().trim());
                ps.setNString(4, khach.getQueQuan() != null ? khach.getQueQuan().trim() : null);
                ps.setDate(5, ngayVao);
                ps.setDate(6, ngayHetHan != null ? ngayHetHan : ngayVao);
                ps.setString(7, khach.getMaPhong());
                ps.setNString(8, khach.getTrangThai());
                ps.setInt(9, khach.getMaKhach());

                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Không tìm thấy khách thuê mã " + khach.getMaKhach() + " để cập nhật.");
                }
            } catch (SQLException ex) {
                if (ex.getErrorCode() == 1) {
                    throw new SQLException("Số CCCD '" + cccd + "' đã thuộc về khách thuê khác.", ex);
                }
                throw ex;
            }

            dongBoTrangThaiPhong(conn, khach.getMaPhong());
            if (oldMaPhong != null && !Objects.equals(oldMaPhong, khach.getMaPhong())) {
                dongBoTrangThaiPhong(conn, oldMaPhong);
            }
        });
    }

    /**
     * Gọi Stored Procedure Oracle SP_XU_LY_PHONG_HET_HAN để tự động khóa hợp đồng quá hạn và mở lại phòng.
     */
    public void xuLyPhongHetHan() throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             CallableStatement cs = conn.prepareCall("{call SP_XU_LY_PHONG_HET_HAN()}")) {
            cs.execute();
        }
    }

    /**
     * Lấy danh sách phòng khách đang thuê (kèm số ngày còn lại đến NGAY_HET_HAN)
     * và các phòng vừa bị chuyển sang trạng thái Hết hạn.
     */
    public List<PhongThueCanhBao> getPhongDangThueVaCanhBao(int maNd) throws SQLException {
        String sql = "SELECT kt.MA_KHACH, kt.MA_PHONG, p.TEN_PHONG, p.DIA_CHI, p.GIA_THUE, "
                + "p.TRANG_THAI AS TRANG_THAI_PHONG, kt.NGAY_VAO, kt.NGAY_HET_HAN, kt.TRANG_THAI, "
                + "CASE WHEN kt.NGAY_HET_HAN IS NULL THEN 0 "
                + "     ELSE TRUNC(kt.NGAY_HET_HAN) - TRUNC(SYSDATE) END AS SO_NGAY_CON_LAI, "
                + "CASE WHEN EXISTS ("
                + "    SELECT 1 FROM DAT_PHONG dp "
                + "    WHERE dp.MA_ND = kt.MA_ND AND dp.MA_PHONG = kt.MA_PHONG "
                + "      AND dp.LOAI_DON = N'Gia hạn' "
                + "      AND dp.TRANG_THAI IN (N'Chờ chuyển khoản', N'Chờ admin duyệt')"
                + ") THEN 1 ELSE 0 END AS DANG_GIA_HAN "
                + "FROM KHACH_THUE kt "
                + "JOIN PHONG p ON kt.MA_PHONG = p.MA_PHONG "
                + "WHERE kt.MA_ND = ? AND kt.TRANG_THAI IN (N'Đang thuê', N'Hết hạn') "
                + "ORDER BY CASE WHEN kt.TRANG_THAI = N'Đang thuê' THEN 0 ELSE 1 END, "
                + "kt.NGAY_HET_HAN ASC NULLS LAST, kt.MA_KHACH DESC";

        List<PhongThueCanhBao> danhSach = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maNd);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(new PhongThueCanhBao(
                            rs.getInt("MA_KHACH"),
                            rs.getString("MA_PHONG"),
                            rs.getNString("TEN_PHONG"),
                            rs.getNString("DIA_CHI"),
                            rs.getLong("GIA_THUE"),
                            rs.getDate("NGAY_VAO"),
                            rs.getDate("NGAY_HET_HAN"),
                            rs.getNString("TRANG_THAI"),
                            rs.getNString("TRANG_THAI_PHONG"),
                            rs.getLong("SO_NGAY_CON_LAI"),
                            rs.getInt("DANG_GIA_HAN") == 1
                    ));
                }
            }
        }
        return danhSach;
    }

    /**
     * Đổi trạng thái khách sang Đã trả phòng; nếu phòng hết người thuê thì tự động chuyển về Trống.
     */
    public void traPhong(int maKhach) throws SQLException {
        runInTransaction(conn -> {
            String maPhong = null;
            String trangThaiHienTai = null;
            String selectSql = "SELECT MA_PHONG, TRANG_THAI FROM KHACH_THUE WHERE MA_KHACH = ?";
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, maKhach);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Không tìm thấy khách thuê mã " + maKhach + ".");
                    }
                    maPhong = rs.getString("MA_PHONG");
                    trangThaiHienTai = rs.getNString("TRANG_THAI");
                }
            }

            if ("Đã trả phòng".equals(trangThaiHienTai)) {
                throw new SQLException("Khách thuê này đã trả phòng trước đó.");
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE KHACH_THUE SET TRANG_THAI = N'Đã trả phòng' WHERE MA_KHACH = ?")) {
                ps.setInt(1, maKhach);
                ps.executeUpdate();
            }

            dongBoTrangThaiPhong(conn, maPhong);
        });
    }

    /**
     * Xóa khách thuê và cập nhật lại trạng thái phòng nếu phòng không còn ai đang thuê.
     */
    public void delete(int maKhach) throws SQLException {
        runInTransaction(conn -> {
            String maPhong = layMaPhongCuaKhach(conn, maKhach);

            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM KHACH_THUE WHERE MA_KHACH = ?")) {
                ps.setInt(1, maKhach);
                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Không tìm thấy khách thuê mã " + maKhach + " để xóa.");
                }
            }

            dongBoTrangThaiPhong(conn, maPhong);
        });
    }

    private void runInTransaction(SqlWork work) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                work.run(conn);
                conn.commit();
            } catch (SQLException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                throw ex;
            } finally {
                conn.setAutoCommit(originalAutoCommit);
            }
        }
    }

    private void kiemTraTrungCccd(Connection conn, String cccd, Integer excludeMaKhach) throws SQLException {
        String sql = excludeMaKhach == null
                ? "SELECT COUNT(*) FROM KHACH_THUE WHERE CCCD = ?"
                : "SELECT COUNT(*) FROM KHACH_THUE WHERE CCCD = ? AND MA_KHACH <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cccd);
            if (excludeMaKhach != null) {
                ps.setInt(2, excludeMaKhach);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new SQLException("Số CCCD '" + cccd + "' đã tồn tại trong hệ thống.");
                }
            }
        }
    }

    private String layMaPhongCuaKhach(Connection conn, int maKhach) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT MA_PHONG FROM KHACH_THUE WHERE MA_KHACH = ?")) {
            ps.setInt(1, maKhach);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("MA_PHONG") : null;
            }
        }
    }

    /**
     * Đồng bộ trạng thái phòng dựa trên số lượng khách Đang thuê thực tế trong phòng đó.
     */
    private void dongBoTrangThaiPhong(Connection conn, String maPhong) throws SQLException {
        if (maPhong == null || maPhong.isBlank()) {
            return;
        }
        int soKhachDangThue = 0;
        String countSql = "SELECT COUNT(*) FROM KHACH_THUE WHERE MA_PHONG = ? AND TRANG_THAI = N'Đang thuê'";
        try (PreparedStatement ps = conn.prepareStatement(countSql)) {
            ps.setString(1, maPhong);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    soKhachDangThue = rs.getInt(1);
                }
            }
        }

        if (soKhachDangThue > 0) {
            phongDAO.updateTrangThai(conn, maPhong, "Đã thuê");
            return;
        }

        // Chỉ tự động chuyển về Trống nếu phòng đang ở trạng thái Đã thuê (giữ nguyên nếu Đang sửa)
        try (PreparedStatement ps = conn.prepareStatement("SELECT TRANG_THAI FROM PHONG WHERE MA_PHONG = ?")) {
            ps.setString(1, maPhong);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && "Đã thuê".equals(rs.getNString("TRANG_THAI"))) {
                    phongDAO.updateTrangThai(conn, maPhong, "Trống");
                }
            }
        }
    }

    private KhachThue mapRow(ResultSet rs) throws SQLException {
        KhachThue khach = new KhachThue();
        khach.setMaKhach(rs.getInt("MA_KHACH"));
        khach.setHoTen(rs.getNString("HO_TEN"));
        khach.setCccd(rs.getString("CCCD"));
        khach.setSoDienThoai(rs.getString("SO_DIEN_THOAI"));
        khach.setQueQuan(rs.getNString("QUE_QUAN"));
        khach.setNgayVao(rs.getDate("NGAY_VAO"));
        khach.setNgayHetHan(rs.getDate("NGAY_HET_HAN"));
        khach.setMaPhong(rs.getString("MA_PHONG"));
        khach.setTrangThai(rs.getNString("TRANG_THAI"));
        int maNd = rs.getInt("MA_ND");
        khach.setMaNd(rs.wasNull() ? null : maNd);
        return khach;
    }
}
