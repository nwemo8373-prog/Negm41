package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface NegmRoute {
    @Serializable
    data object Welcome : NegmRoute

    @Serializable
    data object Dashboard : NegmRoute

    @Serializable
    data object DeviceLibrary : NegmRoute

    @Serializable
    data object VirtualWorkspace : NegmRoute

    @Serializable
    data object Marketplace : NegmRoute

    @Serializable
    data object Notifications : NegmRoute

    @Serializable
    data object BackupCenter : NegmRoute

    @Serializable
    data object Settings : NegmRoute
}
