package com.utc.phongtro.util;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Tiện ích cấu hình tài khoản nhận chuyển khoản, sinh URL và tải ảnh VietQR chuẩn ngân hàng.
 */
public final class VietQRUtil {

    public static final String BANK_ID = "MB";
    public static final String BANK_NAME = "MB Bank";
    public static final String ACCOUNT_NO = "081838956666";
    public static final String ACCOUNT_NAME = "KHUAT DINH LONG";

    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36";
    private static final String ACCEPT_HEADER =
            "image/png,image/*;q=0.9,*/*;q=0.8";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private VietQRUtil() {
    }

    /**
     * Tạo URL ảnh VietQR dạng compact2 với số tiền nguyên long, nội dung CK và tên chủ tài khoản mã hóa chuẩn.
     */
    public static String taoUrlVietQR(long soTien, String noiDungCk) {
        long soTienLong = Math.max(0L, soTien);
        String safeNoiDung = noiDungCk != null ? noiDungCk.trim() : "";
        String noiDungEncoded = encodeParam(safeNoiDung);
        String accountNameEncoded = encodeParam(ACCOUNT_NAME);

        return "https://img.vietqr.io/image/" + BANK_ID + "-" + ACCOUNT_NO + "-compact2.png"
                + "?amount=" + Long.toString(soTienLong)
                + "&addInfo=" + noiDungEncoded
                + "&accountName=" + accountNameEncoded;
    }

    /**
     * Tải ảnh mã VietQR bằng java.net.http.HttpClient với timeout 10 giây và chuyển thành BufferedImage.
     */
    public static BufferedImage taiAnhQR(long soTien, String noiDung) throws Exception {
        String qrUrl = taoUrlVietQR(soTien, noiDung);
        System.out.println("[VietQR] URL: " + qrUrl);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(qrUrl))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", USER_AGENT)
                .header("Accept", ACCEPT_HEADER)
                .GET()
                .build();

        HttpResponse<byte[]> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofByteArray());
        int statusCode = response.statusCode();
        System.out.println("[VietQR] statusCode = " + statusCode);

        if (statusCode != 200) {
            throw new IllegalStateException("Máy chủ VietQR trả về mã lỗi HTTP " + statusCode);
        }

        byte[] bytes = response.body();
        if (bytes == null || bytes.length == 0) {
            throw new IllegalStateException("Dữ liệu ảnh VietQR trả về rỗng (0 byte).");
        }

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        if (image == null) {
            throw new IllegalStateException("Không thể giải mã dữ liệu phản hồi thành ảnh QR hợp lệ.");
        }
        return image;
    }

    private static String encodeParam(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
