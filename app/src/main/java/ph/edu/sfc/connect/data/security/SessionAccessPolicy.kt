package ph.edu.sfc.connect.data.security

/** An offline identity may display cached snapshots but must never create live API repositories. */
internal fun canUseAuthenticatedWorkspaceApi(apiBaseUrl: String, isOfflineSession: Boolean): Boolean =
    apiBaseUrl.isNotBlank() && !isOfflineSession
