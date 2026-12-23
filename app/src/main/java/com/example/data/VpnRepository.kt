package com.example.data

import com.example.data.local.MaxoPreferences
import com.example.data.local.MozillaAccountDao
import com.example.data.local.MozillaAccountEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.VpnServerDao
import com.example.data.local.VpnServerEntity
import kotlinx.coroutines.flow.Flow

class VpnRepository(
    private val serverDao: VpnServerDao,
    private val mozillaAccountDao: MozillaAccountDao,
    private val preferencesManager: PreferencesManager
) {
    val servers: Flow<List<VpnServerEntity>> = serverDao.observeServers()
    val selectedServer: Flow<VpnServerEntity?> = serverDao.observeSelectedServer()
    val mozillaAccount: Flow<MozillaAccountEntity?> = mozillaAccountDao.observeAccount()
    val preferences: Flow<MaxoPreferences> = preferencesManager.preferences

    suspend fun getAllServersOnce(): List<VpnServerEntity> = serverDao.getAllServersOnce()

    suspend fun getMozillaAccountOnce(): MozillaAccountEntity? = mozillaAccountDao.getAccountOnce()

    suspend fun addServer(server: VpnServerEntity, selectImmediately: Boolean = true): Long {
        val id = serverDao.insertServer(server)
        if (selectImmediately) {
            serverDao.selectServer(id)
        }
        return id
    }

    suspend fun replaceMozillaServers(servers: List<VpnServerEntity>, source: String = VpnServerEntity.SOURCE_MOZILLA) {
        val currentSelected = serverDao.getAllServersOnce().firstOrNull { it.isSelected }
        serverDao.deleteBySource(source)
        if (servers.isNotEmpty()) {
            serverDao.insertServers(servers)
            val refreshed = serverDao.getAllServersOnce()
            val match = currentSelected?.let { sel ->
                refreshed.firstOrNull { it.endpointHost == sel.endpointHost && it.protocol == sel.protocol }
            }
            if (match != null) {
                serverDao.selectServer(match.id)
            } else if (refreshed.none { it.isSelected }) {
                serverDao.selectServer(refreshed.first().id)
            }
        }
    }

    suspend fun selectServer(id: Long) = serverDao.selectServer(id)

    suspend fun updatePing(id: Long, pingMs: Int) {
        serverDao.updatePing(id, pingMs, System.currentTimeMillis())
    }

    suspend fun deleteServer(id: Long) {
        val existing = serverDao.getServerById(id)
        serverDao.deleteById(id)
        if (existing?.isSelected == true) {
            serverDao.getAllServersOnce().firstOrNull()?.let { serverDao.selectServer(it.id) }
        }
    }

    suspend fun saveMozillaAccount(account: MozillaAccountEntity) = mozillaAccountDao.saveAccount(account)

    suspend fun signOutMozilla() {
        mozillaAccountDao.clearAccount()
        serverDao.deleteBySource(VpnServerEntity.SOURCE_MOZILLA)
        serverDao.deleteBySource(VpnServerEntity.SOURCE_MOZILLA_FREE)
    }

    suspend fun addTrafficDelta(rxDelta: Long, txDelta: Long) = preferencesManager.addTrafficDelta(rxDelta, txDelta)

    suspend fun resetUsage() = preferencesManager.resetUsage()

    suspend fun setMonthlyQuotaGb(gb: Int) = preferencesManager.setMonthlyQuotaGb(gb)

    suspend fun setShowLiveNotification(enabled: Boolean) = preferencesManager.setShowLiveNotification(enabled)

    suspend fun setParticlesEnabled(enabled: Boolean) = preferencesManager.setParticlesEnabled(enabled)

    suspend fun setBypassLan(enabled: Boolean) = preferencesManager.setBypassLan(enabled)

    suspend fun setCustomDns(dns: String) = preferencesManager.setCustomDns(dns)
}
