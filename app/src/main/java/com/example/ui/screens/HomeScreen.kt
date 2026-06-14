package com.example.ui.screens

import android.app.Activity
import android.widget.Space
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.FragmentActivity
import com.example.data.SavedLoan
import com.example.ui.LoanViewModel
import com.example.ui.components.ScenarioGraph
import com.example.util.AppLanguage
import com.example.util.BiometricHelper
import com.example.util.Localization
import com.example.util.LoanResult
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Delete

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: LoanViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentLang by viewModel.currentLanguage.collectAsState()
    val currency by viewModel.selectedCurrency.collectAsState()
    val result by viewModel.calculatedResult.collectAsState()
    val scenarios by viewModel.rateScenarios.collectAsState()
    val savedLoans by viewModel.savedLoans.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val isAppLocked by viewModel.isAppLocked.collectAsState()

    var showLanguageMenu by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveTitleInput by remember { mutableStateOf("") }
    
    var showCurrencyConversionDialog by remember { mutableStateOf<com.example.ui.CurrencyOption?>(null) }

    // If biometric is enabled and the app is locked, show a full secure lock overlay
    if (isAppLocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "App Locked",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(100.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            CircleShape
                        )
                        .padding(20.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = Localization.get("app_title", currentLang),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = Localization.get("auth_reason", currentLang),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(36.dp))

                Button(
                    onClick = {
                        val activity = context as? FragmentActivity
                        if (activity != null) {
                            BiometricHelper.showBiometricPrompt(
                                activity = activity,
                                title = Localization.get("authenticate", currentLang),
                                subtitle = Localization.get("auth_reason", currentLang),
                                onSuccess = {
                                    viewModel.unlockApp()
                                },
                                onError = {
                                    // Handle errors silently or via toast
                                }
                            )
                        } else {
                            viewModel.unlockApp() // Debug safety fallback
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(50.dp)
                        .testTag("unlock_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Fingerprint, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = Localization.get("authenticate", currentLang))
                }
            }
        }
    } else {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                // Customized Header Toolbar with Dynamic Options
                LargeTopAppBar(
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Text(
                            text = Localization.get("app_title", currentLang),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 24.sp,
                                letterSpacing = (-0.5).sp
                            )
                        )
                    },
                    actions = {
                        // Language switcher drop-down indicator
                        Box {
                            IconButton(onClick = { showLanguageMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = "Change Language",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            DropdownMenu(
                                expanded = showLanguageMenu,
                                onDismissRequest = { showLanguageMenu = false }
                            ) {
                                AppLanguage.values().forEach { lang ->
                                    DropdownMenuItem(
                                        text = { Text(lang.displayName) },
                                        onClick = {
                                            viewModel.setLanguage(lang)
                                            showLanguageMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        // Light / Dark Mode Toggle Button
                        IconButton(onClick = { viewModel.toggleDarkMode() }) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Theme",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Lock Button displaying Authentication status
                        IconButton(
                            onClick = {
                                val hasBio = BiometricHelper.isBiometricAvailable(context)
                                if (hasBio) {
                                    viewModel.setBiometricSettings(!isBiometricEnabled)
                                    if (!isBiometricEnabled) {
                                        // Auto Lock demo trigger
                                        viewModel.lockApp()
                                    }
                                } else {
                                    // Toast alert
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isBiometricEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = "Biometric Security Status",
                                tint = if (isBiometricEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val isTablet = maxWidth > 720.dp

                if (isTablet) {
                    // Modern Tablet Dual Pane Split view
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Left Column: Parameters controller
                        Column(
                            modifier = Modifier
                                .weight(1.0f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            UserAccountCard(viewModel, currentLang, context)
                            ParametersCard(viewModel, currentLang, currency)
                            CurrencySelectionSection(viewModel, currency, currentLang) { opt ->
                                showCurrencyConversionDialog = opt
                            }
                            BiometricManagementCard(viewModel, currentLang, isBiometricEnabled, context)
                        }

                        // Right Column: Summary analysis & Amortizations
                        Column(
                            modifier = Modifier
                                .weight(1.2f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            SummaryWidget(result, currentLang, currency, viewModel) {
                                showSaveDialog = true
                            }
                            
                            if (scenarios.isNotEmpty()) {
                                ScenarioGraph(scenarios, viewModel.interestRateInput.toDoubleOrNull() ?: 0.0, currency.symbol)
                            }

                            InteractiveScheduleWidget(result, currentLang, currency)
                            SavedProfilesSection(savedLoans, viewModel, currentLang, currency)
                        }
                    }
                } else {
                    // Mobile Single Column Sequenced Layout
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ParametersCard(viewModel, currentLang, currency)
                        
                        CurrencySelectionSection(viewModel, currency, currentLang) { opt ->
                            showCurrencyConversionDialog = opt
                        }

                        SummaryWidget(result, currentLang, currency, viewModel) {
                            showSaveDialog = true
                        }

                        if (scenarios.isNotEmpty()) {
                            ScenarioGraph(scenarios, viewModel.interestRateInput.toDoubleOrNull() ?: 0.0, currency.symbol)
                        }

                        InteractiveScheduleWidget(result, currentLang, currency)
                        
                        UserAccountCard(viewModel, currentLang, context)
                        
                        SavedProfilesSection(savedLoans, viewModel, currentLang, currency)
                        
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                BiometricManagementCard(viewModel, currentLang, isBiometricEnabled, context)
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog 1: Saved loan profile nickname input
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(Localization.get("title_dialog", currentLang)) },
            text = {
                OutlinedTextField(
                    value = saveTitleInput,
                    onValueChange = { saveTitleInput = it },
                    placeholder = { Text(Localization.get("title_placeholder", currentLang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentLoanProfile(saveTitleInput, context)
                        saveTitleInput = ""
                        showSaveDialog = false
                    }
                ) {
                    Text(Localization.get("save", currentLang))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(Localization.get("cancel", currentLang))
                }
            }
        )
    }

    // Dialog 2: Currency Exchange Conversion option
    showCurrencyConversionDialog?.let { targetCurrency ->
        AlertDialog(
            onDismissRequest = { showCurrencyConversionDialog = null },
            title = { Text(Localization.get("currency_converter", currentLang)) },
            text = {
                Text("Do you want to convert the values mathematically using standard index rates, or update the symbol prefix ONLY?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setCurrency(targetCurrency, convertValues = true)
                        showCurrencyConversionDialog = null
                    }
                ) {
                    Text("Convert Amount")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.setCurrency(targetCurrency, convertValues = false)
                        showCurrencyConversionDialog = null
                    }
                ) {
                    Text("Symbol prefix ONLY")
                }
            }
        )
    }
}

// Sub-composed Components below:
@Composable
fun ParametersCard(
    viewModel: LoanViewModel,
    lang: AppLanguage,
    currency: com.example.ui.CurrencyOption
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Loan Parameters".uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.2.sp
                )
            )

            // 1. Principal Amount Field
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${Localization.get("loan_amount", lang)} (${currency.symbol})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${currency.symbol} ${String.format("%,.0f", viewModel.principalInput.toDoubleOrNull() ?: 0.0)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = viewModel.principalInput,
                    onValueChange = {
                        viewModel.principalInput = it
                        viewModel.recalculate()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("principal_input"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        Row(modifier = Modifier.padding(end = 8.dp)) {
                            TextButton(onClick = {
                                val cur = viewModel.principalInput.toDoubleOrNull() ?: 0.0
                                viewModel.principalInput = (cur + 50000).toInt().toString()
                                viewModel.recalculate()
                            }) {
                                Text("+50k", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                )
            }

            // 2. Annual Interest Rate
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Localization.get("interest_rate", lang),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${viewModel.interestRateInput} %",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = viewModel.interestRateInput,
                    onValueChange = {
                        viewModel.interestRateInput = it
                        viewModel.recalculate()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("interest_input"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        Row(modifier = Modifier.padding(end = 8.dp)) {
                            IconButton(onClick = {
                                val r = viewModel.interestRateInput.toDoubleOrNull() ?: 0.0
                                if (r > 0.25) {
                                    viewModel.interestRateInput = String.format("%.2f", r - 0.25)
                                    viewModel.recalculate()
                                }
                            }) {
                                Icon(imageVector = Icons.Default.Remove, contentDescription = "Decrease Rate")
                            }
                            IconButton(onClick = {
                                val r = viewModel.interestRateInput.toDoubleOrNull() ?: 0.0
                                viewModel.interestRateInput = String.format("%.2f", r + 0.25)
                                viewModel.recalculate()
                            }) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "Increase Rate")
                            }
                        }
                    }
                )
            }

            // 3. Tenure in Years
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Localization.get("tenure", lang),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${viewModel.tenureYearsInput} Years",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = viewModel.tenureYearsInput,
                    onValueChange = {
                        viewModel.tenureYearsInput = it
                        viewModel.recalculate()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("tenure_input"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        Row(modifier = Modifier.padding(end = 8.dp)) {
                            IconButton(onClick = {
                                val t = viewModel.tenureYearsInput.toIntOrNull() ?: 0
                                if (t > 1) {
                                    viewModel.tenureYearsInput = (t - 1).toString()
                                    viewModel.recalculate()
                                }
                            }) {
                                Icon(imageVector = Icons.Default.Remove, contentDescription = "Decrease Years")
                            }
                            IconButton(onClick = {
                                val t = viewModel.tenureYearsInput.toIntOrNull() ?: 0
                                viewModel.tenureYearsInput = (t + 1).toString()
                                viewModel.recalculate()
                            }) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "Increase Years")
                            }
                        }
                    }
                )
            }

            // 4. Tax Rate (%) applied to EMI
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Localization.get("tax_rate", lang),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${viewModel.taxRateInput} %",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Slider(
                    value = (viewModel.taxRateInput.toFloatOrNull() ?: 18.0f),
                    onValueChange = {
                        viewModel.taxRateInput = String.format("%.1f", it)
                        viewModel.recalculate()
                    },
                    valueRange = 0.0f..30.0f,
                    steps = 30,
                    modifier = Modifier.fillMaxWidth().testTag("tax_slider")
                )
                Text(
                    text = Localization.get("total_applied_tax", lang),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
fun CurrencySelectionSection(
    viewModel: LoanViewModel,
    selectedOption: com.example.ui.CurrencyOption,
    lang: AppLanguage,
    onRequestConversionChoice: (com.example.ui.CurrencyOption) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = Localization.get("currency_converter", lang).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.2.sp
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                viewModel.currencyOptions.forEach { opt ->
                    val isSelected = opt.code == selectedOption.code
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable {
                                if (opt.code != selectedOption.code) {
                                    onRequestConversionChoice(opt)
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${opt.symbol} ${opt.code}",
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryWidget(
    result: com.example.util.LoanResult? = null,
    lang: AppLanguage,
    currency: com.example.ui.CurrencyOption,
    viewModel: LoanViewModel,
    onSaveRequested: () -> Unit
) {
    val res = result ?: return
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = "Monthly Installment".uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.5.sp
                )
            )
            
            Spacer(modifier = Modifier.height(12.dp))

            // Large Monthly total outflow badge
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                val formattedStr = String.format("%,.2f", res.totalMonthlyPayment)
                val parts = formattedStr.split(".")
                val wholePart = parts.getOrNull(0) ?: ""
                val decimalPart = parts.getOrNull(1) ?: "00"
                
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Text(
                        text = "${currency.symbol}$wholePart",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontWeight = FontWeight.Light,
                            color = Color.White,
                            fontSize = 44.sp
                        )
                    )
                    Text(
                        text = ".$decimalPart",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Light,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 22.sp
                        ),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = Localization.get("monthly_emi", lang).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${currency.symbol}${String.format("%,.0f", res.baseMonthlyEmi)}",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 16.sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tax / EMI".uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "+${currency.symbol}${String.format("%,.2f", res.monthlyTax)}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Grid breakdown ratios
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricsProgressRow(
                    label = Localization.get("total_interest", lang),
                    value = "${currency.symbol} ${String.format("%,.0f", res.totalInterestPayable)}",
                    color = MaterialTheme.colorScheme.secondary,
                    progress = (res.totalInterestPayable / res.totalPayment).toFloat()
                )
                MetricsProgressRow(
                    label = Localization.get("total_tax", lang),
                    value = "${currency.symbol} ${String.format("%,.0f", res.totalTaxPayable)}",
                    color = MaterialTheme.colorScheme.tertiary,
                    progress = (res.totalTaxPayable / res.totalPayment).toFloat()
                )
                MetricsProgressRow(
                    label = "Total Loan Repayment",
                    value = "${currency.symbol} ${String.format("%,.0f", res.totalPayment)}",
                    color = MaterialTheme.colorScheme.primary,
                    progress = 1.0f
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveRequested,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = Localization.get("save_loan", lang), fontSize = 12.sp)
                }

                Button(
                    onClick = { viewModel.exportPdf(context) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = Localization.get("export_pdf", lang), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun MetricsProgressRow(
    label: String,
    value: String,
    color: Color,
    progress: Float
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
            Text(text = value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = progress.coerceIn(0f, 1f),
            color = color,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
fun InteractiveScheduleWidget(
    result: com.example.util.LoanResult? = null,
    lang: AppLanguage,
    currency: com.example.ui.CurrencyOption
) {
    val res = result ?: return
    var listType by remember { mutableStateOf(0) } // 0 = Yearly Breakdowns, 1 = Monthly Schedule
    var expandedYearIndex by remember { mutableStateOf(-1) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Localization.get("amortization_schedule", lang).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.2.sp
                    )
                )

                // Filter pills to swap yearly vs full monthly schedules
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TabPill(
                        label = Localization.get("yearly_schedule", lang),
                        selected = listType == 0
                    ) { listType = 0 }
                    TabPill(
                        label = Localization.get("monthly_schedule", lang),
                        selected = listType == 1
                    ) { listType = 1 }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (listType == 0) {
                    // Iterating over Years list
                    res.yearlySummary.forEachIndexed { index, yr ->
                        val isExpanded = expandedYearIndex == index
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isExpanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { expandedYearIndex = if (isExpanded) -1 else index }
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Year ${yr.yearNumber}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "- ${currency.symbol} ${String.format("%,.0f", yr.totalPaid)}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier.padding(start = 12.dp, top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    ScheduleSplitRow(Localization.get("principal", lang), "${currency.symbol} ${String.format("%,.0f", yr.principalPaid)}")
                                    ScheduleSplitRow(Localization.get("interest", lang), "${currency.symbol} ${String.format("%,.0f", yr.interestPaid)}")
                                    ScheduleSplitRow(Localization.get("tax", lang), "${currency.symbol} ${String.format("%,.0f", yr.taxPaid)}")
                                    ScheduleSplitRow(Localization.get("balance", lang), "${currency.symbol} ${String.format("%,.0f", yr.endingBalance)}")
                                }
                            }
                        }
                    }
                } else {
                    // Pre-limiting first 36 row list in view container, pointing user to PDF reports for fully complete records
                    res.schedule.take(36).forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Month ${row.monthNumber}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    text = "Principal: ${currency.symbol}${String.format("%.0f", row.principalPaid)} | Int: ${currency.symbol}${String.format("%.0f", row.interestPaid)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${currency.symbol}${String.format("%,.0f", row.totalPayment)}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Tax: ${currency.symbol}${String.format("%.0f", row.taxPaid)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                shape = CircleShape
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun ScheduleSplitRow(title: String, valStr: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
        Text(text = valStr, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun SavedProfilesSection(
    profiles: List<SavedLoan>,
    viewModel: LoanViewModel,
    lang: AppLanguage,
    currency: com.example.ui.CurrencyOption
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = Localization.get("saved_profiles", lang).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.2.sp
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (profiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Localization.get("no_profiles", lang),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profiles.forEach { profile ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                .clickable { viewModel.loadSavedLoanProfile(profile) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = profile.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${profile.currency} ${String.format("%,.0f", profile.principal)} | ${profile.interestRate}% | ${profile.tenureYears} yrs",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                            IconButton(onClick = { viewModel.deleteSavedProfile(profile) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Profile",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BiometricManagementCard(
    viewModel: LoanViewModel,
    lang: AppLanguage,
    enabled: Boolean,
    context: android.content.Context
) {
    val hasSystemBio = BiometricHelper.isBiometricAvailable(context)

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = Localization.get("biometric_security", lang),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = if (hasSystemBio) Localization.get("biometric_desc", lang) else "Biometrics not available on device",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = {
                if (hasSystemBio) {
                    viewModel.setBiometricSettings(it)
                }
            },
            enabled = hasSystemBio,
            modifier = Modifier.testTag("biometric_switch")
        )
    }
}

@Composable
fun UserAccountCard(
    viewModel: LoanViewModel,
    lang: AppLanguage,
    context: android.content.Context
) {
    val currentUserEmail by viewModel.currentUserEmail.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()
    val isRegisterMode by viewModel.isRegisterMode.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val syncLog by viewModel.syncLog.collectAsState()

    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header with Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (currentUserEmail != null) Icons.Default.Cloud else Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (currentUserEmail != null) "Cloud Sync Active".uppercase() else "User Accounts & Sync".uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.2.sp
                        )
                    )
                }
                
                if (currentUserEmail != null) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SYNCED",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (currentUserEmail == null) {
                // Anonymous Guest mode: Show Register/Login Inputs
                Text(
                    text = if (isRegisterMode) "Create an account to backup your loan profiles to the cloud and sync them across devices." else "Log in to load and synchronize your saved loan designs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Email Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Password (Min 4 chars)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )

                if (authError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = authError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { viewModel.toggleAuthMode() }
                    ) {
                        Text(
                            text = if (isRegisterMode) "Having an account? Log In" else "Create Account",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.handleAuthSubmit(emailInput, passwordInput, context)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("auth_submit_button"),
                        enabled = !isSyncing
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(if (isRegisterMode) "Sign Up" else "Log In")
                        }
                    }
                }
            } else {
                // Logged-in Cloud Active mode
                Text(
                    text = "Logged in as:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = currentUserEmail ?: "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (syncMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = syncMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (syncLog.isNotEmpty()) {
                    Text(
                        text = "SYNC LOG",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            letterSpacing = 1.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        syncLog.forEach { log ->
                            Text(
                                text = log,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.handleLogOut() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("logout_button")
                    ) {
                        Icon(imageVector = Icons.Default.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }

                    Button(
                        onClick = { viewModel.triggerSync(context) },
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isSyncing,
                        modifier = Modifier.weight(1.2f).testTag("sync_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync")
                        }
                    }
                }
            }
        }
    }
}
