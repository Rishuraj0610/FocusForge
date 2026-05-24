package com.example.ui

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiManager
import com.example.data.local.BePresentDatabase
import com.example.data.model.AppUsage
import com.example.data.model.Challenge
import com.example.data.model.FocusSession
import com.example.data.model.UserProfile
import com.example.data.repository.BePresentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BePresentViewModel(application: Application) : AndroidViewModel(application) {

    private val database = BePresentDatabase.getDatabase(application)
    private val repository = BePresentRepository(database.dao())

    // --- Database Flows for UI ---
    val userProfile: StateFlow<UserProfile?> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allSessions: StateFlow<List<FocusSession>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChallenges: StateFlow<List<Challenge>> = repository.allChallenges
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAppUsages: StateFlow<List<AppUsage>> = repository.allAppUsages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Timer States ---
    val timerRemainingSeconds = mutableStateOf(25 * 60)
    val totalFocusTargetMinutes = mutableStateOf(25)
    val isTimerRunning = mutableStateOf(false)
    val isTimerPaused = mutableStateOf(false)
    val selectedEnvironment = mutableStateOf("Forest") // "Forest", "Space Glow", "Ocean Silence", "Cyber Neon"
    val selectedModeName = mutableStateOf("Pomodoro") // "Pomodoro" (25m), "Deep Focus" (45m), "Short Study" (15m)
    val moodCheckIn = mutableStateOf<String?>("Calm") // "Calm", "Focused", "Energetic", "Tired", "Anxious"
    
    // Summary screen triggers
    val showSessionCompleteDialog = mutableStateOf(false)
    val lastCompletedSession = mutableStateOf<FocusSession?>(null)

    // --- AI Coach States ---
    private val _coachInsights = MutableStateFlow<String?>(null)
    val coachInsights: StateFlow<String?> = _coachInsights.asStateFlow()
    val isFetchingCoachInsights = mutableStateOf(false)

    // Current screen
    val currentTab = mutableStateOf("home") // "home", "focus", "analytics", "rewards", "coach", "blocking"

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.initializeSeedData()
        }
    }

    // --- Timer Control Logic ---
    fun startTimer(durationMinutes: Int, modeName: String) {
        totalFocusTargetMinutes.value = durationMinutes
        selectedModeName.value = modeName
        timerRemainingSeconds.value = durationMinutes * 60
        isTimerRunning.value = true
        isTimerPaused.value = false
        
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (timerRemainingSeconds.value > 0) {
                if (!isTimerPaused.value) {
                    delay(1000)
                    timerRemainingSeconds.value -= 1
                } else {
                    delay(200)
                }
            }
            // Finished!
            completeActiveSessionAndReward()
        }
    }

    fun togglePauseTimer() {
        if (isTimerRunning.value) {
            isTimerPaused.value = !isTimerPaused.value
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        isTimerRunning.value = false
        isTimerPaused.value = false
        timerRemainingSeconds.value = totalFocusTargetMinutes.value * 60
    }

    private fun completeActiveSessionAndReward() {
        isTimerRunning.value = false
        isTimerPaused.value = false
        timerJob?.cancel()
        timerJob = null

        viewModelScope.launch {
            val session = repository.completeFocusSession(
                durationMinutes = totalFocusTargetMinutes.value,
                mode = selectedModeName.value,
                environment = selectedEnvironment.value,
                moodBefore = moodCheckIn.value,
                reflection = "Fantastic session! Maintained 100% focus in the beautiful context of " + selectedEnvironment.value + "."
            )
            lastCompletedSession.value = session
            showSessionCompleteDialog.value = true
        }
    }

    // Emergency unlock with a penalty of 30 coins
    fun emergencyUnlock() {
        stopTimer()
        viewModelScope.launch {
            val profile = userProfile.value ?: return@launch
            val updatedCoins = (profile.coins - 40).coerceAtLeast(0)
            database.dao().insertOrUpdateProfile(profile.copy(coins = updatedCoins))
        }
    }

    // --- App Blocking Toggle ---
    fun toggleAppBlockedStatus(packageName: String, shouldBlock: Boolean) {
        viewModelScope.launch {
            repository.toggleAppBlocked(packageName, shouldBlock)
        }
    }

    // --- Claim Challenge XP and Coins ---
    fun claimChallenge(challengeId: Int) {
        viewModelScope.launch {
            repository.claimChallengeReward(challengeId)
        }
    }

    // --- Unlock New Environment Theme ---
    fun purchaseEnvironment(envName: String, cost: Int) {
        viewModelScope.launch {
            repository.unlockEnvironment(envName, cost)
        }
    }

    // --- Update Goals ---
    fun updateDailyScreenTimeGoal(goalMins: Int) {
        viewModelScope.launch {
            repository.updateUserDailyGoal(goalMins)
        }
    }

    // --- Choose Avatar ---
    fun selectAvatar(avatar: String) {
        viewModelScope.launch {
            repository.updateUserAvatar(avatar)
        }
    }

    // --- Pull AI insights from Gemini ---
    fun generateCoachInsights() {
        if (isFetchingCoachInsights.value) return
        isFetchingCoachInsights.value = true
        _coachInsights.value = null
        
        viewModelScope.launch {
            val profile = userProfile.value ?: UserProfile()
            val apps = allAppUsages.value
            
            // Format today's apps report for the AI template
            val distractingApps = apps.filter { it.isBlocked || it.category == "Social" || it.category == "Entertainment" }
            val reportStr = if (distractingApps.isEmpty()) {
                "Minimal distracting app usage today. Leading with productivity app usage!"
            } else {
                distractingApps.joinToString("; ") { "${it.appName} (${it.minutesUsed}m, Category: ${it.category})" }
            }

            val totalScreenTime = apps.sumOf { it.minutesUsed }
            val blockedCount = apps.count { it.isBlocked }
            val completedSessions = allSessions.value.count()

            val insightsResult = GeminiManager.generateCoachInsights(
                totalScreenTimeMinutes = totalScreenTime,
                blockedAppsCount = blockedCount,
                totalCompletedSessionsCount = completedSessions,
                currentStreak = profile.currentStreak,
                distractingAppUsageReport = reportStr
            )

            _coachInsights.value = insightsResult
            isFetchingCoachInsights.value = false
        }
    }

    // --- Simulate minute tracking for dashboard updates ---
    fun addSimulatedAppUsage(packageName: String, minutes: Int) {
        viewModelScope.launch {
            repository.trackAppUsageMinutes(packageName, minutes)
        }
    }
}

class BePresentViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BePresentViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BePresentViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
