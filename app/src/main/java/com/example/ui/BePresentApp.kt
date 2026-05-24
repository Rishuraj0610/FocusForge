package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BePresentDatabase
import com.example.data.model.AppUsage
import com.example.data.model.Challenge
import com.example.data.model.FocusSession
import com.example.data.model.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Color Scheme Constants for Premium Dark Theme (Cosmic Deep Slate & Neon Accents)
val DarkDeepSlate = Color(0xFF0A0A12)
val DarkSurfaceCard = Color(0xFF141424)
val DarkSurfaceCardSecondary = Color(0xFF1E1E34)

// Accent Glow gradients
val TealGlow = Color(0xFF10B981)
val TealGlowSecondary = Color(0xFF059669)
val VioletGlow = Color(0xFF8B5CF6)
val VioletGlowSecondary = Color(0xFF6D28D9)
val AmberStreak = Color(0xFFF59E0B)
val LightBlueGlow = Color(0xFF06B6D4)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BePresentApp(viewModel: BePresentViewModel) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val allChallenges by viewModel.allChallenges.collectAsStateWithLifecycle()
    val allAppUsages by viewModel.allAppUsages.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Determine if onboarding needs to be shown (if profile name is still empty or initial state)
    var showOnboarding by remember { mutableStateOf(false) }
    LaunchedEffect(userProfile) {
        if (userProfile != null && userProfile?.name == "Achiever") {
            showOnboarding = true
        }
    }

    // Edge to edge wrapping with Deep Space canvas background
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DarkDeepSlate
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Soft glowing aesthetic ambient radial circles
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x1F8B5CF6), Color.Transparent),
                            center = Offset(size.width * 0.1f, size.height * 0.2f),
                            radius = size.width * 0.8f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x1F10B981), Color.Transparent),
                            center = Offset(size.width * 0.9f, size.height * 0.8f),
                            radius = size.width * 0.8f
                        )
                    )
                }
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    BottomNavigationBar(
                        selectedTab = viewModel.currentTab.value,
                        onTabSelected = { viewModel.currentTab.value = it }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (viewModel.currentTab.value) {
                        "home" -> HomeScreen(viewModel, userProfile, allChallenges, allSessions)
                        "focus" -> FocusTimerScreen(viewModel, userProfile)
                        "analytics" -> ScreenTimeAnalyticsScreen(viewModel, allAppUsages)
                        "rewards" -> RewardsScreen(viewModel, userProfile, allChallenges)
                        "coach" -> CoachScreen(viewModel)
                        "blocking" -> AppBlockingScreen(viewModel, allAppUsages)
                    }
                }
            }

            // Onboarding Dialog Flow
            if (showOnboarding) {
                OnboardingDialog(
                    onDismiss = { showOnboarding = false },
                    onComplete = { name, goal ->
                        coroutineScope.launch {
                            viewModel.updateDailyScreenTimeGoal(goal)
                            val profile = userProfile
                            if (profile != null) {
                                viewModel.selectAvatar("Sprout")
                                // Let's rename user profile as well
                                BePresentDatabase.getDatabase(context).dao().insertOrUpdateProfile(
                                    profile.copy(name = name, dailyScreenTimeGoal = goal)
                                )
                            }
                        }
                        showOnboarding = false
                    }
                )
            }

            // Fullscreen Deep Focus Timer Mode Overlay
            if (viewModel.isTimerRunning.value) {
                DeepFocusOverlay(viewModel = viewModel)
            }

            // Celebration Session Complete Dialog
            if (viewModel.showSessionCompleteDialog.value) {
                SessionCompleteDialog(
                    session = viewModel.lastCompletedSession.value,
                    onDismiss = { viewModel.showSessionCompleteDialog.value = false }
                )
            }
        }
    }
}

