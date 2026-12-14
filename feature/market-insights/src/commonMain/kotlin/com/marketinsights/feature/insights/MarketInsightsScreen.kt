package com.marketinsights.feature.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marketinsights.core.designsystem.MarketColors
import com.marketinsights.core.designsystem.PriceTicker
import com.marketinsights.core.designsystem.rememberTickFlash
import com.marketinsights.core.domain.ValidationResult
import com.marketinsights.core.model.InsightScores
import com.marketinsights.core.model.Quote
import com.marketinsights.core.model.ResearchCall
import com.marketinsights.core.model.Side
import com.marketinsights.core.model.Symbol
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketInsightsScreen(viewModel: MarketInsightsViewModel, modifier: Modifier = Modifier) {
    // Deliberately NOT delegated with `by`: reading .value here would recompose the whole
    // screen 20×/s. The State object is passed down and read only inside each row.
    val quotes = viewModel.quotes.collectAsStateWithLifecycle()
    val research by viewModel.research.collectAsStateWithLifecycle()
    val ticket by viewModel.ticket.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Column (not Scaffold topBar): title takes intrinsic height; list is constrained below it.
    // statusBarsPadding on the root clears Android edge-to-edge / shared safe-area inset.
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Text(
            "Market Radar Research",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
        Scaffold(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { padding ->
            InsightsList(
                watchlist = viewModel.watchlist,
                quotes = quotes,
                research = research,
                selected = ticket.symbol,
                onSelect = viewModel::onSelect,
                onResearchCallClick = viewModel::onResearchCallClick,
                onRetry = viewModel::loadResearch,
                contentPadding = padding,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    // Watchlist row or research call: both open Validate & place in the same drawer.
    val sheetSymbol = ticket.symbol
    if (sheetSymbol != null) {
        ModalBottomSheet(
            onDismissRequest = viewModel::onDismissSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            val call = activeCall
            if (call != null) {
                ResearchTradeSheet(
                    call = call,
                    ticket = ticket,
                    quotes = quotes,
                    onSideChange = viewModel::onSideChange,
                    onQuantityChange = viewModel::onQuantityChange,
                    onLimitPriceChange = viewModel::onLimitPriceChange,
                    onSubmit = viewModel::onSubmit,
                )
            } else {
                QuoteTradeSheet(
                    symbol = sheetSymbol,
                    ticket = ticket,
                    quotes = quotes,
                    onSideChange = viewModel::onSideChange,
                    onQuantityChange = viewModel::onQuantityChange,
                    onLimitPriceChange = viewModel::onLimitPriceChange,
                    onSubmit = viewModel::onSubmit,
                )
            }
        }
    }
}

@Composable
private fun InsightsList(
    watchlist: ImmutableList<Symbol>,
    quotes: State<ImmutableMap<Symbol, Quote>>,
    research: ResearchState,
    selected: Symbol?,
    onSelect: (Symbol) -> Unit,
    onResearchCallClick: (ResearchCall) -> Unit,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    // rememberLazyListState is saveable: scroll position survives rotation / process recreation.
    LazyColumn(
        modifier = modifier,
        state = rememberLazyListState(),
        contentPadding = contentPadding,
    ) {
        item(key = "header-markets", contentType = "header") { SectionHeader("Live markets") }

        // Stable keys + contentType: rows are reused and never re-created on a tick.
        items(watchlist, key = { it.value }, contentType = { "quote" }) { symbol ->
            // State read scoped to THIS item. If the row's Quote is unchanged (data-class equality),
            // QuoteRow is skipped; only rows whose price moved do any work.
            val quote = quotes.value[symbol]
            if (quote != null) {
                QuoteRow(quote = quote, selected = symbol == selected, onClick = { onSelect(symbol) })
            } else {
                Text("${symbol.value}  —", Modifier.padding(16.dp), color = MarketColors.Neutral)
            }
        }

        item(key = "header-research", contentType = "header") { SectionHeader("Research calls") }
        when (research) {
            ResearchState.Loading -> item(key = "research-loading") {
                Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
            }
            is ResearchState.Error -> item(key = "research-error") {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(research.message, Modifier.weight(1f), color = MarketColors.Down)
                    TextButton(onClick = onRetry) { Text("Retry") }
                }
            }
            is ResearchState.Content -> items(research.calls, key = { it.id }, contentType = { "research" }) {
                ResearchCallCard(call = it, onClick = { onResearchCallClick(it) })
            }
        }
    }
}

@Composable
private fun QuoteRow(quote: Quote, selected: Boolean, onClick: () -> Unit) {
    val flash = rememberTickFlash(quote.last.ticks)
    val changeColor = when {
        quote.change.ticks > 0 -> MarketColors.Up
        quote.change.ticks < 0 -> MarketColors.Down
        else -> MarketColors.Neutral
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.background)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(quote.symbol.value, style = MaterialTheme.typography.titleSmall)
            Text(quote.name, style = MaterialTheme.typography.bodySmall, color = MarketColors.Neutral)
        }
        PriceTicker(quote.displayPrice(), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(16.dp))
        PriceTicker(
            quote.displayChange(),
            modifier = Modifier.semantics { contentDescription = quote.changeDescription() },
            color = changeColor,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ResearchCallCard(call: ResearchCall, onClick: () -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${call.rating}  ${call.symbol.value}",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                Text("Target ${call.target.format(2)}", style = MaterialTheme.typography.labelMedium)
            }
            Text(call.headline, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
            Text(call.verdict, style = MaterialTheme.typography.bodySmall, color = MarketColors.Neutral, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun QuoteTradeSheet(
    symbol: Symbol,
    ticket: OrderTicketState,
    quotes: State<ImmutableMap<Symbol, Quote>>,
    onSideChange: (Side) -> Unit,
    onQuantityChange: (String) -> Unit,
    onLimitPriceChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        QuoteTradeHeader(symbol = symbol, quotes = quotes)
        OrderTicketFields(
            ticket = ticket,
            onSideChange = onSideChange,
            onQuantityChange = onQuantityChange,
            onLimitPriceChange = onLimitPriceChange,
            onSubmit = onSubmit,
        )
    }
}

@Composable
private fun QuoteTradeHeader(symbol: Symbol, quotes: State<ImmutableMap<Symbol, Quote>>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(symbol.value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        QuoteName(symbol = symbol, quotes = quotes)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LivePrice(symbol = symbol, quotes = quotes, style = MaterialTheme.typography.titleLarge)
            LiveChange(symbol = symbol, quotes = quotes)
        }
    }
}

/** Isolated so a name lookup does not recompose the sheet chrome on every tick. */
@Composable
private fun QuoteName(symbol: Symbol, quotes: State<ImmutableMap<Symbol, Quote>>) {
    val name = quotes.value[symbol]?.name ?: return
    Text(name, style = MaterialTheme.typography.bodyMedium, color = MarketColors.Neutral)
}

@Composable
private fun ResearchTradeSheet(
    call: ResearchCall,
    ticket: OrderTicketState,
    quotes: State<ImmutableMap<Symbol, Quote>>,
    onSideChange: (Side) -> Unit,
    onQuantityChange: (String) -> Unit,
    onLimitPriceChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ResearchOverviewHeader(call = call, quotes = quotes)
        VerdictAndScores(verdict = call.verdict, scores = call.scores)
        ResearchNarrative(call = call)
        OrderTicketFields(
            ticket = ticket,
            onSideChange = onSideChange,
            onQuantityChange = onQuantityChange,
            onLimitPriceChange = onLimitPriceChange,
            onSubmit = onSubmit,
        )
    }
}

@Composable
private fun ResearchOverviewHeader(call: ResearchCall, quotes: State<ImmutableMap<Symbol, Quote>>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(call.symbol.value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LivePrice(symbol = call.symbol, quotes = quotes, style = MaterialTheme.typography.titleLarge)
            LiveChange(symbol = call.symbol, quotes = quotes)
        }
        Text(
            "${call.rating} · Target ${call.target.format(2)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MarketColors.Neutral,
        )
    }
}

@Composable
private fun VerdictAndScores(verdict: String, scores: InsightScores) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(verdict, style = MaterialTheme.typography.titleSmall)
        Row(
            // Match chip heights when labels wrap to different line counts.
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScoreChip(
                title = financialLabel(scores.financialStrength),
                score = scores.financialStrength,
                tone = scoreTone(scores.financialStrength, highIsGood = true),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            ScoreChip(
                title = valuationLabel(scores.valuation),
                score = scores.valuation,
                tone = scoreTone(scores.valuation, highIsGood = true),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            ScoreChip(
                title = technicalLabel(scores.technical),
                score = scores.technical,
                tone = scoreTone(scores.technical, highIsGood = true),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun ScoreChip(
    title: String,
    score: Int,
    tone: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MarketColors.Neutral, maxLines = 2)
            Text(
                "$score/100",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tone,
            )
        }
    }
}

@Composable
private fun ResearchNarrative(call: ResearchCall) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(call.headline, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Text(call.rationale, style = MaterialTheme.typography.bodyMedium, color = MarketColors.Neutral)
        Text("— ${call.analyst}", style = MaterialTheme.typography.bodySmall, color = MarketColors.Neutral)
    }
}

@Composable
private fun OrderTicketFields(
    ticket: OrderTicketState,
    onSideChange: (Side) -> Unit,
    onQuantityChange: (String) -> Unit,
    onLimitPriceChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (ticket.symbol == null) return
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Place order", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Side.entries.forEach { side ->
                FilterChip(selected = ticket.side == side, onClick = { onSideChange(side) }, label = { Text(side.name) })
            }
        }
        Row(
            // Stretch both fields to the taller label (Limit vs Qty).
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                ticket.quantity,
                onQuantityChange,
                Modifier.weight(1f).fillMaxHeight(),
                label = { Text("Qty") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            OutlinedTextField(
                ticket.limitPrice,
                onLimitPriceChange,
                Modifier.weight(1f).fillMaxHeight(),
                label = { Text("Limit (blank = market)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
        }
        Button(onClick = onSubmit, modifier = Modifier.fillMaxWidth()) {
            Text("Validate & place ${ticket.side.name}")
        }
        when (val result = ticket.result) {
            ValidationResult.Valid -> Text("Order passed pre-trade checks", color = MarketColors.Up)
            is ValidationResult.Invalid -> result.errors.forEach { Text("• ${it.message}", color = MarketColors.Down) }
            null -> Unit
        }
    }
}

/** Isolated so only this small label recomposes on each tick, not the whole ticket/sheet. */
@Composable
private fun LivePrice(
    symbol: Symbol,
    quotes: State<ImmutableMap<Symbol, Quote>>,
    style: TextStyle,
) {
    val quote = quotes.value[symbol] ?: run {
        Text("—", style = style, color = MarketColors.Neutral)
        return
    }
    PriceTicker(quote.displayPrice(), style = style)
}

@Composable
private fun LiveChange(
    symbol: Symbol,
    quotes: State<ImmutableMap<Symbol, Quote>>,
) {
    val quote = quotes.value[symbol] ?: return
    val color = when {
        quote.change.ticks > 0 -> MarketColors.Up
        quote.change.ticks < 0 -> MarketColors.Down
        else -> MarketColors.Neutral
    }
    PriceTicker(quote.displayChange(), color = color, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MarketColors.Neutral,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp),
    )
}

private fun financialLabel(score: Int): String = when {
    score >= 70 -> "High Financial Strength"
    score >= 45 -> "Adequate Financial Strength"
    else -> "Weak Financial Strength"
}

private fun valuationLabel(score: Int): String = when {
    score >= 60 -> "Attractive Valuation"
    score >= 40 -> "Fair Valuation"
    else -> "Expensive Valuation"
}

private fun technicalLabel(score: Int): String = when {
    score >= 60 -> "Technically Positive"
    score >= 40 -> "Technically Neutral"
    else -> "Technically Weak"
}

private fun scoreTone(score: Int, highIsGood: Boolean): Color {
    val strong = score >= 60
    val weak = score < 40
    return when {
        strong && highIsGood -> MarketColors.Up
        weak && highIsGood -> MarketColors.Down
        strong -> MarketColors.Down
        weak -> MarketColors.Up
        else -> Color(0xFFF59E0B)
    }
}
