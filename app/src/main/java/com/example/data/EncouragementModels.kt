package com.example.data

import androidx.annotation.Keep
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Locale
import kotlin.math.abs

/**
 * Moments in the KindBudget journey where a calm, shame-free encouragement message can appear.
 */
enum class EncouragementTrigger {
    DAILY_CHECK_IN,
    SPEND_LOGGED,
    BUDGET_ON_PACE,
    BUDGET_SHIFTED,
    SAVINGS_DEPOSIT,
    SAVINGS_MILESTONE,
    IMPULSE_PAUSED,
    IMPULSE_RESISTED,
    DEBT_PAYMENT,
    WELCOME_BACK,
    FRESH_START;

    companion object {
        fun fromRaw(raw: String): EncouragementTrigger =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: DAILY_CHECK_IN
    }
}

/**
 * Emotional pacing tone for an encouragement message so low-stimulation and high-stress moments
 * stay grounded and supportive.
 */
enum class EncouragementTone {
    GENTLE_REASSURANCE,
    QUIET_CELEBRATION,
    RESET_KINDNESS,
    GROUNDING_PAUSE;

    companion object {
        fun fromRaw(raw: String): EncouragementTone =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: GENTLE_REASSURANCE
    }
}

/**
 * Structured shame-free encouragement message model designed for neurodivergent-friendly,
 * zero-guilt financial feedback.
 */
@Keep
@IgnoreExtraProperties
data class EncouragementMessage(
    val id: String = "",
    val trigger: String = EncouragementTrigger.DAILY_CHECK_IN.name,
    val tone: String = EncouragementTone.GENTLE_REASSURANCE.name,
    val headline: String = "",
    val body: String = "",
    val lowStimFriendly: Boolean = true,
    val localeTag: String = "en"
) {
    @Exclude
    fun parsedTrigger(): EncouragementTrigger = EncouragementTrigger.fromRaw(trigger)

    @Exclude
    fun parsedTone(): EncouragementTone = EncouragementTone.fromRaw(tone)
}

/**
 * Curated catalog of shame-free encouragement messages across all core KindBudget flows,
 * supporting both English and Canadian French locales.
 */
object ShameFreeEncouragementCatalog {

    private data class LocalizedCopy(
        val id: String,
        val trigger: EncouragementTrigger,
        val tone: EncouragementTone,
        val headlineEn: String,
        val headlineFr: String,
        val bodyEn: String,
        val bodyFr: String,
        val lowStimFriendly: Boolean = true
    )

