package com.utc.phongtro.model;

import java.sql.Date;

/**
 * Lớp thực thể ánh xạ bảng HOA_DON trong cơ sở dữ liệu Oracle.
 */
public class HoaDon {

    private int maHd;
    private String maPhong;
    private int thang;
    private int nam;
    private long tienPhong;
    private int soDienCu;
    private int soDienMoi;
    private long donGiaDien;
    private int soNuocCu;
    private int soNuocMoi;
    private long donGiaNuoc;
    private long phiDichVu;
    private long tongTien;
    private Date ngayLap;
    private String trangThai;

    public HoaDon() {
        this.donGiaDien = 3500L;
        this.donGiaNuoc = 25000L;
        this.phiDichVu = 100000L;
        this.trangThai = "Chưa thanh toán";
    }

    public HoaDon(int maHd, String maPhong, int thang, int nam, long tienPhong,
                  int soDienCu, int soDienMoi, long donGiaDien,
                  int soNuocCu, int soNuocMoi, long donGiaNuoc,
                  long phiDichVu, long tongTien, Date ngayLap, String trangThai) {
        this.maHd = maHd;
        this.maPhong = maPhong;
        this.thang = thang;
        this.nam = nam;
        this.tienPhong = tienPhong;
        this.soDienCu = soDienCu;
        this.soDienMoi = soDienMoi;
        this.donGiaDien = donGiaDien;
        this.soNuocCu = soNuocCu;
        this.soNuocMoi = soNuocMoi;
        this.donGiaNuoc = donGiaNuoc;
        this.phiDichVu = phiDichVu;
        this.tongTien = tongTien;
        this.ngayLap = ngayLap;
        this.trangThai = trangThai;
    }

    public int getMaHd() {
        return maHd;
    }

    public void setMaHd(int maHd) {
        this.maHd = maHd;
    }

    public String getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(String maPhong) {
        this.maPhong = maPhong;
    }

    public int getThang() {
        return thang;
    }

    public void setThang(int thang) {
        this.thang = thang;
    }

    public int getNam() {
        return nam;
    }

    public void setNam(int nam) {
        this.nam = nam;
    }

    public long getTienPhong() {
        return tienPhong;
    }

    public void setTienPhong(long tienPhong) {
        this.tienPhong = tienPhong;
    }

    public int getSoDienCu() {
        return soDienCu;
    }

    public void setSoDienCu(int soDienCu) {
        this.soDienCu = soDienCu;
    }

    public int getSoDienMoi() {
        return soDienMoi;
    }

    public void setSoDienMoi(int soDienMoi) {
        this.soDienMoi = soDienMoi;
    }

    public long getDonGiaDien() {
        return donGiaDien;
    }

    public void setDonGiaDien(long donGiaDien) {
        this.donGiaDien = donGiaDien;
    }

    public int getSoNuocCu() {
        return soNuocCu;
    }

    public void setSoNuocCu(int soNuocCu) {
        this.soNuocCu = soNuocCu;
    }

    public int getSoNuocMoi() {
        return soNuocMoi;
    }

    public void setSoNuocMoi(int soNuocMoi) {
        this.soNuocMoi = soNuocMoi;
    }

    public long getDonGiaNuoc() {
        return donGiaNuoc;
    }

    public void setDonGiaNuoc(long donGiaNuoc) {
        this.donGiaNuoc = donGiaNuoc;
    }

    public long getPhiDichVu() {
        return phiDichVu;
    }

    public void setPhiDichVu(long phiDichVu) {
        this.phiDichVu = phiDichVu;
    }

    public long getTongTien() {
        return tongTien;
    }

    public void setTongTien(long tongTien) {
        this.tongTien = tongTien;
    }

    public Date getNgayLap() {
        return ngayLap;
    }

    public void setNgayLap(Date ngayLap) {
        this.ngayLap = ngayLap;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    @Override
    public String toString() {
        return "HĐ " + maPhong + " (" + thang + "/" + nam + ")";
    }
}
