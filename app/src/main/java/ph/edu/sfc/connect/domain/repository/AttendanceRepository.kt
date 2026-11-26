package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.data.remote.attendance.AttendanceRosterDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSaveResultDto

interface AttendanceRepository {
    suspend fun roster(loadId: String, date: String): Result<AttendanceRosterDto>
    suspend fun mark(loadId: String, date: String, records: List<Pair<String, String>>): Result<AttendanceSaveResultDto>
}