    private val entries: List<LocalizedCopy> = listOf(
        // Daily check-in / gentle affirmations
        LocalizedCopy(
            id = "daily_future_care",
            trigger = EncouragementTrigger.DAILY_CHECK_IN,
            tone = EncouragementTone.GENTLE_REASSURANCE,
            headlineEn = "Small Care Counts",
            headlineFr = "Chaque petit geste compte",
            bodyEn = "Even $5 tucked away today is a real act of care for Future You.",
            bodyFr = "Même 5 $ mis de côté aujourd’hui sont un vrai geste de soin pour votre futur vous."
        ),
        LocalizedCopy(
            id = "daily_imperfect_progress",
            trigger = EncouragementTrigger.DAILY_CHECK_IN,
            tone = EncouragementTone.GENTLE_REASSURANCE,
            headlineEn = "Progress Over Perfection",
            headlineFr = "Progrès avant perfection",
            bodyEn = "Slow, uneven progress is still real progress — your brain doesn't need perfection to succeed.",
            bodyFr = "Un progrès lent et irrégulier reste un vrai progrès — votre cerveau n’a pas besoin de perfection pour réussir."
        ),
        LocalizedCopy(
            id = "daily_softer_landing",
            trigger = EncouragementTrigger.DAILY_CHECK_IN,
            tone = EncouragementTone.GENTLE_REASSURANCE,
            headlineEn = "Softer Landing",
            headlineFr = "Un coussin plus doux",
            bodyEn = "Every micro-deposit builds a softer landing for days when energy is low.",
            bodyFr = "Chaque micro-dépôt adoucit les journées où l’énergie est basse."
        ),
        LocalizedCopy(
            id = "daily_one_small_step",
            trigger = EncouragementTrigger.DAILY_CHECK_IN,
            tone = EncouragementTone.GENTLE_REASSURANCE,
            headlineEn = "One Step Is Plenty",
            headlineFr = "Un petit pas suffit",
            bodyEn = "You don't have to save it all at once. One small step today is plenty.",
            bodyFr = "Vous n’avez pas à tout épargner d’un coup. Un petit pas aujourd’hui suffit."
        ),
        LocalizedCopy(
            id = "daily_noticing_win",
            trigger = EncouragementTrigger.DAILY_CHECK_IN,
            tone = EncouragementTone.QUIET_CELEBRATION,
            headlineEn = "Awareness Is a Win",
            headlineFr = "Remarquer est une victoire",
            bodyEn = "Pausing to notice what you've already saved counts as a win.",
            bodyFr = "Prendre une pause pour remarquer ce que vous avez déjà épargné compte comme une victoire."
        ),
        LocalizedCopy(
            id = "daily_valid_pace",
            trigger = EncouragementTrigger.DAILY_CHECK_IN,
            tone = EncouragementTone.GENTLE_REASSURANCE,
            headlineEn = "Your Pace Is Valid",
            headlineFr = "Votre rythme est valide",
            bodyEn = "Your pace is valid. Growing a cushion gently beats burning out every single time.",
            bodyFr = "Votre rythme est valide. Faire grandir un coussin doucement vaut toujours mieux que s’épuiser."
        ),

        // Spend logged
        LocalizedCopy(
            id = "spend_noticed",
            trigger = EncouragementTrigger.SPEND_LOGGED,
            tone = EncouragementTone.GENTLE_REASSURANCE,
            headlineEn = "Noticed With Kindness",
            headlineFr = "Noté avec bienveillance",
            bodyEn = "Logging an expense is just helpful information — never a grade.",
            bodyFr = "Noter une dépense est simplement une information utile — jamais une note."
        ),
        LocalizedCopy(
            id = "spend_clarity",
            trigger = EncouragementTrigger.SPEND_LOGGED,
            tone = EncouragementTone.QUIET_CELEBRATION,
            headlineEn = "Clarity Logged",
            headlineFr = "Clarté enregistrée",
            bodyEn = "Showing up to record real life keeps your plan honest and calm.",
            bodyFr = "Prendre un moment pour noter la réalité garde votre budget calme et juste."
        ),

        // Budget on pace
        LocalizedCopy(
            id = "budget_steady",
            trigger = EncouragementTrigger.BUDGET_ON_PACE,
            tone = EncouragementTone.QUIET_CELEBRATION,
            headlineEn = "Comfortably Paced",
            headlineFr = "Rythme confortable",
            bodyEn = "Your spending has comfortable breathing room right now — steady and calm.",
            bodyFr = "Vos dépenses laissent une belle marge de manœuvre en ce moment — calme et stable."
        ),
        LocalizedCopy(
            id = "budget_gentle_rhythm",
            trigger = EncouragementTrigger.BUDGET_ON_PACE,
            tone = EncouragementTone.GENTLE_REASSURANCE,
            headlineEn = "Calm Rhythm",
            headlineFr = "Rythme apaisé",
            bodyEn = "Your plan is working with you today. No need to overthink every dollar.",
            bodyFr = "Votre plan travaille avec vous aujourd’hui. Inutile de vous soucier de chaque dollar."
        ),

        // Budget shifted (over limit, zero shame)
        LocalizedCopy(
            id = "budget_shifted_rebalance",
            trigger = EncouragementTrigger.BUDGET_SHIFTED,
            tone = EncouragementTone.RESET_KINDNESS,
            headlineEn = "Plans Flex With Life",
            headlineFr = "Les plans s’adaptent",
            bodyEn = "This bucket shifted past its target — zero guilt. Real life changes, and you can rebalance anytime.",
            bodyFr = "Cette catégorie a dépassé son objectif — sans culpabilité. La vie évolue, et vous pouvez rééquilibrer à tout moment."
        ),
        LocalizedCopy(
            id = "budget_shifted_data_only",
            trigger = EncouragementTrigger.BUDGET_SHIFTED,
            tone = EncouragementTone.RESET_KINDNESS,
            headlineEn = "Helpful Signal",
            headlineFr = "Signal utile",
            bodyEn = "Going past a limit is just feedback for next time, never a personal failure.",
            bodyFr = "Dépasser une limite est simplement un repère pour la suite, jamais un échec."
        ),

        // Savings deposit
        LocalizedCopy(
            id = "savings_every_drop",
            trigger = EncouragementTrigger.SAVINGS_DEPOSIT,
            tone = EncouragementTone.QUIET_CELEBRATION,
            headlineEn = "Future You Thanks You",
            headlineFr = "Votre futur vous remercie",
            bodyEn = "Every drop fills the jar — thank you for looking out for Future You.",
            bodyFr = "Chaque goutte remplit la jarre — merci de veiller sur votre futur vous."
        ),
        LocalizedCopy(
            id = "savings_small_deposits",
            trigger = EncouragementTrigger.SAVINGS_DEPOSIT,
            tone = EncouragementTone.QUIET_CELEBRATION,
            headlineEn = "Quiet Momentum",
            headlineFr = "Élan tranquille",
            bodyEn = "Small, kind deposits add up faster than you think.",
            bodyFr = "Les petits dépôts gentils s’additionnent plus vite qu’on le pense."
        ),
        LocalizedCopy(
            id = "savings_steady_care",
            trigger = EncouragementTrigger.SAVINGS_DEPOSIT,
            tone = EncouragementTone.GENTLE_REASSURANCE,
            headlineEn = "Steady Care",
            headlineFr = "Soin constant",
            bodyEn = "No pressure, no perfection — just steady care in action.",
            bodyFr = "Sans pression ni perfection — seulement un soin constant en action."
        ),
        LocalizedCopy(
            id = "savings_own_pace",
            trigger = EncouragementTrigger.SAVINGS_DEPOSIT,
            tone = EncouragementTone.QUIET_CELEBRATION,
            headlineEn = "Calm Security",
            headlineFr = "Sécurité calme",
            bodyEn = "That deposit is proof you can build calm security at your own pace.",
            bodyFr = "Ce dépôt prouve que vous pouvez bâtir une sécurité calme à votre rythme."
        ),

        // Savings milestone
        LocalizedCopy(
            id = "savings_milestone_bloom",
            trigger = EncouragementTrigger.SAVINGS_MILESTONE,
            tone = EncouragementTone.QUIET_CELEBRATION,
            headlineEn = "Milestone Reached",
            headlineFr = "Palier atteint",
            bodyEn = "Take one slow breath and appreciate turning an intention into real, tangible progress.",
            bodyFr = "Prenez une respiration calme et appréciez cette intention devenue un progrès concret."
        ),

        // Impulse paused
        LocalizedCopy(
            id = "impulse_pause_win",
            trigger = EncouragementTrigger.IMPULSE_PAUSED,
            tone = EncouragementTone.GROUNDING_PAUSE,
            headlineEn = "Pause Is Power",
            headlineFr = "La pause est une force",
            bodyEn = "Pausing doesn't mean saying no forever — it simply gives your calm brain room to choose.",
            bodyFr = "Faire une pause ne veut pas dire non pour toujours — cela laisse simplement place au choix calme."
        ),

        // Impulse resisted
        LocalizedCopy(
            id = "impulse_resisted_win",
            trigger = EncouragementTrigger.IMPULSE_RESISTED,
            tone = EncouragementTone.QUIET_CELEBRATION,
            headlineEn = "Cushion Protected",
            headlineFr = "Coussin protégé",
            bodyEn = "You checked in with yourself and chose what mattered most today. That's real self-trust.",
            bodyFr = "Vous avez pris le temps d’écouter ce qui compte le plus aujourd’hui. C’est une vraie confiance en soi."
        ),

        // Debt payment
        LocalizedCopy(
            id = "debt_steady_step",
            trigger = EncouragementTrigger.DEBT_PAYMENT,
            tone = EncouragementTone.QUIET_CELEBRATION,
            headlineEn = "Weight Lifted",
            headlineFr = "Un poids en moins",
            bodyEn = "Every payment chips away at tomorrow's stress. Steady steps count more than speed.",
            bodyFr = "Chaque paiement allège le stress de demain. La constance compte plus que la vitesse."
        ),

        // Welcome back after a gap
        LocalizedCopy(
            id = "welcome_back_kind",
            trigger = EncouragementTrigger.WELCOME_BACK,
            tone = EncouragementTone.RESET_KINDNESS,
            headlineEn = "Glad You're Here",
            headlineFr = "Heureux de vous revoir",
            bodyEn = "Missed days never erase your progress. Picking up right here is the only step that matters.",
            bodyFr = "Les jours manqués n’effacent jamais vos progrès. Reprendre ici est le seul pas qui compte."
        ),

        // Fresh Start reset
        LocalizedCopy(
            id = "fresh_start_clean_slate",
            trigger = EncouragementTrigger.FRESH_START,
            tone = EncouragementTone.RESET_KINDNESS,
            headlineEn = "Clean Calm Slate",
            headlineFr = "Nouveau départ serein",
            bodyEn = "Starting fresh is a smart tool, not giving up. Today's plan begins with kindness.",
            bodyFr = "Repartir à neuf est un outil intelligent, pas un abandon. Votre plan commence avec douceur."
        )
    )

