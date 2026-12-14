package com.marketinsights.core.data

import com.marketinsights.core.model.InsightScores
import com.marketinsights.core.model.Price
import com.marketinsights.core.model.Rating
import com.marketinsights.core.model.ResearchCall
import com.marketinsights.core.model.Symbol
import kotlinx.coroutines.delay

interface ResearchRepository {
    /** Main-safe: implementations switch dispatchers internally if they do blocking work. */
    suspend fun getCalls(): List<ResearchCall>
}

class FakeResearchRepository(private val latencyMs: Long = 400) : ResearchRepository {
    override suspend fun getCalls(): List<ResearchCall> {
        delay(latencyMs)
        return listOf(
            ResearchCall(
                id = "rc-101",
                analyst = "Fixed Income Desk",
                symbol = Symbol("GS2033"),
                rating = Rating.BUY,
                target = Price.parse("6.95")!!,
                headline = "Duration play ahead of policy easing",
                rationale = "Softer CPI prints and steady liquidity support a 15–20 bp rally at the 10-year point.",
                verdict = "Solid carry, Fairly valued",
                scores = InsightScores(financialStrength = 72, valuation = 58, technical = 64),
            ),
            ResearchCall(
                id = "rc-102",
                analyst = "Banking Analyst",
                symbol = Symbol("AXISBANK"),
                rating = Rating.BUY,
                target = Price.parse("1350.00")!!,
                headline = "Margin stability with improving asset quality",
                rationale = "Deposit growth is catching up with credit; slippages trending lower for three quarters.",
                verdict = "Strong performer, Getting Expensive",
                scores = InsightScores(financialStrength = 76, valuation = 25, technical = 36),
            ),
            ResearchCall(
                id = "rc-103",
                analyst = "IT Services Analyst",
                symbol = Symbol("INFY"),
                rating = Rating.HOLD,
                target = Price.parse("1650.00")!!,
                headline = "Deal wins strong, discretionary spend still soft",
                rationale = "Large-deal TCV supports FY guidance but near-term margin upside looks limited.",
                verdict = "Stable franchise, Fully priced",
                scores = InsightScores(financialStrength = 68, valuation = 32, technical = 48),
            ),
            ResearchCall(
                id = "rc-104",
                analyst = "Energy Analyst",
                symbol = Symbol("RELIANCE"),
                rating = Rating.BUY,
                target = Price.parse("3250.00")!!,
                headline = "Retail and telecom re-rating",
                rationale = "Tariff hikes and new-energy capex visibility underpin a sum-of-the-parts upgrade.",
                verdict = "Strong performer, Attractive",
                scores = InsightScores(financialStrength = 81, valuation = 62, technical = 55),
            ),
        )
    }
}
