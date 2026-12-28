package de.mcdax.wristcards

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.RadioButtonDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.SwitchButtonDefaults
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.navigation.composable
import anki.decks.DeckTreeNode
import kotlinx.coroutines.launch

/**
 * All settings pages as navigation destinations under "settings…".
 * MainActivity attaches them to its SwipeDismissableNavHost with one line.
 */
fun NavGraphBuilder.settingsGraph(nav: NavHostController, repo: AnkiRepository, decks: () -> List<DeckTreeNode>) {
    composable("settings") { SettingsScreen(repo, page = null, onNavigate = { nav.navigate(it) }) }
    // Submenus, so the list stays short on the watch.
    composable("settings/page/{page}") { entry ->
        val page = SettingsPage.entries.firstOrNull { it.name == entry.arguments?.getString("page") } ?: return@composable
        when (page) {
            SettingsPage.BUTTONS -> GradeButtonsScreen()
            SettingsPage.HEIGHT -> GradeBarHeightScreen()
            else -> SettingsScreen(repo, page, onNavigate = { nav.navigate(it) })
        }
    }
    composable("settings/choice/{key}") { entry ->
        val choice = choices.firstOrNull { it.key == entry.arguments?.getString("key") } ?: return@composable
        ChoiceScreen(choice, onDone = { nav.popBackStack() })
    }
    composable("settings/account") { AccountScreen(repo, onDone = { nav.popBackStack() }) }
    composable("settings/decks/hidden") { DeckPickScreen(decks = decks()) }
}

/** Setting with fixed choices; the value is shown as a second line under the title. */
private class Choice<T>(
    val key: String,
    @StringRes val title: Int,
    val options: List<Pair<T, Int>>,
    val get: (AppSettings) -> T,
    val set: (AppSettings, T) -> AppSettings,
) {
    fun label(s: AppSettings) = options.first { it.first == get(s) }.second
}

private val fontSizeChoice = Choice(
    "font", R.string.set_font_size,
    listOf(FontSize.SMALL to R.string.opt_small, FontSize.NORMAL to R.string.opt_normal, FontSize.LARGE to R.string.opt_large),
    { it.fontSize }, { s, v -> s.copy(fontSize = v) },
)
private val extraChoice = Choice(
    "extra", R.string.set_extra,
    listOf(ExtraMode.SHOW to R.string.opt_show, ExtraMode.COLLAPSED to R.string.opt_collapsed, ExtraMode.HIDE to R.string.opt_hide),
    { it.extraMode }, { s, v -> s.copy(extraMode = v) },
)
private val audioChoice = Choice(
    "audio", R.string.set_audio,
    listOf(AudioMode.AUTO to R.string.opt_auto, AudioMode.ON_TAP to R.string.opt_on_tap),
    { it.audioMode }, { s, v -> s.copy(audioMode = v) },
)
private val audioOutputChoice = Choice(
    "audio_out", R.string.set_audio_output,
    listOf(AudioOutput.NEVER to R.string.opt_never, AudioOutput.BLUETOOTH_ONLY to R.string.opt_bt_only, AudioOutput.ALWAYS to R.string.opt_always),
    { it.audioOutput }, { s, v -> s.copy(audioOutput = v) },
)
private val gestureOptions = listOf(
    GestureAction.NONE to R.string.opt_off,
    GestureAction.REVEAL to R.string.opt_reveal,
    GestureAction.UNDO to R.string.opt_undo,
    GestureAction.AGAIN to R.string.opt_again,
    GestureAction.HARD to R.string.opt_hard,
    GestureAction.GOOD to R.string.opt_good,
    GestureAction.EASY to R.string.opt_easy,
)
private val singleTapChoice = Choice("single_tap", R.string.set_single_tap, gestureOptions, { it.singleTap }, { s, v -> s.copy(singleTap = v) })
private val doubleTapChoice = Choice("double_tap", R.string.set_double_tap, gestureOptions, { it.doubleTap }, { s, v -> s.copy(doubleTap = v) })
private val tripleTapChoice = Choice("triple_tap", R.string.set_triple_tap, gestureOptions, { it.tripleTap }, { s, v -> s.copy(tripleTap = v) })
private val swipeLeftChoice = Choice("swipe_left", R.string.set_swipe_left, gestureOptions, { it.swipeLeftGesture }, { s, v -> s.copy(swipeLeftGesture = v) })
private val longPressChoice = Choice("long_press", R.string.set_long_press, gestureOptions, { it.longPress }, { s, v -> s.copy(longPress = v) })
private val mediaChoice = Choice(
    "media", R.string.set_media,
    listOf(MediaMode.ALL to R.string.opt_all, MediaMode.NONE to R.string.opt_none),
    { it.mediaMode }, { s, v -> s.copy(mediaMode = v) },
)
private val ratedNoteChoice = Choice(
    "rated_note", R.string.set_swipe_feedback,
    listOf(0 to R.string.opt_off, 1 to R.string.opt_sec_1, 2 to R.string.opt_sec_2, 3 to R.string.opt_sec_3, 5 to R.string.opt_sec_5),
    { it.ratedNoteSeconds }, { s, v -> s.copy(ratedNoteSeconds = v) },
)
private val choices: List<Choice<*>> =
    listOf(ratedNoteChoice, fontSizeChoice, extraChoice, audioChoice, audioOutputChoice, singleTapChoice, doubleTapChoice, tripleTapChoice, swipeLeftChoice, longPressChoice, mediaChoice)

