package com.jhaiian.clint.settings.supportclint

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jhaiian.clint.R
import com.jhaiian.clint.settings.common.SettingsRow
import com.jhaiian.clint.settings.common.SettingsScreenScaffold
import com.jhaiian.clint.settings.common.SettingsSection
import com.jhaiian.clint.ui.theme.LocalClintColors

@Composable
fun SupportClintScreen(
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onViewSupportersClick: () -> Unit
) {
    val colors = LocalClintColors.current
    Column(Modifier.fillMaxSize()) {
        SupportClintToolbar(onBack = onBack)
        Box(Modifier.weight(1f)) {
            SettingsScreenScaffold {
                SettingsSection(colors.cardBackground) {
                    SettingsRow(
                        icon = Icons.Filled.Groups,
                        title = stringResource(R.string.support_clint_view_supporters_title),
                        summary = stringResource(R.string.support_clint_view_supporters_summary),
                        colors = colors,
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportClintToolbar(onBack: () -> Unit) {
    val colors = LocalClintColors.current
    Surface(color = colors.background, modifier = Modifier.statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = colors.onSurface)
            }
            Text(
                stringResource(R.string.support_clint_title),
                color = colors.onSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
        }
    }
}
