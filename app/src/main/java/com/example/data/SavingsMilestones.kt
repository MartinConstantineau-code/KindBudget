package com.example.data

import kotlin.math.ceil

/**
 * Finely spaced micro-milestones tailored for ADHD and neurodivergent brains,
 * offering frequent visual wins and warm, shame-free affirmations along every savings jar.
 */
data class SavingsMicroMilestone(
    val percent: Int,
    val title: String,
    val badgeLabel: String,
    val isMajor: Boolean,
    val bonusTokens: Long,
    val affirmation: String,
    val previewPrompt: String
)

object SavingsMilestones {

    val all: List<SavingsMicroMilestone> = listOf(
        SavingsMicroMilestone(
            percent = 5,
            title = "First Seed",
            badgeLabel = "5%",
            isMajor = false,
            bonusTokens = 15L,
            affirmation = "Starting is often the hardest step. You just broke the seal — Future You is already grateful.",
            previewPrompt = "Tuck away your first 5% to plant the seed."
        ),
        SavingsMicroMilestone(
            percent = 15,
            title = "Tiny Roots",
            badgeLabel = "15%",
            isMajor = false,
            bonusTokens = 15L,
            affirmation = "Look at those roots taking hold. Gentle, imperfect steps quietly build real peace of mind.",
            previewPrompt = "Reach 15% to anchor your savings momentum."
        ),
        SavingsMicroMilestone(
            percent = 25,
            title = "First Sprout",
            badgeLabel = "25%",
            isMajor = true,
            bonusTokens = 50L,
            affirmation = "A full quarter of the way there! Your kindness and follow-through matter far more than perfection.",
            previewPrompt = "Cross 25% for a +50 Spark Token major bloom."
        ),
        SavingsMicroMilestone(
            percent = 40,
            title = "Steady Stem",
            badgeLabel = "40%",
            isMajor = false,
            bonusTokens = 20L,
            affirmation = "You're building real momentum now. Every small deposit is a quiet vote of trust in yourself.",
            previewPrompt = "Reach 40% to keep the middle stretch bright."
        ),
        SavingsMicroMilestone(
            percent = 50,
            title = "Halfway Bloom",
            badgeLabel = "50%",
            isMajor = true,
            bonusTokens = 50L,
            affirmation = "Halfway there! Pause for one slow breath and appreciate turning an idea into real progress.",
            previewPrompt = "Hit the 50% halfway mark for +50 Spark Tokens."
        ),
        SavingsMicroMilestone(
            percent = 75,
            title = "Golden Canopy",
            badgeLabel = "75%",
            isMajor = true,
            bonusTokens = 50L,
            affirmation = "Three-quarters full! You've already done the heavy lifting — the finish line is glowing ahead.",
            previewPrompt = "Reach 75% to light up the golden canopy."
        ),
        SavingsMicroMilestone(
            percent = 90,
            title = "Almost Home",
            badgeLabel = "90%",
            isMajor = false,
            bonusTokens = 25L,
            affirmation = "Just one tiny stretch left! No rush, no pressure — look how beautifully you cared for Future You.",
            previewPrompt = "Cross 90% for your final-stretch cheer."
        ),
        SavingsMicroMilestone(
            percent = 100,
            title = "Full Harvest",
            badgeLabel = "100%",
            isMajor = true,
            bonusTokens = 100L,
            affirmation = "100% complete! You stayed gentle, kept coming back, and grew this jar all the way to full bloom.",
            previewPrompt = "Complete 100% for a +100 Spark Token celebration!"
        )
    )

    val dailyGentleAffirmations: List<String> = listOf(
        "Even $5 tucked away today is a real act of care for Future You.",
        "Slow, uneven progress is still real progress — your brain doesn't need perfection to succeed.",
        "Every micro-deposit builds a softer landing for days when energy is low.",
        "You don't have to save it all at once. One small step today is plenty.",
        "Pausing to notice what you've already saved counts as a win.",
        "Your pace is valid. Growing a cushion gently beats burning out every single time."
    )

    private val depositAffirmations: List<String> = listOf(
        "Every drop fills the jar — thank you for looking out for Future You.",
        "Small, kind deposits add up faster than you think.",
        "No pressure, no perfection — just steady care in action.",
        "That deposit is proof you can build calm security at your own pace."
    )

    fun depositAffirmationFor(seed: Int): String =
        depositAffirmations[kotlin.math.abs(seed) % depositAffirmations.size]

    fun highestReached(progressFraction: Float): SavingsMicroMilestone? {
        val pct = (progressFraction.coerceIn(0f, 1f) * 100f).toInt()
        return all.lastOrNull { pct >= it.percent }
    }

    fun nextUpcoming(progressFraction: Float): SavingsMicroMilestone? {
        val pct = (progressFraction.coerceIn(0f, 1f) * 100f).toInt()
        return all.firstOrNull { pct < it.percent }
    }

    fun reachedCount(progressFraction: Float): Int {
        val pct = (progressFraction.coerceIn(0f, 1f) * 100f).toInt()
        return all.count { pct >= it.percent }
    }

    /**
     * Returns the highest micro-milestone newly crossed between [previousFraction] and [newFraction],
     * or null if no micro-milestone boundary was crossed.
     */
    fun newlyCrossed(previousFraction: Float, newFraction: Float): SavingsMicroMilestone? {
        val oldPct = (previousFraction.coerceIn(0f, 1f) * 100f).toInt()
        val newPct = (newFraction.coerceIn(0f, 1f) * 100f).toInt()
        if (newPct <= oldPct) return null
        return all.lastOrNull { it.percent in (oldPct + 1)..newPct }
    }

    /**
     * Returns the clean whole-dollar (rounded up) amount needed to reach [milestone] for [goal].
     */
    fun amountNeededFor(goal: SavingsGoal, milestone: SavingsMicroMilestone): Double {
        if (goal.targetAmount <= 0.0) return 0.0
        val milestoneTarget = goal.targetAmount * (milestone.percent / 100.0)
        val rawDiff = (milestoneTarget - goal.currentAmount).coerceAtLeast(0.0)
        return if (rawDiff <= 0.0) 0.0 else ceil(rawDiff).coerceAtLeast(1.0)
    }
}
