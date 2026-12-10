package com.utc.phongtro.model;

import java.sql.Date;

/**
 * Lớp thực thể ánh xạ bảng KHACH_THUE trong cơ sở dữ liệu Oracle.
 */
public class KhachThue {

    private int maKhach;
    private String hoTen;
    private String cccd;
    private String soDienThoai;
    private String queQuan;
    private Date ngayVao;
    private Date ngayHetHan;
    private String maPhong;
    private String trangThai;
    private Integer maNd;

    public KhachThue() {
        this.trangThai = "Đang thuê";
    }

    public KhachThue(int maKhach, String hoTen, String cccd, String soDienThoai,
                     String queQuan, Date ngayVao, String maPhong, String trangThai) {
        this(maKhach, hoTen, cccd, soDienThoai, queQuan, ngayVao, maPhong, trangThai, null);
    }

    public KhachThue(int maKhach, String hoTen, String cccd, String soDienThoai,
                     String queQuan, Date ngayVao, String maPhong, String trangThai, Integer maNd) {
        this(maKhach, hoTen, cccd, soDienThoai, queQuan, ngayVao, null, maPhong, trangThai, maNd);
    }

    public KhachThue(int maKhach, String hoTen, String cccd, String soDienThoai,
                     String queQuan, Date ngayVao, Date ngayHetHan, String maPhong,
                     String trangThai, Integer maNd) {
        this.maKhach = maKhach;
        this.hoTen = hoTen;
        this.cccd = cccd;
        this.soDienThoai = soDienThoai;
        this.queQuan = queQuan;
        this.ngayVao = ngayVao;
        this.ngayHetHan = ngayHetHan;
        this.maPhong = maPhong;
        this.trangThai = trangThai;
        this.maNd = maNd;
    }

    public int getMaKhach() {
        return maKhach;
    }

    public void setMaKhach(int maKhach) {
        this.maKhach = maKhach;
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

    public Date getNgayVao() {
        return ngayVao;
    }

    public void setNgayVao(Date ngayVao) {
        this.ngayVao = ngayVao;
    }

    public Date getNgayHetHan() {
        return ngayHetHan;
    }

    public void setNgayHetHan(Date ngayHetHan) {
        this.ngayHetHan = ngayHetHan;
    }

    public String getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(String maPhong) {
        this.maPhong = maPhong;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public Integer getMaNd() {
        return maNd;
    }

    public void setMaNd(Integer maNd) {
        this.maNd = maNd;
    }

    @Override
    public String toString() {
        return hoTen + " (" + cccd + ")";
    }
}
