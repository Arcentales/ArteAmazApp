package com.arcentales.arteamazapp.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.util.Date

// ── Roles ─────────────────────────────────────────────────────────────────────
enum class UserRole { ADMIN, STAFF, USER }

// ── Usuario ───────────────────────────────────────────────────────────────────
data class User(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: UserRole = UserRole.USER,
    val photoUrl: String? = null
)

// ── Evento ────────────────────────────────────────────────────────────────────
@Parcelize
data class Event(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val startAt: Date = Date(),
    val endAt: Date? = null,
    val venueName: String = "",
    val venueAddress: String = "",
    val imageUrl: String? = null,
    val status: EventStatus = EventStatus.DRAFT,
    val walletClassId: String = "",
    val organizerId: String = ""
) : Parcelable

enum class EventStatus { DRAFT, PUBLISHED, CANCELLED, FINISHED }

// ── Tipo de Ticket ────────────────────────────────────────────────────────────
@Parcelize
data class TicketType(
    val id: String = "",
    val eventId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val currency: String = "PEN",
    val capacity: Int = 0,
    val sold: Int = 0
) : Parcelable {
    val available: Int get() = capacity - sold
    val isSoldOut: Boolean get() = available <= 0
}

// ── Orden ─────────────────────────────────────────────────────────────────────
data class Order(
    val id: String = "",
    val userId: String = "",
    val eventId: String = "",
    val ticketTypeId: String = "",
    val quantity: Int = 1,
    val status: OrderStatus = OrderStatus.PENDING,
    val total: Double = 0.0,
    val currency: String = "PEN",
    val createdAt: Date = Date()
)

enum class OrderStatus { PENDING, CONFIRMED, CANCELLED, REFUNDED }

// ── Ticket ────────────────────────────────────────────────────────────────────
data class Ticket(
    val id: String = "",
    val ticketTypeId: String = "",
    val ticketTypeName: String = "",
    val eventId: String = "",
    val eventTitle: String = "",
    val userId: String = "",
    val orderId: String = "",
    val code: String = "",
    val status: TicketStatus = TicketStatus.ISSUED,
    val usedAt: Date? = null,
    val walletObjectId: String = "",
    val walletSaveUrl: String = "",
    val createdAt: Date = Date()
)

enum class TicketStatus { ISSUED, USED, REFUNDED }

// ── Resultado de escaneo ──────────────────────────────────────────────────────
data class ScanResult(
    val success: Boolean,
    val message: String,
    val ticket: Ticket? = null,
    val attendeeName: String = ""
)
