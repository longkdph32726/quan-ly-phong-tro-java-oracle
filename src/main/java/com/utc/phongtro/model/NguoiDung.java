package com.utc.phongtro.model;

/**
 * Lớp thực thể ánh xạ bảng NGUOI_DUNG trong cơ sở dữ liệu Oracle.
 */
public class NguoiDung {

    private int maNd;
    private String tenDangNhap;
    private String matKhau;
    private String hoTen;
    private String vaiTro;

    public NguoiDung() {
        this.vaiTro = "NHAN_VIEN";
    }

    public NguoiDung(int maNd, String tenDangNhap, String matKhau, String hoTen, String vaiTro) {
        this.maNd = maNd;
        this.tenDangNhap = tenDangNhap;
        this.matKhau = matKhau;
        this.hoTen = hoTen;
        this.vaiTro = vaiTro;
    }

    public int getMaNd() {
        return maNd;
    }

    public void setMaNd(int maNd) {
        this.maNd = maNd;
    }

    public String getTenDangNhap() {
        return tenDangNhap;
    }

    public void setTenDangNhap(String tenDangNhap) {
        this.tenDangNhap = tenDangNhap;
    }

    public String getMatKhau() {
        return matKhau;
    }

    public void setMatKhau(String matKhau) {
        this.matKhau = matKhau;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    public String getVaiTro() {
        return vaiTro;
    }

    public void setVaiTro(String vaiTro) {
        this.vaiTro = vaiTro;
    }

    @Override
    public String toString() {
        return hoTen + " (" + vaiTro + ")";
    }
}
