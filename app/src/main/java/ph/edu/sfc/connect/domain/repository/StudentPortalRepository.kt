package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.*

interface StudentPortalRepository {
    suspend fun loadProfile(): Result<StudentPortalData>
    suspend fun loadSchedule(): Result<StudentScheduleData>
    suspend fun loadGrades(): Result<StudentGradesData>
    suspend fun loadAttendance(): Result<StudentAttendanceData>
    suspend fun loadFinance(): Result<StudentFinanceData>
}
