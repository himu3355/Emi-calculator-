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
    val savedLoans: StateFlow<List<SavedLoan>> = repository.allSavedLoans.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Dark Mode settings
    private var _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // Biometric lock configurations
    private val sharedPrefs = application.getSharedPreferences("home_loan_emi_prefs", Context.MODE_PRIVATE)
    
    private val _isBiometricEnabled = MutableStateFlow(sharedPrefs.getBoolean("biometric_enabled", false))
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isAppLocked = MutableStateFlow(sharedPrefs.getBoolean("biometric_enabled", false))
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    init {
        // Initial setup run
        recalculate()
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
    fun saveCurrentLoanProfile(title: String, context: Context) {
        val p = principalInput.toDoubleOrNull() ?: 0.0
        val r = interestRateInput.toDoubleOrNull() ?: 0.0
        val t = tenureYearsInput.toIntOrNull() ?: 0
        val tax = taxRateInput.toDoubleOrNull() ?: 0.0

        if (p <= 0 || r <= 0 || t <= 0) {
            Toast.makeText(context, "Please enter valid fields first", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch {
            repository.insertLoan(
                SavedLoan(
                    title = title.ifBlank { "Loan Report" },
                    principal = p,
                    interestRate = r,
                    tenureYears = t,
                    taxRate = tax,
                    currency = _selectedCurrency.value.code
                )
            )
            Toast.makeText(context, Localization.get("save_success", _currentLanguage.value), Toast.LENGTH_SHORT).show()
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
        viewModelScope.launch {
            repository.deleteLoan(profile)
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
