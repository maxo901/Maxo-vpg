package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface VpnServerDao {
    @Query("SELECT * FROM vpn_servers ORDER BY isSelected DESC, CASE WHEN lastPingMs > 0 THEN lastPingMs ELSE 999999 END ASC, name ASC")
    fun observeServers(): Flow<List<VpnServerEntity>>

    @Query("SELECT * FROM vpn_servers ORDER BY id ASC")
    suspend fun getAllServersOnce(): List<VpnServerEntity>

    @Query("SELECT * FROM vpn_servers WHERE id = :id LIMIT 1")
    suspend fun getServerById(id: Long): VpnServerEntity?

    @Query("SELECT * FROM vpn_servers WHERE isSelected = 1 LIMIT 1")
    fun observeSelectedServer(): Flow<VpnServerEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServer(server: VpnServerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServers(servers: List<VpnServerEntity>)

    @Query("UPDATE vpn_servers SET isSelected = 0")
    suspend fun clearSelection()

    @Query("UPDATE vpn_servers SET isSelected = 1 WHERE id = :id")
    suspend fun markSelected(id: Long)

    @Transaction
    suspend fun selectServer(id: Long) {
        clearSelection()
        markSelected(id)
    }

    @Query("UPDATE vpn_servers SET lastPingMs = :pingMs, lastTestedAt = :testedAt WHERE id = :id")
    suspend fun updatePing(id: Long, pingMs: Int, testedAt: Long)

    @Query("DELETE FROM vpn_servers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM vpn_servers WHERE source = :source")
    suspend fun deleteBySource(source: String)
}

@Dao
interface MozillaAccountDao {
    @Query("SELECT * FROM mozilla_accounts WHERE id = 1 LIMIT 1")
    fun observeAccount(): Flow<MozillaAccountEntity?>

    @Query("SELECT * FROM mozilla_accounts WHERE id = 1 LIMIT 1")
    suspend fun getAccountOnce(): MozillaAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAccount(account: MozillaAccountEntity)

    @Query("DELETE FROM mozilla_accounts")
    suspend fun clearAccount()
}
