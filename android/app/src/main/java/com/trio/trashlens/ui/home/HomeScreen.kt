package com.trio.trashlens.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val CATEGORIES =
    listOf(
        "Cardboard" to "Kardus dan kemasan kertas.",
        "Glass" to "Botol dan wadah kaca.",
        "Metal" to "Kaleng dan logam.",
        "Paper" to "Kertas dan majalah.",
        "Plastic" to "Botol dan kemasan plastik.",
        "Trash" to "Sampah campuran.",
    )

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "EcoScan",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Klasifikasi sampah langsung di perangkat, tanpa jaringan.",
            fontSize = 16.sp,
        )

        when (val state = uiState) {
            is HomeUiState.Loading -> Text("Memuat ringkasan...")

            is HomeUiState.Error -> Text(state.message)

            is HomeUiState.Ready -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        CardDefaults.cardColors(
                            containerColor =
                                androidx.compose.ui.graphics
                                    .Color(0xFFEAF3EE),
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("Total Pemindaian: ${state.totalScans}", fontSize = 16.sp)
                        Text(
                            text = "Kategori Terbanyak: ${state.topLabel ?: "-"}",
                            fontSize = 16.sp,
                        )
                    }
                }

                Text("Kategori Sampah", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

                CATEGORIES.forEach { (label, description) ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            Text(description, fontSize = 14.sp)
                        }
                    }
                }

                Text("Tips", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text =
                        "Pisahkan sampah organik, dapat didaur ulang, dan residu " +
                            "sebelum membuangnya.",
                    fontSize = 14.sp,
                )
            }
        }
    }
}
