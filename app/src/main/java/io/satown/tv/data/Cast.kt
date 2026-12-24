package io.satown.tv.data

import io.satown.tv.data.jellyfin.PersonDto

/** Một diễn viên hiện trong cửa sổ chi tiết phim — bấm vào để xem các phim khác có người này. */
data class CastMember(
    val id: String,
    val name: String,
    val role: String?,
    /** null khi server không có ảnh (đo: ~50% diễn viên) → UI vẽ avatar chữ cái. */
    val imageUrl: String?,
)

/**
 * Lọc danh sách người của một phim thành những diễn viên ĐÁNG bấm: đóng từ 2 phim trở lên trong
 * thư viện (tính cả phim đang xem). Người chỉ có đúng 1 phim thì bấm vào chỉ ra lại chính phim
 * này → bỏ. Giữ nguyên thứ tự server trả (thứ tự ghi danh — vai chính trước).
 *
 * @param filmCounts id người → số phim (MovieCount + SeriesCount) lấy từ Fields=ItemCounts.
 */
fun castWithOtherFilms(
    people: List<PersonDto>,
    filmCounts: Map<String, Int>,
    serverUrl: String,
    token: String,
): List<CastMember> =
    people.asSequence()
        .filter { it.type == "Actor" }
        .distinctBy { it.id }
        .filter { (filmCounts[it.id] ?: 0) >= 2 }
        .map { person ->
            CastMember(
                id = person.id,
                name = person.name,
                role = person.role?.takeIf { it.isNotBlank() },
                imageUrl = person.imageTag?.let { tag ->
                    "$serverUrl/Items/${person.id}/Images/Primary?fillWidth=160&quality=85&tag=$tag&ApiKey=$token"
                },
            )
        }
        .toList()
