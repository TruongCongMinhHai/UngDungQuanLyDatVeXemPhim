package com.ute.cinenow.ui.seat

import kotlin.math.abs

/**
 * Thuật toán SmartSeat tự động tìm nhóm ghế tối ưu theo cấu trúc phòng chiếu thực tế
 * Thang điểm 100:
 * - Đúng khu vực mong muốn: tối đa 40 điểm (lọc ưu tiên cứng khi khu vực còn đủ ghế)
 * - Gần trung tâm màn hình (tính động theo số cột & hàng của phòng): tối đa 30 điểm
 * - Không sát góc: tối đa 15 điểm
 * - Không quá gần màn hình: tối đa 15 điểm
 */
object SmartSeatAlgorithm {

    private data class RoomMetrics(
        val minX: Int,
        val maxX: Int,
        val centerCol: Double,
        val minY: Int,
        val maxY: Int,
        val idealY: Double
    )

    private data class ScoredCandidate(
        val seats: List<Seat>,
        val score: Int,
        val colOffset: Double,
        val rowOffset: Double,
        val rowY: Int,
        val unmet: List<String>
    )

    fun findBestSeats(preference: SeatPreference, allSeats: List<Seat>): SeatSuggestion {
        val peopleCount = preference.numberOfPeople.coerceIn(1, 6)

        // 1. Chỉ lấy ghế AVAILABLE
        val availableSeats = allSeats.filter { it.status == SeatStatus.AVAILABLE }

        // 2. Lọc theo loại ghế (nếu chọn khu vực Ghế đôi nhưng loại ghế để VIP thì vẫn cho fallback hợp lý)
        val candidatePool = when (preference.preferredSeatType) {
            SeatTypePreference.VIP -> availableSeats.filter { it.seatType == SeatType.VIP }
            SeatTypePreference.STANDARD -> availableSeats.filter { it.seatType == SeatType.STANDARD }
            SeatTypePreference.ANY -> availableSeats
        }

        // 3. Tìm nhóm N ghế liền kề
        val allCandidateGroups = if (peopleCount == 1) {
            candidatePool.map { listOf(it) }
        } else {
            findConsecutiveSeatGroups(candidatePool, peopleCount, preference.preferredSeatType)
        }

        if (allCandidateGroups.isEmpty()) {
            val typeText = when (preference.preferredSeatType) {
                SeatTypePreference.VIP -> "ghế VIP"
                SeatTypePreference.STANDARD -> "ghế thường"
                SeatTypePreference.ANY -> "ghế"
            }
            return SeatSuggestion(
                seats = emptyList(),
                matchScore = 0,
                matchPercentage = 0,
                reason = "Không còn đủ $peopleCount $typeText liền nhau phù hợp yêu cầu. Bạn có thể chọn khu vực khác hoặc tự chọn ghế trên sơ đồ.",
                unmetCriteria = listOf("Không đủ ghế trống liền nhau thỏa mãn số lượng và loại ghế"),
                totalPrice = 0L,
                isSuccess = false
            )
        }

        // 3b. Ưu tiên cứng theo khu vực đã chọn: chỉ xét khu vực khác nếu khu vực mong muốn hết ghế
        val candidateGroups = if (preference.preferredZone != SeatZone.ALL) {
            val exactZone = allCandidateGroups.filter { it.first().zone == preference.preferredZone }
            exactZone.ifEmpty { allCandidateGroups }
        } else {
            allCandidateGroups
        }

        val metrics = computeRoomMetrics(allSeats, candidateGroups, preference)

        // 4. Chấm điểm từng ứng viên
        val scoredList = candidateGroups.map { group ->
            scoreCandidate(group, preference, metrics)
        }

        // 5. Chọn ứng viên tốt nhất: điểm cao nhất -> sát trục giữa nhất -> sát hàng tầm mắt nhất -> tránh hàng trên cùng
        val bestCandidate = scoredList.minWithOrNull(
            compareByDescending<ScoredCandidate> { it.score }
                .thenBy { it.colOffset }
                .thenBy { it.rowOffset }
                .thenByDescending { it.rowY }
        ) ?: return SeatSuggestion(isSuccess = false, reason = "Không tìm thấy phương án phù hợp")

        val matchPercent = bestCandidate.score.coerceIn(0, 100)
        val selectedSeats = bestCandidate.seats
        val totalPrice = selectedSeats.sumOf { it.price }
        val reasonText = buildReasonText(bestCandidate, preference)

        return SeatSuggestion(
            seats = selectedSeats,
            matchScore = bestCandidate.score,
            matchPercentage = matchPercent,
            reason = reasonText,
            unmetCriteria = bestCandidate.unmet,
            totalPrice = totalPrice,
            isSuccess = true
        )
    }

