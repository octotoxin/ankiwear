package de.mcdax.wristcards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.PullToRefreshBox
import androidx.wear.compose.material3.PullToRefreshDefaults
import androidx.wear.compose.material3.PullToRefreshState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import anki.decks.DeckTreeNode

@Composable
internal fun DeckList(
    listState: TransformingLazyColumnState,
    sync: SyncState,
    decks: List<DeckTreeNode>,
    onSync: () -> Unit,
    onOpen: (DeckTreeNode) -> Unit,
    onResolveConflict: (ConflictChoice) -> Unit,
    onDismissFullDownload: () -> Unit,
    settings: AppSettings,
    onSettingsChange: ((AppSettings) -> AppSettings) -> Unit,
    onSettings: () -> Unit,
    // Intro tip of this deck-list visit (chosen in AppNav), and how it was closed.
    tip: Tip? = null,
    onTipClose: (skipAll: Boolean) -> Unit = {},
) {
    val c = LocalAnkiColors.current
    // Deck for which the long-press menu is currently open
    var menuFor by remember { mutableStateOf<DeckEntry?>(null) }
    val tipTargets = remember { TipTargets() }
    // Whether the tip is really on screen (TipHost): only then does it take the crown from the list.
    var tipVisible by remember { mutableStateOf(false) }
    // Not over the long-press menu; it waits until the menu is closed.
    val tipFrame = when (tip.takeIf { menuFor == null }) {
        Tip.DECKS -> decksTip(onDismiss = { onTipClose(false) }, onSkipAll = { onTipClose(true) })
        Tip.COMPLICATION -> complicationTip(visibleDueCounts(decks, settings.hiddenDecks).total, onDismiss = { onTipClose(false) })
        else -> null
    }

    // Pulling down at the top of the list triggers a sync using the Wear OS Material loading indicator.
    val pullToRefreshState = remember { PullToRefreshState() }
    val syncing = sync == SyncState.Running

    // Second stage of the conflict prompt: uploading overwrites the server.
    var confirmUpload by remember { mutableStateOf(false) }
    // The warning replaces the question; bring it to the top so it can be read completely.
    LaunchedEffect(confirmUpload, sync) {
        if (sync == SyncState.NeedsConfirmation) listState.animateScrollToItem(0)
    }
    // Only re-sort when decks or settings change, not on every sync status or pull-down.
    val entries = remember(decks, settings) { arrangeDecks(decks, settings) }
    Box(Modifier.fillMaxSize()) {
    // The first tip points at the first deck and waits until it is in view: if it isn't (coming back from the
    // settings, the list may still be scrolled to its end), scroll back to the top. A list already at the top stays.
    val deckInView = tipTargets[TipTargetKeys.DECK] != null
    LaunchedEffect(tip, deckInView) {
        if (tip == Tip.DECKS && !deckInView) {
            kotlinx.coroutines.delay(300)
            listState.animateScrollToItem(0)
        }
    }
    TipHost(tipTargets, tipFrame, onShowing = { tipVisible = it }) {
    PullToRefreshBox(
        isRefreshing = syncing,
        onRefresh = onSync,
        state = pullToRefreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullToRefreshState,
                isRefreshing = syncing,
                containerColor = MaterialTheme.colorScheme.tertiary,
                color = MaterialTheme.colorScheme.onTertiary,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
    val spec = rememberTransformationSpec()
    ScreenScaffold(
        scrollState = listState,
        modifier = Modifier.fillMaxSize().background(c.background),
        edgeButton = {
            EdgeButton(
                onClick = onSettings,
                buttonSize = EdgeButtonSize.Small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
                modifier = Modifier.scrollable(
                    listState,
                    orientation = Orientation.Vertical,
                    reverseDirection = true,
                    overscrollEffect = rememberOverscrollEffect(),
                ),
            ) {
                Text(
                    stringResource(R.string.open_settings),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
        },
    ) { contentPadding ->
    TransformingLazyColumn(
        state = listState,
        contentPadding = withCenterBottomPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            val (label, color) = when {
                sync == SyncState.Done -> stringResource(R.string.synced) to c.accent
                sync is SyncState.Failed -> stringResource(R.string.sync_failed) to c.again
                sync == SyncState.NeedsConfirmation -> stringResource(R.string.sync_paused) to c.again
                else -> stringResource(R.string.sync) to c.textDim
            }
            Text(
                label,
                color = color,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    // Keep the item's space while syncing so the list below does not jump.
                    .alpha(if (syncing) 0f else 1f)
                    .clip(RoundedCornerShape(50))
                    .clickable(enabled = !syncing, onClick = onSync)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        if (sync is SyncState.Failed) {
            item {
                Text(sync.message, color = c.textDim, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 3)
            }
        }
        // Conflict: one side has to win, only on explicit request. Uploading needs a second confirmation.
        // Text and each button are separate list items so on small displays every button can be scrolled into view.
        if (sync == SyncState.NeedsConfirmation) {
            if (!confirmUpload) {
                item { Text(stringResource(R.string.full_download_question), color = c.text, fontSize = 12.sp, textAlign = TextAlign.Center) }
                item { ListPill(stringResource(R.string.full_download_confirm), c.again, c.background, spec) { onResolveConflict(ConflictChoice.USE_SERVER) } }
                item { ListPill(stringResource(R.string.full_upload_offer), c.surface, c.text, spec) { confirmUpload = true } }
                item { ListPill(stringResource(R.string.full_download_cancel), c.surface, c.text, spec, onDismissFullDownload) }
            } else {
                item { Text(stringResource(R.string.full_upload_warning), color = c.again, fontSize = 12.sp, textAlign = TextAlign.Center) }
                item {
                    ListPill(stringResource(R.string.full_upload_confirm), c.again, c.background, spec) {
                        confirmUpload = false
                        onResolveConflict(ConflictChoice.USE_WATCH)
                    }
                }
                item { ListPill(stringResource(R.string.full_download_cancel), c.surface, c.text, spec) { confirmUpload = false } }
            }
        }
        // Legend for the three numbers on the right of each deck.
        if (settings.showLegend) item {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = c.newCount)) { append(stringResource(R.string.legend_new)) }
                    append("  ·  ")
                    withStyle(SpanStyle(color = c.learnCount)) { append(stringResource(R.string.legend_learn)) }
                    append("  ·  ")
                    withStyle(SpanStyle(color = c.reviewCount)) { append(stringResource(R.string.legend_due)) }
                },
                color = c.textDim,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            )
        }
        // arrangeDecks (DeckListPrefs.kt) applies hiding/pinning/collapsing.
        items(entries, key = { it.key }) { entry ->
            DeckRow(
                entry, onOpen,
                onLongPress = { menuFor = entry },
                onToggleCollapse = { onSettingsChange { it.copy(toggledDecks = it.toggledDecks.toggle(entry.deck.deckId)) } },
                spec = spec,
                // The first tip points at the first deck.
                tipTarget = entry.key == entries.first().key,
            )
        }
    }
    }
    }
    }
    // Long-press menu: pin/unpin, hide
    menuFor?.let { entry ->
        val id = entry.deck.deckId
        DeckMenu(
            entry.deck,
            pinned = id in settings.pinnedDecks,
            onTogglePin = { onSettingsChange { it.copy(pinnedDecks = it.pinnedDecks.toggle(id)) }; menuFor = null },
            onHide = { onSettingsChange { it.copy(hiddenDecks = it.hiddenDecks + id, pinnedDecks = it.pinnedDecks - id) }; menuFor = null },
            onDismiss = { menuFor = null },
        )
    }
    }
}

