package com.utc.phongtro.model;

import java.sql.Date;

/**
 * Lớp thực thể ánh xạ bảng DAT_PHONG (kèm thông tin phòng hiển thị) trong Oracle Database.
 */
public class DatPhong {

    private int maDat;
    private int maNd;
    private String maPhong;
    private String hoTen;
    private String cccd;
    private String soDienThoai;
    private String queQuan;
    private long soTien;
    private String noiDungCk;
    private Date ngayTao;
    private String trangThai;
    private String loaiDon;

    // Thông tin bổ sung khi JOIN với bảng PHONG
    private String tenPhong;
    private String diaChiPhong;

    public DatPhong() {
        this.trangThai = "Chờ chuyển khoản";
        this.loaiDon = "Thuê mới";
    }

    public DatPhong(int maDat, int maNd, String maPhong, String hoTen, String cccd,
                    String soDienThoai, String queQuan, long soTien, String noiDungCk,
                    Date ngayTao, String trangThai) {
        this(maDat, maNd, maPhong, hoTen, cccd, soDienThoai, queQuan, soTien,
                noiDungCk, ngayTao, trangThai, "Thuê mới");
    }

    public DatPhong(int maDat, int maNd, String maPhong, String hoTen, String cccd,
                    String soDienThoai, String queQuan, long soTien, String noiDungCk,
                    Date ngayTao, String trangThai, String loaiDon) {
        this.maDat = maDat;
        this.maNd = maNd;
        this.maPhong = maPhong;
        this.hoTen = hoTen;
        this.cccd = cccd;
        this.soDienThoai = soDienThoai;
        this.queQuan = queQuan;
        this.soTien = soTien;
        this.noiDungCk = noiDungCk;
        this.ngayTao = ngayTao;
        this.trangThai = trangThai;
        this.loaiDon = loaiDon;
    }

    public int getMaDat() {
        return maDat;
    }

    public void setMaDat(int maDat) {
        this.maDat = maDat;
    }

    public int getMaNd() {
        return maNd;
    }

    public void setMaNd(int maNd) {
        this.maNd = maNd;
    }

    public String getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(String maPhong) {
        this.maPhong = maPhong;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    public String getCccd() {
        return cccd;
    }

    public void setCccd(String cccd) {
        this.cccd = cccd;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public String getQueQuan() {
        return queQuan;
    }

    public void setQueQuan(String queQuan) {
        this.queQuan = queQuan;
    }

    public long getSoTien() {
        return soTien;
    }

    public void setSoTien(long soTien) {
        this.soTien = soTien;
    }

    public String getNoiDungCk() {
        return noiDungCk;
    }

    public void setNoiDungCk(String noiDungCk) {
        this.noiDungCk = noiDungCk;
    }

    public Date getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(Date ngayTao) {
        this.ngayTao = ngayTao;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public String getLoaiDon() {
        return loaiDon;
    }

    public void setLoaiDon(String loaiDon) {
        this.loaiDon = loaiDon;
    }

    public String getTenPhong() {
        return tenPhong;
    }

    public void setTenPhong(String tenPhong) {
        this.tenPhong = tenPhong;
    }

    public String getDiaChiPhong() {
        return diaChiPhong;
    }

    public void setDiaChiPhong(String diaChiPhong) {
        this.diaChiPhong = diaChiPhong;
    }

    @Override
    public String toString() {
        return "Đơn #" + maDat + " - " + maPhong + " (" + trangThai + ")";
    }
}