// Custom Bottom Navigation Bar matching modern glass design
@Composable
fun BottomNavigationBar(selectedTab: String, onTabSelected: (String) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .shadow(16.dp, RoundedCornerShape(24.dp), clip = false),
        color = DarkSurfaceCard.copy(alpha = 0.92f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0x1AFFFFFF))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                NavigationTabItem("home", Icons.Filled.Home, "Home"),
                NavigationTabItem("focus", Icons.Filled.Timer, "Focus"),
                NavigationTabItem("analytics", Icons.Filled.BarChart, "Analytics"),
                NavigationTabItem("rewards", Icons.Filled.EmojiEvents, "Rewards"),
                NavigationTabItem("coach", Icons.Filled.Psychology, "AI Coach"),
                NavigationTabItem("blocking", Icons.Filled.Block, "Shield")
            )

            tabs.forEach { tab ->
                val isSelected = selectedTab == tab.id
                val activeTint = if (tab.id == "focus") AmberStreak else TealGlow
                val inactiveTint = Color(0xFF6B7280)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabSelected(tab.id) }
                        .padding(vertical = 8.dp)
                        .testTag("nav_tab_${tab.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (isSelected) activeTint else inactiveTint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else inactiveTint
                        )
                    )
                }
            }
        }
    }
}

data class NavigationTabItem(val id: String, val icon: ImageVector, val label: String)

