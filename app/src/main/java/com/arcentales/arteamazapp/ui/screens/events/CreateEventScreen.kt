package com.arcentales.arteamazapp.ui.screens.events

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.arcentales.arteamazapp.ui.theme.*
import com.arcentales.arteamazapp.ui.viewmodel.EventViewModel
import java.util.*

// ── Crear Evento ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventScreen(
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    vm: EventViewModel = hiltViewModel()
) {
    val isLoading    by vm.isLoading.collectAsState()
    val actionSuccess by vm.actionSuccess.collectAsState()
    val error        by vm.error.collectAsState()

    var title        by remember { mutableStateOf("") }
    var description  by remember { mutableStateOf("") }
    var venueName    by remember { mutableStateOf("") }
    var venueAddress by remember { mutableStateOf("") }

    LaunchedEffect(actionSuccess) { if (actionSuccess) { vm.clearSuccess(); onSuccess() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo Evento", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SuperficieOscura)
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EventTextField(title, { title = it }, "Título del evento *", Icons.Default.Title)
            EventTextField(description, { description = it }, "Descripción", Icons.Default.Description, maxLines = 4)
            EventTextField(venueName, { venueName = it }, "Nombre del lugar *", Icons.Default.LocationOn)
            EventTextField(venueAddress, { venueAddress = it }, "Dirección *", Icons.Default.Map)

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = {
                    vm.createEvent(title, description, Date(), venueName, venueAddress)
                },
                enabled  = title.isNotBlank() && venueName.isNotBlank() && venueAddress.isNotBlank() && !isLoading,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text("Crear Evento", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ── Gestionar Tipos de Ticket ─────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageTicketTypesScreen(
    eventId: String,
    onBack: () -> Unit,
    vm: EventViewModel = hiltViewModel()
) {
    val types        by vm.ticketTypes.collectAsState()
    val isLoading    by vm.isLoading.collectAsState()
    val actionSuccess by vm.actionSuccess.collectAsState()

    var name        by remember { mutableStateOf("") }
    var price       by remember { mutableStateOf("") }
    var capacity    by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var showForm    by remember { mutableStateOf(false) }

    LaunchedEffect(eventId) { vm.loadEvent(eventId) }
    LaunchedEffect(actionSuccess) { if (actionSuccess) { vm.clearSuccess(); showForm = false; name=""; price=""; capacity=""; description="" } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tipos de Ticket", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = { showForm = !showForm }) {
                        Icon(if (showForm) Icons.Default.Close else Icons.Default.Add, null, tint = Verde80)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SuperficieOscura)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

            // Formulario para nuevo tipo
            if (showForm) {
                Card(
                    shape  = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SuperficieMedia)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Nuevo tipo de ticket", fontWeight = FontWeight.Bold, color = Verde80)
                        EventTextField(name, { name = it }, "Nombre *", Icons.Default.Label)
                        EventTextField(description, { description = it }, "Descripción", Icons.Default.Notes)
                        EventTextField(price, { price = it }, "Precio (S/)*", Icons.Default.AttachMoney, keyboardType = KeyboardType.Decimal)
                        EventTextField(capacity, { capacity = it }, "Capacidad *", Icons.Default.People, keyboardType = KeyboardType.Number)
                        Button(
                            onClick = {
                                vm.createTicketType(
                                    eventId, name,
                                    price.toDoubleOrNull() ?: 0.0,
                                    capacity.toIntOrNull() ?: 0,
                                    description
                                )
                            },
                            enabled  = name.isNotBlank() && price.isNotBlank() && capacity.isNotBlank() && !isLoading,
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)
                        ) { Text("Agregar") }
                    }
                }
            }

            // Lista existente
            types.forEach { tt ->
                Card(
                    shape  = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SuperficieMedia),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(tt.name, fontWeight = FontWeight.SemiBold)
                            Text("S/ %.2f  •  Cap: ${tt.capacity}  •  Vendidos: ${tt.sold}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.deleteTicketType(eventId, tt.id) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Delete, null, tint = ColorError, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

// ── Helper ────────────────────────────────────────────────────────────────────

@Composable
private fun EventTextField(
    value: String, onValueChange: (String) -> Unit,
    label: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    maxLines: Int = 1, keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        label = { Text(label) }, leadingIcon = { Icon(icon, null) },
        maxLines = maxLines, singleLine = maxLines == 1,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
    )
}