    private fun computeRoomMetrics(
        allSeats: List<Seat>,
        candidateGroups: List<List<Seat>>,
        preference: SeatPreference
    ): RoomMetrics {
        val minX = allSeats.minOfOrNull { it.positionX } ?: 1
        val maxX = allSeats.maxOfOrNull { it.positionX } ?: 10
        val minY = allSeats.minOfOrNull { it.positionY } ?: 1
        val maxY = allSeats.maxOfOrNull { it.positionY } ?: 8
        val centerCol = (minX + maxX) / 2.0

        val zoneRows = candidateGroups
            .map { it.first().positionY }
            .distinct()
            .sorted()

        val idealY = when (preference.preferredZone) {
            // Với khu vực trung tâm: chọn hàng giữa/dưới cụm trung tâm (tránh hàng trên cùng gần màn hình)
            SeatZone.CENTER -> {
                if (zoneRows.isNotEmpty()) {
                    val idx = ((zoneRows.size * 2) / 3).coerceIn(0, zoneRows.lastIndex)
                    zoneRows[idx].toDouble()
                } else {
                    minY + (maxY - minY) * 0.6
                }
            }
            SeatZone.FRONT -> (zoneRows.maxOrNull() ?: (minY + 1)).toDouble()
            SeatZone.BACK -> (zoneRows.minOrNull() ?: maxY).toDouble()
            SeatZone.COUPLE -> (zoneRows.maxOrNull() ?: maxY).toDouble()
            SeatZone.ALL -> minY + (maxY - minY) * 0.6
        }

        return RoomMetrics(
            minX = minX,
            maxX = maxX,
            centerCol = centerCol,
            minY = minY,
            maxY = maxY,
            idealY = idealY
        )
    }

    private fun findConsecutiveSeatGroups(
        pool: List<Seat>,
        peopleCount: Int,
        seatTypePref: SeatTypePreference
    ): List<List<Seat>> {
        val groups = mutableListOf<List<Seat>>()
        val byRow = pool.groupBy { it.row }

        for ((_, rowSeats) in byRow) {
            val sorted = rowSeats.sortedBy { it.number }
            if (sorted.size < peopleCount) continue

            for (i in 0..(sorted.size - peopleCount)) {
                val sub = sorted.subList(i, i + peopleCount)

                var isConsecutive = true
                for (j in 0 until sub.size - 1) {
                    val current = sub[j]
                    val next = sub[j + 1]
                    if (next.number != current.number + 1 || next.adjacencyGroup != current.adjacencyGroup) {
                        isConsecutive = false
                        break
                    }
                }

                if (!isConsecutive) continue

                if (seatTypePref == SeatTypePreference.VIP && sub.any { it.seatType != SeatType.VIP }) {
                    continue
                }
                if (seatTypePref == SeatTypePreference.STANDARD && sub.any { it.seatType != SeatType.STANDARD }) {
                    continue
                }

                groups.add(sub)
            }
        }
        return groups
    }

