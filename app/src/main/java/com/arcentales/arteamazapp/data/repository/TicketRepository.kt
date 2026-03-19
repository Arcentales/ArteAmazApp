package com.arcentales.arteamazapp.data.repository

import com.arcentales.arteamazapp.data.model.toOrder
import com.arcentales.arteamazapp.data.model.toTicket
import com.arcentales.arteamazapp.domain.model.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TicketRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions
) {
    private val ticketsCol = firestore.collection("tickets")
    private val ordersCol  = firestore.collection("orders")

    // ── Tickets del usuario ────────────────────────────────────────────────

    fun getUserTickets(userId: String): Flow<List<Ticket>> = callbackFlow {
        val listener = ticketsCol
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.mapNotNull {
                    runCatching { it.toTicket() }.getOrNull()
                } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    fun getEventTickets(eventId: String): Flow<List<Ticket>> = callbackFlow {
        val listener = ticketsCol
            .whereEqualTo("eventId", eventId)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.mapNotNull {
                    runCatching { it.toTicket() }.getOrNull()
                } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    suspend fun getTicketByCode(code: String): Ticket? =
        ticketsCol.whereEqualTo("code", code).get().await()
            .documents.firstOrNull()?.toTicket()

    // ── Órdenes ────────────────────────────────────────────────────────────

    fun getUserOrders(userId: String): Flow<List<Order>> = callbackFlow {
        val listener = ordersCol
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.mapNotNull {
                    runCatching { it.toOrder() }.getOrNull()
                } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    // ── Cloud Functions ────────────────────────────────────────────────────

    /**
     * Llama a la Cloud Function `createOrderAndTickets`.
     * Controla cupos atómicamente y genera tickets únicos.
     */
    suspend fun purchaseTickets(
        eventId: String,
        ticketTypeId: String,
        quantity: Int,
        userId: String
    ): Result<List<String>> = runCatching {
        val data = mapOf(
            "eventId"      to eventId,
            "ticketTypeId" to ticketTypeId,
            "quantity"     to quantity,
            "userId"       to userId
        )
        val result = functions
            .getHttpsCallable("createOrderAndTickets")
            .call(data).await()

        @Suppress("UNCHECKED_CAST")
        (result.getData() as? Map<*, *>)
            ?.get("ticketIds") as? List<String> ?: emptyList()
    }

    /**
     * Llama a `getWalletSaveUrl` para obtener el enlace de Google Wallet.
     */
    suspend fun getWalletSaveUrl(ticketId: String): Result<String> = runCatching {
        val result = functions
            .getHttpsCallable("getWalletSaveUrl")
            .call(mapOf("ticketId" to ticketId)).await()

        @Suppress("UNCHECKED_CAST")
        (result.getData() as? Map<*, *>)?.get("saveUrl") as? String
            ?: error("No saveUrl returned")
    }

    /**
     * Llama a `scanTicket` para validar un código QR en el ingreso.
     */
    suspend fun scanTicket(code: String, staffId: String): Result<ScanResult> = runCatching {
        val result = functions
            .getHttpsCallable("scanTicket")
            .call(mapOf("code" to code, "staffId" to staffId)).await()

        @Suppress("UNCHECKED_CAST")
        val map = result.getData() as? Map<*, *> ?: error("Empty response")
        ScanResult(
            success      = map["success"] as? Boolean ?: false,
            message      = map["message"] as? String ?: "",
            attendeeName = map["attendeeName"] as? String ?: ""
        )
    }
}