/**
 * Submenus of the settings; title and short description for the overview. The rating bar's own pages at the end
 * ([barPages], GradeBarSettings.kt) are reached from the rating page instead.
 */
private enum class SettingsPage(@StringRes val title: Int, @StringRes val summary: Int) {
    CARDS(R.string.page_cards, R.string.page_cards_summary),
    RATING(R.string.page_rating, R.string.page_rating_summary),
    SOUND(R.string.page_sound, R.string.page_sound_summary),
    SYNC(R.string.group_sync, R.string.page_sync_summary),
    DECKS(R.string.group_decks, R.string.page_decks_summary),
    MORE(R.string.page_more, R.string.page_more_summary),
    BUTTONS(R.string.set_buttons, R.string.page_rating_summary),
    HEIGHT(R.string.set_bar_height, R.string.page_rating_summary),
}

private val barPages = listOf(SettingsPage.BUTTONS, SettingsPage.HEIGHT)

/** The pages reached from another submenu than the overview, with that submenu. */
internal val settingsPageParents: Map<String, String> get() = barPages.associate { it.name to SettingsPage.RATING.name }

/** The names in the routes "settings/page/<name>" (debugBackStack; ci/screens_plan.py reads them from the enum). */
internal val settingsPageNames: List<String> get() = SettingsPage.entries.map { it.name }