// --- SCREEN 1: HOME & DASHBOARD ---
@Composable
fun HomeScreen(
    viewModel: BePresentViewModel,
    profile: UserProfile?,
    challenges: List<Challenge>,
    sessions: List<FocusSession>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App header & Top greeting info
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "BE PRESENT",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = TealGlow,
                            letterSpacing = 2.sp
                        )
                    )
                    Text(
                        text = "Hello, ${profile?.name ?: "Achiever"}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    )
                }
                
                // Avatar evolution preview container
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0x3310B981), CircleShape)
                        .border(1.dp, TealGlow, CircleShape)
                        .clickable { viewModel.currentTab.value = "rewards" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (profile?.selectedAvatar) {
                            "Seed" -> "🌱"
                            "Sprout" -> "🌿"
                            "Tree" -> "🪴"
                            "Phoenix" -> "🦅"
                            else -> "🌿"
                        },
                        fontSize = 24.sp
                    )
                }
            }
        }

        // Streak Card & Level Indicator
        item {
            PremiumGlowCard(
                accentColor = VioletGlow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.3f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Active Streak",
                                tint = AmberStreak,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${profile?.currentStreak ?: 0} Day Streak",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Level ${profile?.level ?: 1} Focus Explorer",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = VioletGlow.copy(alpha = 0.9f)
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        // Level progress bar
                        val xpProgress = ((profile?.xp ?: 0) % 500) / 500f
                        LinearProgressIndicator(
                            progress = { xpProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = VioletGlow,
                            trackColor = Color(0x33FFFFFF)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${(profile?.xp ?: 0) % 500}/500 XP to Level ${ (profile?.level ?: 1) + 1 }",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.LightGray)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.7f)
                            .padding(start = 12.dp)
                            .background(Color(0x1F8B5CF6), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "🪙 ${profile?.coins ?: 0}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFBBF24)
                                )
                            )
                            Text(
                                text = "Spent in shop",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    color = Color.LightGray
                                )
                            )
                        }
                    }
                }
            }
        }

        // Live accountability room preview & Social lobby stats
        item {
            Column {
                Text(
                    text = "LIVE FOCUS GROUPS (3 MOCK ONLINE)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.Gray,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = DarkSurfaceCard,
                    border = BorderStroke(1.dp, Color(0x1AFFFFFF))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(TealGlow, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Social accountability study circles",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Divider(color = Color(0x11FFFFFF))

                        val mockFriends = listOf(
                            Triple("Emma Stone", "25m studying in Forest", "🌿"),
                            Triple("Liam H.", "45m deep focus in Cyber Neon", "⚡"),
                            Triple("Sophia Rose", "15m study in Ocean Silence", "🌊")
                        )

                        mockFriends.forEach { (name, task, logo) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(Color(0x33FFFFFF), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(logo)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                        Text(
                                            text = task,
                                            style = MaterialTheme.typography.labelSmall.copy(color = Color.LightGray)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .background(Color(0x1A10B981), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            color = TealGlow
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Challenges list with dynamic items
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACTIVE DAILY QUESTS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.Gray,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                )

                Text(
                    text = "Tap rewards to unlock more",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TealGlow,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.clickable { viewModel.currentTab.value = "rewards" }
                )
            }
        }

        val incompleteQuests = challenges.take(3)
        if (incompleteQuests.isEmpty()) {
            item {
                Text(
                    text = "All quests cleared! Great job today! 🎉",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = Color.LightGray
                )
            }
        } else {
            items(incompleteQuests) { c ->
                ChallengeRow(c = c, onClaimClicked = { viewModel.claimChallenge(c.id) })
            }
        }
    }
}

// Custom reusable card with animated neon shadow colors
@Composable
fun PremiumGlowCard(
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = accentColor,
                spotColor = accentColor
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
        border = BorderStroke(1.dp, Color(0x1EFFFFFF))
    ) {
        content()
    }
}

@Composable
fun ChallengeRow(c: Challenge, onClaimClicked: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
        border = BorderStroke(1.dp, if (c.isCompleted) TealGlow.copy(alpha = 0.5f) else Color(0x15FFFFFF))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = c.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                if (c.type == "DAILY") Color(0x2210B981) else Color(0x228B5CF6),
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = c.type,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (c.type == "DAILY") TealGlow else VioletGlow
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = c.description,
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Progress Indicator
                val pct = c.currentMinutes / c.targetMinutes.toFloat()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier
                            .width(100.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = if (c.isCompleted) TealGlow else VioletGlow,
                        trackColor = Color(0x11FFFFFF)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${c.currentMinutes}/${c.targetMinutes} m",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.LightGray)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Action section to claim or showing checkmark
            if (c.isCompleted) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Completed",
                    tint = TealGlow,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Button(
                    onClick = onClaimClicked,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x15FFFFFF)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "🔬 Claim",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }
}


// --- SCREEN 2 & SCREEN 5: FOCUS TIMER & DEEP FOCUS INTERFACE ---
@Composable
fun FocusTimerScreen(viewModel: BePresentViewModel, profile: UserProfile?) {
    var customTimeMins by remember { mutableStateOf("25") }
    val coroutineScope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "FOCUS LAB",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = AmberStreak,
                        letterSpacing = 2.sp
                    )
                )
                Text(
                    text = "Enter Deep Concentration",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                )
            }
        }

        // Environments selector cards
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "1. CHOOSE CONCENTRATION REALM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Row scroll list of environments
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val envs = listOf(
                        FocusEnvironmentDesc("Forest", "🌿 Forest Flutes", "Nature's acoustic protection.", 0),
                        FocusEnvironmentDesc("Space Glow", "👽 Space Glow", "Cosmic synths & stardust waves.", 0),
                        FocusEnvironmentDesc("Ocean Silence", "🌊 Ocean Silence", "Sub-aquatic soothing currents.", 80),
                        FocusEnvironmentDesc("Cyber Neon", "⚡ Cyber Neon", "Lo-Fi productivity neon pulses.", 150)
                    )

                    val ownedList = profile?.unlockedEnvironments?.split(",") ?: listOf("Forest")

                    envs.forEach { env ->
                        val isSelected = viewModel.selectedEnvironment.value == env.id
                        val isLocked = !ownedList.contains(env.id)

                        Card(
                            modifier = Modifier
                                .width(150.dp)
                                .clickable {
                                    if (!isLocked) {
                                        viewModel.selectedEnvironment.value = env.id
                                    } else {
                                        // Attempt buying
                                        viewModel.purchaseEnvironment(env.id, env.cost)
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0x3D8B5CF6) else DarkSurfaceCard
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) VioletGlow else Color(0x1FFFFFFF)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = env.avatar,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = env.desc,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.LightGray,
                                        fontSize = 11.sp
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                if (isLocked) {
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFFBBF24).copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "🔒 Unlock ${env.cost}🪙",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color(0xFFFBBF24),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp
                                            )
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (isSelected) VioletGlow else Color(0x22FFFFFF),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isSelected) "ACTIVE" else "SELECT",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pomodoro presets selections
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "2. DEFINE FOCUS INTERVALS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val presets = listOf(
                        FocusPresetDesc("Pomodoro", 25, "🍅"),
                        FocusPresetDesc("Deep Work", 45, "🧠"),
                        FocusPresetDesc("Short Study", 15, "⚡")
                    )

                    presets.forEach { preset ->
                        val isSelected = viewModel.selectedModeName.value == preset.id && customTimeMins == preset.minutes.toString()

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    viewModel.selectedModeName.value = preset.id
                                    customTimeMins = preset.minutes.toString()
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0x3D10B981) else DarkSurfaceCard
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) TealGlow else Color(0x1FFFFFFF)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(preset.logo, fontSize = 20.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = preset.id,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                                Text(
                                    text = "${preset.minutes}m",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        color = if (isSelected) TealGlow else Color.LightGray
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mood check in selection
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "3. MOOD CHECK-IN BEFORE STUDY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val moods = listOf(
                        "Calm" to "😌",
                        "Focused" to "🎯",
                        "Energetic" to "⚡",
                        "Tired" to "🥱",
                        "Anxious" to "😰"
                    )

                    moods.forEach { (moodName, emoji) ->
                        val isSelected = viewModel.moodCheckIn.value == moodName

                        Column(
                            modifier = Modifier
                                .clickable { viewModel.moodCheckIn.value = moodName }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        if (isSelected) Color(0x3D10B981) else Color(0x11FFFFFF),
                                        CircleShape
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) TealGlow else Color.Transparent,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = moodName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    color = if (isSelected) TealGlow else Color.Gray,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        }
                    }
                }
            }
        }

        // Custom duration slider / manual form
        item {
            PremiumGlowCard(
                accentColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "MANUAL FOCUS MINUTES",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customTimeMins,
                            onValueChange = {
                                if (it.all { char -> char.isDigit() }) {
                                    customTimeMins = it
                                }
                            },
                            modifier = Modifier.weight(1f),
                            textStyle = LocalTextStyle.current.copy(color = Color.White, fontWeight = FontWeight.Bold),
                            label = { Text("Minutes Limit", color = Color.Gray) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TealGlow,
                                unfocusedBorderColor = Color(0x33FFFFFF)
                            )
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        
                        // Active Start deep work button!
                        Button(
                            onClick = {
                                val mins = customTimeMins.toIntOrNull() ?: 25
                                viewModel.startTimer(mins, viewModel.selectedModeName.value)
                            },
                            modifier = Modifier
                                .height(56.dp)
                                .weight(1.2f)
                                .testTag("start_focus_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberStreak)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Start", tint = Color.Black)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "DEEP WORK",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color.Black
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

data class FocusEnvironmentDesc(val id: String, val avatar: String, val desc: String, val cost: Int)
data class FocusPresetDesc(val id: String, val minutes: Int, val logo: String)


// --- SCREEN 5: DEEP FOCUS OVERLAY SCREEN ---
@Composable
fun DeepFocusOverlay(viewModel: BePresentViewModel) {
    val totalSeconds = viewModel.totalFocusTargetMinutes.value * 60
    val secondsLeft = viewModel.timerRemainingSeconds.value
    val percentCompleted = if (totalSeconds > 0) {
        (totalSeconds - secondsLeft) / totalSeconds.toFloat()
    } else 0f

    // Scale animation looping for breathing focus circle guidelines (4s inhale, 4s exhale scale)
    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )

    // Formatted time display
    val mins = secondsLeft / 60
    val secs = secondsLeft % 60
    val timeFormatted = String.format("%02d:%02d", mins, secs)

    // Breathing sub instructions depending on pulse state
    val breathProgressVal = (pulseScale - 1f) / 0.25f
    val breathLabel = if (breathProgressVal > 0.5f) "Inhale Deeply... 🌊" else "Exhale Slowly... 🍃"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkDeepSlate.copy(alpha = 0.98f))
            .drawBehind {
                // Glow ambient according to selected environment style
                val radialColor = when (viewModel.selectedEnvironment.value) {
                    "Forest" -> Color(0x3310B981)
                    "Space Glow" -> Color(0x338B5CF6)
                    "Ocean Silence" -> Color(0x3306B6D4)
                    else -> Color(0x33EC4899)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(radialColor, Color.Transparent),
                        center = center,
                        radius = size.width * 0.9f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .safeDrawingPadding()
        ) {
            // App state heading
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ACTIVE Focus Orbit",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.LightGray,
                        letterSpacing = 2.sp
                    )
                )
                Text(
                    text = "Realm: " + viewModel.selectedEnvironment.value,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
            }

            // Big Glowing Circle Visual Meter containing timer text and pulse breathing guides
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(280.dp)
            ) {
                // Outer animated breathing vector card
                Box(
                    modifier = Modifier
                        .size((240 * pulseScale).dp)
                        .scale(pulseScale)
                        .background(
                            when (viewModel.selectedEnvironment.value) {
                                "Forest" -> Color(0x1110B981)
                                "Space Glow" -> Color(0x118B5CF6)
                                "Ocean Silence" -> Color(0x1106B6D4)
                                else -> Color(0x11EC4899)
                            },
                            CircleShape
                        )
                )

                // High fidelity stroke drawing progress circle
                Canvas(modifier = Modifier.size(240.dp)) {
                    // Full track back
                    drawCircle(
                        color = Color(0x12FFFFFF),
                        radius = size.minDimension / 2,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Forward active track drawing
                    val sweep = percentCompleted * 360f
                    drawArc(
                        color = when (viewModel.selectedEnvironment.value) {
                            "Forest" -> TealGlow
                            "Space Glow" -> VioletGlow
                            "Ocean Silence" -> LightBlueGlow
                            else -> Color(0xFFEC4899)
                        },
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Internal text label
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = timeFormatted,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            fontSize = 48.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = breathLabel,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.LightGray
                        )
                    )
                }
            }

            // Interactive Buttons to pause, continue or clear out
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(0.8f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Pause Button
                    Button(
                        onClick = { viewModel.togglePauseTimer() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (viewModel.isTimerPaused.value) TealGlow else Color(0x22FFFFFF)
                        ),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = if (viewModel.isTimerPaused.value) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (viewModel.isTimerPaused.value) "Play" else "Pause",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Stop / Quit Button
                    Button(
                        onClick = { viewModel.stopTimer() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x22FFFFFF)),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "Stop",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Bottom critical warning "Emergency Unlock" penalty trigger
                IconButton(
                    onClick = { viewModel.emergencyUnlock() },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33DC2626))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = "Unlock", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Emergency Unlock (-40🪙)",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEF4444)
                            )
                        )
                    }
                }
            }
        }
    }
}


