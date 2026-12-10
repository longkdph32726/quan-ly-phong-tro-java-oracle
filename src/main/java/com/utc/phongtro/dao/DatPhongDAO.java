package com.utc.phongtro.dao;

import com.utc.phongtro.config.DBConnection;
import com.utc.phongtro.model.DatPhong;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Lớp DAO xử lý nghiệp vụ đặt phòng online, chuyển khoản QR và duyệt đơn trên bảng DAT_PHONG.
 */
public class DatPhongDAO {

    private static final String SELECT_JOIN =
            "SELECT dp.MA_DAT, dp.MA_ND, dp.MA_PHONG, dp.HO_TEN, dp.CCCD, dp.SO_DIEN_THOAI, "
            + "dp.QUE_QUAN, dp.SO_TIEN, dp.NOI_DUNG_CK, dp.NGAY_TAO, dp.TRANG_THAI, dp.LOAI_DON, "
            + "p.TEN_PHONG, p.DIA_CHI "
            + "FROM DAT_PHONG dp "
            + "JOIN PHONG p ON dp.MA_PHONG = p.MA_PHONG";

    private final PhongDAO phongDAO = new PhongDAO();

    @FunctionalInterface
    private interface SqlWork<T> {
        T run(Connection conn) throws SQLException;
    }

    /**
     * Tạo đơn đặt phòng mới (sinh mã NOI_DUNG_CK duy nhất, trạng thái Chờ chuyển khoản)
     * và chuyển trạng thái phòng sang Chờ duyệt trong cùng transaction.
     */
    public DatPhong taoDonDatPhong(DatPhong dp) throws SQLException {
        String maPhong = dp.getMaPhong() != null ? dp.getMaPhong().trim().toUpperCase() : "";
        String cccd = dp.getCccd() != null ? dp.getCccd().trim() : "";
        return runInTransaction(conn -> {
            // Chặn ngay khi khách đặt phòng bằng CCCD đang thuê phòng khác (do CCCD là UNIQUE trên KHACH_THUE)
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT MA_PHONG FROM KHACH_THUE WHERE CCCD = ? AND TRANG_THAI = N'Đang thuê'")) {
                ps.setString(1, cccd);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        throw new SQLException("Số CCCD '" + cccd + "' hiện đang thuê phòng "
                                + rs.getString("MA_PHONG") + ", không thể đặt thêm phòng mới.");
                    }
                }
            }

