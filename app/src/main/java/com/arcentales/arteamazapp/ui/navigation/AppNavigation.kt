package com.arcentales.arteamazapp.ui.navigation

import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.*
import androidx.navigation.compose.*
import com.arcentales.arteamazapp.domain.model.UserRole
import com.arcentales.arteamazapp.ui.screens.auth.LoginScreen
import com.arcentales.arteamazapp.ui.screens.auth.RegisterScreen
import com.arcentales.arteamazapp.ui.screens.events.*
import com.arcentales.arteamazapp.ui.screens.tickets.*
import com.arcentales.arteamazapp.ui.screens.scanner.ScannerScreen
import com.arcentales.arteamazapp.ui.screens.profile.ProfileScreen
import com.arcentales.arteamazapp.ui.viewmodel.AuthViewModel

// ── Rutas ──────────────────────────────────────────────────────────────────────
sealed class Screen(val route: String) {
    // Auth
    object Login    : Screen("login")
    object Register : Screen("register")

    // Eventos
    object EventList   : Screen("events")
    object EventDetail : Screen("event_detail/{eventId}") {
        fun go(id: String) = "event_detail/$id"
    }
    object CreateEvent : Screen("create_event")
    object ManageTicketTypes : Screen("manage_ticket_types/{eventId}") {
        fun go(id: String) = "manage_ticket_types/$id"
    }

    // Tickets del usuario
    object MyTickets   : Screen("my_tickets")
    object TicketDetail: Screen("ticket_detail/{ticketId}") {
        fun go(id: String) = "ticket_detail/$id"
    }

    // Compra
    object Purchase : Screen("purchase/{eventId}/{ticketTypeId}") {
        fun go(eventId: String, ttId: String) = "purchase/$eventId/$ttId"
    }

    // Escaneo QR (Staff/Admin)
    object Scanner : Screen("scanner/{eventId}") {
        fun go(eventId: String) = "scanner/$eventId"
    }

    // Perfil
    object Profile : Screen("profile")
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = hiltViewModel()
    val currentUser by authViewModel.currentUser.collectAsState()

    // Determinar pantalla de inicio según estado de auth
    val startDestination = if (currentUser != null) Screen.EventList.route
                           else Screen.Login.route

    NavHost(navController = navController, startDestination = startDestination) {

        // ── AUTH ──────────────────────────────────────────────────────────
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess  = { navController.navigate(Screen.EventList.route) {
                    popUpTo(Screen.Login.route) { inclusive = true }
                }},
                onGoToRegister  = { navController.navigate(Screen.Register.route) }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = { navController.navigate(Screen.EventList.route) {
                    popUpTo(Screen.Login.route) { inclusive = true }
                }},
                onGoToLogin = { navController.popBackStack() }
            )
        }

        // ── EVENTOS ───────────────────────────────────────────────────────
        composable(Screen.EventList.route) {
            EventListScreen(
                currentUser  = currentUser,
                onEventClick = { navController.navigate(Screen.EventDetail.go(it.id)) },
                onCreateClick= { navController.navigate(Screen.CreateEvent.route) },
                onMyTickets  = { navController.navigate(Screen.MyTickets.route) },
                onProfile    = { navController.navigate(Screen.Profile.route) },
                onScanClick  = { navController.navigate(Screen.Scanner.go(it)) }
            )
        }

        composable(
            Screen.EventDetail.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType })
        ) { back ->
            EventDetailScreen(
                eventId       = back.arguments?.getString("eventId") ?: "",
                currentUser   = currentUser,
                onBack        = { navController.popBackStack() },
                onBuyTicket   = { eid, ttid -> navController.navigate(Screen.Purchase.go(eid, ttid)) },
                onManageTypes = { navController.navigate(Screen.ManageTicketTypes.go(it)) },
                onScan        = { navController.navigate(Screen.Scanner.go(it)) }
            )
        }

        composable(Screen.CreateEvent.route) {
            CreateEventScreen(
                onBack    = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() }
            )
        }

        composable(
            Screen.ManageTicketTypes.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType })
        ) { back ->
            ManageTicketTypesScreen(
                eventId = back.arguments?.getString("eventId") ?: "",
                onBack  = { navController.popBackStack() }
            )
        }

        // ── TICKETS ───────────────────────────────────────────────────────
        composable(Screen.MyTickets.route) {
            MyTicketsScreen(
                onBack        = { navController.popBackStack() },
                onTicketClick = { navController.navigate(Screen.TicketDetail.go(it.id)) }
            )
        }

        composable(
            Screen.TicketDetail.route,
            arguments = listOf(navArgument("ticketId") { type = NavType.StringType })
        ) { back ->
            TicketDetailScreen(
                ticketId = back.arguments?.getString("ticketId") ?: "",
                onBack   = { navController.popBackStack() }
            )
        }

        composable(
            Screen.Purchase.route,
            arguments = listOf(
                navArgument("eventId")      { type = NavType.StringType },
                navArgument("ticketTypeId") { type = NavType.StringType }
            )
        ) { back ->
            PurchaseScreen(
                eventId      = back.arguments?.getString("eventId") ?: "",
                ticketTypeId = back.arguments?.getString("ticketTypeId") ?: "",
                onBack       = { navController.popBackStack() },
                onSuccess    = {
                    navController.navigate(Screen.MyTickets.route) {
                        popUpTo(Screen.EventList.route)
                    }
                }
            )
        }

        // ── SCANNER ───────────────────────────────────────────────────────
        composable(
            Screen.Scanner.route,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType })
        ) { back ->
            ScannerScreen(
                eventId = back.arguments?.getString("eventId") ?: "",
                onBack  = { navController.popBackStack() }
            )
        }

        // ── PERFIL ────────────────────────────────────────────────────────
        composable(Screen.Profile.route) {
            ProfileScreen(
                currentUser = currentUser,
                onBack      = { navController.popBackStack() },
                onSignOut   = {
                    authViewModel.signOut()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