// --- SCREEN 3: SCREEN TIME ANALYTICS SCREEN ---
@Composable
fun ScreenTimeAnalyticsScreen(viewModel: BePresentViewModel, allUsages: List<AppUsage>) {
    val totalTime = allUsages.sumOf { it.minutesUsed }
    val goalMinutes = 180f // 3 hours mock goal

    // Categorized summing logic
    val usageByCategory = allUsages.groupBy { it.category }.mapValues { entry ->
        entry.value.sumOf { it.minutesUsed }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "HABITS AND INSIGHTS",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = TealGlow,
                        letterSpacing = 2.sp
                    )
                )
                Text(
                    text = "Acoustic Screen Monitoring",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                )
            }
        }

        // Circular overall percentage indicator (combating distraction)
        item {
            PremiumGlowCard(
                accentColor = TealGlow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(110.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color(0x22FFFFFF),
                                style = Stroke(width = 8.dp.toPx())
                            )
                            val usagePct = (totalTime / 400f).coerceAtMost(1f)
                            drawArc(
                                color = TealGlow,
                                startAngle = -90f,
                                sweepAngle = usagePct * 360f,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${totalTime / 60}h ${totalTime % 60}m",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                            )
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Screen Goal",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Limit: 3 Hours (180 mins)",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val overGoal = totalTime > goalMinutes
                        Box(
                            modifier = Modifier
                                .background(
                                    if (overGoal) Color(0x33DC2626) else Color(0x3310B981),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (overGoal) {
                                    "🚨 Spent ${totalTime - 180}m OVER limit!"
                                } else {
                                    "💚 Safe: ${180 - totalTime}m left of limit!"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (overGoal) Color(0xFFEF4444) else TealGlow
                                )
                            )
                        }
                    }
                }
            }
        }

        // Simulating screen minute triggers
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                border = BorderStroke(1.dp, Color(0x12FFFFFF))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "🛠️ MOCK BACKGROUND SCREEN MONITOR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Because sandbox background limitations block Android's system API logs, test real-time monitoring by simulating +15 minutes on TikTok/Instagram to see gauges update directly!",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.addSimulatedAppUsage("com.zhiliaoapp.musically", 15) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x22FFFFFF))
                        ) {
                            Text("+15m TikTok", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { viewModel.addSimulatedAppUsage("com.instagram.android", 15) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x22FFFFFF))
                        ) {
                            Text("+15m Instagram", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Category analysis progress metrics
        item {
            Column {
                Text(
                    text = "USAGE BREAKDOWN BY MODULE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = DarkSurfaceCard,
                    border = BorderStroke(1.dp, Color(0x1AFFFFFF))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        val categories = listOf(
                            Triple("Social", usageByCategory["Social"] ?: 0, Color(0xFFEF4444)),
                            Triple("Entertainment", usageByCategory["Entertainment"] ?: 0, Color(0xFFF59E0B)),
                            Triple("Productivity", usageByCategory["Productivity"] ?: 0, Color(0xFF10B981)),
                            Triple("Utilities", usageByCategory["Utility"] ?: 0, Color(0xFF3B82F6))
                        )

                        categories.forEach { (cat, minutes, color) ->
                            val percent = if (totalTime > 0) minutes / totalTime.toFloat() else 0f
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(color, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Text(
                                        text = "$minutes minutes (${(percent * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelSmall.copy(color = Color.LightGray)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { percent },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = color,
                                    trackColor = Color(0x1AFFFFFF)
                                )
                            }
                        }
                    }
                }
            }
        }

        // List of tracked apps
        item {
            Text(
                text = "INDIVIDUAL APP METRICS",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )
        }

        items(allUsages) { app ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                border = BorderStroke(1.dp, Color(0x0EFFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0x19FFFFFF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (app.appName) {
                                    "TikTok" -> "🎬"
                                    "Instagram" -> "📸"
                                    "YouTube" -> "📺"
                                    "Chrome" -> "🌐"
                                    "X (Twitter)" -> "🐦"
                                    "Slack" -> "💬"
                                    "Notion" -> "🗒️"
                                    else -> "📱"
                                },
                                fontSize = 18.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "${app.category} • ${app.launchCount} launches",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${app.minutesUsed}m used",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = if (app.isBlocked) Color(0xFFEF4444) else Color.White
                            )
                        )
                        if (app.isBlocked) {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFEF4444).copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "SHIELDED",
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFEF4444)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


// --- SCREEN 7: REWARDS ROOM & PET EVOLUTION ---
@Composable
fun RewardsScreen(viewModel: BePresentViewModel, profile: UserProfile?, allChallenges: List<Challenge>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "REWARDS AND MILESTONES",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = VioletGlow,
                        letterSpacing = 2.sp
                    )
                )
                Text(
                    text = "Evolving Botanical Mascot",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                )
            }
        }

        // MASCOT PET LEVEL CARD
        item {
            PremiumGlowCard(
                accentColor = Color(0xFF10B981),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(Color(0x3310B981), CircleShape)
                            .border(2.dp, TealGlow, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (profile?.selectedAvatar) {
                                "Seed" -> "🌱"
                                "Sprout" -> "🌿"
                                "Tree" -> "🪴"
                                "Phoenix" -> "🦅"
                                else -> "🌿"
                            },
                            fontSize = 60.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Your Focus Partner: \"${profile?.selectedAvatar ?: "Sprout"}\"",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your streak maintains and grows this plant. Completed focus sessions award vitamins representing coin levels! It will evolve into \"Great Oak (Tree)\" once you cross Level 4.",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val avatars = listOf("Seed", "Sprout", "Tree")
                        avatars.forEach { av ->
                            val isSelected = profile?.selectedAvatar == av
                            val canSelect = av != "Tree" || (profile?.level ?: 1) >= 4

                            Button(
                                onClick = { if (canSelect) viewModel.selectAvatar(av) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) TealGlow else Color(0x1AFFFFFF)
                                ),
                                enabled = canSelect
                            ) {
                                Text(
                                    text = if (canSelect) av else "🔒 Lvl 4",
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // UNLOCKED ACHIEVEMENT LISTS
        item {
            Text(
                text = "COMPLETED SCHOLAR MILESTONES",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )
        }

        val completed = allChallenges.filter { it.isCompleted }
        if (completed.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                    border = BorderStroke(1.dp, Color(0x0EFFFFFF))
                ) {
                    Text(
                        text = "No milestones completed yet. Set a 25-minute study block to claim your first reward! 🪵",
                        modifier = Modifier.padding(16.dp),
                        color = Color.LightGray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(completed) { ach ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                    border = BorderStroke(1.dp, TealGlow.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Badge Unlocked",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = ach.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            Text(
                                text = ach.description,
                                style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Earned +${ach.rewardXp} XP • +${ach.rewardCoins} Coins",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = TealGlow,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}


// --- SCREEN 9: AI PRODUCTIVITY COACH PANEL ---
@Composable
fun CoachScreen(viewModel: BePresentViewModel) {
    val coachInsights by viewModel.coachInsights.collectAsStateWithLifecycle()
    val isAnalyzing = viewModel.isFetchingCoachInsights.value

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "PRESENTAI DIRECT COACH",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = LightBlueGlow,
                        letterSpacing = 2.sp
                    )
                )
                Text(
                    text = "Behavioral Psychology Expert",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                )
            }
        }

        // Welcome introduction
        item {
            PremiumGlowCard(
                accentColor = LightBlueGlow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(Color(0x3306B6D4), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🤖", fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Meet PresentAI Coach",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Based on atomic habits and behavioral therapy, the coach scans study durations and blocked distractors to produce tailor-made habit tweaks.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray)
                        )
                    }
                }
            }
        }

        // Trigger / Prompt button
        item {
            Button(
                onClick = { viewModel.generateCoachInsights() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("request_ai_insights_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LightBlueGlow),
                enabled = !isAnalyzing
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("GENERATING BEHAVIOR ANALYSIS...", color = Color.Black, fontWeight = FontWeight.Black)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Psychology, contentDescription = "AI Action", tint = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("REQUEST PERSONALIZED INSIGHTS", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Coach terminal text window
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                border = BorderStroke(1.dp, Color(0x1FFFFFFF))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE PSYCHOLOGY TRANSCRIPT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.Gray,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Box(
                            modifier = Modifier
                                .background(Color(0x3306B6D4), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "SYSTEM READY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 7.sp,
                                    color = LightBlueGlow,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = Color(0x11FFFFFF))
                    Spacer(modifier = Modifier.height(12.dp))

                    if (coachInsights == null) {
                        // Instruction warning representation
                        Text(
                            text = "BePresent intelligence engine idling.\n\nClick the button above. The coach will read today's TikTok/Instagram screentime metrics, verify blocked boundaries, and generate structured atomic remedies directly utilizing the Gemini API.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.LightGray,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 20.sp
                            )
                        )
                    } else {
                        // Display actual Gemini output
                        Text(
                            text = coachInsights!!,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.White,
                                lineHeight = 22.sp
                            )
                        )
                    }
                }
            }
        }
    }
}


// --- SCREEN 12: APP BLOCKING SETTINGS & CONTROLS ---
@Composable
fun AppBlockingScreen(viewModel: BePresentViewModel, usages: List<AppUsage>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "DISTRACTION GUARD SHIELD",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEF4444),
                        letterSpacing = 2.sp
                    )
                )
                Text(
                    text = "App Blocker & Controls",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                )
            }
        }

        // Info prompt
        item {
            PremiumGlowCard(
                accentColor = Color(0xFFEF4444),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(Color(0x33EF4444), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = "Shield Guard", tint = Color(0xFFEF4444), modifier = Modifier.size(28.dp))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Focus Shield Status",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Apps checked BELOW will be closed/blocked once you initialize deep focus mode. Emergency unlock is guarded with a penalty to enforce habit change.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "MANAGE SHIELDED APPLICATION MATRIX",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )
        }

        // Render toggles of apps
        items(usages) { app ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                border = BorderStroke(1.dp, Color(0x0EFFFFFF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color(0x19FFFFFF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (app.appName) {
                                    "TikTok" -> "🎬"
                                    "Instagram" -> "📸"
                                    "YouTube" -> "📺"
                                    "Chrome" -> "🌐"
                                    "X (Twitter)" -> "🐦"
                                    "Slack" -> "💬"
                                    "Notion" -> "🗒️"
                                    else -> "📱"
                                },
                                fontSize = 18.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                app.appName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            Text(
                                "${app.category} • ${app.packageName}",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray)
                            )
                        }
                    }

                    Switch(
                        checked = app.isBlocked,
                        onCheckedChange = { viewModel.toggleAppBlockedStatus(app.packageName, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFFEF4444)
                        ),
                        modifier = Modifier.testTag("switch_${app.packageName}")
                    )
                }
            }
        }
    }
}