    private fun LocalizedCopy.toMessage(locale: Locale): EncouragementMessage {
        val isFrench = locale.language.equals("fr", ignoreCase = true)
        return EncouragementMessage(
            id = id,
            trigger = trigger.name,
            tone = tone.name,
            headline = if (isFrench) headlineFr else headlineEn,
            body = if (isFrench) bodyFr else bodyEn,
            lowStimFriendly = lowStimFriendly,
            localeTag = if (isFrench) "fr-CA" else "en"
        )
    }

    fun all(locale: Locale = Locale.getDefault()): List<EncouragementMessage> =
        entries.map { it.toMessage(locale) }

    fun forTrigger(
        trigger: EncouragementTrigger,
        locale: Locale = Locale.getDefault()
    ): List<EncouragementMessage> =
        entries.filter { it.trigger == trigger }.map { it.toMessage(locale) }

    fun pick(
        trigger: EncouragementTrigger,
        seed: Int = 0,
        lowStimOnly: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): EncouragementMessage {
        val candidates = forTrigger(trigger, locale).let { list ->
            if (lowStimOnly) list.filter { it.lowStimFriendly }.ifEmpty { list } else list
        }.ifEmpty { all(locale) }
        val index = if (seed == Int.MIN_VALUE) 0 else abs(seed) % candidates.size
        return candidates[index]
    }

    fun forBudgetState(
        spentCents: Long,
        limitCents: Long,
        seed: Int = 0,
        locale: Locale = Locale.getDefault()
    ): EncouragementMessage {
        val trigger = if (limitCents > 0L && spentCents > limitCents) {
            EncouragementTrigger.BUDGET_SHIFTED
        } else {
            EncouragementTrigger.BUDGET_ON_PACE
        }
        return pick(trigger = trigger, seed = seed, locale = locale)
    }

    fun forSavingsProgress(
        goal: SavingsGoal,
        seed: Int = 0,
        locale: Locale = Locale.getDefault()
    ): EncouragementMessage {
        val trigger = if (goal.progressPercentInt() >= 25) {
            EncouragementTrigger.SAVINGS_MILESTONE
        } else {
            EncouragementTrigger.SAVINGS_DEPOSIT
        }
        return pick(trigger = trigger, seed = seed, locale = locale)
    }
}
