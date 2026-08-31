package de.simonwesthoff.mediawidget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import de.simonwesthoff.mediawidget.R
import de.simonwesthoff.mediawidget.media.MediaSessionListenerService
import de.simonwesthoff.mediawidget.permission.NotificationAccess

/**
 * Exhaustively renders each [WidgetDisplayState] per data-model.md; no tap action for [WidgetDisplayState.NoMedia]
 * (spec.md Assumptions). The state itself is resolved once per Glance recomposition in [provideGlance].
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
    MediaSessionListenerService
    val tapModifier = when (state) {
        is WidgetDisplayState.PermissionNeeded ->
            GlanceModifier.clickable(actionStartActivity(NotificationAccess.settingsIntent()))
        is WidgetDisplayState.NoMedia ->
            GlanceModifier
        is WidgetDisplayState.PlaybackControl ->
            GlanceModifier.clickable(actionRunCallback<TogglePlaybackAction>())
    }

    GlanceTheme {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .then(tapModifier)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = state.label(context),
                style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Medium),
            )
        }
    }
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
@Preview(widthDp = 250, heightDp = 40)
private fun MediaWidgetPlayingPreview() {
    MediaWidgetContent(LocalContext.current, WidgetDisplayState.PlaybackControl(isPlaying = true))
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Composable
@Preview(widthDp = 250, heightDp = 40)
private fun MediaWidgetPausedPreview() {
    MediaWidgetContent(LocalContext.current, WidgetDisplayState.PlaybackControl(isPlaying = false))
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