// --- SCREEN 1: WELCOME ONBOARDING FLOW MODAL ---
@Composable
fun OnboardingDialog(
    onDismiss: () -> Unit,
    onComplete: (name: String, screenGoalMinutes: Int) -> Unit
) {
    var nameField by remember { mutableStateOf("") }
    var goalSliderValue by remember { mutableStateOf(180f) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
            border = BorderStroke(1.dp, TealGlow.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🌿", fontSize = 48.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Welcome to BePresent",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Set up your focus identity to unlock behavioral gamified tracking and coaching.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Name field
                OutlinedTextField(
                    value = nameField,
                    onValueChange = { nameField = it },
                    label = { Text("What's your name?", color = Color.Gray) },
                    textStyle = LocalTextStyle.current.copy(color = Color.White, fontWeight = FontWeight.Bold),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealGlow,
                        unfocusedBorderColor = Color(0x33FFFFFF)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Slider Screentime goal
                Text(
                    text = "Daily Allowed Screens Target: ${(goalSliderValue / 60).toInt()}h",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
                Slider(
                    value = goalSliderValue,
                    onValueChange = { goalSliderValue = it },
                    valueRange = 60f..360f,
                    steps = 4,
                    colors = SliderDefaults.colors(
                        thumbColor = TealGlow,
                        activeTrackColor = TealGlow,
                        inactiveTrackColor = Color(0x11FFFFFF)
                    ),
                    modifier = Modifier.testTag("onboarding_slider")
                )
                Text(
                    text = "Default limit: 3 hours inside apps. If you drift above this, warnings trigger.",
                    style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray, fontSize = 9.sp),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val finalName = if (nameField.isBlank()) "Explorer" else nameField
                        onComplete(finalName, goalSliderValue.toInt())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("onboarding_finish_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealGlow),
                    enabled = nameField.isNotBlank()
                ) {
                    Text(
                        text = "INITIALIZE FLIGHT",
                        color = Color.Black,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}


// --- SCREEN CONTROLS: CELEBRATION DISMISSIBLE DIALOG ---
@Composable
fun SessionCompleteDialog(session: FocusSession?, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
            border = BorderStroke(1.dp, VioletGlow.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🔥", fontSize = 60.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "GREAT FLIGHT CLEARED!",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "You cleared a full study module without shifting screens.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x0AFFFFFF), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Duration:", color = Color.Gray)
                        Text("${session?.durationMinutes ?: 0} minutes", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Environment:", color = Color.Gray)
                        Text(session?.environment ?: "Forest", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("XP Gained:", color = Color.Gray)
                        Text("+${session?.xpEarned ?: 0} XP", color = TealGlow, fontWeight = FontWeight.Black)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Coins Earned:", color = Color.Gray)
                        Text("+${session?.coinsEarned ?: 0} 🪙", color = Color(0xFFFBBF24), fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletGlow)
                ) {
                    Text(
                        text = "COMPLETE QUEST & ADVANCE",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
