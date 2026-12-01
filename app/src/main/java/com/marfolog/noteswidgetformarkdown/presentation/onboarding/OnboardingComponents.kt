package com.marfolog.noteswidgetformarkdown.presentation.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.marfolog.noteswidgetformarkdown.R

/** Navy of the launcher icon's background, behind its light foreground. */
private val LOGO_BACKGROUND = Color(0xFF061B2A)

@Composable
internal fun OnboardingHeader(position: Int, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(LOGO_BACKGROUND)
        ) {
            Image(painter = painterResource(R.drawable.ic_launcher_foreground), contentDescription = null)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.onboarding_step_counter, position, count),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        repeat(count) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (index < position) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            )
        }
    }
}

/**
 * Scrollable body above buttons that stay at the bottom, so a small screen never hides them. Below
 * [SHORT_SCREEN_DP] (landscape) the buttons scroll with the body instead, because a pinned button
 * column would leave the body only a sliver.
 */
@Composable
internal fun ColumnScope.StepLayout(
    @StringRes titleRes: Int,
    @StringRes bodyRes: Int,
    content: @Composable ColumnScope.() -> Unit,
    buttons: @Composable ColumnScope.() -> Unit,
    subtitle: String? = null
) {
    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (maxHeight < SHORT_SCREEN_DP.dp) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                StepHeader(titleRes, bodyRes, subtitle)
                content()
                Spacer(modifier = Modifier.height(16.dp))
                buttons()
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    StepHeader(titleRes, bodyRes, subtitle)
                    content()
                }
                Spacer(modifier = Modifier.height(16.dp))
                buttons()
            }
        }
    }
}

private const val SHORT_SCREEN_DP = 480

@Composable
private fun StepHeader(@StringRes titleRes: Int, @StringRes bodyRes: Int, subtitle: String? = null) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
    if (subtitle != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = stringResource(bodyRes),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(24.dp))
}

@Composable
internal fun StatusCard(icon: ImageVector, title: String?, text: String, warning: Boolean = false) {
    val container = if (warning) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
    val content = if (warning) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
    Surface(color = container, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = content)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                if (title != null) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, color = content)
                }
                Text(text = text, style = MaterialTheme.typography.bodyMedium, color = content, textAlign = TextAlign.Start)
            }
        }
    }
}

/** One answer of a pick-one question: nothing is selected until the user taps one. */
@Composable
internal fun ChoiceCard(
    selected: Boolean,
    @StringRes titleRes: Int,
    onSelect: () -> Unit,
    @StringRes descRes: Int? = null,
    compact: Boolean = false,
    preview: (@Composable () -> Unit)? = null
) = ChoiceCard(
    selected = selected,
    title = stringResource(titleRes),
    onSelect = onSelect,
    description = descRes?.let { stringResource(it) },
    compact = compact,
    preview = preview
)

/** The same card for an answer whose words are only known at runtime, such as a folder's name. */
@Composable
internal fun ChoiceCard(
    selected: Boolean,
    title: String,
    onSelect: () -> Unit,
    description: String? = null,
    compact: Boolean = false,
    preview: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        val space = if (compact) 12.dp else 16.dp
        Row(
            modifier = Modifier.padding(space),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space)
        ) {
            preview?.invoke()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (description != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            RadioButton(selected = selected, onClick = null)
        }
    }
}
