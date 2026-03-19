package com.arcentales.arteamazapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arcentales.arteamazapp.data.repository.AuthRepository
import com.arcentales.arteamazapp.data.repository.EventRepository
import com.arcentales.arteamazapp.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class EventViewModel @Inject constructor(
    private val eventRepo: EventRepository,
    private val authRepo: AuthRepository
) : ViewModel() {

    // ── Listas ─────────────────────────────────────────────────────────────

    val publishedEvents: StateFlow<List<Event>> = eventRepo.getPublishedEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allEvents: StateFlow<List<Event>> = eventRepo.getAllEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ── Evento seleccionado ────────────────────────────────────────────────

    private val _selectedEvent = MutableStateFlow<Event?>(null)
    val selectedEvent: StateFlow<Event?> = _selectedEvent.asStateFlow()

    private val _ticketTypes = MutableStateFlow<List<TicketType>>(emptyList())
    val ticketTypes: StateFlow<List<TicketType>> = _ticketTypes.asStateFlow()

    // ── UI State ───────────────────────────────────────────────────────────

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _actionSuccess = MutableStateFlow(false)
    val actionSuccess: StateFlow<Boolean> = _actionSuccess.asStateFlow()

    // ── Acciones ───────────────────────────────────────────────────────────

    fun selectEvent(event: Event) {
        _selectedEvent.value = event
        viewModelScope.launch {
            eventRepo.getTicketTypes(event.id).collect { _ticketTypes.value = it }
        }
    }

    fun loadEvent(id: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val ev = eventRepo.getEvent(id)
            _selectedEvent.value = ev
            if (ev != null) {
                eventRepo.getTicketTypes(ev.id).collect { _ticketTypes.value = it }
            }
            _isLoading.value = false
        }
    }

    fun createEvent(
        title: String, description: String,
        startAt: Date, venueName: String, venueAddress: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            val event = Event(
                title = title, description = description,
                startAt = startAt, venueName = venueName,
                venueAddress = venueAddress,
                organizerId = authRepo.uid ?: "",
                status = EventStatus.DRAFT
            )
            eventRepo.createEvent(event)
                .onSuccess { _actionSuccess.value = true }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun updateEventStatus(id: String, status: EventStatus) {
        viewModelScope.launch {
            eventRepo.updateEventStatus(id, status)
                .onFailure { _error.value = it.message }
        }
    }

    fun createTicketType(eventId: String, name: String, price: Double, capacity: Int, description: String = "") {
        viewModelScope.launch {
            _isLoading.value = true
            val tt = TicketType(
                eventId = eventId, name = name,
                price = price, capacity = capacity,
                description = description, currency = "PEN"
            )
            eventRepo.createTicketType(tt)
                .onSuccess { _actionSuccess.value = true }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun deleteTicketType(eventId: String, typeId: String) {
        viewModelScope.launch {
            eventRepo.deleteTicketType(eventId, typeId)
                .onFailure { _error.value = it.message }
        }
    }

    fun clearError() { _error.value = null }
    fun clearSuccess() { _actionSuccess.value = false }
}
