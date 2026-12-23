package com.example

import android.app.Application
import com.example.data.VpnRepository
import com.example.data.local.MaxoDatabase
import com.example.data.local.PreferencesManager
import com.example.network.MozillaVpnApiClient
import com.example.vpn.VpnTunnelController

class MaxoVpnApplication : Application() {
    val database: MaxoDatabase by lazy { MaxoDatabase.getInstance(this) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
    val repository: VpnRepository by lazy {
        VpnRepository(
            serverDao = database.serverDao(),
            mozillaAccountDao = database.mozillaAccountDao(),
            preferencesManager = preferencesManager
        )
    }
    val mozillaApiClient: MozillaVpnApiClient by lazy { MozillaVpnApiClient() }
    val tunnelController: VpnTunnelController by lazy { VpnTunnelController(this, repository) }
}
