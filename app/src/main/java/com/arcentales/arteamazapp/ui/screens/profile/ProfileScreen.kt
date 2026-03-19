package com.arcentales.arteamazapp.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcentales.arteamazapp.domain.model.User
import com.arcentales.arteamazapp.domain.model.UserRole
import com.arcentales.arteamazapp.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    currentUser: User?,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    var showSignOutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Perfil", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SuperficieOscura)
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // Avatar
            Box(
                Modifier.size(90.dp).clip(CircleShape).background(Verde40),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    currentUser?.displayName?.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                    fontSize = 36.sp, fontWeight = FontWeight.Bold, color = FondoOscuro
                )
            }

            Text(currentUser?.displayName ?: "Usuario", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(currentUser?.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Rol badge
            val (roleLabel, roleColor) = when (currentUser?.role) {
                UserRole.ADMIN -> "Administrador" to Verde80
                UserRole.STAFF -> "Staff"          to Dorado80
                else           -> "Usuario"        to MaterialTheme.colorScheme.outline
            }
            Surface(
                color = roleColor.copy(alpha = .15f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    roleLabel, color = roleColor, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Divider(Modifier.padding(vertical = 4.dp))

            // Opciones
            ProfileOption(Icons.Default.ConfirmationNumber, "Mis Tickets", onClick = {})
            ProfileOption(Icons.Default.Notifications, "Notificaciones", onClick = {})
            ProfileOption(Icons.Default.Help, "Ayuda", onClick = {})

            Divider(Modifier.padding(vertical = 4.dp))

            // Cerrar sesión
            OutlinedButton(
                onClick = { showSignOutDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ColorError)
            ) {
                Icon(Icons.Default.Logout, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title  = { Text("¿Cerrar sesión?") },
            text   = { Text("Se cerrará tu sesión actual.") },
            confirmButton = {
                TextButton(onClick = { showSignOutDialog = false; onSignOut() }) {
                    Text("Salir", color = ColorError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ProfileOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape  = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SuperficieMedia),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Verde80, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}
