package io.satown.tv.data

import java.io.EOFException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `isNetworkError` quyết định một lỗi lúc tải có phải "mất mạng" hay không.
 *
 * Vì sao quan trọng: khoá màn hình thì Android cắt mạng của app nền. Đo trên máy thật: lỗi đầu là
 * `SocketException: Software caused connection abort`, rồi `UnknownHostException` liên tục. Trước đây
 * mọi lỗi đều đốt một trong 5 lần thử cách nhau 3–12s, nên hết trong ~30 giây → "Tải thất bại". Lỗi
 * mất mạng phải được CHỜ mạng quay lại thay vì tính vào số lần thử; còn lỗi thật của server (HTTP 4xx/5xx)
 * thì vẫn phải đếm, không thì tải mãi một URL hỏng.
 */
class DownloadErrorTest {

    @Test fun `khong phan giai duoc ten mien la loi mang`() =
        assertTrue(isNetworkError(UnknownHostException("Unable to resolve host")))

    @Test fun `connection abort khi khoa man hinh la loi mang`() =
        assertTrue(isNetworkError(SocketException("Software caused connection abort")))

    @Test fun `timeout va connect refused la loi mang`() {
        assertTrue(isNetworkError(SocketTimeoutException("timeout")))
        assertTrue(isNetworkError(ConnectException("refused")))
    }

    @Test fun `dong ket noi giua chung la loi mang`() =
        assertTrue(isNetworkError(EOFException("unexpected end of stream")))

    @Test fun `file tai thieu byte la loi mang - cat giua chung`() =
        assertTrue(isNetworkError(IOException("Truncated: 100/200")))

    @Test fun `HTTP 5xx khong phai loi mang, phai dem lan thu`() =
        assertFalse(isNetworkError(HttpStatusException(503)))

    @Test fun `HTTP 404 khong phai loi mang`() =
        assertFalse(isNetworkError(HttpStatusException(404)))

    @Test fun `loi lap trinh khong phai loi mang`() =
        assertFalse(isNetworkError(IllegalStateException("bug")))
}
