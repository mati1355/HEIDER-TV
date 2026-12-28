package com.heider.tv.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.heider.tv.data.local.ChannelEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    username: String,
    channels: List<ChannelEntity>,
    onChannelClick: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onSyncChannels: () -> Unit,
    onLogout: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Todos") }

    val filters = listOf(
        "Todos", "Favoritos", "Colombia", "Latinoamérica", "Estados Unidos", "España",
        "Noticias", "Deportes", "Películas", "Música", "Entretenimiento", "Infantil", "Religión", "Cultura y educación"
    )

    val filtered = remember(channels, searchQuery, selectedFilter) {
        channels.filter { ch ->
            val matchesQuery = searchQuery.isBlank() ||
                ch.name.contains(searchQuery, ignoreCase = true) ||
                ch.category.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "Todos" -> true
                "Favoritos" -> ch.isFavorite
                "Colombia", "Latinoamérica", "Estados Unidos", "España" -> ch.country == selectedFilter
                else -> ch.category == selectedFilter
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        containerColor = Color(0xFF0B1020),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF151C32)),
                title = {
                    Column {
                        Text("HEIDER TV", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                        Text("Usuario: $username • ${filtered.size} canales", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }
                },
                actions = {
                    IconButton(onClick = onSyncChannels) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar canales", tint = Color.White)
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, contentDescription = "Cerrar sesión", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Buscar canal o categoría...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.streamUrl }) { channel ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF151C32)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onChannelClick(channel) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(channel.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                Text("${channel.country} • ${channel.category}", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            }
                            IconButton(onClick = { onToggleFavorite(channel) }) {
                                Icon(
                                    imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorito",
                                    tint = if (channel.isFavorite) Color(0xFFF43F5E) else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
