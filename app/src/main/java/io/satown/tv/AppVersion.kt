package io.satown.tv

/**
 * Chuỗi phiên bản hiển thị trong app, dùng chung TV + Mobile.
 *
 * Gồm versionName, versionCode và mã commit — versionName một mình KHÔNG đủ vì nó gắn cứng và mọi
 * bản debug đều là cùng một số. Hậu tố `-dirty` nghĩa là bản này build từ code CHƯA commit, nên mã
 * commit không phản ánh đúng thứ đang chạy.
 */
fun appVersionLabel(): String = formatVersionLabel(
    name = BuildConfig.VERSION_NAME,
    code = BuildConfig.VERSION_CODE,
    sha = BuildConfig.GIT_SHA,
    dirty = BuildConfig.GIT_DIRTY,
)

/** Tách riêng khỏi BuildConfig để test được trên JVM thuần. */
fun formatVersionLabel(name: String, code: Int, sha: String, dirty: Boolean): String =
    "v$name ($code) · $sha" + if (dirty) "-dirty" else ""
