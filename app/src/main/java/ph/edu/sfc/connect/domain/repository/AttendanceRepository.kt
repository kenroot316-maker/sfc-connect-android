package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.data.remote.attendance.AttendanceRosterDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSaveResultDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceOpenSessionRequestDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceScanLogDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSessionBoardDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSessionListDto
import ph.edu.sfc.connect.data.remote.attendance.AttendanceSessionScanResponseDto

interface AttendanceRepository {
    suspend fun roster(loadId: String, date: String): Result<AttendanceRosterDto>
    suspend fun mark(loadId: String, date: String, records: List<Pair<String, String>>): Result<AttendanceSaveResultDto>
    suspend fun listSessions(date: String, sectionId: String? = null, loadId: String? = null): Result<AttendanceSessionListDto>
    suspend fun openSession(request: AttendanceOpenSessionRequestDto): Result<AttendanceSessionBoardDto>
    suspend fun sessionBoard(sessionId: String): Result<AttendanceSessionBoardDto>
    suspend fun closeSession(sessionId: String): Result<AttendanceSessionBoardDto>
    suspend fun scanSession(sessionId: String, idValue: String, kind: String, deviceLabel: String = "SFC Connect Android"): Result<AttendanceSessionScanResponseDto>
    suspend fun scanLog(from: String? = null, to: String? = null, sessionId: String? = null, limit: Int = 100): Result<AttendanceScanLogDto>
}
