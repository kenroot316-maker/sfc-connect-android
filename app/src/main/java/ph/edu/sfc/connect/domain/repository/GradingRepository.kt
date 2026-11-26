package ph.edu.sfc.connect.domain.repository

import com.google.gson.JsonObject
import ph.edu.sfc.connect.data.remote.grading.GradeSheetDto
import ph.edu.sfc.connect.data.remote.grading.SaveScoresResultDto

interface GradingRepository {
    suspend fun sheet(loadId: String): Result<GradeSheetDto>
    suspend fun saveScores(loadId: String, entries: List<GradeEntry>): Result<SaveScoresResultDto>
    suspend fun finalize(loadId: String): Result<JsonObject>
}
data class GradeEntry(
    val enrollmentId: String,
    val component: String,
    val rawScore: Double?,
    val baseScore: Double
)
