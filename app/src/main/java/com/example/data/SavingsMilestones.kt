package com.example.data

import com.example.finance.BudgetMoney
import java.util.Locale
import kotlin.math.floor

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

    private fun text(en: String, fr: String): String =
        if (Locale.getDefault().language == "fr") fr else en

    val all: List<SavingsMicroMilestone> = listOf(
        SavingsMicroMilestone(
            percent = 5,
            title = text("First Seed", "Première graine"),
            badgeLabel = "5%",
            isMajor = false,
            bonusTokens = 15L,
            affirmation = text("Starting is often the hardest step. You just broke the seal — Future You is already grateful.", "Commencer est souvent l’étape la plus difficile. Vous venez d’ouvrir la voie — votre futur vous est déjà reconnaissant."),
            previewPrompt = text("Tuck away your first 5% to plant the seed.", "Mettez de côté vos premiers 5 % pour planter la graine.")
        ),
        SavingsMicroMilestone(
            percent = 15,
            title = text("Tiny Roots", "Petites racines"),
            badgeLabel = "15%",
            isMajor = false,
            bonusTokens = 15L,
            affirmation = text("Look at those roots taking hold. Gentle, imperfect steps quietly build real peace of mind.", "Voyez ces racines s’installer. Des pas doux et imparfaits construisent tranquillement une vraie paix d’esprit."),
            previewPrompt = text("Reach 15% to anchor your savings momentum.", "Atteignez 15 % pour ancrer votre élan d’épargne.")
        ),
        SavingsMicroMilestone(
            percent = 25,
            title = text("First Sprout", "Première pousse"),
            badgeLabel = "25%",
            isMajor = true,
            bonusTokens = 50L,
            affirmation = text("A full quarter of the way there! Your kindness and follow-through matter far more than perfection.", "Déjà le quart du chemin! Votre gentillesse et votre constance comptent bien plus que la perfection."),
            previewPrompt = text("Cross 25% for a +50 Spark Token major bloom.", "Passez 25 % pour une floraison majeure de +50 jetons.")
        ),
        SavingsMicroMilestone(
            percent = 40,
            title = text("Steady Stem", "Tige stable"),
            badgeLabel = "40%",
            isMajor = false,
            bonusTokens = 20L,
            affirmation = text("You're building real momentum now. Every small deposit is a quiet vote of trust in yourself.", "Vous créez une vraie dynamique. Chaque petit dépôt est un vote tranquille de confiance en vous."),
            previewPrompt = text("Reach 40% to keep the middle stretch bright.", "Atteignez 40 % pour garder le milieu du parcours lumineux.")
        ),
        SavingsMicroMilestone(
            percent = 50,
            title = text("Halfway Bloom", "Floraison à mi-chemin"),
            badgeLabel = "50%",
            isMajor = true,
            bonusTokens = 50L,
            affirmation = text("Halfway there! Pause for one slow breath and appreciate turning an idea into real progress.", "À mi-chemin! Prenez une grande respiration et appréciez cette idée devenue un vrai progrès."),
            previewPrompt = text("Hit the 50% halfway mark for +50 Spark Tokens.", "Atteignez 50 % pour gagner +50 jetons.")
        ),
        SavingsMicroMilestone(
            percent = 75,
            title = text("Golden Canopy", "Canopée dorée"),
            badgeLabel = "75%",
            isMajor = true,
            bonusTokens = 50L,
            affirmation = text("Three-quarters full! You've already done the heavy lifting — the finish line is glowing ahead.", "Aux trois quarts rempli! Vous avez déjà fait le plus difficile — la ligne d’arrivée s’illumine."),
            previewPrompt = text("Reach 75% to light up the golden canopy.", "Atteignez 75 % pour illuminer la canopée dorée.")
        ),
        SavingsMicroMilestone(
            percent = 90,
            title = text("Almost Home", "Presque arrivé"),
            badgeLabel = "90%",
            isMajor = false,
            bonusTokens = 25L,
            affirmation = text("Just one tiny stretch left! No rush, no pressure — look how beautifully you cared for Future You.", "Il ne reste qu’un petit bout! Sans précipitation ni pression — voyez comme vous avez bien pris soin de votre futur vous."),
            previewPrompt = text("Cross 90% for your final-stretch cheer.", "Passez 90 % pour recevoir vos encouragements finaux.")
        ),
        SavingsMicroMilestone(
            percent = 100,
            title = text("Full Harvest", "Pleine récolte"),
            badgeLabel = "100%",
            isMajor = true,
            bonusTokens = 100L,
            affirmation = text("100% complete! You stayed gentle, kept coming back, and grew this jar all the way to full bloom.", "100 % complété! Vous êtes resté doux, vous êtes revenu, et cette jarre a grandi jusqu’en pleine floraison."),
            previewPrompt = text("Complete 100% for a +100 Spark Token celebration!", "Complétez 100 % pour une célébration de +100 jetons!")
        )
    )

    val dailyGentleAffirmations: List<String>
        get() = ShameFreeEncouragementCatalog.forTrigger(EncouragementTrigger.DAILY_CHECK_IN).map { it.body }

    fun depositAffirmationFor(seed: Int): String =
        ShameFreeEncouragementCatalog.pick(EncouragementTrigger.SAVINGS_DEPOSIT, seed = seed).body

    private fun fractionToPercentInt(progressFraction: Float): Int {
        if (!progressFraction.isFinite() || progressFraction <= 0f) return 0
        return floor(progressFraction.coerceIn(0f, 1f).toDouble() * 100.0 + 1e-6)
            .toInt()
            .coerceIn(0, 100)
    }

    fun highestReached(progressFraction: Float): SavingsMicroMilestone? {
        val pct = fractionToPercentInt(progressFraction)
        return all.lastOrNull { pct >= it.percent }
    }

    fun nextUpcoming(progressFraction: Float): SavingsMicroMilestone? {
        val pct = fractionToPercentInt(progressFraction)
        return all.firstOrNull { pct < it.percent }
    }

    fun reachedCount(progressFraction: Float): Int {
        val pct = fractionToPercentInt(progressFraction)
        return all.count { pct >= it.percent }
    }

    /**
     * Returns the highest micro-milestone newly crossed between [previousFraction] and [newFraction],
     * or null if no micro-milestone boundary was crossed.
     */
    fun newlyCrossed(previousFraction: Float, newFraction: Float): SavingsMicroMilestone? {
        val oldPct = fractionToPercentInt(previousFraction)
        val newPct = fractionToPercentInt(newFraction)
        if (newPct <= oldPct) return null
        return all.lastOrNull { it.percent in (oldPct + 1)..newPct }
    }

    /**
     * Returns the clean whole-dollar (rounded up) amount needed to reach [milestone] for [goal],
     * calculated in exact integer cents to avoid floating-point rounding drift.
     */
    fun amountNeededFor(goal: SavingsGoal, milestone: SavingsMicroMilestone): Double {
        if (goal.targetAmount <= 0.0 || !goal.targetAmount.isFinite()) return 0.0
        val targetCents = BudgetMoney.cents(goal.targetAmount)
        val currentCents = if (goal.currentAmount.isFinite() && goal.currentAmount > 0.0) {
            BudgetMoney.cents(goal.currentAmount)
        } else 0L
        val milestoneTargetCents = (targetCents * milestone.percent.toLong() + 99L) / 100L
        val diffCents = (milestoneTargetCents - currentCents).coerceAtLeast(0L)
        if (diffCents <= 0L) return 0.0
        val wholeDollars = ((diffCents + 99L) / 100L).coerceAtLeast(1L)
        return wholeDollars.toDouble()
    }
}
