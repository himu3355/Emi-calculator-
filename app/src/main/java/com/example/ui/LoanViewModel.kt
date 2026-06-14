package com.example.ui

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.LoanDatabase
import com.example.data.LoanRepository
import com.example.data.SavedLoan
import com.example.data.api.CloudLoan
import com.example.data.api.SyncServiceClient
import com.example.util.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val rateVsUsd: Double
)

class LoanViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LoanDatabase.getDatabase(application)
    private val repository = LoanRepository(database.savedLoanDao)
    private val sharedPrefs = application.getSharedPreferences("home_loan_emi_prefs", Context.MODE_PRIVATE)

    // Current State values
    var principalInput by mutableStateOf("100000")
    var interestRateInput by mutableStateOf("7.5")
    var tenureYearsInput by mutableStateOf("20")
    var taxRateInput by mutableStateOf("18.0") // Standard service tax e.g. 18%

    // Language selection
    private val _currentLanguage = MutableStateFlow(AppLanguage.ENGLISH)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    // Currencies list & chosen index
    val currencyOptions = listOf(
        CurrencyOption("USD", "$", 1.0),
        CurrencyOption("INR", "₹", 83.5),
        CurrencyOption("EUR", "€", 0.92),
        CurrencyOption("GBP", "£", 0.79),
        CurrencyOption("AED", "د.إ", 3.67)
    )
    private val _selectedCurrency = MutableStateFlow(currencyOptions[0]) // USD default
    val selectedCurrency: StateFlow<CurrencyOption> = _selectedCurrency.asStateFlow()

    // Calculated Loan Output
    private val _calculatedResult = MutableStateFlow<LoanResult?>(null)
    val calculatedResult: StateFlow<LoanResult?> = _calculatedResult.asStateFlow()

    // Rate Comparison scenarios
    private val _rateScenarios = MutableStateFlow<List<ScenarioResult>>(emptyList())
    val rateScenarios: StateFlow<List<ScenarioResult>> = _rateScenarios.asStateFlow()

    // Persistent Saved Loans from database
    private val _userLoansState = MutableStateFlow<List<SavedLoan>>(emptyList())
    val savedLoans: StateFlow<List<SavedLoan>> = _userLoansState.asStateFlow()

    // Dark Mode settings
    private var _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // Biometric lock configurations
    private val _isBiometricEnabled = MutableStateFlow(sharedPrefs.getBoolean("biometric_enabled", false))
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isAppLocked = MutableStateFlow(sharedPrefs.getBoolean("biometric_enabled", false))
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    // Authentication and synchronization state
    private val syncServiceClient = SyncServiceClient(application)

    private val _currentUserEmail = MutableStateFlow<String?>(sharedPrefs.getString("auth_user_email", null))
    val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

    private val _authToken = MutableStateFlow<String?>(sharedPrefs.getString("auth_token", null))
    val authToken: StateFlow<String?> = _authToken.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _syncLog = MutableStateFlow<List<String>>(emptyList())
    val syncLog: StateFlow<List<String>> = _syncLog.asStateFlow()

    private val _isRegisterMode = MutableStateFlow(false)
    val isRegisterMode: StateFlow<Boolean> = _isRegisterMode.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    init {
        // Initial setup run
        recalculate()
        observeLoansForCurrentUser()
    }

    fun recalculate() {
        val p = principalInput.toDoubleOrNull() ?: 0.0
        val r = interestRateInput.toDoubleOrNull() ?: 0.0
        val t = tenureYearsInput.toIntOrNull() ?: 0
        val tax = taxRateInput.toDoubleOrNull() ?: 0.0

        if (p > 0 && r > 0 && t > 0) {
            val res = LoanCalculator.calculate(p, r, t, tax)
            _calculatedResult.value = res

            // Also update graph comparison interest scenarios
            _rateScenarios.value = LoanCalculator.generateScenarios(p, r, t, tax)
        } else {
            _calculatedResult.value = null
            _rateScenarios.value = emptyList()
        }
    }

    // Toggle app theme
    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    // Set custom Dark Mode state directly
    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
    }

    // Swapping app language
    fun setLanguage(language: AppLanguage) {
        _currentLanguage.value = language
    }

    // Select Currency (with real-time conversion togglable)
    fun setCurrency(option: CurrencyOption, convertValues: Boolean = false) {
        val oldOpt = _selectedCurrency.value
        _selectedCurrency.value = option

        if (convertValues && oldOpt != option) {
            // Apply conversion multiplier to the inputs
            val principalVal = principalInput.toDoubleOrNull() ?: 0.0
            if (principalVal > 0) {
                // Convert principal from old currency rate to new currency rate
                val usdVal = principalVal / oldOpt.rateVsUsd
                val newVal = usdVal * option.rateVsUsd
                principalInput = String.format("%.0f", newVal)
                recalculate()
            }
        } else {
            // Just update the visual state indicator (labels change, numbers stay as inputed)
            recalculate()
        }
    }

    // Biometrics controls
    fun setBiometricSettings(enabled: Boolean) {
        sharedPrefs.edit().putBoolean("biometric_enabled", enabled).apply()
        _isBiometricEnabled.value = enabled
    }

    fun unlockApp() {
        _isAppLocked.value = false
    }

    fun lockApp() {
        if (_isBiometricEnabled.value) {
            _isAppLocked.value = true
        }
    }

    // Database integrations
    fun observeLoansForCurrentUser() {
        viewModelScope.launch {
            val email = _currentUserEmail.value
            val loansFlow = if (email == null) {
                repository.getGuestLoans()
            } else {
                repository.getLoansForUser(email)
            }
            loansFlow.collect {
                _userLoansState.value = it
            }
        }
    }

    fun saveCurrentLoanProfile(title: String, context: Context) {
        val p = principalInput.toDoubleOrNull() ?: 0.0
        val r = interestRateInput.toDoubleOrNull() ?: 0.0
        val t = tenureYearsInput.toIntOrNull() ?: 0
        val tax = taxRateInput.toDoubleOrNull() ?: 0.0

        if (p <= 0 || r <= 0 || t <= 0) {
            Toast.makeText(context, "Please enter valid fields first", Toast.LENGTH_SHORT).show()
            return
        }

        val email = _currentUserEmail.value
        val syncState = if (email == null) "SYNCED" else "PENDING"

        viewModelScope.launch {
            repository.insertLoan(
                SavedLoan(
                    title = title.ifBlank { "Loan Report" },
                    principal = p,
                    interestRate = r,
                    tenureYears = t,
                    taxRate = tax,
                    currency = _selectedCurrency.value.code,
                    userEmail = email,
                    syncStatus = syncState
                )
            )
            Toast.makeText(context, Localization.get("save_success", _currentLanguage.value), Toast.LENGTH_SHORT).show()
            
            // Auto sync changes
            if (email != null) {
                triggerSyncSilent()
            }
        }
    }

    fun loadSavedLoanProfile(profile: SavedLoan) {
        principalInput = profile.principal.toString()
        interestRateInput = profile.interestRate.toString()
        tenureYearsInput = profile.tenureYears.toString()
        taxRateInput = profile.taxRate.toString()
        
        // Match saved currency option
        val matchingCurrency = currencyOptions.firstOrNull { it.code == profile.currency }
        if (matchingCurrency != null) {
            _selectedCurrency.value = matchingCurrency
        }
        recalculate()
    }

    fun deleteSavedProfile(profile: SavedLoan) {
        val email = _currentUserEmail.value
        viewModelScope.launch {
            repository.deleteLoan(profile)
            if (email != null) {
                triggerSyncSilent()
            }
        }
    }

    // Authentication and Sync actions
    fun toggleAuthMode() {
        _isRegisterMode.value = !_isRegisterMode.value
        _authError.value = null
    }

    private fun addSyncLog(message: String) {
        val current = _syncLog.value.toMutableList()
        current.add(0, "[Local Log] $message")
        _syncLog.value = current.take(10)
    }

    fun handleAuthSubmit(emailInput: String, passInput: String, context: Context) {
        _authError.value = null
        if (emailInput.isBlank() || !emailInput.contains("@") || passInput.length < 4) {
            _authError.value = "Enter a valid email and minimum 4-character password."
            return
        }

        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = if (_isRegisterMode.value) "Registering account..." else "Logging in..."
            
            val response = if (_isRegisterMode.value) {
                syncServiceClient.registerUser(emailInput, passInput)
            } else {
                syncServiceClient.loginUser(emailInput, passInput)
            }

            if (response.success && response.token != null) {
                _currentUserEmail.value = response.email
                _authToken.value = response.token
                
                sharedPrefs.edit()
                    .putString("auth_user_email", response.email)
                    .putString("auth_token", response.token)
                    .apply()

                addSyncLog("Authenticated as ${response.email}")
                Toast.makeText(context, response.message, Toast.LENGTH_SHORT).show()
                
                observeLoansForCurrentUser()
                triggerSync(context)
            } else {
                _authError.value = response.message
            }
            _isSyncing.value = false
        }
    }

    fun handleLogOut() {
        val email = _currentUserEmail.value
        if (email != null) {
            addSyncLog("Session ended for $email")
        }
        _currentUserEmail.value = null
        _authToken.value = null
        sharedPrefs.edit()
            .remove("auth_user_email")
            .remove("auth_token")
            .apply()

        observeLoansForCurrentUser()
    }

    fun triggerSync(context: Context) {
        val email = _currentUserEmail.value ?: return
        val token = _authToken.value ?: return

        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = "Synchronizing profiles..."
            addSyncLog("Connecting to cloud synchronization service...")

            val localLoans = _userLoansState.value
            val clientLoans = localLoans.map {
                CloudLoan(
                    title = it.title,
                    principal = it.principal,
                    interestRate = it.interestRate,
                    tenureYears = it.tenureYears,
                    taxRate = it.taxRate,
                    currency = it.currency,
                    timestamp = it.timestamp
                )
            }

            val result = syncServiceClient.synchronizeLoans(token, clientLoans)
            if (result.success) {
                repository.clearUserLoans(email)
                result.activeCloudLoans.forEach { cloud ->
                    repository.insertLoan(
                        SavedLoan(
                            title = cloud.title,
                            principal = cloud.principal,
                            interestRate = cloud.interestRate,
                            tenureYears = cloud.tenureYears,
                            taxRate = cloud.taxRate,
                            currency = cloud.currency,
                            timestamp = cloud.timestamp,
                            userEmail = email,
                            syncStatus = "SYNCED"
                        )
                    )
                }
                _syncMessage.value = result.message
                addSyncLog("Cloud synchronization completed.")
                addSyncLog("Successfully synced ${result.activeCloudLoans.size} profiles.")
                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
            } else {
                _syncMessage.value = result.message
                addSyncLog("Interrupted: ${result.message}")
                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
            }
            _isSyncing.value = false
        }
    }

    private suspend fun triggerSyncSilent() {
        val email = _currentUserEmail.value ?: return
        val token = _authToken.value ?: return

        val localLoans = _userLoansState.value
        val clientLoans = localLoans.map {
            CloudLoan(
                title = it.title,
                principal = it.principal,
                interestRate = it.interestRate,
                tenureYears = it.tenureYears,
                taxRate = it.taxRate,
                currency = it.currency,
                timestamp = it.timestamp
            )
        }

        val result = syncServiceClient.synchronizeLoans(token, clientLoans)
        if (result.success) {
            repository.clearUserLoans(email)
            result.activeCloudLoans.forEach { cloud ->
                repository.insertLoan(
                    SavedLoan(
                        title = cloud.title,
                        principal = cloud.principal,
                        interestRate = cloud.interestRate,
                        tenureYears = cloud.tenureYears,
                        taxRate = cloud.taxRate,
                        currency = cloud.currency,
                        timestamp = cloud.timestamp,
                        userEmail = email,
                        syncStatus = "SYNCED"
                    )
                )
            }
            addSyncLog("Quiet push update: successfully synced.")
        }
    }

    // PDF sharing and exports
    fun exportPdf(context: Context) {
        val res = _calculatedResult.value
        val p = principalInput.toDoubleOrNull() ?: 0.0
        val r = interestRateInput.toDoubleOrNull() ?: 0.0
        val t = tenureYearsInput.toIntOrNull() ?: 0
        val tax = taxRateInput.toDoubleOrNull() ?: 0.0

        if (res == null || p <= 0) {
            Toast.makeText(context, Localization.get("pdf_fail", _currentLanguage.value), Toast.LENGTH_SHORT).show()
            return
        }

        val destination = PdfExporter.exportLoanReport(
            context = context,
            principal = p,
            rate = r,
            years = t,
            taxPercent = tax,
            currencySymbol = _selectedCurrency.value.symbol,
            result = res,
            language = _currentLanguage.value
        )

        if (destination != null) {
            Toast.makeText(context, "${Localization.get("pdf_success", _currentLanguage.value)} ($destination)", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, Localization.get("pdf_fail", _currentLanguage.value), Toast.LENGTH_SHORT).show()
        }
    }
}

class LoanViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoanViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LoanViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