    private fun scoreCandidate(
        seats: List<Seat>,
        preference: SeatPreference,
        metrics: RoomMetrics
    ): ScoredCandidate {
        val unmet = mutableListOf<String>()

        // 1. Đúng khu vực mong muốn (Tối đa 40 điểm)
        val firstSeat = seats.first()
        val zoneScore = when {
            preference.preferredZone == SeatZone.ALL -> 40
            firstSeat.zone == preference.preferredZone -> 40
            preference.preferredZone == SeatZone.CENTER && (firstSeat.zone == SeatZone.BACK || firstSeat.zone == SeatZone.FRONT) -> {
                unmet.add("Khu vực ${firstSeat.zone.displayName} thay vì ${preference.preferredZone.displayName}")
                20
            }
            preference.preferredZone == SeatZone.COUPLE && firstSeat.zone == SeatZone.BACK -> {
                unmet.add("Hàng ghế sau thay vì khu vực ghế đôi")
                25
            }
            else -> {
                unmet.add("Đổi sang khu vực ${firstSeat.zone.displayName}")
                10
            }
        }

        // 2. Gần trung tâm màn hình theo kích thước phòng thực tế (Tối đa 30 điểm)
        val avgCol = (seats.first().positionX + seats.last().positionX) / 2.0
        val colOffset = abs(avgCol - metrics.centerCol)

        val colScore = when {
            colOffset <= 0.6 -> 20
            colOffset <= 1.5 -> 16
            colOffset <= 2.5 -> 12
            colOffset <= 3.5 -> 7
            else -> 3
        }

        val rowOffset = abs(firstSeat.positionY - metrics.idealY)
        val rowScore = when {
            rowOffset <= 0.5 -> 10
            rowOffset <= 1.2 -> 8
            rowOffset <= 2.2 -> 6
            rowOffset <= 3.2 -> 4
            else -> 2
        }
        val centerScore = colScore + rowScore

        // 3. Không sát góc theo số cột thực tế (Tối đa 15 điểm)
        val cornerMargin = if (metrics.maxX >= 9) 1 else 0
        val hasCornerSeat = seats.any {
            it.positionX <= metrics.minX + cornerMargin || it.positionX >= metrics.maxX - cornerMargin
        }
        val cornerScore = if (!hasCornerSeat) {
            15
        } else {
            if (preference.avoidCorner) {
                unmet.add("Chưa tránh được vị trí sát góc do số ghế trống trung tâm có hạn")
                0
            } else {
                8
            }
        }

        // 4. Không quá gần màn hình (Tối đa 15 điểm)
        val isFrontRow = seats.any { it.zone == SeatZone.FRONT || it.positionY <= metrics.minY + 1 }
        val frontScore = if (!isFrontRow) {
            15
        } else {
            if (preference.avoidFrontRows) {
                unmet.add("Chưa tránh được hàng ghế gần màn hình do các hàng sau đã kín chỗ")
                0
            } else {
                6
            }
        }

        val totalScore = (zoneScore + centerScore + cornerScore + frontScore).coerceIn(0, 100)

        return ScoredCandidate(
            seats = seats,
            score = totalScore,
            colOffset = colOffset,
            rowOffset = rowOffset,
            rowY = firstSeat.positionY,
            unmet = unmet
        )
    }

    private fun buildReasonText(candidate: ScoredCandidate, preference: SeatPreference): String {
        val count = candidate.seats.size
        val row = candidate.seats.first().row
        val seatTypes = candidate.seats.map { it.seatType }.distinct()
        val typeStr = when {
            seatTypes.size > 1 -> "VIP & Thường"
            seatTypes.first() == SeatType.VIP -> "ghế VIP"
            else -> "ghế thường"
        }

        val baseReason = "Thỏa mãn $count $typeStr liền nhau tại dãy $row (${candidate.seats.first().zone.displayName}), góc nhìn cân đối."
        return if (candidate.unmet.isNotEmpty()) {
            "$baseReason (Lưu ý: ${candidate.unmet.first()})"
        } else {
            baseReason
        }
    }
}