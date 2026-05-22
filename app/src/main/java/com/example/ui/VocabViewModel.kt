package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.UserStatsEntity
import com.example.data.VocabRepository
import com.example.data.WordEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuizQuestion(
    val targetWord: WordEntity,
    val prompt: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val isWordQuestion: Boolean // true if prompt is the word, false if prompt is definition
)

sealed interface QuizState {
    object Idle : QuizState
    data class Active(
        val questions: List<QuizQuestion>,
        val currentIndex: Int,
        val selectedIndex: Int? = null,
        val isAnswered: Boolean = false,
        val correctCount: Int = 0,
        val earnedXp: Int = 0
    ) : QuizState
    data class Finished(
        val correctCount: Int,
        val totalQuestions: Int,
        val earnedXp: Int
    ) : QuizState
}

class VocabViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: VocabRepository

    val allWords: StateFlow<List<WordEntity>>
    val userStats: StateFlow<UserStatsEntity?>

    private val _quizState = MutableStateFlow<QuizState>(QuizState.Idle)
    val quizState: StateFlow<QuizState> = _quizState.asStateFlow()

    // Filter and search state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDifficulty = MutableStateFlow<String?>(null) // "Easy", "Medium", "Hard" or null (All)
    val selectedDifficulty: StateFlow<String?> = _selectedDifficulty.asStateFlow()

    init {
        val db = AppDatabase.getDatabase(application)
        repository = VocabRepository(db.wordDao(), db.userStatsDao())

        allWords = repository.allWords.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        userStats = repository.userStats.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

        // Prepopulate database if empty on launch
        viewModelScope.launch {
            repository.getInitialUserStats()
            try {
                // Wait for the first list emission
                val list = repository.allWords.first()
                if (list.isEmpty()) {
                    repository.prePopulateIfEmpty(0)
                }
            } catch (e: Exception) {
                // Fail-safe manual prepopulation triggers
                repository.prePopulateIfEmpty(0)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateDifficultyFilter(difficulty: String?) {
        _selectedDifficulty.value = difficulty
    }

    fun addCustomWord(word: String, definition: String, partOfSpeech: String, example: String, difficulty: String) {
        viewModelScope.launch {
            val entity = WordEntity(
                word = word.trim().capitalize(),
                definition = definition.trim(),
                partOfSpeech = partOfSpeech,
                exampleSentence = example.trim(),
                difficulty = difficulty
            )
            repository.addWord(entity)
        }
    }

    fun deleteWord(wordId: Int) {
        viewModelScope.launch {
            repository.deleteWord(wordId)
        }
    }

    fun toggleWordLearned(wordId: Int, isLearned: Boolean) {
        viewModelScope.launch {
            repository.toggleWordLearned(wordId, isLearned)
        }
    }

    fun reviewWordDirectly(wordId: Int) {
        viewModelScope.launch {
            repository.incrementWordReview(wordId)
        }
    }

    fun resetStatsAndProgress() {
        viewModelScope.launch {
            repository.resetProgress()
        }
    }

    // --- Dynamic Gamified Quiz Mechanics ---

    fun startQuiz() {
        val wordsList = allWords.value
        if (wordsList.size < 4) {
            // Unlikely due to 12 pre-populated words, but safeguard
            return
        }

        viewModelScope.launch {
            val generatedQuestions = mutableListOf<QuizQuestion>()
            val quizLength = minOf(5, wordsList.size)
            
            // Draw random unique words to build quiz
            val targetWords = wordsList.shuffled().take(quizLength)

            for (targetWord in targetWords) {
                // Dynamic choice styles: alternating Word-to-definition and Definition-to-word
                val isWordQuestion = (0..1).random() == 0
                val answersPool = wordsList.filter { it.id != targetWord.id }.shuffled()
                
                if (isWordQuestion) {
                    // Question: "What is the definition of Acme?"
                    val correctOption = targetWord.definition
                    val incorrectOptions = answersPool.take(3).map { it.definition }
                    val finalOptions = (incorrectOptions + correctOption).shuffled()
                    val correctIndex = finalOptions.indexOf(correctOption)

                    generatedQuestions.add(
                        QuizQuestion(
                            targetWord = targetWord,
                            prompt = targetWord.word,
                            options = finalOptions,
                            correctAnswerIndex = correctIndex,
                            isWordQuestion = true
                        )
                    )
                } else {
                    // Question: "Which word means: Lasting for a short time?"
                    val correctOption = targetWord.word
                    val incorrectOptions = answersPool.take(3).map { it.word }
                    val finalOptions = (incorrectOptions + correctOption).shuffled()
                    val correctIndex = finalOptions.indexOf(correctOption)

                    generatedQuestions.add(
                        QuizQuestion(
                            targetWord = targetWord,
                            prompt = targetWord.definition,
                            options = finalOptions,
                            correctAnswerIndex = correctIndex,
                            isWordQuestion = false
                        )
                    )
                }
            }

            _quizState.value = QuizState.Active(
                questions = generatedQuestions,
                currentIndex = 0,
                selectedIndex = null,
                isAnswered = false,
                correctCount = 0,
                earnedXp = 0
            )
        }
    }

    fun selectQuizOption(optionIndex: Int) {
        val current = _quizState.value as? QuizState.Active ?: return
        if (current.isAnswered) return // already answered this question

        val question = current.questions[current.currentIndex]
        val isCorrect = optionIndex == question.correctAnswerIndex
        val xpReward = if (isCorrect) 10 else 0 // +10 XP per correct match

        val updatedCorrectCount = if (isCorrect) current.correctCount + 1 else current.correctCount
        val updatedEarnedXp = current.earnedXp + xpReward

        _quizState.value = current.copy(
            selectedIndex = optionIndex,
            isAnswered = true,
            correctCount = updatedCorrectCount,
            earnedXp = updatedEarnedXp
        )

        // If correct, record review increments and award XP
        viewModelScope.launch {
            if (isCorrect) {
                repository.incrementWordReview(question.targetWord.id)
            } else {
                // Smaller touch of +2 XP for attempting a quiz question
                repository.awardXp(2)
            }
        }
    }

    fun nextQuizQuestion() {
        val current = _quizState.value as? QuizState.Active ?: return
        if (!current.isAnswered) return // must submit an answer first

        val nextIndex = current.currentIndex + 1
        if (nextIndex < current.questions.size) {
            _quizState.value = current.copy(
                currentIndex = nextIndex,
                selectedIndex = null,
                isAnswered = false
            )
        } else {
            // End of quiz - award completion bonus if they got everything right!
            val perfectBonus = if (current.correctCount == current.questions.size) 25 else 0
            val totalFinalXpEarned = current.earnedXp + perfectBonus

            viewModelScope.launch {
                if (perfectBonus > 0) {
                    repository.awardXp(perfectBonus)
                }
            }

            _quizState.value = QuizState.Finished(
                correctCount = current.correctCount,
                totalQuestions = current.questions.size,
                earnedXp = totalFinalXpEarned
            )
        }
    }

    fun finishAndExitQuiz() {
        _quizState.value = QuizState.Idle
    }
}
