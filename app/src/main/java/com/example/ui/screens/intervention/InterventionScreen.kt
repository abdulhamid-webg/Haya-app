package com.example.ui.screens.intervention

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaEmblem
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.IslamicGoldDivider
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.theme.WarmAlabaster

@Composable
fun InterventionScreen(
    reason: String,
    remainingText: String,
    sessionStatusText: String,
    onReturnHome: () -> Unit
) {
    val ext = HayaThemeTokens.extended

    Scaffold(
        containerColor = ext.heroStart,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(ext.heroStart, ext.heroEnd)))
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HayaEmblem(size = 64.dp, primaryColor = ext.goldAccent)
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(id = R.string.intervention_arabic),
                    fontFamily = NotoNaskhArabicFontFamily,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = ext.goldAccent,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(id = R.string.intervention_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = WarmAlabaster,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                IslamicGoldDivider(modifier = Modifier.padding(horizontal = 42.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(id = R.string.intervention_message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = WarmAlabaster.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))
                HayaCard(containerColor = MaterialTheme.colorScheme.surface) {
                    RowDetail("Restriction Reason", reason)
                    Spacer(modifier = Modifier.height(8.dp))
                    RowDetail("Remaining Duration", remainingText)
                    Spacer(modifier = Modifier.height(8.dp))
                    RowDetail("Focus Status", sessionStatusText)
                    Spacer(modifier = Modifier.height(10.dp))
                    HayaStatusBadge(label = "TRANSPARENT ANDROID POLICY", tone = BadgeTone.GOLD)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(id = R.string.intervention_system_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onReturnHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("intervention_return_home_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("Return to Haya Dashboard")
                }
            }
        }
    }
}

@Composable
private fun RowDetail(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