/**
 * Material 3 button of the conflict prompt, at the size of the former pills (see [PillButton]): Material's 52 dp
 * minimum and 15 sp label made "Upload watch version" wrap and run into the round edge on small, square and
 * upright watches.
 */
@Composable
private fun TransformingLazyColumnItemScope.ListPill(
    label: String,
    background: Color,
    foreground: Color,
    spec: TransformationSpec,
    onClick: () -> Unit,
) {
    PillButton(
        label,
        ButtonDefaults.buttonColors(containerColor = background, contentColor = foreground),
        onClick,
        modifier = Modifier.transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec),
    )
}

/**
 * Smallest height of a deck row. Material's Button asks for 52 dp; a deck row is as tall as its content
 * (38 dp for a one-line name, 40 dp with the collapse arrow, 56 dp for two lines), as before the switch to Material,
 * so a small watch still shows as many decks. Any value above 0 replaces Material's minimum.
 */
private val DECK_ROW_MIN_HEIGHT = 36.dp

@Composable
private fun TransformingLazyColumnItemScope.DeckRow(
    entry: DeckEntry,
    onOpen: (DeckTreeNode) -> Unit,
    onLongPress: () -> Unit,
    onToggleCollapse: () -> Unit,
    spec: TransformationSpec,
    tipTarget: Boolean = false,
) {
    val c = LocalAnkiColors.current
    val deck = entry.deck
    val empty = deck.newCount + deck.learnCount + deck.reviewCount == 0
    val sub = entry.level > 1
    val indent = 10.dp * (entry.level - 1)
    val scheme = MaterialTheme.colorScheme
    val label = MaterialTheme.typography.labelMedium
    // Material 3 filled tonal button: container surfaceContainer (subdecks: surfaceContainerLow, a touch darker),
    // Material's button shape, ripple and edge transformation. Paddings inside are the old ones, see
    // DECK_ROW_MIN_HEIGHT.
    FilledTonalButton(
        onClick = { onOpen(deck) },
        onLongClick = onLongPress, // long press opens DeckMenu
        modifier = Modifier.transformedHeight(this, spec)
            .fillMaxWidth()
            // Subdecks: indented, slightly darker and with an accent bar on the left so the hierarchy is clear.
            .padding(start = indent)
            // The first tip points at the first deck (TipOverlay).
            .then(if (tipTarget) Modifier.tipTarget(TipTargetKeys.DECK, onTap = { onOpen(deck) }, onLongPress = onLongPress) else Modifier)
            .heightIn(min = DECK_ROW_MIN_HEIGHT),
        transformation = SurfaceTransformation(spec),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (sub) scheme.surfaceContainerLow else scheme.surfaceContainer,
            contentColor = scheme.onSurface,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        if (sub) {
            Box(
                Modifier
                    .padding(start = 7.dp)
                    .width(3.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c.accent.copy(alpha = 0.55f)),
            )
        }
        Text(
            (if (entry.pinned && entry.key.startsWith("pin-")) "★ " else "") + deck.name,
            color = if (empty) scheme.onSurfaceVariant else scheme.onSurface,
            fontSize = if (sub) 14.sp else label.fontSize,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            // Material's labelMedium (15/18 sp) without its 0.4 sp letter spacing, which would make names wrap or
            // hyphenate earlier on small watches, and in normal weight: medium is for button labels (see AnkiTheme),
            // a deck row reads as a list entry.
            // Hyphenate long words by syllable instead of "Allgemeinwisse/n".
            style = label.copy(
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                hyphens = androidx.compose.ui.text.style.Hyphens.Auto,
                lineBreak = androidx.compose.ui.text.style.LineBreak.Paragraph,
            ),
            modifier = Modifier.weight(1f).padding(start = if (sub) 8.dp else 14.dp, top = 10.dp, bottom = 10.dp),
        )
        Text(
            buildAnnotatedString {
                fun count(n: Int, color: Color) = withStyle(SpanStyle(color = if (n == 0) c.textDim.copy(alpha = 0.5f) else color)) { append("$n") }
                count(deck.newCount, c.newCount); append("  ")
                count(deck.learnCount, c.learnCount); append("  ")
                count(deck.reviewCount, c.reviewCount)
            },
            // labelSmall is 13 sp, as the counts were before; normal weight like the name.
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal, letterSpacing = 0.sp),
            // Enough space on the right so the round edge doesn't cut off the last number.
            modifier = Modifier.padding(start = 6.dp, end = if (entry.hasChildren) 0.dp else 18.dp),
        )
        // Arrow to expand/collapse on parent decks; on the right so the name has the full width
        if (entry.hasChildren) {
            Text(
                if (entry.collapsed) "▸" else "▾",
                color = c.accent,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = stringResource(if (entry.collapsed) R.string.deck_expand else R.string.deck_collapse), onClick = onToggleCollapse)
                    .padding(top = 6.dp),
            )
        }
    }
}
