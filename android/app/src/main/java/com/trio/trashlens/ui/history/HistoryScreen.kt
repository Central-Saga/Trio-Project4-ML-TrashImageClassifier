package com.trio.trashlens.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Riwayat Pemindaian", fontSize = 24.sp, fontWeight = FontWeight.Bold)

        when (val state = uiState) {
            is HistoryUiState.Loading -> Text("Memuat...")
            is HistoryUiState.Error -> Text(state.message)
            is HistoryUiState.Empty -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        CardDefaults.cardColors(
                            containerColor =
                                androidx.compose.ui.graphics
                                    .Color(0xFFEAF3EE),
                        ),
                ) {
                    androidx.compose.foundation.layout.Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Belum ada riwayat pemindaian.", fontSize = 16.sp)
                    }
                }
            }
            is HistoryUiState.Ready -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.records) { record ->
                        HistoryItem(record)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryItem(record: com.trio.trashlens.domain.model.ScanRecord) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    androidx.compose.ui.graphics
                        .Color(0xFFEAF3EE),
            ),
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = record.label.replaceFirstChar { it.uppercase() },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Keyakinan ${formatPercent(record.confidence)} • ${formatTime(record.createdAtEpochMillis)}",
                fontSize = 14.sp,
                color =
                    androidx.compose.ui.graphics
                        .Color(0xFF68766F),
            )
        }
    }
}

private fun formatPercent(value: Float): String = "%.1f%%".format(value * 100)

private fun formatTime(epochMillis: Long): String {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = epochMillis
    return java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.getDefault()).format(cal.time)
}
