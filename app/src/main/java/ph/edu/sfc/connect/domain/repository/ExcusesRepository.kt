package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.data.remote.excuses.*

interface ExcusesRepository {
    suspend fun loadMyLetters(): Result<ExcuseListDto>
    suspend fun loadReviewQueue(): Result<ExcuseListDto>
    suspend fun loadSummary(): Result<ExcuseSummaryDto>
    suspend fun submit(studentId: String, date: String, reason: String): Result<ExcuseLetterDto>
    suspend fun decide(letterId: String, status: String, note: String?): Result<DecideExcuseResultDto>
}
