package com.arcentales.arteamazapp.data.repository

import com.arcentales.arteamazapp.data.model.toEvent
import com.arcentales.arteamazapp.data.model.toMap
import com.arcentales.arteamazapp.data.model.toTicketType
import com.arcentales.arteamazapp.domain.model.Event
import com.arcentales.arteamazapp.domain.model.EventStatus
import com.arcentales.arteamazapp.domain.model.TicketType
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val eventsCol = firestore.collection("events")

    // ── Eventos ────────────────────────────────────────────────────────────

    fun getPublishedEvents(): Flow<List<Event>> = callbackFlow {
        val listener = eventsCol
            .whereEqualTo("status", EventStatus.PUBLISHED.name)
            .orderBy("startAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.mapNotNull {
                    runCatching { it.toEvent() }.getOrNull()
                } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    fun getAllEvents(): Flow<List<Event>> = callbackFlow {
        val listener = eventsCol
            .orderBy("startAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.mapNotNull {
                    runCatching { it.toEvent() }.getOrNull()
                } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    suspend fun getEvent(id: String): Event? =
        eventsCol.document(id).get().await()
            .let { if (it.exists()) it.toEvent() else null }

    suspend fun createEvent(event: Event): Result<String> = runCatching {
        val ref = eventsCol.add(event.toMap()).await()
        ref.id
    }

    suspend fun updateEvent(event: Event): Result<Unit> = runCatching {
        eventsCol.document(event.id).set(event.toMap()).await()
    }

    suspend fun updateEventStatus(id: String, status: EventStatus): Result<Unit> = runCatching {
        eventsCol.document(id).update("status", status.name).await()
    }

    suspend fun deleteEvent(id: String): Result<Unit> = runCatching {
        eventsCol.document(id).delete().await()
    }

    // ── Tipos de Ticket ────────────────────────────────────────────────────

    fun getTicketTypes(eventId: String): Flow<List<TicketType>> = callbackFlow {
        val listener = eventsCol.document(eventId).collection("ticketTypes")
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.mapNotNull {
                    runCatching { it.toTicketType() }.getOrNull()
                } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    suspend fun createTicketType(ticketType: TicketType): Result<String> = runCatching {
        val ref = eventsCol.document(ticketType.eventId)
            .collection("ticketTypes")
            .add(ticketType.toMap()).await()
        ref.id
    }

    suspend fun updateTicketType(ticketType: TicketType): Result<Unit> = runCatching {
        eventsCol.document(ticketType.eventId)
            .collection("ticketTypes")
            .document(ticketType.id)
            .set(ticketType.toMap()).await()
    }

    suspend fun deleteTicketType(eventId: String, typeId: String): Result<Unit> = runCatching {
        eventsCol.document(eventId).collection("ticketTypes").document(typeId).delete().await()
    }
}
