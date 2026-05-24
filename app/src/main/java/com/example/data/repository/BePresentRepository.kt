package com.example.data.repository

import com.example.data.local.BePresentDao
import com.example.data.model.AppUsage
import com.example.data.model.Challenge
import com.example.data.model.FocusSession
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BePresentRepository(private val dao: BePresentDao) {

    // --- Core Observables ---
    val userProfile: Flow<UserProfile?> = dao.getUserProfileFlow()
    val allSessions: Flow<List<FocusSession>> = dao.getAllFocusSessionsFlow()
    val allChallenges: Flow<List<Challenge>> = dao.getAllChallengesFlow()
    val allAppUsages: Flow<List<AppUsage>> = dao.getAllAppUsagesFlow()

    // --- App Usage ---
    fun getAppUsagesByDateFlow(date: String): Flow<List<AppUsage>> = dao.getAppUsagesByDateFlow(date)

    // --- Initialize Seed Data ---
    suspend fun initializeSeedData() {
        // Only initialize if profile doesn't exist yet
        val existingProfile = dao.getUserProfile()
        if (existingProfile == null) {
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

            val defaultProfile = UserProfile(
                name = "Alpha Focused",
                xp = 680,
                coins = 320,
                level = 3,
                currentStreak = 4,
                highestStreak = 7,
                dailyScreenTimeGoal = 240, // 4 hours
                selectedAvatar = "Sprout"
            )
            dao.insertOrUpdateProfile(defaultProfile)

            // Dynamic screen usage seed
            val appUsageSeeds = listOf(
                AppUsage(appName = "TikTok", packageName = "com.zhiliaoapp.musically", category = "Social", minutesUsed = 95, isBlocked = true, launchCount = 18, date = todayStr),
                AppUsage(appName = "Instagram", packageName = "com.instagram.android", category = "Social", minutesUsed = 74, isBlocked = true, launchCount = 12, date = todayStr),
                AppUsage(appName = "YouTube", packageName = "com.google.android.youtube", category = "Entertainment", minutesUsed = 85, isBlocked = false, launchCount = 8, date = todayStr),
                AppUsage(appName = "Chrome", packageName = "com.android.chrome", category = "Utility", minutesUsed = 42, isBlocked = false, launchCount = 14, date = todayStr),
                AppUsage(appName = "X (Twitter)", packageName = "com.twitter.android", category = "Social", minutesUsed = 38, isBlocked = true, launchCount = 11, date = todayStr),
                AppUsage(appName = "Slack", packageName = "com.Slack", category = "Productivity", minutesUsed = 30, isBlocked = false, launchCount = 6, date = todayStr),
                AppUsage(appName = "Notion", packageName = "notion.id", category = "Productivity", minutesUsed = 25, isBlocked = false, launchCount = 5, date = todayStr),
                AppUsage(appName = "BePresent", packageName = "com.aistudio.bepresent", category = "Productivity", minutesUsed = 12, isBlocked = false, launchCount = 3, date = todayStr)
            )
            dao.insertAppUsages(appUsageSeeds)

            // Historic Focus Sessions
            val weekAgo = System.currentTimeMillis() - 86400000 * 2
            val yesterday = System.currentTimeMillis() - 86400000
            val sessionSeeds = listOf(
                FocusSession(
                    durationMinutes = 25,
                    startTime = weekAgo,
                    mode = "Pomodoro",
                    isCompleted = true,
                    xpEarned = 50,
                    coinsEarned = 15,
                    reflectionJournal = "Productive pomodoro session on marketing deck. Highly energetic.",
                    moodBefore = "Energetic",
                    environment = "Forest"
                ),
                FocusSession(
                    durationMinutes = 45,
                    startTime = yesterday - 3600000,
                    mode = "Custom",
                    isCompleted = true,
                    xpEarned = 90,
                    coinsEarned = 30,
                    reflectionJournal = "Coded local database functionality. Kept focus with minimal wandering.",
                    moodBefore = "Anxious",
                    environment = "Space Glow"
                ),
                FocusSession(
                    durationMinutes = 15,
                    startTime = yesterday,
                    mode = "Short Focus",
                    isCompleted = true,
                    xpEarned = 30,
                    coinsEarned = 10,
                    reflectionJournal = "Quick morning planning session. Kept it tight and distracted-free.",
                    moodBefore = "Calm",
                    environment = "Ocean Silence"
                )
            )
            for (sess in sessionSeeds) {
                dao.insertFocusSession(sess)
            }

            // Challenges
            val achievements = listOf(
                Challenge(title = "Morning Warrior", description = "Complete at least one focus session before 12:00 PM.", rewardXp = 40, rewardCoins = 15, targetMinutes = 20, currentMinutes = 20, isCompleted = true, type = "DAILY"),
                Challenge(title = "Screen Slasher", description = "Keep total entertainment screen time under 90 minutes.", rewardXp = 100, rewardCoins = 40, targetMinutes = 90, currentMinutes = 85, isCompleted = false, type = "DAILY"),
                Challenge(title = "Deep Deep Flight", description = "Accumulate 120 minutes of focus sessions in any environment.", rewardXp = 150, rewardCoins = 60, targetMinutes = 120, currentMinutes = 85, isCompleted = false, type = "WEEKLY"),
                Challenge(title = "Digital Fast", description = "Avoid social media apps during active focus hours today.", rewardXp = 50, rewardCoins = 20, targetMinutes = 1, currentMinutes = 1, isCompleted = true, type = "DAILY")
            )
            dao.insertChallenges(achievements)
        }
    }

    // --- Complete a focus session and reward user ---
    suspend fun completeFocusSession(
        durationMinutes: Int,
        mode: String,
        environment: String,
        moodBefore: String?,
        reflection: String?
    ): FocusSession {
        val xpEarned = durationMinutes * 2 // 2 XP per minute
        val coinsEarned = durationMinutes / 2 // 1 coin per 2 minutes

        val session = FocusSession(
            durationMinutes = durationMinutes,
            startTime = System.currentTimeMillis(),
            mode = mode,
            isCompleted = true,
            xpEarned = xpEarned,
            coinsEarned = coinsEarned,
            reflectionJournal = reflection,
            moodBefore = moodBefore,
            environment = environment
        )

        dao.insertFocusSession(session)

        // Award rewards to user profile
        val profile = dao.getUserProfile() ?: UserProfile()
        val newXp = profile.xp + xpEarned
        val newCoins = profile.coins + coinsEarned
        
        // Calculate optional level up (500 XP per level)
        val targetXpPerLevel = 500
        val targetLevel = (newXp / targetXpPerLevel) + 1
        var currentStreak = profile.currentStreak
        
        // Seed some level up logic
        val updatedProfile = profile.copy(
            xp = newXp,
            coins = newCoins,
            level = if (targetLevel > profile.level) targetLevel else profile.level,
            currentStreak = currentStreak
        )
        dao.insertOrUpdateProfile(updatedProfile)

        // Advance challenges
        val challenges = dao.getAllChallengesFlow().firstOrNull() ?: emptyList()
        for (c in challenges) {
            if (!c.isCompleted && c.title == "Deep Deep Flight") {
                val newMin = (c.currentMinutes + durationMinutes).coerceAtMost(c.targetMinutes)
                dao.updateChallenge(c.copy(currentMinutes = newMin, isCompleted = newMin >= c.targetMinutes))
            }
        }

        return session
    }

    // --- Buy theme or background ---
    suspend fun unlockEnvironment(envName: String, cost: Int): Boolean {
        val profile = dao.getUserProfile() ?: return false
        if (profile.coins >= cost) {
            val owned = profile.unlockedEnvironments.split(",")
            if (!owned.contains(envName)) {
                val updatedList = profile.unlockedEnvironments + ",$envName"
                dao.insertOrUpdateProfile(
                    profile.copy(
                        coins = profile.coins - cost,
                        unlockedEnvironments = updatedList
                    )
                )
                return true
            }
        }
        return false
    }

    // --- Update Distracting App Block Status ---
    suspend fun toggleAppBlocked(packageName: String, shouldBlock: Boolean) {
        dao.updateAppBlockedStatus(packageName, shouldBlock)
    }

    // --- Complete a challenge manually ---
    suspend fun claimChallengeReward(challengeId: Int) {
        val challenges = dao.getAllChallengesFlow().firstOrNull() ?: return
        val challenge = challenges.firstOrNull { it.id == challengeId } ?: return
        if (challenge.isCompleted) return

        // Update challenge as completed
        dao.updateChallenge(challenge.copy(isCompleted = true, currentMinutes = challenge.targetMinutes))

        // Award rewards
        val profile = dao.getUserProfile() ?: return
        val newXp = profile.xp + challenge.rewardXp
        val newCoins = profile.coins + challenge.rewardCoins
        val targetLevel = (newXp / 500) + 1

        dao.insertOrUpdateProfile(
            profile.copy(
                xp = newXp,
                coins = newCoins,
                level = if (targetLevel > profile.level) targetLevel else profile.level
            )
        )
    }

    suspend fun updateUserDailyGoal(goalMins: Int) {
        val profile = dao.getUserProfile() ?: return
        dao.insertOrUpdateProfile(profile.copy(dailyScreenTimeGoal = goalMins))
    }

    suspend fun updateUserAvatar(avatar: String) {
        val profile = dao.getUserProfile() ?: return
        dao.insertOrUpdateProfile(profile.copy(selectedAvatar = avatar))
    }

    // --- Force refresh usages (e.g. mock a new tracked minute) ---
    suspend fun trackAppUsageMinutes(packageName: String, additionalMinutes: Int) {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val usages = dao.getAppUsagesByDate(todayStr)
        val match = usages.firstOrNull { it.packageName == packageName }
        if (match != null) {
            dao.updateAppUsage(match.copy(minutesUsed = match.minutesUsed + additionalMinutes))
        }
    }
}
