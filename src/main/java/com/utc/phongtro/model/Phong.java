package com.utc.phongtro.model;

/**
 * Lớp thực thể ánh xạ bảng PHONG trong cơ sở dữ liệu Oracle.
 */
public class Phong {

    private String maPhong;
    private String tenPhong;
    private String loaiPhong;
    private double dienTich;
    private long giaThue;
    private String trangThai;
    private String moTa;
    private String diaChi;

    public Phong() {
        this.trangThai = "Trống";
    }

    public Phong(String maPhong, String tenPhong, String loaiPhong, double dienTich,
                 long giaThue, String trangThai, String moTa) {
        this(maPhong, tenPhong, loaiPhong, dienTich, giaThue, trangThai, moTa, null);
    }

    public Phong(String maPhong, String tenPhong, String loaiPhong, double dienTich,
                 long giaThue, String trangThai, String moTa, String diaChi) {
        this.maPhong = maPhong;
        this.tenPhong = tenPhong;
        this.loaiPhong = loaiPhong;
        this.dienTich = dienTich;
        this.giaThue = giaThue;
        this.trangThai = trangThai;
        this.moTa = moTa;
        this.diaChi = diaChi;
    }

    public String getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(String maPhong) {
        this.maPhong = maPhong;
    }

    public String getTenPhong() {
        return tenPhong;
    }

    public void setTenPhong(String tenPhong) {
        this.tenPhong = tenPhong;
    }

    public String getLoaiPhong() {
        return loaiPhong;
    }

    public void setLoaiPhong(String loaiPhong) {
        this.loaiPhong = loaiPhong;
    }

    public double getDienTich() {
        return dienTich;
    }

    public void setDienTich(double dienTich) {
        this.dienTich = dienTich;
    }

    public long getGiaThue() {
        return giaThue;
    }

    public void setGiaThue(long giaThue) {
        this.giaThue = giaThue;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public String getMoTa() {
        return moTa;
    }

    public void setMoTa(String moTa) {
        this.moTa = moTa;
    }

    public String getDiaChi() {
        return diaChi;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    @Override
    public String toString() {
        return maPhong + " - " + tenPhong;
    }
}
