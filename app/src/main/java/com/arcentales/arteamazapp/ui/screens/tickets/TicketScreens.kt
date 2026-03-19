package com.arcentales.arteamazapp.ui.screens.tickets

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.arcentales.arteamazapp.domain.model.Ticket
import com.arcentales.arteamazapp.domain.model.TicketStatus
import com.arcentales.arteamazapp.ui.theme.*
import com.arcentales.arteamazapp.ui.viewmodel.TicketViewModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.SimpleDateFormat
import java.util.*

// ── Pantalla de Compra ────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseScreen(
    eventId: String,
    ticketTypeId: String,
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    vm: TicketViewModel = hiltViewModel()
) {
    val isLoading      by vm.isLoading.collectAsState()
    val purchaseSuccess by vm.purchaseSuccess.collectAsState()
    val error          by vm.error.collectAsState()
    var quantity       by remember { mutableStateOf(1) }

    LaunchedEffect(purchaseSuccess) { if (purchaseSuccess) { vm.clearPurchaseSuccess(); onSuccess() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Comprar Ticket", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SuperficieOscura)
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.ConfirmationNumber, null, tint = Dorado80, modifier = Modifier.size(64.dp))
            Text("¿Cuántos tickets deseas?", style = MaterialTheme.typography.titleMedium)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                IconButton(onClick = { if (quantity > 1) quantity-- }, enabled = quantity > 1) {
                    Icon(Icons.Default.Remove, null)
                }
                Text("$quantity", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { if (quantity < 10) quantity++ }) {
                    Icon(Icons.Default.Add, null)
                }
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick  = { vm.purchaseTickets(eventId, ticketTypeId, quantity) },
                enabled  = !isLoading,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(12.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = Verde40)
            ) {
                if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text("Confirmar compra • $quantity entrada${if (quantity != 1) "s" else ""}", fontWeight = FontWeight.Bold)
            }

            TextButton(onClick = onBack) { Text("Cancelar", color = ColorError) }
        }
    }
}

// ── Mis Tickets ───────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyTicketsScreen(
    onBack: () -> Unit,
    onTicketClick: (Ticket) -> Unit,
    vm: TicketViewModel = hiltViewModel()
) {
    val tickets by vm.userTickets.collectAsState()
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale("es","PE"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis Tickets", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SuperficieOscura)
            )
        }
    ) { padding ->
        if (tickets.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ConfirmationNumber, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    Text("No tienes tickets aún", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(padding)
            ) {
                items(tickets, key = { it.id }) { ticket ->
                    TicketCard(ticket = ticket, onClick = { onTicketClick(ticket) })
                }
            }
        }
    }
}

@Composable
fun TicketCard(ticket: Ticket, onClick: () -> Unit) {
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale("es","PE"))
    Card(
        onClick = onClick,
        shape  = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieMedia),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.ConfirmationNumber,
                null,
                tint = when (ticket.status) {
                    TicketStatus.ISSUED   -> Verde80
                    TicketStatus.USED     -> MaterialTheme.colorScheme.outline
                    TicketStatus.REFUNDED -> ColorError
                },
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ticket.eventTitle, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(ticket.ticketTypeName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(fmt.format(ticket.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
            TicketStatusBadge(ticket.status)
        }
    }
}

@Composable
fun TicketStatusBadge(status: TicketStatus) {
    val (label, color) = when (status) {
        TicketStatus.ISSUED   -> "Válido"     to ColorExito
        TicketStatus.USED     -> "Usado"      to MaterialTheme.colorScheme.outline
        TicketStatus.REFUNDED -> "Reembolsado" to ColorError
    }
    Surface(color = color.copy(alpha = .18f), shape = RoundedCornerShape(6.dp)) {
        Text(label, color = color, fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}

// ── Detalle del Ticket con QR ─────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketDetailScreen(
    ticketId: String,
    onBack: () -> Unit,
    vm: TicketViewModel = hiltViewModel()
) {
    val context    = LocalContext.current
    val tickets    by vm.userTickets.collectAsState()
    val isLoading  by vm.isLoading.collectAsState()
    val walletUrl  by vm.walletUrl.collectAsState()

    val ticket = tickets.find { it.id == ticketId }
    val fmt = SimpleDateFormat("dd 'de' MMMM yyyy • HH:mm", Locale("es","PE"))

    // Abrir Google Wallet URL
    LaunchedEffect(walletUrl) {
        walletUrl?.let { url ->
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            vm.clearWalletUrl()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Ticket", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SuperficieOscura)
            )
        }
    ) { padding ->
        if (ticket == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }

        Column(
            Modifier.padding(padding).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // QR Code
            val qrBitmap = remember(ticket.code) { generateQrBitmap(ticket.code) }
            qrBitmap?.let {
                Card(shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(6.dp)) {
                    Image(it.asImageBitmap(), contentDescription = "QR Ticket", modifier = Modifier.size(220.dp).padding(12.dp))
                }
            }

            Text(ticket.code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)

            // Datos
            Card(
                shape  = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SuperficieMedia),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TicketInfoRow("Evento",     ticket.eventTitle)
                    TicketInfoRow("Tipo",       ticket.ticketTypeName)
                    TicketInfoRow("Estado",     ticket.status.name)
                    ticket.usedAt?.let { TicketInfoRow("Usado el", fmt.format(it)) }
                }
            }

            TicketStatusBadge(ticket.status)

            // Botón Google Wallet
            if (ticket.status == TicketStatus.ISSUED) {
                Button(
                    onClick  = { vm.getWalletSaveUrl(ticket.id) },
                    enabled  = !isLoading,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = Dorado40)
                ) {
                    Icon(Icons.Default.Wallet, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar en Google Wallet", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TicketInfoRow(label: String, value: String) {
    Row {
        Text("$label: ", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ── Generador QR con ZXing ────────────────────────────────────────────────────

fun generateQrBitmap(content: String, size: Int = 512): Bitmap? {
    return try {
        val bits = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
        val bmp  = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) for (y in 0 until size)
            bmp.setPixel(x, y, if (bits[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        bmp
    } catch (e: Exception) { null }
}
