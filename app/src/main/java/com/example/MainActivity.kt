package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.UserStatsEntity
import com.example.data.WordEntity
import com.example.ui.QuizQuestion
import com.example.ui.QuizState
import com.example.ui.VocabViewModel
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DarkBackground
                ) {
                    VocabAppScreen()
                }
            }
        }
    }
}

enum class VocabTab {
    LEARN, QUIZ, GOALS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabAppScreen(vocabViewModel: VocabViewModel = viewModel()) {
    val words by vocabViewModel.allWords.collectAsStateWithLifecycle()
    val stats by vocabViewModel.userStats.collectAsStateWithLifecycle()
    val quizState by vocabViewModel.quizState.collectAsStateWithLifecycle()
    
    val searchQuery by vocabViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedDifficulty by vocabViewModel.selectedDifficulty.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(VocabTab.LEARN) }
    var showAddDialog by remember { mutableStateOf(false) }

    // Screen shell with clean bottom navigation bar spacing
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (quizState is QuizState.Idle) {
                NavigationBar(
                    containerColor = DeepSlate,
                    tonalElevation = 8.dp,
                    modifier = Modifier.border(1.dp, BorderGray, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                ) {
                    NavigationBarItem(
                        selected = activeTab == VocabTab.LEARN,
                        onClick = { activeTab = VocabTab.LEARN },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Learn") },
                        label = { Text("Vocabulary", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldGreen,
                            selectedTextColor = EmeraldGreen,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = EmeraldGreen.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.testTag("nav_tab_learn")
                    )
                    NavigationBarItem(
                        selected = activeTab == VocabTab.QUIZ,
                        onClick = { activeTab = VocabTab.QUIZ },
                        icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Quiz Arena") },
                        label = { Text("Quiz Arena", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TealAccent,
                            selectedTextColor = TealAccent,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = TealAccent.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.testTag("nav_tab_quiz")
                    )
                    NavigationBarItem(
                        selected = activeTab == VocabTab.GOALS,
                        onClick = { activeTab = VocabTab.GOALS },
                        icon = { Icon(Icons.Default.Star, contentDescription = "Achievements") },
                        label = { Text("Progress", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StreakOrange,
                            selectedTextColor = StreakOrange,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = StreakOrange.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.testTag("nav_tab_goals")
                    )
                }
            }
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Main Content Layout
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Area
                HeaderWidget(stats = stats)

                Divider(color = BorderGray, thickness = 1.dp)

                // Render dynamic content or active Quiz Arena overlay
                if (quizState !is QuizState.Idle) {
                    QuizArenaPanel(
                        quizState = quizState,
                        onSelectOption = { vocabViewModel.selectQuizOption(it) },
                        onNextQuestion = { vocabViewModel.nextQuizQuestion() },
                        onCloseQuiz = { vocabViewModel.finishAndExitQuiz() }
                    )
                } else {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                        },
                        label = "tab_fade",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            VocabTab.LEARN -> {
                                LearnContent(
                                    words = words,
                                    searchQuery = searchQuery,
                                    selectedDifficulty = selectedDifficulty,
                                    onSearchQueryChanged = { vocabViewModel.updateSearchQuery(it) },
                                    onDifficultyChanged = { vocabViewModel.updateDifficultyFilter(it) },
                                    onToggleLearned = { id, learned -> vocabViewModel.toggleWordLearned(id, learned) },
                                    onReviewWord = { id -> vocabViewModel.reviewWordDirectly(id) },
                                    onDeleteWord = { id -> vocabViewModel.deleteWord(id) },
                                    onOpenAddDialog = { showAddDialog = true }
                                )
                            }
                            VocabTab.QUIZ -> {
                                QuizLobbyPanel(
                                    wordsCount = words.size,
                                    onStartQuiz = { vocabViewModel.startQuiz() }
                                )
                            }
                            VocabTab.GOALS -> {
                                ProgressDashboardPanel(
                                    stats = stats,
                                    totalWordsLoaded = words.size,
                                    totalLearnedWords = words.count { it.isLearned },
                                    onResetProgress = { vocabViewModel.resetStatsAndProgress() }
                                )
                            }
                        }
                    }
                }
            }

            // Create Word Dialog Overlay
            if (showAddDialog) {
                AddWordDialog(
                    onDismiss = { showAddDialog = false },
                    onAddWord = { w, d, pos, ex, diff ->
                        vocabViewModel.addCustomWord(w, d, pos, ex, diff)
                        showAddDialog = false
                    }
                )
            }
        }
    }
}

// Global Core Header Display
@Composable
fun HeaderWidget(stats: UserStatsEntity?) {
    val totalXp = stats?.totalXp ?: 0
    val level = (totalXp / 100) + 1
    val currentLevelXp = totalXp % 100
    val xpProgress = currentLevelXp.toFloat() / 100f

    val userRank = when (level) {
        1, 2 -> "Word Novice"
        3, 4, 5 -> "Lexi Scholar"
        6, 7, 8 -> "Verb Ninja"
        9, 10, 11, 12, 13, 14 -> "Etymology Guru"
        else -> "Ultimate Word Master"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepSlate)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Vocabulary Builder",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = TextPrimary
                )
                Text(
                    text = "Level $level • $userRank",
                    color = TealAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Streak & XP Metrics Pill Row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Streak Indicator with glowing orange motif
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(StreakOrange.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                        .border(1.dp, StreakOrange.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("streak_indicator")
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Streak Count",
                        tint = StreakOrange,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${stats?.currentStreak ?: 0} Days",
                        color = StreakOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                // Cumulative XP Medal with gold badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(GoldXP.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                        .border(1.dp, GoldXP.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("xp_badge")
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Accumulated XP Points",
                        tint = GoldXP,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$totalXp XP",
                        color = GoldXP,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Level Up Linear Progress Meter
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "LVL $level",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(38.dp)
            )
            LinearProgressIndicator(
                progress = xpProgress,
                color = TealAccent,
                trackColor = BorderGray,
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CircleShape)
            )
            Text(
                text = "$currentLevelXp / 100",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

// ---------------- LEARN SUB-TAB COMPONENTS ----------------

@Composable
fun LearnContent(
    words: List<WordEntity>,
    searchQuery: String,
    selectedDifficulty: String?,
    onSearchQueryChanged: (String) -> Unit,
    onDifficultyChanged: (String?) -> Unit,
    onToggleLearned: (Int, Boolean) -> Unit,
    onReviewWord: (Int) -> Unit,
    onDeleteWord: (Int) -> Unit,
    onOpenAddDialog: () -> Unit
) {
    // Filter words reactively based on difficulty chip and search keyword
    val filteredWords = remember(words, searchQuery, selectedDifficulty) {
        words.filter { word ->
            val matchesSearch = word.word.contains(searchQuery, ignoreCase = true) ||
                    word.definition.contains(searchQuery, ignoreCase = true) ||
                    word.partOfSpeech.contains(searchQuery, ignoreCase = true)
            val matchesDifficulty = selectedDifficulty == null || word.difficulty.equals(selectedDifficulty, ignoreCase = true)
            matchesSearch && matchesDifficulty
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Action Row & Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Outlined Custom Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = { Text("Search words, speech, etc...", color = TextSecondary, fontSize = 14.sp) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldGreen,
                    unfocusedBorderColor = BorderGray,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = DeepSlate,
                    unfocusedContainerColor = DeepSlate
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("vocabulary_search_bar")
            )

            // Dynamic Plus Button to trigger Custom Word Creator
            Button(
                onClick = onOpenAddDialog,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("add_custom_word_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add custom vocabulary word",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Horizontal Difficulty Filters Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(null, "Easy", "Medium", "Hard").forEach { diff ->
                val isSelected = selectedDifficulty == diff
                val label = diff ?: "All Levels"
                val activeColor = when (diff) {
                    "Easy" -> EmeraldGreen
                    "Medium" -> TealAccent
                    "Hard" -> ErrorRed
                    else -> TextPrimary
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) activeColor.copy(alpha = 0.2f) else DeepSlate)
                        .border(
                            1.dp,
                            if (isSelected) activeColor else BorderGray,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onDifficultyChanged(diff) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) activeColor else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Vocabulary List Cards Scroll
        if (filteredWords.isEmpty()) {
            EmptyListPlaceholder()
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredWords, key = { it.id }) { word ->
                    WordItemCard(
                        word = word,
                        onToggleLearned = { onToggleLearned(word.id, !word.isLearned) },
                        onReviewAction = { onReviewWord(word.id) },
                        onDeleteAction = { onDeleteWord(word.id) }
                    )
                }
            }
        }
    }
}

// Custom Single Word View Item
@Composable
fun WordItemCard(
    word: WordEntity,
    onToggleLearned: () -> Unit,
    onReviewAction: () -> Unit,
    onDeleteAction: () -> Unit
) {
    val difficultyColor = when (word.difficulty.lowercase()) {
        "easy" -> EmeraldGreen
        "medium" -> TealAccent
        "hard" -> ErrorRed
        else -> TextSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DeepSlate)
            .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
            .padding(14.dp)
            .testTag("word_card_${word.word}")
    ) {
        // First row: word headers, part of speech, difficulty indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = word.word,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )
                
                // Formatted Part of Speech Badge
                Text(
                    text = "(${word.partOfSpeech.lowercase()})",
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Italic,
                    color = TextSecondary
                )
            }

            // Word difficulty Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(difficultyColor.copy(alpha = 0.12f))
                    .border(1.dp, difficultyColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = word.difficulty.uppercase(),
                    color = difficultyColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Large Definition Row
        Text(
            text = word.definition,
            fontSize = 14.sp,
            color = TextPrimary,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Example sentence block formatted as quoted box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(DarkBackground.copy(alpha = 0.3f))
                .padding(vertical = 8.dp, horizontal = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Context Example",
                tint = TealAccent,
                modifier = Modifier
                    .size(14.dp)
                    .offset(y = 2.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "\"${word.exampleSentence}\"",
                fontSize = 13.sp,
                color = TextSecondary,
                fontStyle = FontStyle.Italic,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Divider(color = BorderGray, thickness = 0.8.dp)

        Spacer(modifier = Modifier.height(8.dp))

        // Core Gamified interactive actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Action: Togglable Fully Learned badge
            IconButton(
                onClick = onToggleLearned,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (word.isLearned) EmeraldGreen.copy(alpha = 0.15f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (word.isLearned) EmeraldGreen else BorderGray,
                        RoundedCornerShape(8.dp)
                    )
                    .height(36.dp)
                    .padding(horizontal = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Toggle fully learned status",
                        tint = if (word.isLearned) EmeraldGreen else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (word.isLearned) "LEARNED" else "LEARN",
                        fontSize = 11.sp,
                        color = if (word.isLearned) EmeraldGreen else TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Right Actions: Quick Active Recall review, or deletion option
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Active review cycle trigger (+5 XP and counts up)
                IconButton(
                    onClick = onReviewAction,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TealAccent.copy(alpha = 0.1f))
                        .border(
                            1.dp,
                            TealAccent.copy(alpha = 0.4f),
                            RoundedCornerShape(8.dp)
                        )
                        .height(36.dp)
                        .padding(horizontal = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Active recall review cycle",
                            tint = TealAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "REVIEW (${word.reviewCount}) • +5 XP",
                            fontSize = 10.sp,
                            color = TealAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Delete custom/pre-populated word card
                IconButton(
                    onClick = onDeleteAction,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ErrorRed.copy(alpha = 0.08f))
                        .border(1.dp, ErrorRed.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete from lexicon pool",
                        tint = ErrorRed,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

// Visual Placeholder for Empty Card lists
@Composable
fun EmptyListPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = "Empty dictionary list",
            tint = TextSecondary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No Words Match Your Filters",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Create customized words by tapping the '+' addition button in the top bar to expand your learning roster!",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}

// ---------------- DYNAMIC QUIZ LOBBY PANEL ----------------

@Composable
fun QuizLobbyPanel(wordsCount: Int, onStartQuiz: () -> Unit) {
    val canStart = wordsCount >= 4

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = "Arena Entrance",
            tint = TealAccent,
            modifier = Modifier
                .size(72.dp)
                .background(TealAccent.copy(alpha = 0.12f), CircleShape)
                .padding(12.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "The Vocab Quiz Arena",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Put your active recall to the test with multiple-choice puzzles constructed dynamically from your learning deck.",
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Stat overview box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DeepSlate)
                .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total Learn Pool", color = TextSecondary, fontSize = 13.sp)
                Text("$wordsCount Words Available", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quiz Size", color = TextSecondary, fontSize = 13.sp)
                Text("5 Questions (Max)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Perfect Score Reward", color = TextSecondary, fontSize = 13.sp)
                Text("+50 XP Base + 25 XP Perfect", color = GoldXP, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        if (canStart) {
            Button(
                onClick = onStartQuiz,
                colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("start_quiz_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "ENTER QUIZ ARENA",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = Color.White
                )
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.1f)),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "You need at least 4 words in your vocabulary database to begin dynamic quiz challenges and secure streak boosts. Populate some custom words first!",
                    color = ErrorRed,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

// ---------------- ACTIVE PLAYING ARENA PANEL ----------------

@Composable
fun QuizArenaPanel(
    quizState: QuizState,
    onSelectOption: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onCloseQuiz: () -> Unit
) {
    when (quizState) {
        is QuizState.Active -> {
            val question = quizState.questions[quizState.currentIndex]
            val totalQuestions = quizState.questions.size

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Stepper Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onCloseQuiz,
                        modifier = Modifier
                            .background(BorderGray, CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Exit active arena", tint = TextPrimary, modifier = Modifier.size(16.dp))
                    }

                    Text(
                        text = "Question ${quizState.currentIndex + 1} of $totalQuestions",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = "Active XP", tint = GoldXP, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+${quizState.earnedXp} XP", color = GoldXP, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom Linear Stepper Indicator
                LinearProgressIndicator(
                    progress = (quizState.currentIndex).toFloat() / totalQuestions,
                    color = TealAccent,
                    trackColor = BorderGray,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Arena Question Canvas Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(DeepSlate)
                        .border(1.dp, BorderGray, RoundedCornerShape(16.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (question.isWordQuestion) "What is the meaning of this word?" else "Which word matches this definition?",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = question.prompt,
                        fontSize = 22.sp,
                        color = if (question.isWordQuestion) EmeraldGreen else TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 28.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (question.isWordQuestion) {
                        Text(
                            text = "(${question.targetWord.partOfSpeech.lowercase()})",
                            fontSize = 14.sp,
                            fontStyle = FontStyle.Italic,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Grid of multiple choice buttons (touch size 48dp+ with Material Ripple feedback rules)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    question.options.forEachIndexed { idx, option ->
                        val isSelected = quizState.selectedIndex == idx
                        val isCorrectChoice = question.correctAnswerIndex == idx
                        
                        val containerBg = when {
                            !quizState.isAnswered -> DeepSlate
                            isSelected && isCorrectChoice -> EmeraldGreen.copy(alpha = 0.2f)
                            isSelected && !isCorrectChoice -> ErrorRed.copy(alpha = 0.2f)
                            isCorrectChoice -> EmeraldGreen.copy(alpha = 0.25f) // highlight correct answer
                            else -> DeepSlate.copy(alpha = 0.4f)
                        }

                        val borderOutlineColor = when {
                            !quizState.isAnswered -> if (isSelected) TealAccent else BorderGray
                            isSelected && isCorrectChoice -> EmeraldGreen
                            isSelected && !isCorrectChoice -> ErrorRed
                            isCorrectChoice -> EmeraldGreen
                            else -> BorderGray
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(containerBg)
                                .border(1.dp, borderOutlineColor, RoundedCornerShape(12.dp))
                                .clickable(enabled = !quizState.isAnswered) { onSelectOption(idx) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("quiz_option_$idx"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option,
                                    color = if (isSelected || (quizState.isAnswered && isCorrectChoice)) TextPrimary else TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )

                                // Tick/cross feedbacks
                                if (quizState.isAnswered) {
                                    if (isCorrectChoice) {
                                        Icon(Icons.Default.Check, contentDescription = "Correct Choice", tint = EmeraldGreen)
                                    } else if (isSelected) {
                                        Icon(Icons.Default.Close, contentDescription = "Incorrect Choice", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom confirmation stepper
                if (quizState.isAnswered) {
                    val isLast = quizState.currentIndex == totalQuestions - 1
                    Button(
                        onClick = onNextQuestion,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("quiz_next_btn")
                    ) {
                        Text(
                            text = if (isLast) "FINISH & GET REWARDS" else "NEXT CHALLENGE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
        is QuizState.Finished -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Trophy/Badge Reward graphic
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Trophy Cup",
                    tint = GoldXP,
                    modifier = Modifier
                        .size(110.dp)
                        .background(GoldXP.copy(alpha = 0.12f), CircleShape)
                        .padding(20.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Championship Finished!",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "A massive win for your memory metrics! Keep practicing to secure daily streak streaks.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp),
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Stats Dashboard Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepSlate)
                            .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Accuracy", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${quizState.correctCount}/${quizState.totalQuestions}", fontSize = 18.sp, color = EmeraldGreen, fontWeight = FontWeight.ExtraBold)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepSlate)
                            .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("XP Gained", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("+${quizState.earnedXp} XP", fontSize = 18.sp, color = GoldXP, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))

                Button(
                    onClick = onCloseQuiz,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "RETURN TO LOBBY",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }
        }
        else -> {}
    }
}

// ---------------- PROGRESS & ACHIEVEMENTS SUB-TAB ----------------

@Composable
fun ProgressDashboardPanel(
    stats: UserStatsEntity?,
    totalWordsLoaded: Int,
    totalLearnedWords: Int,
    onResetProgress: () -> Unit
) {
    var showResetConfirmation by remember { mutableStateOf(false) }

    val activeStreak = stats?.currentStreak ?: 0
    val highestStreak = stats?.highestStreak ?: 0
    val totalXp = stats?.totalXp ?: 0
    val dailyProgressXp = stats?.dailyXpProgress ?: 0
    val dailyGoal = stats?.dailyGoalXp ?: 50
    val dailyGoalProgress = minOf(1f, dailyProgressXp.toFloat() / dailyGoal)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Daily Activity Progress Panel
        Card(
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(1.dp, BorderGray),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Daily Grind Goal", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Earn $dailyGoal XP every 24 hours to fuel your streak", color = TextSecondary, fontSize = 12.sp)
                    }
                    
                    if (dailyProgressXp >= dailyGoal) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Daily milestone accomplished",
                            tint = EmeraldGreen,
                            modifier = Modifier
                                .background(EmeraldGreen.copy(alpha = 0.15f), CircleShape)
                                .padding(4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$dailyProgressXp / $dailyGoal XP TODAY", color = TealAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("${(dailyGoalProgress * 100).toInt()}% Done", color = TextPrimary, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = dailyGoalProgress,
                    color = EmeraldGreen,
                    trackColor = BorderGray,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                )
            }
        }

        // Streak Metrics Matrix Card
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepSlate)
                    .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Current Fire Streak",
                    tint = StreakOrange,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("Current Streak", fontSize = 11.sp, color = TextSecondary)
                Text("$activeStreak Days", fontSize = 18.sp, color = StreakOrange, fontWeight = FontWeight.ExtraBold)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepSlate)
                    .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.ThumbUp,
                    contentDescription = "Lifetime Highest streak",
                    tint = TealAccent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("Personal High", fontSize = 11.sp, color = TextSecondary)
                Text("$highestStreak Days", fontSize = 18.sp, color = TealAccent, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Learning Stats Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DeepSlate)
                .border(1.dp, BorderGray, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Text("Lexicon Statistics", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total words in deck", color = TextSecondary, fontSize = 13.sp)
                Text("$totalWordsLoaded", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fully Learned Words (+25 XP each)", color = TextSecondary, fontSize = 13.sp)
                Text("$totalLearnedWords", color = EmeraldGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Learning Ratio", color = TextSecondary, fontSize = 13.sp)
                val pct = if (totalWordsLoaded > 0) (totalLearnedWords * 100) / totalWordsLoaded else 0
                Text("$pct%", color = TealAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        // Daily Achievements Goals Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DeepSlate)
                .border(1.dp, BorderGray, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Text("Achievements & Milestones", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
            Spacer(modifier = Modifier.height(14.dp))

            // Goal Item 1
            AchievementRow(
                title = "Incubator Starter",
                description = "Build a deck of at least 5 customized or preloaded words",
                isUnlocked = totalWordsLoaded >= 5
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Goal Item 2
            AchievementRow(
                title = "Streak Builder",
                description = "Establish a learning streak of at least 2 consecutive days",
                isUnlocked = activeStreak >= 2
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Goal Item 3
            AchievementRow(
                title = "Polished Scholar",
                description = "Master and toggle 3 words as fully fully learned",
                isUnlocked = totalLearnedWords >= 3
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Goal Item 4
            AchievementRow(
                title = "XP Centurion",
                description = "Amass 150 lifetime XP score total",
                isUnlocked = totalXp >= 150
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Danger resetting zone
        Card(
            colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.05f)),
            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Danger Control Zone",
                    color = ErrorRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "This will permanently wipe academic progress, level metrics, custom words, and daily hot streak days.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (!showResetConfirmation) {
                    OutlinedButton(
                        onClick = { showResetConfirmation = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text("RESET PROGRESS METRICS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onResetProgress()
                                showResetConfirmation = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text("CONFIRM WIPE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { showResetConfirmation = false },
                            colors = ButtonDefaults.buttonColors(containerColor = BorderGray),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text("CANCEL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementRow(title: String, description: String, isUnlocked: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isUnlocked) Icons.Default.Star else Icons.Default.Info,
            contentDescription = null,
            tint = if (isUnlocked) GoldXP else TextSecondary,
            modifier = Modifier
                .background(if (isUnlocked) GoldXP.copy(alpha = 0.12f) else BorderGray, CircleShape)
                .size(34.dp)
                .padding(8.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isUnlocked) TextPrimary else TextSecondary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = description,
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

// ---------------- DIALOG OVERLAYS ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWordDialog(
    onDismiss: () -> Unit,
    onAddWord: (word: String, definition: String, pos: String, example: String, difficulty: String) -> Unit
) {
    var word by remember { mutableStateOf("") }
    var partOfSpeech by remember { mutableStateOf("Noun") }
    var difficulty by remember { mutableStateOf("Medium") }
    var definition by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }

    var hasError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(1.dp, BorderGray),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Add Custom Word",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )

                // Validation prompt
                if (hasError) {
                    Text(
                        text = "Roster fields cannot remain empty. Match terms fully!",
                        color = ErrorRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Word term
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Vocabulary Word", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = word,
                        onValueChange = { word = it },
                        singleLine = true,
                        placeholder = { Text("e.g. Acme", color = TextSecondary, fontSize = 14.sp) },
                        modifier = Modifier.fillMaxWidth().testTag("add_word_input_word"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldGreen,
                            unfocusedBorderColor = BorderGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }

                // Part of Speech Horizontal row selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Part of Speech", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Noun", "Verb", "Adjective", "Adverb").forEach { pos ->
                            val isSelected = partOfSpeech == pos
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) EmeraldGreen.copy(alpha = 0.2f) else DarkBackground)
                                    .border(1.dp, if (isSelected) EmeraldGreen else BorderGray, RoundedCornerShape(8.dp))
                                    .clickable { partOfSpeech = pos }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(pos, fontSize = 12.sp, color = if (isSelected) EmeraldGreen else TextSecondary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Difficulty selectors
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Cognitive Level", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Easy", "Medium", "Hard").forEach { diff ->
                            val isSelected = difficulty == diff
                            val activeColor = when (diff) {
                                "Easy" -> EmeraldGreen
                                "Medium" -> TealAccent
                                "Hard" -> ErrorRed
                                else -> TextPrimary
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) activeColor.copy(alpha = 0.2f) else DarkBackground)
                                    .border(1.dp, if (isSelected) activeColor else BorderGray, RoundedCornerShape(8.dp))
                                    .clickable { difficulty = diff }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(diff, fontSize = 12.sp, color = if (isSelected) activeColor else TextSecondary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Definition input
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Definition", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = definition,
                        onValueChange = { definition = it },
                        placeholder = { Text("What does this vocabulary word mean?", color = TextSecondary, fontSize = 14.sp) },
                        modifier = Modifier.fillMaxWidth().testTag("add_word_input_definition"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldGreen,
                            unfocusedBorderColor = BorderGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }

                // Context sentence input
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Example Sentence", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = example,
                        onValueChange = { example = it },
                        placeholder = { Text("Provide a contextual example sentence.", color = TextSecondary, fontSize = 14.sp) },
                        modifier = Modifier.fillMaxWidth().testTag("add_word_input_example"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldGreen,
                            unfocusedBorderColor = BorderGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Submit Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = BorderGray),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("CANCEL", fontWeight = FontWeight.Bold, color = TextPrimary)
                    }

                    Button(
                        onClick = {
                            if (word.isBlank() || definition.isBlank() || example.isBlank()) {
                                hasError = true
                            } else {
                                onAddWord(word, definition, partOfSpeech, example, difficulty)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_word_submit_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("ADD WORD", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
