package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.data.remote.attendance.StaffAttendanceDayDto
import ph.edu.sfc.connect.data.remote.attendance.StaffAttendanceMonthDto
import ph.edu.sfc.connect.data.remote.attendance.StaffAttendanceScanResponseDto

interface StaffAttendanceRepository {
    suspend fun myMonth(month: String): Result<StaffAttendanceMonthDto>
    suspend fun staffDay(date: String): Result<StaffAttendanceDayDto>
    suspend fun scan(kind: String): Result<StaffAttendanceScanResponseDto>
}
