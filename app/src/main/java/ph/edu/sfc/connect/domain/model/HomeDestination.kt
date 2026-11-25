package ph.edu.sfc.connect.domain.model

/**
 * Presentation destination only. This mapping does not grant permissions;
 * the API remains authoritative for every protected operation.
 */
enum class HomeDestination {
    STUDENT,
    FACULTY,
    PARENT,
    ADMINISTRATION,
    ACCESS_PENDING
}

fun destinationForRole(role: String): HomeDestination = when (role.trim().uppercase()) {
    "STUDENT" -> HomeDestination.STUDENT
    "FACULTY" -> HomeDestination.FACULTY
    "PARENT" -> HomeDestination.PARENT
    "SUPER_ADMIN",
    "CAMPUS_ADMIN",
    "REGISTRAR",
    "PRINCIPAL",
    "DEAN",
    "ACCOUNTING",
    "FFC",
    "HR_OFFICER" -> HomeDestination.ADMINISTRATION
    else -> HomeDestination.ACCESS_PENDING
}
