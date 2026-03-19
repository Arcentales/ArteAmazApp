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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.arcentales.arteamazapp.domain.model.Event
import com.arcentales.arteamazapp.domain.model.User
import com.arcentales.arteamazapp.domain.model.UserRole
import com.arcentales.arteamazapp.ui.theme.*
import com.arcentales.arteamazapp.ui.viewmodel.EventViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventListScreen(
    currentUser: User?,
    onEventClick: (Event) -> Unit,
    onCreateClick: () -> Unit,
    onMyTickets: () -> Unit,
    onProfile: () -> Unit,
    onScanClick: (String) -> Unit,
    vm: EventViewModel = hiltViewModel()
) {
    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isStaff = currentUser?.role == UserRole.STAFF

    val events by (if (isAdmin) vm.allEvents else vm.publishedEvents).collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.TheaterComedy, null, tint = Verde80, modifier = Modifier.size(26.dp))
                        Text("Arte Amaz", fontWeight = FontWeight.ExtraBold, color = Verde80)
                    }
                },
                actions = {
                    if (!isAdmin && !isStaff) {
                        IconButton(onClick = onMyTickets) {
                            Icon(Icons.Default.ConfirmationNumber, "Mis Tickets", tint = Dorado80)
                        }
                    }
                    IconButton(onClick = onProfile) {
                        Icon(Icons.Default.AccountCircle, "Perfil")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SuperficieOscura)
            )
        },
        floatingActionButton = {
            if (isAdmin) {
                ExtendedFloatingActionButton(
                    onClick = onCreateClick,
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text("Nuevo Evento") },
                    containerColor = Verde40
                )
            }
        }
    ) { padding ->
        if (events.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.EventBusy, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    Text("No hay eventos disponibles", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = 88.dp, start = 16.dp, end = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(events, key = { it.id }) { event ->
                    EventCard(
                        event = event,
                        isAdmin = isAdmin,
                        isStaff = isStaff,
                        onClick = { onEventClick(event) },
                        onScan  = { onScanClick(event.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun EventCard(
    event: Event,
    isAdmin: Boolean,
    isStaff: Boolean,
    onClick: () -> Unit,
    onScan: () -> Unit
) {
    val fmt = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("es", "PE"))

    Card(
        onClick = onClick,
        shape  = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieMedia),
        elevation = CardDefaults.cardElevation(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Imagen de portada
        if (!event.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = event.imageUrl,
                contentDescription = event.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp)
            )
        } else {
            Box(
                Modifier.fillMaxWidth().height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.TheaterComedy, null, tint = Verde80, modifier = Modifier.size(48.dp))
            }
        }

        Column(Modifier.padding(14.dp)) {
            // Status badge
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(event.status.name)
                Spacer(Modifier.weight(1f))
                if (isAdmin || isStaff) {
                    IconButton(onClick = onScan, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.QrCodeScanner, "Escanear", tint = Dorado80, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.width(4.dp))
                Text(fmt.format(event.startAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.width(4.dp))
                Text(event.venueName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun StatusBadge(status: String) {
    val (label, color) = when (status) {
        "PUBLISHED"  -> "Publicado" to ColorExito
        "DRAFT"      -> "Borrador"  to ColorAdvertencia
        "CANCELLED"  -> "Cancelado" to ColorError
        "FINISHED"   -> "Finalizado" to MaterialTheme.colorScheme.outline
        else -> status to MaterialTheme.colorScheme.outline
    }
    Surface(color = color.copy(alpha = .18f), shape = RoundedCornerShape(6.dp)) {
        Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}
