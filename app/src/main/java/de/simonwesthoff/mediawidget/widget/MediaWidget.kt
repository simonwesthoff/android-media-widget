package de.simonwesthoff.mediawidget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import de.simonwesthoff.mediawidget.R
import de.simonwesthoff.mediawidget.media.MediaSessionListenerService
import de.simonwesthoff.mediawidget.permission.NotificationAccess

/**
 * Exhaustively renders each [WidgetDisplayState] per data-model.md. `PermissionNeeded`/`NoMedia`
 * keep the original single-centered-text layout (spec.md 002 FR-009: unchanged by
 * specs/002-rich-media-controls); `PlaybackControl` uses the new left-art / right-split layout
 * from spec.md 002 FR-011. The state itself is resolved once per Glance recomposition in
 * [provideGlance].
 */
class MediaWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // load initial data before calling provideContent
        val state = MediaSessionListenerService.currentDisplayState(context)
        provideContent {
            MediaWidgetContent(context, state)
        }
    }
}

class MediaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediaWidget()
}

@Composable
private fun MediaWidgetContent(context: Context, state: WidgetDisplayState) {
    GlanceTheme {
        when (state) {
            is WidgetDisplayState.PermissionNeeded -> TextStateContent(
                text = state.label(context),
                tapModifier = GlanceModifier.clickable(actionStartActivity(NotificationAccess.settingsIntent())),
            )
            is WidgetDisplayState.NoMedia -> TextStateContent(
                text = state.label(context),
                tapModifier = GlanceModifier,
            )
            is WidgetDisplayState.PlaybackControl -> PlaybackControlContent(context, state)
        }
    }
}

@Composable
private fun TextStateContent(text: String, tapModifier: GlanceModifier) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .then(tapModifier)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Medium),
        )
    }
}

/**
 * spec.md 002 FR-011 layout: cover art as a left-side square; the right side split into a top
 * text section (title/artist) and a bottom button-row section (previous/play-pause/next — added
 * by User Story 2; left as an empty placeholder here per tasks.md T010).
 */
@Composable
private fun PlaybackControlContent(context: Context, state: WidgetDisplayState.PlaybackControl) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = if (state.coverArt != null) ImageProvider(state.coverArt) else ImageProvider(R.drawable.ic_default_album_art),
            contentDescription = context.getString(R.string.widget_album_art_description),
            modifier = GlanceModifier.defaultWeight(),
        )
        Column(
            modifier = GlanceModifier
                .padding(start = 8.dp),
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = state.title ?: context.getString(R.string.widget_unknown_title),
                    style = TextStyle(
                        color = GlanceTheme.colors.onBackground,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                )
                Text(
                    text = state.artist ?: context.getString(R.string.widget_unknown_artist),
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant),
                    maxLines = 1,
                )
            }
            TransportControls(
                context = context,
                isPlaying = state.isPlaying,
                canSkipToPrevious = state.canSkipToPrevious,
                canSkipToNext = state.canSkipToNext,
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }
}

/**
 * Previous / play-pause / next, left-to-right (spec.md FR-011). Play/pause is always enabled;
 * each skip control independently reflects its own availability (spec.md FR-007).
 */
@Composable
private fun TransportControls(
    context: Context,
    isPlaying: Boolean,
    canSkipToPrevious: Boolean,
    canSkipToNext: Boolean,
    modifier: GlanceModifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TransportButton(
            enabled = canSkipToPrevious,
            icon = R.drawable.ic_skip_previous,
            contentDescription = context.getString(R.string.widget_skip_previous_action),
            action = actionRunCallback<SkipToPreviousAction>(),
        )
        TransportButton(
            enabled = true,
            icon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
            contentDescription = if (isPlaying) {
                context.getString(R.string.widget_pause_action)
            } else {
                context.getString(R.string.widget_play_action)
            },
            action = actionRunCallback<TogglePlaybackAction>(),
        )
        TransportButton(
            enabled = canSkipToNext,
            icon = R.drawable.ic_skip_next,
            contentDescription = context.getString(R.string.widget_skip_next_action),
            action = actionRunCallback<SkipToNextAction>(),
        )
    }
}

/**
 * No "enabled" API exists for a Glance clickable Image, so both halves of "disabled" are done
 * explicitly from the same flag (research.md #7): no clickable modifier when disabled (functional
 * no-op on tap), and a muted tint (visual distinction) — using the same theme-aware ColorFilter
 * approach as the rest of the widget (research.md #8).
 */
@Composable
private fun TransportButton(enabled: Boolean, icon: Int, contentDescription: String, action: Action) {
    val tint = if (enabled) GlanceTheme.colors.onBackground else GlanceTheme.colors.onSurfaceVariant
    val tapModifier = if (enabled) GlanceModifier.clickable(action) else GlanceModifier
    Image(
        provider = ImageProvider(icon),
        contentDescription = contentDescription,
        modifier = tapModifier.padding(4.dp),
        colorFilter = ColorFilter.tint(tint),
    )
}

private fun WidgetDisplayState.label(context: Context): String = when (this) {
    is WidgetDisplayState.PermissionNeeded -> context.getString(R.string.widget_permission_needed)
    is WidgetDisplayState.NoMedia -> context.getString(R.string.widget_no_media)
    is WidgetDisplayState.PlaybackControl ->
        if (isPlaying) context.getString(R.string.widget_pause_action) else context.getString(R.string.widget_play_action)
}

// Glance composables (Box/Text from androidx.glance.*) don't render in the regular Compose-UI
// @Preview — they need Glance's own preview annotation (androidx.glance.preview.Preview) and the
// glance-preview / glance-appwidget-preview dependencies for Android Studio's preview pane to
// render them. One preview per visually distinct WidgetDisplayState.

@OptIn(ExperimentalGlancePreviewApi::class)
@Composable
@Preview(widthDp = 250, heightDp = 60)
private fun MediaWidgetPlayingPreview() {
    MediaWidgetContent(
        LocalContext.current,
        WidgetDisplayState.PlaybackControl(
            isPlaying = true,
            title = "Some Song",
            artist = "Some Artist",
            coverArt = null,
            canSkipToPrevious = true,
            canSkipToNext = true,
        ),
    )
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Composable
@Preview(widthDp = 250, heightDp = 60)
private fun MediaWidgetPausedPreview() {
    MediaWidgetContent(
        LocalContext.current,
        WidgetDisplayState.PlaybackControl(
            isPlaying = false,
            title = null,
            artist = null,
            coverArt = null,
            canSkipToPrevious = false,
            canSkipToNext = true,
        ),
    )
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Composable
@Preview(widthDp = 250, heightDp = 40)
private fun MediaWidgetNoMediaPreview() {
    MediaWidgetContent(LocalContext.current, WidgetDisplayState.NoMedia)
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Composable
@Preview(widthDp = 250, heightDp = 40)
private fun MediaWidgetPermissionNeededPreview() {
    MediaWidgetContent(LocalContext.current, WidgetDisplayState.PermissionNeeded)
}
