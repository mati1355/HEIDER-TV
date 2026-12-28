package com.heider.tv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.heider.tv.data.local.ChannelEntity
import com.heider.tv.ui.player.PlayerScreen
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(
    username: String,
    channels: List<ChannelEntity>,
    onChannelClick: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onSyncChannels: () -> Unit,
    onImportM3u: (String, String) -> Unit = { _, _ -> },
    onLogout: () -> Unit
) {
    val menuItems = listOf(
        "TV",
        "DESTACADOS",
        "PELICULA",
        "SERIES",
        "KIDS",
        "ANIME",
        "FAVORITOS"
    )

    var selectedMenu by remember { mutableStateOf("TV") }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var customM3uUrl by remember { mutableStateOf("") }
    var customFolder by remember { mutableStateOf("TV") }
    var previewChannel by remember { mutableStateOf<ChannelEntity?>(null) }
    var currentTime by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
        while (true) {
            currentTime = formatter.format(Date())
            delay(15_000)
        }
    }

    val filteredChannels = remember(channels, selectedMenu, searchQuery) {
        channels
            .distinctBy { it.streamUrl }
            .filter { ch ->
                val cat = ch.category.orEmpty().uppercase(Locale.ROOT)
                val name = ch.name.orEmpty()
                val matchesMenu = when (selectedMenu) {
                    "FAVORITOS" -> ch.isFavorite
                    "PELICULA" -> cat == "PELICULA" || cat.contains("MOVIE") || cat.contains("CINE")
                    "SERIES" -> cat == "SERIES" || cat.contains("SERIE") || cat.contains("NOVELA")
                    "KIDS" -> cat == "KIDS" || cat.contains("INFANTIL") || cat.contains("CARTOON")
                    "ANIME" -> cat == "ANIME" || cat.contains("ANIMATION")
                    "DESTACADOS" -> cat == "DESTACADOS" || cat.contains("SPORT") || cat.contains("COLOMBIA")
                    else -> true
                }
                val matchesSearch = searchQuery.isBlank() ||
                    name.contains(searchQuery, ignoreCase = true) ||
                    cat.contains(searchQuery, ignoreCase = true)
                matchesMenu && matchesSearch
            }
    }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF070B14), Color(0xFF0D1526), Color(0xFF070B14))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "HEIDER",
                    color = Color(0xFF38BDF8),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = " TV",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "$selectedMenu • ${filteredChannels.size}",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showSearch) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .width(170.dp)
                            .height(44.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }

                IconButton(onClick = { showSearch = !showSearch }) {
                    Icon(
                        imageVector = if (showSearch) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = Color.White
                    )
                }
                IconButton(onClick = { showImportDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Agregar lista M3U",
                        tint = Color(0xFF38BDF8)
                    )
                }
                IconButton(onClick = onSyncChannels) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar canales",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onLogout) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Cerrar sesión ($username)",
                        tint = Color(0xFF94A3B8)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = currentTime,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .width(140.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(menuItems) { item ->
                    val isSelected = selectedMenu == item
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) Color(0xFF1E3A5F) else Color(0x66111827)
                            )
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) Color(0xFF38BDF8) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedMenu = item }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item == "FAVORITOS") Icons.Default.Star else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (isSelected) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item,
                            color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
            ) {
                val active = previewChannel
                if (active != null && active.streamUrl.isNotBlank()) {
                    key(active.streamUrl) {
                        PlayerScreen(
                            streamUrl = active.streamUrl,
                            onNextChannel = {
                                val idx = filteredChannels.indexOfFirst { it.streamUrl == active.streamUrl }
                                if (filteredChannels.isNotEmpty() && idx >= 0) {
                                    previewChannel = filteredChannels[(idx + 1) % filteredChannels.size]
                                }
                            },
                            onPreviousChannel = {
                                val idx = filteredChannels.indexOfFirst { it.streamUrl == active.streamUrl }
                                if (filteredChannels.isNotEmpty() && idx >= 0) {
                                    val prev = if (idx - 1 < 0) filteredChannels.lastIndex else idx - 1
                                    previewChannel = filteredChannels[prev]
                                }
                            },
                            onBack = { previewChannel = null }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xAA000000))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFEF4444))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = active.name.orEmpty(),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { onChannelClick(active) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xCC0F172A),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text("Pantalla completa", fontSize = 11.sp)
                    }
                } else {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (filteredChannels.isEmpty()) {
                                "Toca Actualizar para cargar canales"
                            } else {
                                "Toca un canal de la derecha para reproducir"
                            },
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                        if (filteredChannels.isEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = onSyncChannels) {
                                Text("Cargar canales")
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .width(210.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(
                    items = filteredChannels,
                    key = { index, ch -> "${index}_${ch.streamUrl}" }
                ) { _, ch ->
                    val isPlaying = previewChannel?.streamUrl == ch.streamUrl
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isPlaying) Color(0xFF1E3A5F) else Color(0x88111827)
                            )
                            .border(
                                width = if (isPlaying) 1.dp else 0.dp,
                                color = if (isPlaying) Color(0xFF38BDF8) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { previewChannel = ch }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0F172A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch.name.orEmpty().take(3).uppercase(Locale.ROOT),
                                color = Color(0xFF38BDF8),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ch.name.orEmpty(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ch.category.orEmpty().ifBlank { "TV" },
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(ch) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Favorito",
                                tint = if (ch.isFavorite) Color(0xFFFACC15) else Color(0xFF475569),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = Color(0xFF0F172A),
            title = { Text("Agregar lista M3U", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customM3uUrl,
                        onValueChange = { customM3uUrl = it },
                        label = { Text("Enlace .m3u") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Guardar en carpeta:", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(menuItems.filter { it != "FAVORITOS" }) { folder ->
                            val isChosen = customFolder == folder
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isChosen) Color(0xFF1E3A5F) else Color(0xFF1E293B))
                                    .border(
                                        width = 1.dp,
                                        color = if (isChosen) Color(0xFF38BDF8) else Color(0xFF334155),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { customFolder = folder }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = folder,
                                    color = Color.White,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onImportM3u(customM3uUrl, customFolder)
                    customM3uUrl = ""
                    showImportDialog = false
                }) {
                    Text("Importar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancelar", color = Color(0xFF94A3B8))
                }
            }
        )
    }
}
