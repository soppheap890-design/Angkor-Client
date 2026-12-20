package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AngkorDao {
    // Installed Versions
    @Query("SELECT * FROM installed_versions ORDER BY installedAt DESC")
    fun observeInstalledVersions(): Flow<List<InstalledVersionEntity>>

    @Query("SELECT * FROM installed_versions WHERE id = :id LIMIT 1")
    suspend fun getInstalledVersion(id: String): InstalledVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVersion(version: InstalledVersionEntity)

    @Query("DELETE FROM installed_versions WHERE id = :id")
    suspend fun deleteVersion(id: String)

    // Installed Mods / Packs / Shaders
    @Query("SELECT * FROM installed_mods ORDER BY installedAt DESC")
    fun observeInstalledMods(): Flow<List<InstalledModEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMod(mod: InstalledModEntity)

    @Query("UPDATE installed_mods SET enabled = :enabled WHERE id = :id")
    suspend fun setModEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM installed_mods WHERE id = :id")
    suspend fun deleteMod(id: String)

    // Accounts
    @Query("SELECT * FROM accounts ORDER BY isActive DESC, addedAt DESC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: AccountEntity)

    @Query("UPDATE accounts SET isActive = 0")
    suspend fun clearActiveAccount()

    @Query("UPDATE accounts SET isActive = 1 WHERE uuid = :uuid")
    suspend fun markAccountActive(uuid: String)

    @Transaction
    suspend fun switchActiveAccount(uuid: String) {
        clearActiveAccount()
        markAccountActive(uuid)
    }

    @Query("DELETE FROM accounts WHERE uuid = :uuid")
    suspend fun deleteAccount(uuid: String)

    // Java Runtimes
    @Query("SELECT * FROM java_runtimes ORDER BY majorVersion ASC")
    fun observeRuntimes(): Flow<List<JavaRuntimeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRuntime(runtime: JavaRuntimeEntity)

    @Query("DELETE FROM java_runtimes WHERE majorVersion = :majorVersion")
    suspend fun deleteRuntime(majorVersion: Int)

    // Logs
    @Query("SELECT * FROM launcher_logs ORDER BY timestamp DESC LIMIT 250")
    fun observeLogs(): Flow<List<LogEntryEntity>>

    @Insert
    suspend fun insertLog(entry: LogEntryEntity)

    @Query("DELETE FROM launcher_logs")
    suspend fun clearLogs()

    // Touch Controls
    @Query("SELECT * FROM touch_buttons")
    fun observeTouchButtons(): Flow<List<TouchButtonEntity>>

    @Query("SELECT COUNT(*) FROM touch_buttons")
    suspend fun countTouchButtons(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTouchButton(button: TouchButtonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTouchButtons(buttons: List<TouchButtonEntity>)

    @Query("DELETE FROM touch_buttons")
    suspend fun clearTouchButtons()
}