@Composable
private fun SettingsScreen(repo: AnkiRepository, page: SettingsPage?, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val store = remember { SettingsStore.get(context) }
    val s by store.flow.collectAsState()
    // Deliberately without remember: read fresh when returning from the sign-in page.
    val account = repo.account
    val view = LocalView.current
    val hasStatusBar = remember(view) {
        (ViewCompat.getRootWindowInsets(view)?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars())?.top ?: 0) > 0
    }

    SettingsList {
        item { Header(page?.title ?: R.string.settings) }
        when (page) {
            null -> {
                (SettingsPage.entries - barPages).forEach { p ->
                    item { NavRow(p.title, stringResource(p.summary)) { onNavigate("settings/page/${p.name}") } }
                }
                // Intro tips (Tips.kt) and the reveal hint of the first cards come back.
                item { ShowTipsAgain() }
            }

            SettingsPage.CARDS -> {
                item { ChoiceRow(fontSizeChoice, s, onNavigate) }
                item { ChoiceRow(extraChoice, s, onNavigate) }
                item { Toggle(R.string.set_scrollbar, s.showScrollbar) { v -> store.update { it.copy(showScrollbar = v) } } }
                item { Toggle(R.string.set_keep_screen_on, s.keepScreenOn) { v -> store.update { it.copy(keepScreenOn = v) } } }
                item { Toggle(R.string.set_lock_orientation, s.lockOrientation) { v -> store.update { it.copy(lockOrientation = v) } } }
                // Only where the device has a status bar at all (Android watches without Wear OS); stays visible
                // while switched on, because the bar then no longer takes up space.
                if (hasStatusBar || s.hideStatusBar) {
                    item { Toggle(R.string.set_hide_status_bar, s.hideStatusBar) { v -> store.update { it.copy(hideStatusBar = v) } } }
                }
            }

            SettingsPage.RATING -> {
                item { NavRow(R.string.set_buttons, gradeNames(s.gradeButtons)) { onNavigate("settings/page/${SettingsPage.BUTTONS.name}") } }
                if (!s.canRate) item { Warning(R.string.cannot_rate) }
                if (s.gradeButtons.isNotEmpty()) item {
                    NavRow(R.string.set_bar_height, stringResource(R.string.bar_height_value, s.gradeBarHeight)) {
                        onNavigate("settings/page/${SettingsPage.HEIGHT.name}")
                    }
                }
                item { Toggle(R.string.set_button_labels, s.showButtonLabels) { v -> store.update { it.copy(showButtonLabels = v) } } }
                item { Toggle(R.string.set_intervals, s.showIntervals) { v -> store.update { it.copy(showIntervals = v) } } }
                item { ChoiceRow(ratedNoteChoice, s, onNavigate) }
                item { ChoiceRow(singleTapChoice, s, onNavigate) }
                item { ChoiceRow(doubleTapChoice, s, onNavigate) }
                item { ChoiceRow(tripleTapChoice, s, onNavigate) }
                item { ChoiceRow(swipeLeftChoice, s, onNavigate) }
                item { ChoiceRow(longPressChoice, s, onNavigate) }
                if (s.swipeToRate) item { Note(R.string.set_swipe_hint) }
                item { Toggle(R.string.set_vibrate_rate, s.vibrateOnRate) { v -> store.update { it.copy(vibrateOnRate = v) } } }
                item { Toggle(R.string.set_vibrate_done, s.vibrateOnDeckDone) { v -> store.update { it.copy(vibrateOnDeckDone = v) } } }
            }

            // Screens of their own, see settingsGraph.
            SettingsPage.BUTTONS, SettingsPage.HEIGHT -> Unit

            SettingsPage.SOUND -> {
                item { ChoiceRow(audioOutputChoice, s, onNavigate) }
                if (s.audioOutput != AudioOutput.NEVER) item { ChoiceRow(audioChoice, s, onNavigate) }
            }

            SettingsPage.SYNC -> {
                item { Toggle(R.string.set_sync_open, s.syncOnOpen) { v -> store.update { it.copy(syncOnOpen = v) } } }
                item { Toggle(R.string.set_sync_exit, s.syncOnDeckExit) { v -> store.update { it.copy(syncOnDeckExit = v) } } }
                if (s.manualSyncOnly) item { Note(R.string.set_sync_manual_hint) }
                item { Toggle(R.string.set_cellular_sync, s.cellularSync, R.string.set_cellular_sync_hint) { v -> store.update { it.copy(cellularSync = v) } } }
                item { ChoiceRow(mediaChoice, s, onNavigate) }
                item {
                    val label = when (account) {
                        is Account.SignedIn -> account.user
                        Account.BuiltIn -> stringResource(R.string.account_built_in)
                        Account.SignedOut -> stringResource(R.string.account_signed_out)
                    }
                    NavRow(R.string.set_account, label) { onNavigate("settings/account") }
                }
                item {
                    Toggle(R.string.set_background_sync, s.backgroundSync, R.string.set_background_sync_hint) { v ->
                        store.update { it.copy(backgroundSync = v) }
                        BackgroundSync.schedule(context)
                    }
                }
            }

            SettingsPage.DECKS -> {
                item { Toggle(R.string.set_legend, s.showLegend) { v -> store.update { it.copy(showLegend = v) } } }
                item { Toggle(R.string.set_confirm_exit, s.confirmExit, R.string.set_confirm_exit_hint) { v -> store.update { it.copy(confirmExit = v) } } }
                item { Toggle(R.string.set_hide_empty, s.hideEmptyDecks) { v -> store.update { it.copy(hideEmptyDecks = v) } } }
                item {
                    // New default: individually toggled decks follow the default again.
                    Toggle(R.string.set_collapse, s.collapseSubdecks) { v -> store.update { it.copy(collapseSubdecks = v, toggledDecks = emptySet()) } }
                }
                if (s.hiddenDecks.isNotEmpty()) {
                    item {
                        NavRow(R.string.set_hidden_decks, pluralStringResource(R.plurals.deck_count, s.hiddenDecks.size, s.hiddenDecks.size)) { onNavigate("settings/decks/hidden") }
                    }
                }
                item { Note(R.string.set_long_press_hint) }
            }

            SettingsPage.MORE -> {
                item {
                    Toggle(R.string.set_dynamic_theme, s.dynamicTheme, R.string.set_dynamic_theme_hint) { v ->
                        store.update { it.copy(dynamicTheme = v) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceScreen(choice: Choice<*>, onDone: () -> Unit) {
    @Suppress("UNCHECKED_CAST")
    val ch = choice as Choice<Any?>
    val context = LocalContext.current
    val store = remember { SettingsStore.get(context) }
    val s by store.flow.collectAsState()
    SettingsList {
        item { Header(ch.title) }
        items(ch.options) { (value, label) ->
            val spec = rememberTransformationSpec()
            val transformation = remember(spec) { SurfaceTransformation(spec) }
            RadioButton(
                selected = ch.get(s) == value,
                onSelect = {
                    store.update { ch.set(it, value) }
                    onDone()
                },
                colors = radioColors(),
                modifier = Modifier.transformedHeight(this, spec).fillMaxWidth(),
                transformation = transformation,
                label = { Text(stringResource(label)) },
            )
        }
    }
}

/** Toggle hidden decks on/off. */
@Composable
private fun DeckPickScreen(decks: List<DeckTreeNode>) {
    val context = LocalContext.current
    val store = remember { SettingsStore.get(context) }
    val s by store.flow.collectAsState()
    SettingsList {
        item { Header(R.string.set_hidden_decks) }
        item { Note(R.string.hidden_decks_hint) }
        items(decks, key = { it.deckId }) { deck ->
            val indent = 8.dp * (deck.level - 1)
            val spec = rememberTransformationSpec()
            val transformation = remember(spec) { SurfaceTransformation(spec) }
            SwitchButton(
                checked = deck.deckId in s.hiddenDecks,
                onCheckedChange = {
                    store.update { it.copy(hiddenDecks = it.hiddenDecks.toggle(deck.deckId)) }
                },
                colors = switchColors(),
                modifier = Modifier.transformedHeight(this, spec).fillMaxWidth().padding(start = indent),
                transformation = transformation,
                label = { Text(deck.name, maxLines = 2) },
            )
        }
    }
}

@Composable
private fun AccountScreen(repo: AnkiRepository, onDone: () -> Unit) {
    val c = LocalAnkiColors.current
    val scope = rememberCoroutineScope()
    var account by remember { mutableStateOf(repo.account) }
    val signedIn = account as? Account.SignedIn
    // Prefill: stored server or the built-in values; never the password.
    var server by remember { mutableStateOf(signedIn?.endpoint ?: BuildConfig.SYNC_ENDPOINT) }
    var user by remember { mutableStateOf(signedIn?.user ?: BuildConfig.SYNC_USER) }
    var password by remember { mutableStateOf("") }
    // Plain remember, like password (neither goes into saveable state): a rotation without a rebuild keeps the
    // user's choice in the open form, while a rebuilt activity starts empty and masked again.
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    SettingsList {
        item { Header(R.string.set_account) }
        item {
            val status = when (val a = account) {
                is Account.SignedIn -> stringResource(R.string.account_signed_in_as, a.user, a.endpoint.ifEmpty { "AnkiWeb" })
                Account.BuiltIn -> stringResource(R.string.account_built_in)
                Account.SignedOut -> stringResource(R.string.account_signed_out)
            }
            Text(status, color = c.textDim, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
        item { Field(R.string.field_server, server, KeyboardType.Uri) { server = it } }
        item { Field(R.string.field_user, user, KeyboardType.Email) { user = it } }
        item {
            Field(R.string.field_password, password, KeyboardType.Password, shown = showPassword, onToggleShown = { showPassword = !showPassword }) {
                password = it
            }
        }
        error?.let { msg -> item { Text(msg, color = c.again, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 4) } }
        item {
            val spec = rememberTransformationSpec()
            val transformation = remember(spec) { SurfaceTransformation(spec) }
            Button(
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        val r = repo.signIn(server, user.trim(), password, SyncUrlMode.MANUAL)
                        when (r) {
                            SyncResult.Ok -> onDone()
                            is SyncResult.Failed -> error = r.message
                            // Nothing is synced at sign-in; the prompt comes at the next sync.
                            SyncResult.NeedsFullDownload -> onDone()
                        }
                        // Kept only when nothing was sent (refused address): then only the address needs fixing.
                        if (!(r is SyncResult.Failed && r.keepPassword)) {
                            password = ""
                            showPassword = false
                        }
                        account = repo.account
                        busy = false
                    }
                },
                enabled = !busy && user.isNotBlank() && password.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.background),
                // Slightly narrower than the fields above, label centered (issue #37).
                modifier = Modifier.transformedHeight(this, spec).fillMaxWidth(ACCOUNT_BUTTON_WIDTH),
                transformation = transformation,
                label = { Text(stringResource(if (busy) R.string.signing_in else R.string.sign_in), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
            )
        }
        if (account != Account.SignedOut) {
            item {
                val spec = rememberTransformationSpec()
                val transformation = remember(spec) { SurfaceTransformation(spec) }
                Button(
                    onClick = {
                        scope.launch {
                            repo.signOut()
                            account = repo.account
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = c.surface, contentColor = c.again),
                    modifier = Modifier.transformedHeight(this, spec).fillMaxWidth(ACCOUNT_BUTTON_WIDTH),
                    transformation = transformation,
                    label = { Text(stringResource(R.string.sign_out), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                )
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.ShowTipsAgain() {
    val c = LocalAnkiColors.current
    val context = LocalContext.current
    val spec = rememberTransformationSpec()
    val transformation = remember(spec) { SurfaceTransformation(spec) }
    var done by remember { mutableStateOf(false) }
    Button(
        onClick = {
            TipStore.get(context).reset()
            done = true
        },
        colors = ButtonDefaults.buttonColors(containerColor = c.surface, contentColor = c.text, secondaryContentColor = c.accent),
        modifier = Modifier.transformedHeight(this, spec).fillMaxWidth(),
        transformation = transformation,
        secondaryLabel = if (done) ({ Text(stringResource(R.string.tips_reset_done), maxLines = 2) }) else null,
        label = { Text(stringResource(R.string.set_show_tips)) },
    )
}

// --- Building blocks ---

/** Width of the sign-in/sign-out buttons relative to the list width. */
private const val ACCOUNT_BUTTON_WIDTH = 0.85f

/** Common frame for all settings pages using ScreenScaffold and TransformingLazyColumn. */
@Composable
internal fun SettingsList(content: TransformingLazyColumnScope.() -> Unit) {
    val state = rememberTransformingLazyColumnState()
    ScreenScaffold(
        scrollState = state,
        modifier = Modifier.fillMaxSize().background(LocalAnkiColors.current.background),
    ) { contentPadding ->
        TransformingLazyColumn(
            state = state,
            contentPadding = withCenterBottomPadding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxSize(),
            content = content,
        )
    }
}

@Composable
internal fun TransformingLazyColumnItemScope.Header(@StringRes title: Int) {
    Text(
        stringResource(title),
        color = LocalAnkiColors.current.text,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() }.padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
    )
}

@Composable
private fun TransformingLazyColumnItemScope.Group(@StringRes title: Int) {
    val c = LocalAnkiColors.current
    Text(
        stringResource(title),
        color = c.accent,
        fontSize = 13.sp,
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp),
    )
}

@Composable
internal fun TransformingLazyColumnItemScope.Note(@StringRes text: Int) {
    Text(
        stringResource(text),
        color = LocalAnkiColors.current.textDim,
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

/** A note that must not be missed: larger and in the warning colour. */
@Composable
internal fun TransformingLazyColumnItemScope.Warning(@StringRes text: Int) {
    Text(
        stringResource(text),
        color = LocalAnkiColors.current.again,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

@Composable
private fun TransformingLazyColumnItemScope.Toggle(@StringRes label: Int, checked: Boolean, @StringRes hint: Int? = null, onChange: (Boolean) -> Unit) {
    val spec = rememberTransformationSpec()
    val transformation = remember(spec) { SurfaceTransformation(spec) }
    SwitchButton(
        checked = checked,
        onCheckedChange = onChange,
        colors = switchColors(),
        modifier = Modifier.transformedHeight(this, spec).fillMaxWidth(),
        transformation = transformation,
        // Show hints completely instead of cutting off with "…".
        secondaryLabel = hint?.let { { Text(stringResource(it), maxLines = 4) } },
        label = { Text(stringResource(label)) },
    )
}

@Composable
private fun TransformingLazyColumnItemScope.ChoiceRow(choice: Choice<*>, s: AppSettings, onNavigate: (String) -> Unit) {
    NavRow(choice.title, stringResource(choice.label(s))) { onNavigate("settings/choice/${choice.key}") }
}

@Composable
private fun TransformingLazyColumnItemScope.NavRow(@StringRes label: Int, value: String, onClick: () -> Unit) {
    val c = LocalAnkiColors.current
    val spec = rememberTransformationSpec()
    val transformation = remember(spec) { SurfaceTransformation(spec) }
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = c.surface, contentColor = c.text, secondaryContentColor = c.accent),
        modifier = Modifier.transformedHeight(this, spec).fillMaxWidth(),
        transformation = transformation,
        secondaryLabel = { Text(value, maxLines = 2) },
        label = { Text(stringResource(label)) },
    )
}

/**
 * Labelled input field. [shown] makes it a password field (null = ordinary field): masked unless true, with an eye
 * button at the end that calls [onToggleShown]. Typing a password blind on a watch keyboard hardly works.
 */
@Composable
private fun TransformingLazyColumnItemScope.Field(
    @StringRes label: Int,
    value: String,
    type: KeyboardType,
    shown: Boolean? = null,
    onToggleShown: () -> Unit = {},
    onChange: (String) -> Unit,
) {
    val c = LocalAnkiColors.current
    val spec = rememberTransformationSpec()
    val shape = RoundedCornerShape(15.dp)
    androidx.compose.foundation.layout.Column(Modifier.transformedHeight(this, spec).fillMaxWidth()) {
        Text(stringResource(label), color = c.textDim, fontSize = 11.sp, modifier = Modifier.padding(start = 12.dp, bottom = 2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().background(c.surface, shape).clip(shape),
        ) {
            // Tapping opens the watch keyboard. The padding is part of the field, so the whole pill (~40 dp high)
            // takes the tap; Compose extends the touch target of both field and eye button vertically to 48 dp
            // without changing the pill's height or the spacing between rows.
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = 14.sp, fontFamily = GoogleSansFlex),
                cursorBrush = SolidColor(c.accent),
                visualTransformation = if (shown == false) PasswordVisualTransformation() else VisualTransformation.None,
                // The keyboard stays the password keyboard and autocorrect stays off while the password is shown.
                keyboardOptions = KeyboardOptions(keyboardType = type, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier.padding(start = 14.dp, end = if (shown == null) 14.dp else 2.dp, top = 10.dp, bottom = 10.dp),
                    ) { inner() }
                },
            )
            if (shown != null) {
                val toggleLabel = stringResource(if (shown) R.string.hide_password else R.string.show_password)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(48.dp)
                        .clickable(role = Role.Button, onClick = onToggleShown)
                        .semantics { contentDescription = toggleLabel }
                        .padding(vertical = 8.dp),
                ) {
                    Icon(
                        painterResource(if (shown) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                        contentDescription = null,
                        tint = c.textDim,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun switchColors() = LocalAnkiColors.current.let { c ->
    SwitchButtonDefaults.switchButtonColors(
        checkedContainerColor = c.surface,
        checkedContentColor = c.text,
        checkedSecondaryContentColor = c.textDim,
        checkedThumbColor = c.background,
        checkedTrackColor = c.accent,
        checkedTrackBorderColor = c.accent,
        uncheckedContainerColor = c.surface,
        uncheckedContentColor = c.text,
        uncheckedSecondaryContentColor = c.textDim,
        uncheckedThumbColor = c.textDim,
        uncheckedTrackColor = c.subSurface,
        uncheckedTrackBorderColor = c.textDim,
    )
}

@Composable
private fun radioColors() = LocalAnkiColors.current.let { c ->
    RadioButtonDefaults.radioButtonColors(
        selectedContainerColor = c.surface,
        selectedContentColor = c.text,
        selectedControlColor = c.accent,
        unselectedContainerColor = c.surface,
        unselectedContentColor = c.text,
        unselectedControlColor = c.textDim,
    )
}
