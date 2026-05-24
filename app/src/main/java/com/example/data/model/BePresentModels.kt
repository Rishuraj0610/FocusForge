package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val durationMinutes: Int,
    val startTime: Long,
    val mode: String, // "Pomodoro", "Short Break", "Long Break", "Custom"
    val isCompleted: Boolean,
    val xpEarned: Int,
    val coinsEarned: Int,
    val reflectionJournal: String?,
    val moodBefore: String?, // "Calm", "Distracted", "Tired", "Energetic", "Anxious"
    val environment: String // "Forest", "Space Glow", "Ocean Silence", "Cyber Neon"
) : Serializable

@Entity(tableName = "app_usages")
data class AppUsage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val appName: String,
    val packageName: String,
    val category: String, // "Social", "Entertainment", "Productivity", "Games", "Utility"
    val minutesUsed: Int,
    val isBlocked: Boolean,
    val launchCount: Int,
    val date: String // YYYY-MM-DD
) : Serializable

@Entity(tableName = "challenges")
data class Challenge(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val rewardXp: Int,
    val rewardCoins: Int,
    val targetMinutes: Int,
    val currentMinutes: Int,
    val isCompleted: Boolean,
    val type: String // "DAILY", "WEEKLY", "SPECIAL"
) : Serializable

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val id: Int = 1, // Single row user profile
    val name: String = "Achiever",
    val xp: Int = 120,
    val coins: Int = 450,
    val level: Int = 1,
    val currentStreak: Int = 3,
    val highestStreak: Int = 5,
    val dailyScreenTimeGoal: Int = 180, // in minutes
    val selectedAvatar: String = "Sprout", // "Seed", "Sprout", "Tree", "Phoenix"
    val unlockedEnvironments: String = "Forest,Space Glow" // Comma-separated list
) : Serializable
