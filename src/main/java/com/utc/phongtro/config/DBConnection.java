package com.utc.phongtro.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Lớp tiện ích quản lý kết nối tới cơ sở dữ liệu Oracle.
 */
public final class DBConnection {

    private static final String URL = "jdbc:oracle:thin:@//localhost:1521/BTL_PDB";
    private static final String USER = "BTL_phongtro";
    private static final String PASS = "123456";

    private DBConnection() {
    }

    /**
     * Khởi tạo và trả về một kết nối mới tới Oracle Database.
     */
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("oracle.jdbc.OracleDriver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Không tìm thấy Oracle JDBC Driver (ojdbc11).", e);
        }
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
