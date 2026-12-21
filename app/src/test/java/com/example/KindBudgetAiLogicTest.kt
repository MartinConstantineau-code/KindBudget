package com.example

import com.example.ai.AdhdPatternDetector
import com.example.ai.AdhdPatternKind
import com.example.ai.AdhdTaxRadarEngine
import com.example.ai.CoachChatTurn
import com.example.ai.KindBudgetAiService
import com.example.ai.RadarKind
import com.example.ai.SmartDropApplySummary
import com.example.ai.SmartDropBillDraft
import com.example.ai.SmartDropBucketDraft
import com.example.ai.SmartDropDebtDraft
import com.example.ai.SmartDropExpenseDraft
import com.example.ai.SmartDropIncomeDraft
import com.example.ai.SmartDropPlan
import com.example.ai.SmartDropSavingsDraft
import com.example.coach.ScreenGlanceSnapshot
import com.example.coach.ScreenGlanceStateHolder
import com.example.data.BudgetCategory
import com.example.data.CoachActionType
import com.example.data.DebtItem
import com.example.data.DebtStrategy
import com.example.data.ImpulseItem
import com.example.data.MoodTag
import com.example.data.SavingsGoal
import com.example.data.SpendTransaction
import com.example.data.SubscriptionReminder
import com.example.data.TransactionEntryType
import com.example.data.UserProfile
import com.example.data.currentCalendarMonthKey
import com.example.ui.KindBudgetUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class KindBudgetAiLogicTest {

    private fun millisFor(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // ---- AdhdPatternDetector ----

    @Test
    fun adhdPatternDetector_ignoresEmptyAndNonExpenseTransactions() {
        assertTrue(AdhdPatternDetector.analyze(emptyList()).isEmpty())

        val nonExpenses = listOf(
            SpendTransaction(
                id = "inc1", title = "Freelance", amount = 500.0,
                entryType = TransactionEntryType.INCOME.name,
                occurredAtMillis = millisFor(2026, Calendar.MAY, 2, 23, 0)
            ),
            SpendTransaction(
                id = "ref1", title = "Amazon Return", amount = 10.0,
                entryType = TransactionEntryType.REFUND.name,
                occurredAtMillis = millisFor(2026, Calendar.MAY, 2, 23, 30)
            )
        )
        assertTrue(AdhdPatternDetector.analyze(nonExpenses, taxAwareEnabled = true).isEmpty())
    }

    @Test
    fun adhdPatternDetector_exactlyFifteenDollarsIsNotAnUnderFifteenDrip() {
        val txs = listOf(
            SpendTransaction(id = "1", title = "Bookshop", amount = 15.0, occurredAtMillis = millisFor(2026, Calendar.MAY, 4, 10, 0)),
            SpendTransaction(id = "2", title = "Bakery", amount = 6.0, occurredAtMillis = millisFor(2026, Calendar.MAY, 4, 11, 0)),
            SpendTransaction(id = "3", title = "Tea Shop", amount = 5.0, occurredAtMillis = millisFor(2026, Calendar.MAY, 4, 12, 0))
        )

        assertFalse(AdhdPatternDetector.analyze(txs).any { it.kind == AdhdPatternKind.DOPAMINE_DRIPS })
    }

    @Test
    fun adhdPatternDetector_surfacesLateNightDripsWeekendDriftFrequentSpotAndCapsAtFour() {
        // 2026-05-01 is Friday (weekday), 2026-05-02 is Saturday (weekend), 2026-05-03 is Sunday (weekend)
        val txs = listOf(
            // Late-night impulse spend (11:30 PM Friday) + deductible
            SpendTransaction(
                id = "1", title = "Late Ramen", amount = 12.0,
                moodTag = MoodTag.IMPULSE.name,
                isTaxDeductible = true,
                occurredAtMillis = millisFor(2026, Calendar.MAY, 1, 23, 30)
            ),
            // Two more small dopamine drips under $15 on weekday (average weekday total = $12 + $6 + $5 = $23)
            SpendTransaction(
                id = "2", title = "Corner Coffee", amount = 6.0,
                moodTag = MoodTag.TREAT.name,
                occurredAtMillis = millisFor(2026, Calendar.MAY, 1, 10, 0)
            ),
            SpendTransaction(
                id = "3", title = "Corner Coffee", amount = 5.0,
                moodTag = MoodTag.TREAT.name,
                occurredAtMillis = millisFor(2026, Calendar.MAY, 1, 14, 0)
            ),
            // Big Saturday spend ($80 -> avg weekend $80 > 1.25 * $23 and >= $20)
            SpendTransaction(
                id = "4", title = "Weekend Market", amount = 80.0,
                moodTag = MoodTag.PLANNED.name,
                occurredAtMillis = millisFor(2026, Calendar.MAY, 2, 13, 0)
            )
        )

        val patterns = AdhdPatternDetector.analyze(txs, taxAwareEnabled = true)
        // All 5 rules trigger, but detector intentionally caps at 4 to keep ADHD cognitive load low
        assertEquals(4, patterns.size)
        assertEquals(
            listOf(
                AdhdPatternKind.LATE_NIGHT,
                AdhdPatternKind.DOPAMINE_DRIPS,
                AdhdPatternKind.WEEKEND_DRIFT,
                AdhdPatternKind.RECURRING_DRAIN
            ),
            patterns.map { it.kind }
        )
        assertTrue(patterns.first().gentleInsight.contains("treats or impulses"))
        assertTrue(patterns[3].headlineMetric.contains("Corner Coffee"))
    }

    @Test
    fun adhdPatternDetector_surfacesTaxReadyWhenUnderFourPatternsAndTaxAwareEnabled() {
        val txs = listOf(
            SpendTransaction(
                id = "1", title = "Home Office Desk", amount = 180.0,
                isTaxDeductible = true,
                occurredAtMillis = millisFor(2026, Calendar.MAY, 4, 11, 0) // Monday 11 AM
            )
        )

        assertTrue(AdhdPatternDetector.analyze(txs, taxAwareEnabled = false).isEmpty())

        val enabledPatterns = AdhdPatternDetector.analyze(txs, taxAwareEnabled = true)
        assertEquals(1, enabledPatterns.size)
        assertEquals(AdhdPatternKind.TAX_READY, enabledPatterns.first().kind)
        assertTrue(enabledPatterns.first().headlineMetric.contains("$180"))
    }

    // ---- AdhdTaxRadarEngine ----

    @Test
    fun adhdTaxRadarEngine_combinesTrialsBillsDebtsLocalRecurringAndSortsByUrgency() {
        val now = System.currentTimeMillis()
        val currentMonthKey = currentCalendarMonthKey(now)
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val todayDom = cal.get(Calendar.DAY_OF_MONTH).toLong()

        val reminders = listOf(
            // Free trial ending in 2 days -> urgent (needsAttentionSoon = true)
            SubscriptionReminder(
                id = "trial_soon",
                name = "Cloud Pro Trial",
                amount = 19.99,
                isFreeTrial = true,
                trialEndMillis = now + TimeUnit.DAYS.toMillis(2),
                handled = false
            ),
            // Already handled free trial -> ignored
            SubscriptionReminder(
                id = "trial_done",
                name = "Old Trial",
                amount = 9.99,
                isFreeTrial = true,
                trialEndMillis = now + TimeUnit.DAYS.toMillis(1),
                handled = true
            ),
            // Monthly bill handled THIS month -> ignored
            SubscriptionReminder(
                id = "bill_paid",
                name = "Water Bill",
                amount = 45.0,
                dueDayOfMonth = todayDom,
                isFreeTrial = false,
                handled = true,
                lastHandledMonthKey = currentMonthKey
            ),
            // Monthly bill handled LAST month -> auto-resets and shows up!
            SubscriptionReminder(
                id = "bill_reset",
                name = "Netflix",
                amount = 15.99,
                dueDayOfMonth = todayDom,
                isFreeTrial = false,
                handled = true,
                lastHandledMonthKey = "2020-01"
            )
        )

        val debts = listOf(
            // Debt due today -> urgent (daysLeft = 0 <= 4)
            DebtItem(
                id = "d_due",
                name = "Sapphire Card",
                currentBalance = 1200.0,
                minimumPayment = 45.0,
                dueDayOfMonth = todayDom,
                paidOff = false
            ),
            // Paid off debt -> excluded
            DebtItem(
                id = "d_paid",
                name = "Old Card",
                currentBalance = 0.0,
                minimumPayment = 25.0,
                dueDayOfMonth = todayDom,
                paidOff = true
            )
        )

        val transactions = listOf(
            // Already tracked as "Netflix" -> must NOT duplicate as DETECTED_RECURRING
            SpendTransaction(id = "tx1", title = "Netflix!", amount = 15.99, occurredAtMillis = now),
            // Keyword match ("Spotify") even with 1 transaction -> detected locally
            SpendTransaction(id = "tx2", title = "Spotify Duo", amount = 14.99, occurredAtMillis = now),
            // Repeated similar amounts spaced ~30 days apart (within 15%) -> detected locally
            SpendTransaction(id = "tx3", title = "Yoga Studio", amount = 40.0, occurredAtMillis = now - TimeUnit.DAYS.toMillis(30)),
            SpendTransaction(id = "tx4", title = "Yoga Studio", amount = 42.0, occurredAtMillis = now),
            // Refund should NEVER be detected as a recurring charge
            SpendTransaction(
                id = "tx5", title = "Amazon Prime", amount = 14.99,
                entryType = TransactionEntryType.REFUND.name,
                occurredAtMillis = now
            )
        )

        val summary = AdhdTaxRadarEngine.analyze(reminders, debts, transactions, nowMillis = now)

        // Monthly recurring total = unhandled reminders (19.99 + 15.99 = 35.98); bills-only excludes free trial (15.99)
        assertEquals(35.98, summary.monthlyRecurringTotal, 0.01)
        assertEquals(15.99, summary.monthlyBillsOnlyTotal, 0.01)
        // 2 locally detected recurring items: Spotify Duo & Yoga Studio (not Netflix, not Amazon Prime refund)
        assertEquals(2, summary.detectedRecurringCount)
        // Urgent items: Sapphire Card (0d), Netflix (0d), Cloud Pro Trial (~3d)
        assertEquals(3, summary.urgentCount)
        assertEquals(5, summary.alerts.size)

        // Urgent alerts come first, sorted by daysUntil asc, then amount desc
        val firstThree = summary.alerts.take(3)
        assertTrue(firstThree.all { it.needsAttentionSoon })
        // Both Sapphire Card ($45, 0d) and Netflix ($15.99, 0d) are 0 days away -> $45 comes first
        assertEquals(RadarKind.DEBT_DUE, firstThree[0].kind)
        assertEquals(RadarKind.TRACKED_BILL, firstThree[1].kind)
        assertEquals(RadarKind.FREE_TRIAL, firstThree[2].kind)

        // Detected recurring alerts come last (daysUntil = null, needsAttentionSoon = false)
        assertTrue(summary.alerts.drop(3).all { it.kind == RadarKind.DETECTED_RECURRING })
    }

    @Test
    fun adhdTaxRadarEngine_skipsPaidThisMonthDebtSameDayDuplicatesAndGenericMerchants() {
        val now = System.currentTimeMillis()
        val currentMonthKey = currentCalendarMonthKey(now)
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val todayDom = cal.get(Calendar.DAY_OF_MONTH).toLong()

        val debts = listOf(
            DebtItem(
                id = "d_paid_this_month",
                name = "Visa Card",
                currentBalance = 500.0,
                minimumPayment = 35.0,
                dueDayOfMonth = todayDom,
                paidOff = false,
                lastPaidMonthKey = currentMonthKey
            )
        )
        val txs = listOf(
            // Two same-day coffees must NOT be flagged as recurring
            SpendTransaction(id = "c1", title = "Corner Coffee", amount = 5.50, occurredAtMillis = now - TimeUnit.HOURS.toMillis(3)),
            SpendTransaction(id = "c2", title = "Corner Coffee", amount = 5.50, occurredAtMillis = now - TimeUnit.HOURS.toMillis(1)),
            // Generic one-off Apple / Amazon purchases must NOT trigger subscription keywords
            SpendTransaction(id = "a1", title = "Amazon Order", amount = 34.0, occurredAtMillis = now - TimeUnit.DAYS.toMillis(2)),
            SpendTransaction(id = "a2", title = "Apple Store Charger", amount = 29.0, occurredAtMillis = now - TimeUnit.DAYS.toMillis(1)),
            // Future-dated subscription must be ignored
            SpendTransaction(id = "f1", title = "Spotify Family", amount = 19.99, occurredAtMillis = now + TimeUnit.DAYS.toMillis(5))
        )

        val summary = AdhdTaxRadarEngine.analyze(emptyList(), debts, txs, nowMillis = now)
        assertTrue(summary.alerts.isEmpty())
        assertEquals(0, summary.detectedRecurringCount)
    }

    @Test
    fun adhdPatternDetector_respectsRollingWindowAndIgnoresSingleEssentialLateNight() {
        val now = millisFor(2026, Calendar.MAY, 20, 12, 0)
        val txs = listOf(
            // Single essential late-night pharmacy trip -> should NOT trigger late-night alert
            SpendTransaction(
                id = "e1", title = "24h Pharmacy", amount = 24.0,
                moodTag = MoodTag.ESSENTIAL.name,
                occurredAtMillis = millisFor(2026, Calendar.MAY, 19, 23, 15)
            ),
            // Stale 90-day-old late-night impulse -> outside 60-day rolling window
            SpendTransaction(
                id = "old1", title = "Old Late Impulse", amount = 40.0,
                moodTag = MoodTag.IMPULSE.name,
                occurredAtMillis = now - TimeUnit.DAYS.toMillis(90)
            ),
            // Future-dated impulse -> excluded
            SpendTransaction(
                id = "fut1", title = "Future Impulse", amount = 45.0,
                moodTag = MoodTag.IMPULSE.name,
                occurredAtMillis = now + TimeUnit.DAYS.toMillis(2)
            )
        )

        val patterns = AdhdPatternDetector.analyze(txs, taxAwareEnabled = false, nowMillis = now)
        assertTrue(patterns.none { it.kind == AdhdPatternKind.LATE_NIGHT })
    }

    // ---- KindBudgetAiService speech cleanup & Coach action parser ----

    @Test
    fun speechTranscriptCleaner_normalizesFillersAndSpokenCurrencyPatterns() {
        assertEquals("", KindBudgetAiService.cleanSpokenSpendTranscript("   "))
        assertEquals(
            "spent $6.50 on iced matcha",
            KindBudgetAiService.cleanSpokenSpendTranscript("um, uh spent 6 50 on iced matcha")
        )
        assertEquals(
            "coffee $6.50 and bagel $1.50",
            KindBudgetAiService.cleanSpokenSpendTranscript("coffee 6 dollars and 50 cents and bagel a buck fifty")
        )
        assertEquals(
            "tacos $12.75",
            KindBudgetAiService.cleanSpokenSpendTranscript("er tacos 12:75")
        )
        // Clock time with pm/am and quantities like minutes should NOT be turned into dollars
        assertEquals(
            "met friend at 6:50 pm for 10 30 minutes",
            KindBudgetAiService.cleanSpokenSpendTranscript("met friend at 6:50 pm for 10 30 minutes")
        )
    }

    @Test
    fun pickBestSpokenHypothesis_prefersFormattedPriceInTopFourCandidates() {
        assertEquals("", KindBudgetAiService.pickBestSpokenHypothesis(null))
        assertEquals("", KindBudgetAiService.pickBestSpokenHypothesis(listOf("  ", "")))

        val candidates = listOf(
            "um spent six fifty on coffee",
            "spent $6.50 on coffee",
            "spent 650 on coffee"
        )
        assertEquals("spent $6.50 on coffee", KindBudgetAiService.pickBestSpokenHypothesis(candidates))

        // Falls back to cleaning first non-blank when none have formatted currency
        val fallback = listOf("uh lunch 14 25", "lunch fourteen twenty five")
        assertEquals("lunch $14.25", KindBudgetAiService.pickBestSpokenHypothesis(fallback))
    }

    @Test
    fun coachReplyParser_stripsStreamingActionTailAndExtractsValidatedActionCards() {
        val service = KindBudgetAiService()

        // Streaming partial bracket stripping
        assertEquals("Take a calm breath.", service.stripCoachActionTail("Take a calm breath. [["))
        assertEquals(
            "Let's log that snack.",
            service.stripCoachActionTail("Let's log that snack.\n[[ACTION:LOG_SPEND|Tacos|12.50|Dining]]")
        )
        assertEquals(
            "No action here at all.",
            service.stripCoachActionTail("No action here at all.")
        )

        // Valid LOG_SPEND action with $ prefix
        val spendReply = service.parseCoachReply(
            "You're doing great! [[ACTION:LOG_SPEND|Iced Matcha|$6.50|Treats]]"
        )
        assertEquals("You're doing great!", spendReply.replyText)
        val spendAction = spendReply.suggestedAction
        assertNotNull(spendAction)
        assertEquals(CoachActionType.LOG_SPEND, spendAction!!.type)
        assertEquals("Iced Matcha", spendAction.title)
        assertEquals(6.50, spendAction.amount, 0.001)
        assertEquals("Treats", spendAction.categoryName)

        // Valid IMPULSE_PAUSE with lowercase type and fallback text when reply body is empty
        val pauseReply = service.parseCoachReply("[[ACTION:impulse_pause|Mechanical Keyboard|120|Fun]]")
        assertTrue(pauseReply.replyText.isNotBlank())
        assertEquals(CoachActionType.IMPULSE_PAUSE, pauseReply.suggestedAction?.type)
        assertEquals(120.0, pauseReply.suggestedAction!!.amount, 0.001)

        // Invalid amount (0 or non-numeric) drops suggestedAction cleanly
        val badAmount = service.parseCoachReply("Nice job! [[ACTION:SAVINGS_DEPOSIT|Emergency|0|Savings]]")
        assertEquals("Nice job!", badAmount.replyText)
        assertNull(badAmount.suggestedAction)
    }

    // ---- SmartDropModels metrics & summaries ----

    @Test
    fun smartDropModels_planCountsAndApplySummaryFormatting() {
        val plan = SmartDropPlan(
            sourceSummary = "Bank PDF",
            warmSummary = "Found everything cleanly.",
            expenses = listOf(
                SmartDropExpenseDraft(
                    title = "Trader Joe's", amount = 54.0, categoryName = "Groceries",
                    moodTag = MoodTag.ESSENTIAL, isLikelyDuplicate = false, selected = true
                ),
                SmartDropExpenseDraft(
                    title = "Duplicate Coffee", amount = 5.0, categoryName = "Treats",
                    moodTag = MoodTag.TREAT, isLikelyDuplicate = true, selected = false
                )
            ),
            bills = listOf(
                SmartDropBillDraft(
                    name = "Internet", amount = 65.0, dueDayOfMonth = 15,
                    isLikelyDuplicate = true, selected = false
                )
            ),
            savings = listOf(
                SmartDropSavingsDraft(jarName = "Rainy Day", amount = 100.0, selected = true)
            ),
            debts = listOf(
                SmartDropDebtDraft(name = "Visa", amount = 250.0, selected = true)
            ),
            suggestedBuckets = listOf(
                SmartDropBucketDraft(name = "Pets", monthlyLimit = 120.0, selected = false)
            ),
            incomeUpdate = SmartDropIncomeDraft(sourceLabel = "Payroll", monthlyAmount = 3200.0, selected = true)
        )

        assertEquals(7, plan.totalDiscoveredCount)
        assertEquals(4, plan.selectedCount) // 1 expense + 1 savings + 1 debt + 1 income
        assertEquals(2, plan.duplicateCount) // 1 duplicate expense + 1 duplicate bill
        assertEquals(4, plan.destinationAreaCount)

        val singleSummary = SmartDropApplySummary(
            expensesAdded = 1,
            billsAdded = 1,
            savingsUpdated = 1,
            debtsUpdated = 1,
            bucketsCreated = 1,
            incomeUpdated = true,
            totalTokensEarned = 60L
        )
        assertEquals(6, singleSummary.totalItemsApplied)
        assertEquals(
            "1 expense • 1 Radar bill • 1 savings jar • 1 debt update • 1 new bucket • monthly income",
            singleSummary.buildBreakdownLine()
        )

        val pluralSummary = SmartDropApplySummary(
            expensesAdded = 3,
            billsAdded = 2,
            savingsUpdated = 0,
            debtsUpdated = 2,
            bucketsCreated = 0,
            incomeUpdated = false,
            totalTokensEarned = 40L
        )
        assertEquals(7, pluralSummary.totalItemsApplied)
        assertEquals("3 expenses • 2 Radar bills • 2 debt updates", pluralSummary.buildBreakdownLine())

        val emptySummary = SmartDropApplySummary(0, 0, 0, 0, 0, false, 0L)
        assertEquals("Everything synced calmly", emptySummary.buildBreakdownLine())
    }

    // ---- Calm Coach continuous memory, live context, and Screen Glance state ----

    @Test
    fun normalizeChatHistory_enforcesStrictAlternationDropsBlanksAndBridgesTrailingUserTurn() {
        val service = KindBudgetAiService()

        val raw = listOf(
            CoachChatTurn(isUser = false, text = "Welcome back!"), // leading model turn -> dropped
            CoachChatTurn(isUser = true, text = "   "),            // blank -> dropped
            CoachChatTurn(isUser = true, text = "Hi Coach"),
            CoachChatTurn(isUser = true, text = "I saw a $65 lamp"), // adjacent user -> merged
            CoachChatTurn(isUser = false, text = "Take a breath."),
            CoachChatTurn(isUser = false, text = "Let's check your Fun bucket."), // adjacent model -> merged
            CoachChatTurn(isUser = true, text = "Can I afford it?") // trailing user -> bridged with model turn
        )

        val normalized = service.normalizeChatHistory(raw)

        assertEquals(4, normalized.size)
        assertTrue(normalized[0].isUser)
        assertEquals("Hi Coach\nI saw a $65 lamp", normalized[0].text)
        assertFalse(normalized[1].isUser)
        assertEquals("Take a breath.\nLet's check your Fun bucket.", normalized[1].text)
        assertTrue(normalized[2].isUser)
        assertEquals("Can I afford it?", normalized[2].text)
        assertFalse(normalized[3].isUser)
        assertTrue(normalized[3].text.isNotBlank())
    }

    @Test
    fun buildEarlierConversationDigest_condensesOlderTurnsAndRespectsCap() {
        val service = KindBudgetAiService()

        assertEquals("", service.buildEarlierConversationDigest(emptyList()))

        val turns = (1..25).map { idx ->
            CoachChatTurn(
                isUser = idx % 2 == 1,
                text = "Turn $idx   about   groceries and saving for Japan trip   " + "x".repeat(160)
            )
        }
        val digest = service.buildEarlierConversationDigest(turns)

        assertTrue(digest.isNotBlank())
        assertTrue(digest.length <= 1650)
        assertTrue(digest.contains("- User: "))
        assertTrue(digest.contains("- Coach: "))
        // Takes last 18 turns, so early turn 1 is omitted while later turns are kept
        assertFalse(digest.contains("Turn 1 "))
        assertTrue(digest.contains("Turn 20 "))
    }

    @Test
    fun buildLiveContextBlock_includesDebtsRadarPatternsTaxMemoryAndScreenContext() {
        val service = KindBudgetAiService()
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val todayDom = cal.get(Calendar.DAY_OF_MONTH).toLong()

        val state = KindBudgetUiState.Ready(
            profile = UserProfile(
                displayName = "Sam Rivera",
                monthlyIncome = 4200.0,
                taxAwareEnabled = true,
                taxSetAsidePercent = 25.0
            ),
            budgets = listOf(
                BudgetCategory(id = "b1", name = "Groceries", monthlyLimit = 400.0),
                BudgetCategory(id = "b2", name = "Fun & Dopamine", monthlyLimit = 100.0)
            ),
            transactions = listOf(
                SpendTransaction(
                    id = "tx1",
                    title = "Late Night Arcade",
                    amount = 85.0,
                    categoryId = "b2",
                    categoryName = "Fun & Dopamine",
                    moodTag = MoodTag.IMPULSE.name,
                    occurredAtMillis = millisFor(2026, Calendar.MAY, 1, 23, 15)
                ),
                SpendTransaction(
                    id = "tx2",
                    title = "Freelance Invoice",
                    amount = 600.0,
                    entryType = TransactionEntryType.INCOME.name,
                    isPreTaxIncome = true,
                    occurredAtMillis = now
                )
            ),
            impulseItems = listOf(
                ImpulseItem(id = "imp1", itemName = "Standing Desk", estimatedPrice = 240.0)
            ),
            reminders = listOf(
                SubscriptionReminder(
                    id = "sub1",
                    name = "Design Pro Trial",
                    amount = 29.0,
                    isFreeTrial = true,
                    trialEndMillis = now + TimeUnit.DAYS.toMillis(2),
                    handled = false
                )
            ),
            savingsGoals = listOf(
                SavingsGoal(id = "g1", name = "Japan Trip", targetAmount = 2000.0, currentAmount = 500.0)
            ),
            debts = listOf(
                DebtItem(
                    id = "d1",
                    name = "Blue Card",
                    currentBalance = 1450.0,
                    aprPercent = 21.5,
                    minimumPayment = 45.0,
                    dueDayOfMonth = todayDom,
                    paidOff = false
                )
            ),
            debtStrategy = DebtStrategy.AVALANCHE
        )

        val block = service.buildLiveContextBlock(
            state = state,
            aiEngineNote = "Cloud Firebase AI Logic",
            olderConversationDigest = "- User: Saving for Japan in October",
            screenContextNote = "Live Screen Glance OCR:\nCheckout total $79.99",
            requestText = "Review budget category savings debt subscription tax pause spending patterns"
        )

        assertFalse(block.contains("Name: Sam"))
        assertTrue(block.contains("Tax-Aware Mode: ON"))
        assertTrue(block.contains("Fun & Dopamine"))
        assertTrue(block.contains("Japan Trip: $500.00/$2000.00 (25%)"))
        assertTrue(block.contains("Blue Card $1450.00 @ 21.5% APR"))
        assertTrue(block.contains("Design Pro Trial"))
        assertTrue(block.contains("Standing Desk ($240.00)"))
        assertTrue(block.contains("[Earlier Conversation Memory"))
        assertTrue(block.contains("Saving for Japan in October"))
        assertTrue(block.contains("[Live Screen Context]"))
        assertTrue(block.contains("Checkout total $79.99"))
    }

    @Test
    fun buildLiveContextBlock_generalCheckInIncludesOverviewAndRecentSpendsExcludesFuture() {
        val service = KindBudgetAiService()
        val now = System.currentTimeMillis()
        val state = KindBudgetUiState.Ready(
            profile = UserProfile(monthlyIncome = 3000.0),
            budgets = listOf(BudgetCategory(id = "b1", name = "Groceries", monthlyLimit = 400.0)),
            transactions = listOf(
                SpendTransaction(id = "old", title = "Earlier Lunch", amount = 14.0, occurredAtMillis = now - 5000),
                SpendTransaction(id = "future", title = "Scheduled Rent", amount = 1200.0, occurredAtMillis = now + 60_000),
                SpendTransaction(id = "newest", title = "Fresh Coffee", amount = 5.25, occurredAtMillis = now - 1000)
            ),
            savingsGoals = listOf(SavingsGoal(id = "g1", name = "Buffer Jar", targetAmount = 1000.0, currentAmount = 290.0)),
            debts = listOf(DebtItem(id = "d1", name = "Starter Card", currentBalance = 300.0, aprPercent = 19.0, minimumPayment = 25.0, dueDayOfMonth = 15)),
            impulseItems = emptyList(),
            reminders = emptyList(),
            debtStrategy = DebtStrategy.SNOWBALL,
            asOfMillis = now
        )

        val checkIn = service.buildLiveContextBlock(state, "test", requestText = "How am I doing this week?")
        assertTrue(checkIn.contains("Monthly plan:"))
        assertTrue(checkIn.contains("Groceries"))
        assertTrue(checkIn.contains("Buffer Jar: $290.00/$1000.00 (29%)"))
        assertTrue(checkIn.contains("Starter Card"))

        val history = service.buildLiveContextBlock(state, "test", requestText = "Show my recent entries")
        assertTrue(history.contains("Fresh Coffee"))
        assertTrue(history.contains("Earlier Lunch"))
        assertFalse(history.contains("Scheduled Rent"))
        assertTrue(history.indexOf("Fresh Coffee") < history.indexOf("Earlier Lunch"))
    }

    @Test
    fun screenGlanceStateHolder_managesSessionCaptureSnapshotAndResetCleanly() {
        try {
            ScreenGlanceStateHolder.resetAll()
            assertFalse(ScreenGlanceStateHolder.isSessionActive.value)
            assertFalse(ScreenGlanceStateHolder.isCapturing.value)
            assertNull(ScreenGlanceStateHolder.latestSnapshot.value)

            ScreenGlanceStateHolder.setSessionActive(true)
            ScreenGlanceStateHolder.setCapturing(true)
            assertTrue(ScreenGlanceStateHolder.isSessionActive.value)
            assertTrue(ScreenGlanceStateHolder.isCapturing.value)

            val snap = ScreenGlanceSnapshot(
                bitmap = null,
                ocrText = "Cart Subtotal: $54.99",
                sourceLabel = "Live Screen Glance"
            )
            ScreenGlanceStateHolder.updateSnapshot(snap)
            assertFalse(ScreenGlanceStateHolder.isCapturing.value)
            assertEquals("Cart Subtotal: $54.99", ScreenGlanceStateHolder.latestSnapshot.value?.ocrText)

            ScreenGlanceStateHolder.setStatusNotice("Glance paused")
            assertEquals("Glance paused", ScreenGlanceStateHolder.statusNotice.value)

            ScreenGlanceStateHolder.clearSnapshot()
            assertNull(ScreenGlanceStateHolder.latestSnapshot.value)

            ScreenGlanceStateHolder.resetAll()
            assertFalse(ScreenGlanceStateHolder.isSessionActive.value)
            assertNull(ScreenGlanceStateHolder.statusNotice.value)
        } finally {
            ScreenGlanceStateHolder.resetAll()
        }
    }
}
