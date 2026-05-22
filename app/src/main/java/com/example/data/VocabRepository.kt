package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class VocabRepository(
    private val wordDao: WordDao,
    private val userStatsDao: UserStatsDao
) {
    val allWords: Flow<List<WordEntity>> = wordDao.getAllWords()
    val userStats: Flow<UserStatsEntity?> = userStatsDao.getUserStats()

    suspend fun getInitialUserStats(): UserStatsEntity {
        var stats = userStatsDao.getUserStatsSync()
        if (stats == null) {
            stats = UserStatsEntity()
            userStatsDao.insertOrUpdateUserStats(stats)
        }
        return stats
    }

    suspend fun addWord(word: WordEntity): Long {
        val result = wordDao.insertWord(word)
        // Award 15 XP for adding a word to expand the database
        awardXp(15)
        return result
    }

    suspend fun addWords(words: List<WordEntity>) {
        wordDao.insertWords(words)
    }

    suspend fun updateWord(word: WordEntity) {
        wordDao.updateWord(word)
    }

    suspend fun deleteWord(id: Int) {
        wordDao.deleteWordById(id)
    }

    suspend fun toggleWordLearned(id: Int, isLearned: Boolean) {
        wordDao.updateWordLearnedState(id, isLearned)
        if (isLearned) {
            // Reward 25 XP for fully learning a vocabulary word
            awardXp(25)
        }
    }

    suspend fun incrementWordReview(id: Int) {
        wordDao.incrementReviewCount(id)
        // Reward 5 XP for reviewing a word
        awardXp(5)
    }

    suspend fun awardXp(xpAmount: Int) {
        val stats = userStatsDao.getUserStatsSync() ?: UserStatsEntity()
        val now = System.currentTimeMillis()
        
        val currentEpochDay = now / (1000 * 60 * 60 * 24)
        val lastEpochDay = stats.lastActivityTimestamp / (1000 * 60 * 60 * 24)

        var newStreak = stats.currentStreak
        var newHighest = stats.highestStreak
        var newDailyXp = stats.dailyXpProgress

        if (stats.lastActivityTimestamp == 0L) {
            // First time ever getting XP
            newStreak = 1
            newHighest = maxOf(newHighest, 1)
            newDailyXp = xpAmount
        } else if (currentEpochDay > lastEpochDay) {
            // New day!
            if (currentEpochDay == lastEpochDay + 1) {
                // Streak continued consecutively
                newStreak += 1
                newHighest = maxOf(newHighest, newStreak)
            } else {
                // Days missed - reset streak back to 1
                newStreak = 1
            }
            // Daily XP resets and accumulates today's first award
            newDailyXp = xpAmount
        } else {
            // Same day activity - add XP to daily contribution
            newDailyXp += xpAmount
        }

        val updatedStats = stats.copy(
            currentStreak = newStreak,
            highestStreak = newHighest,
            lastActivityTimestamp = now,
            totalXp = stats.totalXp + xpAmount,
            dailyXpProgress = newDailyXp,
            lastXpResetTimestamp = now
        )
        userStatsDao.insertOrUpdateUserStats(updatedStats)
    }

    // Direct manual reset of user stats for the user to start fresh
    suspend fun resetProgress() {
        val emptyStats = UserStatsEntity(
            currentStreak = 0,
            highestStreak = 0,
            lastActivityTimestamp = 0L,
            totalXp = 0,
            dailyXpProgress = 0,
            lastXpResetTimestamp = 0L
        )
        userStatsDao.insertOrUpdateUserStats(emptyStats)
    }

    // Pre-populates a collection of high-yield words if nothing is present
    suspend fun prePopulateIfEmpty(count: Int) {
        if (count == 0) {
            val highYieldWords = listOf(
                WordEntity(
                    word = "Ephemeral",
                    definition = "Lasting for a very short time; transient.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "The ephemeral beauty of cherry blossoms drawing crowds each spring.",
                    difficulty = "Medium"
                ),
                WordEntity(
                    word = "Meticulous",
                    definition = "Showing great attention to detail; extremely careful and precise.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "She was meticulous about her research, checking every reference twice.",
                    difficulty = "Easy"
                ),
                WordEntity(
                    word = "Capricious",
                    definition = "Given to sudden and unaccountable changes of mood or behavior; temperate.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "The capricious weather made planning an outdoor picnic impossible.",
                    difficulty = "Hard"
                ),
                WordEntity(
                    word = "Alacrity",
                    definition = "Brisk and cheerful readiness; eager promptness.",
                    partOfSpeech = "Noun",
                    exampleSentence = "He responded to the volunteer request with enthusiastic alacrity.",
                    difficulty = "Hard"
                ),
                WordEntity(
                    word = "Loquacious",
                    definition = "Tending to talk a great deal; talkative.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "Usually loquacious, she sat completely silent and thoughtful during the trial.",
                    difficulty = "Medium"
                ),
                WordEntity(
                    word = "Pragmatic",
                    definition = "Dealing with things sensibly and realistically based on practical considerations.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "Rather than chasing idealistic dreams, they took a pragmatic approach to the problem.",
                    difficulty = "Easy"
                ),
                WordEntity(
                    word = "Acrimonious",
                    definition = "Angry and bitter in nature, speech, or debate.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "The business partnership dissolved after a series of acrimonious arguments.",
                    difficulty = "Hard"
                ),
                WordEntity(
                    word = "Mellifluous",
                    definition = "Sweet or musical; pleasant and smooth to hear.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "Her mellifluous voice was perfect for late-night radio narration.",
                    difficulty = "Medium"
                ),
                WordEntity(
                    word = "Superfluous",
                    definition = "Unnecessary, especially through being more than enough; excessive.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "Avoid writing superfluous details that distract from your main essay thesis.",
                    difficulty = "Easy"
                ),
                WordEntity(
                    word = "Pernicious",
                    definition = "Having a harmful effect, especially in a gradual or subtle way.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "Fake news spreads rapidly, exerting a pernicious influence on democratic elections.",
                    difficulty = "Medium"
                ),
                WordEntity(
                    word = "Amnesty",
                    definition = "An official pardon for people who have been convicted of political offenses.",
                    partOfSpeech = "Noun",
                    exampleSentence = "The government granted amnesty to political prisoners after signing the peace treaty.",
                    difficulty = "Easy"
                ),
                WordEntity(
                    word = "Incorrigible",
                    definition = "Not able to be corrected, improved, or reformed.",
                    partOfSpeech = "Adjective",
                    exampleSentence = "Despite several warnings, the incorrigible puppy continued to chew up slippers.",
                    difficulty = "Hard"
                )
            )
            addWords(highYieldWords)
        }
    }
}
