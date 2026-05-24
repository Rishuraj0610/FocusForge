package com.example.data.local

import androidx.room.*
import com.example.data.model.AppUsage
import com.example.data.model.Challenge
import com.example.data.model.FocusSession
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface BePresentDao {

    // --- User Profile ---
    @Query("SELECT * FROM user_profiles WHERE id = 1")
    fun getUserProfileFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles WHERE id = 1")
    suspend fun getUserProfile(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfile)

    // --- Focus Sessions ---
    @Query("SELECT * FROM focus_sessions ORDER BY startTime DESC")
    fun getAllFocusSessionsFlow(): Flow<List<FocusSession>>

    @Query("SELECT * FROM focus_sessions WHERE isCompleted = 1")
    suspend fun getCompletedFocusSessions(): List<FocusSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSession): Long

    // --- App Usages ---
    @Query("SELECT * FROM app_usages")
    fun getAllAppUsagesFlow(): Flow<List<AppUsage>>

    @Query("SELECT * FROM app_usages WHERE date = :date ORDER BY minutesUsed DESC")
    fun getAppUsagesByDateFlow(date: String): Flow<List<AppUsage>>

    @Query("SELECT * FROM app_usages WHERE date = :date ORDER BY minutesUsed DESC")
    suspend fun getAppUsagesByDate(date: String): List<AppUsage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppUsages(usages: List<AppUsage>)

    @Update
    suspend fun updateAppUsage(usage: AppUsage)

    @Query("UPDATE app_usages SET isBlocked = :isBlocked WHERE packageName = :packageName")
    suspend fun updateAppBlockedStatus(packageName: String, isBlocked: Boolean)

    // --- Challenges ---
    @Query("SELECT * FROM challenges")
    fun getAllChallengesFlow(): Flow<List<Challenge>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenges(challenges: List<Challenge>)

    @Update
    suspend fun updateChallenge(challenge: Challenge)

    @Query("DELETE FROM focus_sessions")
    suspend fun clearFocusSessions()

    @Query("DELETE FROM app_usages")
    suspend fun clearAppUsages()
}
