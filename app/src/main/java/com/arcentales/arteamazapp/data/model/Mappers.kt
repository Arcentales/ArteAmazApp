package com.arcentales.arteamazapp.data.model

import com.arcentales.arteamazapp.domain.model.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.util.Date

// ── Extensiones para convertir DocumentSnapshot → Domain model ───────────────

fun DocumentSnapshot.toEvent(): Event = Event(
    id          = id,
    title       = getString("title") ?: "",
    description = getString("description") ?: "",
    startAt     = getTimestamp("startAt")?.toDate() ?: Date(),
    endAt       = getTimestamp("endAt")?.toDate(),
    venueName   = getString("venueName") ?: "",
    venueAddress= getString("venueAddress") ?: "",
    imageUrl    = getString("imageUrl"),
    status      = runCatching { EventStatus.valueOf(getString("status") ?: "") }
                    .getOrDefault(EventStatus.DRAFT),
    walletClassId = getString("walletClassId") ?: "",
    organizerId   = getString("organizerId") ?: ""
)

fun DocumentSnapshot.toTicketType(): TicketType = TicketType(
    id       = id,
    eventId  = getString("eventId") ?: "",
    name     = getString("name") ?: "",
    description = getString("description") ?: "",
    price    = getDouble("price") ?: 0.0,
    currency = getString("currency") ?: "PEN",
    capacity = getLong("capacity")?.toInt() ?: 0,
    sold     = getLong("sold")?.toInt() ?: 0
)

fun DocumentSnapshot.toTicket(): Ticket = Ticket(
    id            = id,
    ticketTypeId  = getString("ticketTypeId") ?: "",
    ticketTypeName= getString("ticketTypeName") ?: "",
    eventId       = getString("eventId") ?: "",
    eventTitle    = getString("eventTitle") ?: "",
    userId        = getString("userId") ?: "",
    orderId       = getString("orderId") ?: "",
    code          = getString("code") ?: "",
    status        = runCatching { TicketStatus.valueOf(getString("status") ?: "") }
                      .getOrDefault(TicketStatus.ISSUED),
    usedAt        = getTimestamp("usedAt")?.toDate(),
    walletObjectId= getString("walletObjectId") ?: "",
    walletSaveUrl = getString("walletSaveUrl") ?: "",
    createdAt     = getTimestamp("createdAt")?.toDate() ?: Date()
)

fun DocumentSnapshot.toOrder(): Order = Order(
    id           = id,
    userId       = getString("userId") ?: "",
    eventId      = getString("eventId") ?: "",
    ticketTypeId = getString("ticketTypeId") ?: "",
    quantity     = getLong("quantity")?.toInt() ?: 1,
    status       = runCatching { OrderStatus.valueOf(getString("status") ?: "") }
                     .getOrDefault(OrderStatus.PENDING),
    total        = getDouble("total") ?: 0.0,
    currency     = getString("currency") ?: "PEN",
    createdAt    = getTimestamp("createdAt")?.toDate() ?: Date()
)

fun DocumentSnapshot.toUser(): com.arcentales.arteamazapp.domain.model.User =
    com.arcentales.arteamazapp.domain.model.User(
        uid         = id,
        email       = getString("email") ?: "",
        displayName = getString("displayName") ?: "",
        role        = runCatching { UserRole.valueOf(getString("role") ?: "") }
                        .getOrDefault(UserRole.USER),
        photoUrl    = getString("photoUrl")
    )

// ── Domain → Map para Firestore ───────────────────────────────────────────────

fun Event.toMap(): Map<String, Any?> = mapOf(
    "title"        to title,
    "description"  to description,
    "startAt"      to Timestamp(startAt),
    "endAt"        to endAt?.let { Timestamp(it) },
    "venueName"    to venueName,
    "venueAddress" to venueAddress,
    "imageUrl"     to imageUrl,
    "status"       to status.name,
    "walletClassId" to walletClassId,
    "organizerId"  to organizerId
)

fun TicketType.toMap(): Map<String, Any?> = mapOf(
    "eventId"     to eventId,
    "name"        to name,
    "description" to description,
    "price"       to price,
    "currency"    to currency,
    "capacity"    to capacity,
    "sold"        to sold
)
