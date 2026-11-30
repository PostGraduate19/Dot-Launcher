package dev.yourname.dotlauncher.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppControlDao {

    @Query("SELECT * FROM app_rules")
    fun observeAllRules(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules WHERE packageName = :pkg LIMIT 1")
    suspend fun getRule(pkg: String): AppRuleEntity?

    @Upsert
    suspend fun upsertRule(rule: AppRuleEntity)

    @Query("SELECT * FROM daily_app_usage WHERE dateKey = :dateKey")
    fun observeDailyUsageForDate(dateKey: String): Flow<List<DailyAppUsageEntity>>

    @Query("SELECT * FROM daily_app_usage WHERE packageName = :pkg AND dateKey = :dateKey LIMIT 1")
    suspend fun getDailyUsage(pkg: String, dateKey: String): DailyAppUsageEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUsageIfMissing(entity: DailyAppUsageEntity)

    @Query("UPDATE daily_app_usage SET usedSeconds = usedSeconds + :delta WHERE packageName = :pkg AND dateKey = :dateKey")
    suspend fun addUsedSeconds(pkg: String, dateKey: String, delta: Int)

    @Transaction
    suspend fun incrementUsedSeconds(pkg: String, dateKey: String, delta: Int) {
        insertUsageIfMissing(DailyAppUsageEntity(pkg, dateKey))
        addUsedSeconds(pkg, dateKey, delta)
    }

    @Query(
        "UPDATE daily_app_usage " +
            "SET extensionsUsedToday = extensionsUsedToday + 1, " +
            "extraSecondsGranted = extraSecondsGranted + :extraSeconds " +
            "WHERE packageName = :pkg AND dateKey = :dateKey AND extensionsUsedToday < :maxExtensions"
    )
    suspend fun consumeExtensionRaw(
        pkg: String,
        dateKey: String,
        extraSeconds: Int,
        maxExtensions: Int
    ): Int

    @Transaction
    suspend fun tryConsumeExtension(
        packageName: String,
        dateKey: String,
        extraSeconds: Int,
        maxExtensions: Int
    ): Boolean {
        insertUsageIfMissing(DailyAppUsageEntity(packageName, dateKey))
        return consumeExtensionRaw(packageName, dateKey, extraSeconds, maxExtensions) > 0
    }
}

