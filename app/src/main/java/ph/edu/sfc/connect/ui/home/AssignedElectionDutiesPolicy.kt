package ph.edu.sfc.connect.ui.home

/**
 * Client-side service-catalogue visibility only; the API remains the
 * authorization boundary for the assigned election duties endpoint.
 */
internal fun canReadAssignedElectionDuties(role: String): Boolean =
    role in setOf("PRINCIPAL", "DEAN", "FACULTY", "STUDENT", "PARENT", "HR_OFFICER")
