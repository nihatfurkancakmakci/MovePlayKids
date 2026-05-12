package com.moveplaykids.ui.screens.games.runner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moveplaykids.ui.components.KidsActionButton

/** Paylaşılan "Yapım Aşamasında" bileşeni — dodge ve soccer ekranları da kullanır */
@Composable
fun ComingSoonCard(
    emoji: String,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
) {
    Card(
        modifier = Modifier.padding(32.dp),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.15f)
        ),
    ) {
        Column(
            modifier = Modifier.padding(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(emoji, style = MaterialTheme.typography.displayLarge)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            KidsActionButton(
                text = "⬅️ Geri",
                onClick = onBack,
                color = Color.White.copy(alpha = 0.3f),
            )
        }
    }
}
