package com.hiago.desempenho.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.ui.components.EmptyState

/** Aba que ainda vai ser construída. */
@Composable
fun ComingSoon(emoji: String, title: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.Top) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
        EmptyState(emoji = emoji, title = "Em construção", text = text, modifier = Modifier.padding(top = 48.dp))
    }
}
