package com.arcentales.arteamazapp.ui.screens.events

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.arcentales.arteamazapp.domain.model.*
import com.arcentales.arteamazapp.ui.theme.*
import com.arcentales.arteamazapp.ui.viewmodel.EventViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    eventId: String,
    currentUser: User?,
    onBack: () -> Unit,
    onBuyTicket: (String, String) -> Unit,
    onManageTypes: (String) -> Unit,
    onScan: (String) -> Unit,
    vm: EventViewModel = hiltViewModel()
) {
    val isAdmin  = currentUser?.role == UserRole.ADMIN
    val isStaff  = currentUser?.role == UserRole.STAFF
    val event    by vm.selectedEvent.collectAsState()
    val types    by vm.ticketTypes.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val fmt = SimpleDateFormat("EEEE, dd 'de' MMMM yyyy • HH:mm", Locale("es", "PE"))

    LaunchedEffect(eventId) { vm.loadEvent(eventId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(event?.title ?: "Evento", maxLines = 1) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                actions = {
                    if (isAdmin) {
                        IconButton(onClick = { onManageTypes(eventId) }) {
                            Icon(Icons.Default.ConfirmationNumber, "Gestionar tickets", tint = Dorado80)
                        }
                    }
                    if (isAdmin || isStaff) {
                        IconButton(onClick = { onScan(eventId) }) {
                            Icon(Icons.Default.QrCodeScanner, "Escanear", tint = Verde80)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SuperficieOscura)
            )
        }
    ) { padding ->
        if (isLoading || event == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }

        val ev = event!!
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp, top = padding.calculateTopPadding())) {

            // Imagen
            item {
                if (!ev.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ev.imageUrl, contentDescription = ev.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(220.dp)
                    )
                }
            }

            item {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(ev.status.name)
                        // Admin: cambiar estado
                        if (isAdmin) {
                            Spacer(Modifier.width(8.dp))
                            var menuOpen by remember { mutableStateOf(false) }
                            TextButton(onClick = { menuOpen = true }) { Text("Cambiar estado", color = Dorado80) }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                EventStatus.values().forEach { s ->
                                    DropdownMenuItem(
                                        text = { Text(s.name) },
                                        onClick = { vm.updateEventStatus(eventId, s); menuOpen = false }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(ev.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    InfoRow(Icons.Default.Schedule, fmt.format(ev.startAt))
                    Spacer(Modifier.height(4.dp))
                    InfoRow(Icons.Default.LocationOn, "${ev.venueName} — ${ev.venueAddress}")
                    if (ev.description.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(ev.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Tipos de Ticket", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Verde80)
                }
            }

            if (types.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No hay tipos de ticket disponibles", color = MaterialTheme.colorScheme.outline)
                    }
                }
            } else {
                items(types) { tt ->
                    TicketTypeCard(
                        tt       = tt,
                        canBuy   = !isAdmin && !isStaff && ev.status == EventStatus.PUBLISHED,
                        onBuy    = { onBuyTicket(eventId, tt.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun TicketTypeCard(tt: TicketType, canBuy: Boolean, onBuy: () -> Unit) {
    Card(
        shape  = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieMedia),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tt.name, fontWeight = FontWeight.SemiBold)
                if (tt.description.isNotBlank()) Text(tt.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("S/ %.2f".format(tt.price), color = Dorado80, fontWeight = FontWeight.Bold)
                Text(
                    if (tt.isSoldOut) "Agotado" else "${tt.available} disponibles",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tt.isSoldOut) ColorError else ColorExito
                )
            }
            if (canBuy && !tt.isSoldOut) {
                Spacer(Modifier.width(8.dp))
                Button(onClick = onBuy, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Comprar")
                }
            }
        }
    }
}
