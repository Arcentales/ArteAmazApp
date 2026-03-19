package com.arcentales.arteamazapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arcentales.arteamazapp.data.repository.AuthRepository
import com.arcentales.arteamazapp.data.repository.TicketRepository
import com.arcentales.arteamazapp.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TicketViewModel @Inject constructor(
    private val ticketRepo: TicketRepository,
    private val authRepo: AuthRepository
) : ViewModel() {

    val userTickets: StateFlow<List<Ticket>> = authRepo.currentUser
        .filterNotNull()
        .flatMapLatest { ticketRepo.getUserTickets(it.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _purchaseSuccess = MutableStateFlow(false)
    val purchaseSuccess: StateFlow<Boolean> = _purchaseSuccess.asStateFlow()

    private val _walletUrl = MutableStateFlow<String?>(null)
    val walletUrl: StateFlow<String?> = _walletUrl.asStateFlow()

    private val _scanResult = MutableStateFlow<ScanResult?>(null)
    val scanResult: StateFlow<ScanResult?> = _scanResult.asStateFlow()

    // ── Compra ─────────────────────────────────────────────────────────────

    fun purchaseTickets(eventId: String, ticketTypeId: String, quantity: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            val uid = authRepo.uid ?: run {
                _error.value = "Debes iniciar sesión"
                _isLoading.value = false
                return@launch
            }
            ticketRepo.purchaseTickets(eventId, ticketTypeId, quantity, uid)
                .onSuccess { _purchaseSuccess.value = true }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    // ── Google Wallet ──────────────────────────────────────────────────────

    fun getWalletSaveUrl(ticketId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            ticketRepo.getWalletSaveUrl(ticketId)
                .onSuccess { _walletUrl.value = it }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    // ── Escaneo QR ─────────────────────────────────────────────────────────

    fun scanTicket(code: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val staffId = authRepo.uid ?: ""
            ticketRepo.scanTicket(code, staffId)
                .onSuccess { _scanResult.value = it }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun clearScanResult() { _scanResult.value = null }
    fun clearError() { _error.value = null }
    fun clearPurchaseSuccess() { _purchaseSuccess.value = false }
    fun clearWalletUrl() { _walletUrl.value = null }
}