            long giaThuePhong;
            String checkRoomSql = "SELECT TRANG_THAI, GIA_THUE FROM PHONG WHERE MA_PHONG = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(checkRoomSql)) {
                ps.setString(1, maPhong);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Không tìm thấy phòng " + maPhong + ".");
                    }
                    String trangThaiPhong = rs.getNString("TRANG_THAI");
                    if (!"Trống".equals(trangThaiPhong)) {
                        throw new SQLException("Phòng " + maPhong + " hiện không còn trống (trạng thái: "
                                + trangThaiPhong + ").");
                    }
                    giaThuePhong = rs.getLong("GIA_THUE");
                }
            }

            long soTien = dp.getSoTien() > 0 ? dp.getSoTien() : giaThuePhong;
            String loaiDon = dp.getLoaiDon() != null && !dp.getLoaiDon().isBlank()
                    ? dp.getLoaiDon().trim()
                    : "Thuê mới";
            String noiDungCk = taoNoiDungCkDuyNhat(conn, "THUE", maPhong, dp.getMaNd());
            Date ngayTao = dp.getNgayTao() != null ? dp.getNgayTao() : new Date(System.currentTimeMillis());

            String insertSql = "INSERT INTO DAT_PHONG "
                    + "(MA_ND, MA_PHONG, HO_TEN, CCCD, SO_DIEN_THOAI, QUE_QUAN, SO_TIEN, "
                    + "NOI_DUNG_CK, NGAY_TAO, TRANG_THAI, LOAI_DON) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, N'Chờ chuyển khoản', ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql, new String[]{"MA_DAT"})) {
                ps.setInt(1, dp.getMaNd());
                ps.setString(2, maPhong);
                ps.setNString(3, dp.getHoTen().trim());
                ps.setString(4, dp.getCccd().trim());
                ps.setString(5, dp.getSoDienThoai().trim());
                ps.setNString(6, dp.getQueQuan() != null ? dp.getQueQuan().trim() : null);
                ps.setLong(7, soTien);
                ps.setString(8, noiDungCk);
                ps.setDate(9, ngayTao);
                ps.setNString(10, loaiDon);
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        dp.setMaDat(keys.getInt(1));
                    }
                }
            }

            phongDAO.updateTrangThai(conn, maPhong, "Chờ duyệt");

            dp.setMaPhong(maPhong);
            dp.setSoTien(soTien);
            dp.setNoiDungCk(noiDungCk);
            dp.setNgayTao(ngayTao);
            dp.setTrangThai("Chờ chuyển khoản");
            dp.setLoaiDon(loaiDon);
            return dp;
        });
    }

    /**
     * Tạo đơn gia hạn thuê phòng cho khách đang thuê: lấy thông tin từ KHACH_THUE và GIA_THUE từ PHONG,
     * sinh NOI_DUNG_CK dạng "GIAHAN <MA_PHONG> ND<MA_ND> <4 số>" và giữ nguyên PHONG.TRANG_THAI = 'Đã thuê'.
     */
    public DatPhong taoDonGiaHan(int maNd, String maPhongInput) throws SQLException {
        String maPhong = maPhongInput != null ? maPhongInput.trim().toUpperCase() : "";
        return runInTransaction(conn -> {
            String tenPhong;
            String diaChi;
            long giaThuePhong;
            String roomSql = "SELECT TEN_PHONG, DIA_CHI, GIA_THUE, TRANG_THAI FROM PHONG WHERE MA_PHONG = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(roomSql)) {
                ps.setString(1, maPhong);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Không tìm thấy phòng " + maPhong + ".");
                    }
                    String trangThaiPhong = rs.getNString("TRANG_THAI");
                    if (!"Đã thuê".equals(trangThaiPhong)) {
                        throw new SQLException("Chỉ có thể gia hạn phòng đang ở trạng thái Đã thuê (hiện tại: "
                                + trangThaiPhong + ").");
                    }
                    tenPhong = rs.getNString("TEN_PHONG");
                    diaChi = rs.getNString("DIA_CHI");
                    giaThuePhong = rs.getLong("GIA_THUE");
                }
            }

            String hoTen;
            String cccd;
            String sdt;
            String queQuan;
            String khachSql = "SELECT HO_TEN, CCCD, SO_DIEN_THOAI, QUE_QUAN FROM KHACH_THUE "
                    + "WHERE MA_ND = ? AND MA_PHONG = ? AND TRANG_THAI = N'Đang thuê' "
                    + "ORDER BY MA_KHACH DESC FETCH FIRST 1 ROWS ONLY";
            try (PreparedStatement ps = conn.prepareStatement(khachSql)) {
                ps.setInt(1, maNd);
                ps.setString(2, maPhong);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Không tìm thấy hợp đồng Đang thuê của bạn tại phòng " + maPhong + ".");
                    }
                    hoTen = rs.getNString("HO_TEN");
                    cccd = rs.getString("CCCD");
                    sdt = rs.getString("SO_DIEN_THOAI");
                    queQuan = rs.getNString("QUE_QUAN");
                }
            }

            String dupSql = "SELECT COUNT(*) FROM DAT_PHONG WHERE MA_ND = ? AND MA_PHONG = ? "
                    + "AND LOAI_DON = N'Gia hạn' AND TRANG_THAI IN (N'Chờ chuyển khoản', N'Chờ admin duyệt')";
            try (PreparedStatement ps = conn.prepareStatement(dupSql)) {
                ps.setInt(1, maNd);
                ps.setString(2, maPhong);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new SQLException("Phòng " + maPhong + " hiện đã có đơn gia hạn đang chờ xử lý.");
                    }
                }
            }

            String noiDungCk = taoNoiDungCkDuyNhat(conn, "GIAHAN", maPhong, maNd);
            Date ngayTao = new Date(System.currentTimeMillis());

            DatPhong dp = new DatPhong();
            dp.setMaNd(maNd);
            dp.setMaPhong(maPhong);
            dp.setHoTen(hoTen);
            dp.setCccd(cccd);
            dp.setSoDienThoai(sdt);
            dp.setQueQuan(queQuan);
            dp.setSoTien(giaThuePhong);
            dp.setNoiDungCk(noiDungCk);
            dp.setNgayTao(ngayTao);
            dp.setTrangThai("Chờ chuyển khoản");
            dp.setLoaiDon("Gia hạn");
            dp.setTenPhong(tenPhong);
            dp.setDiaChiPhong(diaChi);

            String insertSql = "INSERT INTO DAT_PHONG "
                    + "(MA_ND, MA_PHONG, HO_TEN, CCCD, SO_DIEN_THOAI, QUE_QUAN, SO_TIEN, "
                    + "NOI_DUNG_CK, NGAY_TAO, TRANG_THAI, LOAI_DON) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, N'Chờ chuyển khoản', N'Gia hạn')";
            try (PreparedStatement ps = conn.prepareStatement(insertSql, new String[]{"MA_DAT"})) {
                ps.setInt(1, maNd);
                ps.setString(2, maPhong);
                ps.setNString(3, hoTen);
                ps.setString(4, cccd);
                ps.setString(5, sdt);
                ps.setNString(6, queQuan);
                ps.setLong(7, giaThuePhong);
                ps.setString(8, noiDungCk);
                ps.setDate(9, ngayTao);
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        dp.setMaDat(keys.getInt(1));
                    }
                }
            }

            // Giữ nguyên PHONG.TRANG_THAI = 'Đã thuê' khi tạo đơn gia hạn
            return dp;
        });
    }

    /**
     * Tìm đơn gia hạn đang ở trạng thái Chờ chuyển khoản hoặc Chờ admin duyệt của khách cho một phòng (nếu có).
     */
    public DatPhong getDonGiaHanDangCho(int maNd, String maPhongInput) throws SQLException {
        String maPhong = maPhongInput != null ? maPhongInput.trim().toUpperCase() : "";
        String sql = SELECT_JOIN + " WHERE dp.MA_ND = ? AND dp.MA_PHONG = ? "
                + "AND dp.LOAI_DON = N'Gia hạn' "
                + "AND dp.TRANG_THAI IN (N'Chờ chuyển khoản', N'Chờ admin duyệt') "
                + "ORDER BY dp.MA_DAT DESC FETCH FIRST 1 ROWS ONLY";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maNd);
            ps.setString(2, maPhong);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * Khách hàng xác nhận đã chuyển khoản: đổi trạng thái đơn sang Chờ admin duyệt
     * và tự động tạo (hoặc cập nhật nếu đã có kỳ tháng/năm đó) hóa đơn Chưa thanh toán trong cùng transaction.
     */
    public void baoDaChuyenKhoan(int maDat) throws SQLException {
        runInTransaction(conn -> {
            int maNd;
            String maPhong;
            long soTien;
            Date ngayTao;
            String trangThai;
            String loaiDon;
            String noiDungCk;

            String checkSql = "SELECT MA_ND, MA_PHONG, SO_TIEN, NGAY_TAO, TRANG_THAI, LOAI_DON, NOI_DUNG_CK "
                    + "FROM DAT_PHONG WHERE MA_DAT = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setInt(1, maDat);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Không tìm thấy đơn đặt phòng #" + maDat + ".");
                    }
                    maNd = rs.getInt("MA_ND");
                    maPhong = rs.getString("MA_PHONG");
                    soTien = rs.getLong("SO_TIEN");
                    ngayTao = rs.getDate("NGAY_TAO");
                    trangThai = rs.getNString("TRANG_THAI");
                    loaiDon = rs.getNString("LOAI_DON");
                    noiDungCk = rs.getString("NOI_DUNG_CK");
                }
            }

            if (!"Chờ chuyển khoản".equals(trangThai)) {
                throw new SQLException("Không thể báo chuyển khoản vì đơn đang ở trạng thái: " + trangThai);
            }
            boolean laGiaHan = isDonGiaHan(loaiDon, noiDungCk);
            if (laGiaHan) {
                kiemTraKhachConThueDeGiaHan(conn, maNd, maPhong);
            }

            String updateSql = "UPDATE DAT_PHONG SET TRANG_THAI = N'Chờ admin duyệt' WHERE MA_DAT = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setInt(1, maDat);
                ps.executeUpdate();
            }

            YearMonth startYm = xacDinhKyHoaDonBatDau(conn, maPhong, maNd, ngayTao, laGiaHan);
            YearMonth freeYm = timKyHoaDonTrong(conn, maPhong, startYm);
            insertHoaDonDatPhong(conn, maPhong, freeYm.getMonthValue(), freeYm.getYear(), soTien, "Chưa thanh toán");
            return null;
        });
    }

    /**
     * Lấy danh sách đơn đặt phòng của một tài khoản khách thuê (kèm tên phòng, địa chỉ).
     */
    public List<DatPhong> getByNguoiDung(int maNd) throws SQLException {
        String sql = SELECT_JOIN + " WHERE dp.MA_ND = ? ORDER BY dp.MA_DAT DESC";
        List<DatPhong> danhSach = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maNd);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(mapRow(rs));
                }
            }
        }
        return danhSach;
    }

    /**
     * Lấy toàn bộ đơn đặt phòng (hỗ trợ lọc theo trạng thái) cho Admin/Nhân viên quản lý.
     */
    public List<DatPhong> getAll(String trangThaiFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_JOIN).append(" WHERE 1=1");
        boolean hasFilter = trangThaiFilter != null && !trangThaiFilter.trim().isEmpty()
                && !"Tất cả".equalsIgnoreCase(trangThaiFilter.trim());
        if (hasFilter) {
            sql.append(" AND dp.TRANG_THAI = ?");
        }
        sql.append(" ORDER BY CASE WHEN dp.TRANG_THAI = N'Chờ admin duyệt' THEN 0 "
                + "WHEN dp.TRANG_THAI = N'Chờ chuyển khoản' THEN 1 ELSE 2 END, dp.MA_DAT DESC");

        List<DatPhong> danhSach = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (hasFilter) {
                ps.setNString(1, trangThaiFilter.trim());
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
     * Admin xác nhận đã nhận tiền:
     * - Với Thuê mới: đổi phòng Đã thuê, tạo khách thuê với NGAY_HET_HAN = ADD_MONTHS(SYSDATE, 1) và chốt hóa đơn.
     * - Với Gia hạn: cộng thêm 1 tháng NGAY_HET_HAN cho khách đang thuê và chốt hóa đơn tháng tiếp theo.
     */
    public void adminXacNhanThanhToan(int maDat) throws SQLException {
        runInTransaction(conn -> {
            int maNd;
            String maPhong;
            String hoTen;
            String cccd;
            String sdt;
            String queQuan;
            long soTien;
            Date ngayTao;
            String trangThai;
            String loaiDon;
            String noiDungCk;

            String selectSql = "SELECT MA_ND, MA_PHONG, HO_TEN, CCCD, SO_DIEN_THOAI, QUE_QUAN, "
                    + "SO_TIEN, NGAY_TAO, TRANG_THAI, LOAI_DON, NOI_DUNG_CK "
                    + "FROM DAT_PHONG WHERE MA_DAT = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, maDat);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Không tìm thấy đơn đặt phòng #" + maDat + ".");
                    }
                    maNd = rs.getInt("MA_ND");
                    maPhong = rs.getString("MA_PHONG");
                    hoTen = rs.getNString("HO_TEN");
                    cccd = rs.getString("CCCD");
                    sdt = rs.getString("SO_DIEN_THOAI");
                    queQuan = rs.getNString("QUE_QUAN");
                    soTien = rs.getLong("SO_TIEN");
                    ngayTao = rs.getDate("NGAY_TAO");
                    trangThai = rs.getNString("TRANG_THAI");
                    loaiDon = rs.getNString("LOAI_DON");
                    noiDungCk = rs.getString("NOI_DUNG_CK");
                }
            }

            if ("Thanh toán thành công".equals(trangThai)) {
                throw new SQLException("Đơn đặt phòng #" + maDat + " đã được xác nhận trước đó.");
            }
            if ("Đã hủy".equals(trangThai)) {
                throw new SQLException("Không thể duyệt đơn đặt phòng đã bị hủy.");
            }

            boolean laGiaHan = isDonGiaHan(loaiDon, noiDungCk);

            // Xác định kỳ hóa đơn khởi điểm trước khi cập nhật NGAY_HET_HAN để khớp với hóa đơn nháp đã tạo
            YearMonth startYm = xacDinhKyHoaDonBatDau(conn, maPhong, maNd, ngayTao, laGiaHan);
            boolean daBaoChuyenKhoan = "Chờ admin duyệt".equals(trangThai);

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE DAT_PHONG SET TRANG_THAI = N'Thanh toán thành công' WHERE MA_DAT = ?")) {
                ps.setInt(1, maDat);
                ps.executeUpdate();
            }

            if (laGiaHan) {
                giaHanNgayHetHanKhachThue(conn, maNd, maPhong);
            } else {
                String checkRoomSql = "SELECT TRANG_THAI FROM PHONG WHERE MA_PHONG = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(checkRoomSql)) {
                    ps.setString(1, maPhong);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Không tìm thấy phòng " + maPhong + ".");
                        }
                        String ttPhong = rs.getNString("TRANG_THAI");
                        if (!"Trống".equals(ttPhong) && !"Chờ duyệt".equals(ttPhong)) {
                            throw new SQLException("Không thể duyệt thuê mới vì phòng " + maPhong
                                    + " hiện đang ở trạng thái '" + ttPhong + "'.");
                        }
                    }
                }
                phongDAO.updateTrangThai(conn, maPhong, "Đã thuê");
                taoHoacCapNhatKhachThue(conn, maNd, maPhong, hoTen, cccd, sdt, queQuan);
            }

            xacNhanHoacTaoHoaDonDaThanhToan(conn, maPhong, startYm, soTien, daBaoChuyenKhoan);
            return null;
        });
    }

    /**
     * Hủy đơn đặt phòng trong transaction, xóa hóa đơn nháp Chưa thanh toán (nếu có);
     * chỉ trả phòng về Trống với đơn Thuê mới (tuyệt đối không trả phòng về Trống nếu là đơn Gia hạn).
     */
    public void huyDonDatPhong(int maDat) throws SQLException {
        runInTransaction(conn -> {
            int maNd;
            String maPhong;
            Date ngayTao;
            String trangThai;
            String loaiDon;
            String noiDungCk;

            String selectSql = "SELECT MA_ND, MA_PHONG, NGAY_TAO, TRANG_THAI, LOAI_DON, NOI_DUNG_CK "
                    + "FROM DAT_PHONG WHERE MA_DAT = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, maDat);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Không tìm thấy đơn đặt phòng #" + maDat + ".");
                    }
                    maNd = rs.getInt("MA_ND");
                    maPhong = rs.getString("MA_PHONG");
                    ngayTao = rs.getDate("NGAY_TAO");
                    trangThai = rs.getNString("TRANG_THAI");
                    loaiDon = rs.getNString("LOAI_DON");
                    noiDungCk = rs.getString("NOI_DUNG_CK");
                }
            }

            if ("Thanh toán thành công".equals(trangThai)) {
                throw new SQLException("Không thể hủy đơn đặt phòng đã thanh toán thành công.");
            }
            if ("Đã hủy".equals(trangThai)) {
                throw new SQLException("Đơn đặt phòng này đã được hủy trước đó.");
            }

            boolean laGiaHan = isDonGiaHan(loaiDon, noiDungCk);
            YearMonth startYm = xacDinhKyHoaDonBatDau(conn, maPhong, maNd, ngayTao, laGiaHan);
            boolean daBaoChuyenKhoan = "Chờ admin duyệt".equals(trangThai);

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE DAT_PHONG SET TRANG_THAI = N'Đã hủy' WHERE MA_DAT = ?")) {
                ps.setInt(1, maDat);
                ps.executeUpdate();
            }

            if (!laGiaHan) {
                // Chỉ trả phòng về Trống với đơn Thuê mới khi phòng đang ở trạng thái Chờ duyệt
                try (PreparedStatement ps = conn.prepareStatement("SELECT TRANG_THAI FROM PHONG WHERE MA_PHONG = ?")) {
                    ps.setString(1, maPhong);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && "Chờ duyệt".equals(rs.getNString("TRANG_THAI"))) {
                            phongDAO.updateTrangThai(conn, maPhong, "Trống");
                        }
                    }
                }
            }

            if (daBaoChuyenKhoan) {
                xoaHoaDonNhapDatPhong(conn, maPhong, startYm);
            }
            return null;
        });
    }

    private boolean isDonGiaHan(String loaiDon, String noiDungCk) {
        if (loaiDon != null && "Gia hạn".equalsIgnoreCase(loaiDon.trim())) {
            return true;
        }
        return noiDungCk != null && noiDungCk.trim().toUpperCase().startsWith("GIAHAN ");
    }

    private YearMonth xacDinhKyHoaDonBatDau(Connection conn, String maPhong, int maNd,
                                            Date ngayTao, boolean laGiaHan) throws SQLException {
        LocalDate baseDate = ngayTao != null ? ngayTao.toLocalDate() : LocalDate.now();
        YearMonth ymBase = YearMonth.from(baseDate);
        if (!laGiaHan) {
            return ymBase;
        }

        Date ngayHetHan = layNgayHetHanKhachDangThue(conn, maPhong, maNd);
        if (ngayHetHan != null) {
            YearMonth ymHetHan = YearMonth.from(ngayHetHan.toLocalDate());
            if (ymHetHan.isAfter(ymBase)) {
                return ymHetHan;
            }
        }
        return ymBase.plusMonths(1);
    }

    private YearMonth timKyHoaDonTrong(Connection conn, String maPhong, YearMonth startYm) throws SQLException {
        YearMonth candidate = startYm;
        for (int i = 0; i < 240; i++) {
            if (timMaHoaDonTheoKy(conn, maPhong, candidate.getMonthValue(), candidate.getYear()) == null) {
                return candidate;
            }
            candidate = candidate.plusMonths(1);
        }
        throw new SQLException("Không tìm thấy kỳ hóa đơn trống hợp lệ cho phòng " + maPhong + ".");
    }

    private Date layNgayHetHanKhachDangThue(Connection conn, String maPhong, int maNd) throws SQLException {
        String sql = "SELECT NGAY_HET_HAN FROM KHACH_THUE "
                + "WHERE MA_PHONG = ? AND TRANG_THAI = N'Đang thuê' "
                + "ORDER BY CASE WHEN MA_ND = ? THEN 0 ELSE 1 END, MA_KHACH DESC "
                + "FETCH FIRST 1 ROWS ONLY";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhong);
            ps.setInt(2, maNd);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDate("NGAY_HET_HAN") : null;
            }
        }
    }

    private void kiemTraKhachConThueDeGiaHan(Connection conn, int maNd, String maPhong) throws SQLException {
        String sql = "SELECT COUNT(*) FROM KHACH_THUE "
                + "WHERE MA_PHONG = ? AND TRANG_THAI = N'Đang thuê' AND (MA_ND = ? OR MA_ND IS NULL)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhong);
            ps.setInt(2, maNd);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getInt(1) == 0) {
                    throw new SQLException("Hợp đồng thuê phòng " + maPhong
                            + " đã hết hạn hoặc không còn hiệu lực để gia hạn.");
                }
            }
        }
    }

    private void giaHanNgayHetHanKhachThue(Connection conn, int maNd, String maPhong) throws SQLException {
        Integer maKhach = null;
        String findSql = "SELECT MA_KHACH FROM KHACH_THUE "
                + "WHERE MA_PHONG = ? AND TRANG_THAI = N'Đang thuê' AND (MA_ND = ? OR MA_ND IS NULL) "
                + "ORDER BY CASE WHEN MA_ND = ? THEN 0 ELSE 1 END, MA_KHACH DESC FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setString(1, maPhong);
            ps.setInt(2, maNd);
            ps.setInt(3, maNd);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    maKhach = rs.getInt("MA_KHACH");
                }
            }
        }
        if (maKhach == null) {
            throw new SQLException("Không tìm thấy hợp đồng Đang thuê của khách tại phòng " + maPhong + " để gia hạn.");
        }

        // Chỉ cập nhật cộng thêm 1 tháng NGAY_HET_HAN trên đúng bản ghi KHACH_THUE hiện tại, không tạo dòng mới
        String updateSql = "UPDATE KHACH_THUE "
                + "SET NGAY_HET_HAN = ADD_MONTHS(GREATEST(NVL(NGAY_HET_HAN, SYSDATE), SYSDATE), 1) "
                + "WHERE MA_KHACH = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setInt(1, maKhach);
            ps.executeUpdate();
        }
    }

    private Integer timMaHoaDonTheoKy(Connection conn, String maPhong, int thang, int nam) throws SQLException {
        String sql = "SELECT MA_HD FROM HOA_DON WHERE MA_PHONG = ? AND THANG = ? AND NAM = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhong);
            ps.setInt(2, thang);
            ps.setInt(3, nam);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("MA_HD") : null;
            }
        }
    }

    private void insertHoaDonDatPhong(Connection conn, String maPhong, int thang, int nam,
                                      long soTien, String trangThaiHoaDon) throws SQLException {
        String insertSql = "INSERT INTO HOA_DON "
                + "(MA_PHONG, THANG, NAM, TIEN_PHONG, SO_DIEN_CU, SO_DIEN_MOI, "
                + "SO_NUOC_CU, SO_NUOC_MOI, PHI_DICH_VU, TONG_TIEN, NGAY_LAP, TRANG_THAI) "
                + "VALUES (?, ?, ?, ?, 0, 0, 0, 0, 0, ?, SYSDATE, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            ps.setString(1, maPhong);
            ps.setInt(2, thang);
            ps.setInt(3, nam);
            ps.setLong(4, soTien);
            ps.setLong(5, soTien);
            ps.setNString(6, trangThaiHoaDon);
            ps.executeUpdate();
        }
    }

    private Integer timMaHoaDonNhap(Connection conn, String maPhong, YearMonth startYm) throws SQLException {
        String sql = "SELECT MA_HD FROM HOA_DON "
                + "WHERE MA_PHONG = ? "
                + "AND (NAM > ? OR (NAM = ? AND THANG >= ?)) "
                + "AND TRANG_THAI = N'Chưa thanh toán' "
                + "AND NVL(SO_DIEN_CU, 0) = 0 AND NVL(SO_DIEN_MOI, 0) = 0 "
                + "AND NVL(SO_NUOC_CU, 0) = 0 AND NVL(SO_NUOC_MOI, 0) = 0 "
                + "AND NVL(PHI_DICH_VU, 0) = 0 "
                + "ORDER BY NAM ASC, THANG ASC FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhong);
            ps.setInt(2, startYm.getYear());
            ps.setInt(3, startYm.getYear());
            ps.setInt(4, startYm.getMonthValue());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("MA_HD") : null;
            }
        }
    }

    private void xacNhanHoacTaoHoaDonDaThanhToan(Connection conn, String maPhong,
                                                 YearMonth startYm, long soTien,
                                                 boolean daBaoChuyenKhoan) throws SQLException {
        if (daBaoChuyenKhoan) {
            Integer maHdNhap = timMaHoaDonNhap(conn, maPhong, startYm);
            if (maHdNhap != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE HOA_DON SET TIEN_PHONG = ?, TONG_TIEN = ?, NGAY_LAP = SYSDATE, "
                        + "TRANG_THAI = N'Đã thanh toán' WHERE MA_HD = ?")) {
                    ps.setLong(1, soTien);
                    ps.setLong(2, soTien);
                    ps.setInt(3, maHdNhap);
                    ps.executeUpdate();
                }
                return;
            }
        }
        YearMonth freeYm = timKyHoaDonTrong(conn, maPhong, startYm);
        insertHoaDonDatPhong(conn, maPhong, freeYm.getMonthValue(), freeYm.getYear(), soTien, "Đã thanh toán");
    }

    private void xoaHoaDonNhapDatPhong(Connection conn, String maPhong, YearMonth startYm) throws SQLException {
        Integer maHdNhap = timMaHoaDonNhap(conn, maPhong, startYm);
        if (maHdNhap == null) {
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM HOA_DON WHERE MA_HD = ?")) {
            ps.setInt(1, maHdNhap);
            ps.executeUpdate();
        }
    }

    private void taoHoacCapNhatKhachThue(Connection conn, int maNd, String maPhong,
                                         String hoTen, String cccd, String sdt, String queQuan) throws SQLException {
        Integer existingMaKhach = null;
        String existingTrangThai = null;
        String checkSql = "SELECT MA_KHACH, TRANG_THAI FROM KHACH_THUE WHERE CCCD = ?";
        try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
            ps.setString(1, cccd);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    existingMaKhach = rs.getInt("MA_KHACH");
                    existingTrangThai = rs.getNString("TRANG_THAI");
                }
            }
        }

        if (existingMaKhach != null) {
            if ("Đang thuê".equals(existingTrangThai)) {
                throw new SQLException("Khách thuê có CCCD " + cccd + " hiện đang thuê một phòng khác.");
            }
            String updateKhachSql = "UPDATE KHACH_THUE SET HO_TEN = ?, SO_DIEN_THOAI = ?, QUE_QUAN = ?, "
                    + "NGAY_VAO = SYSDATE, NGAY_HET_HAN = ADD_MONTHS(SYSDATE, 1), "
                    + "MA_PHONG = ?, TRANG_THAI = N'Đang thuê', MA_ND = ? WHERE MA_KHACH = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateKhachSql)) {
                ps.setNString(1, hoTen);
                ps.setString(2, sdt);
                ps.setNString(3, queQuan);
                ps.setString(4, maPhong);
                ps.setInt(5, maNd);
                ps.setInt(6, existingMaKhach);
                ps.executeUpdate();
            }
            return;
        }

        String insertKhachSql = "INSERT INTO KHACH_THUE "
                + "(HO_TEN, CCCD, SO_DIEN_THOAI, QUE_QUAN, NGAY_VAO, NGAY_HET_HAN, MA_PHONG, TRANG_THAI, MA_ND) "
                + "VALUES (?, ?, ?, ?, SYSDATE, ADD_MONTHS(SYSDATE, 1), ?, N'Đang thuê', ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertKhachSql)) {
            ps.setNString(1, hoTen);
            ps.setString(2, cccd);
            ps.setString(3, sdt);
            ps.setNString(4, queQuan);
            ps.setString(5, maPhong);
            ps.setInt(6, maNd);
            ps.executeUpdate();
        }
    }

    private String taoNoiDungCkDuyNhat(Connection conn, String prefix, String maPhong, int maNd) throws SQLException {
        for (int attempt = 0; attempt < 10; attempt++) {
            int rand = ThreadLocalRandom.current().nextInt(1000, 10000);
            String candidate = prefix + " " + maPhong + " ND" + maNd + " " + rand;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM DAT_PHONG WHERE NOI_DUNG_CK = ?")) {
                ps.setString(1, candidate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) == 0) {
                        return candidate;
                    }
                }
            }
        }
        return prefix + " " + maPhong + " ND" + maNd + " " + (System.currentTimeMillis() % 100000);
    }

    private <T> T runInTransaction(SqlWork<T> work) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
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

    private DatPhong mapRow(ResultSet rs) throws SQLException {
        DatPhong dp = new DatPhong();
        dp.setMaDat(rs.getInt("MA_DAT"));
        dp.setMaNd(rs.getInt("MA_ND"));
        dp.setMaPhong(rs.getString("MA_PHONG"));
        dp.setHoTen(rs.getNString("HO_TEN"));
        dp.setCccd(rs.getString("CCCD"));
        dp.setSoDienThoai(rs.getString("SO_DIEN_THOAI"));
        dp.setQueQuan(rs.getNString("QUE_QUAN"));
        dp.setSoTien(rs.getLong("SO_TIEN"));
        dp.setNoiDungCk(rs.getString("NOI_DUNG_CK"));
        dp.setNgayTao(rs.getDate("NGAY_TAO"));
        dp.setTrangThai(rs.getNString("TRANG_THAI"));
        String loaiDon = rs.getNString("LOAI_DON");
        dp.setLoaiDon(isDonGiaHan(loaiDon, dp.getNoiDungCk()) ? "Gia hạn" : "Thuê mới");
        dp.setTenPhong(rs.getNString("TEN_PHONG"));
        dp.setDiaChiPhong(rs.getNString("DIA_CHI"));
        return dp;
    }
}
