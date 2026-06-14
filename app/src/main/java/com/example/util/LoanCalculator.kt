package com.example.util

import kotlin.math.pow

data class AmortizationRow(
    val monthNumber: Int,
    val beginningBalance: Double,
    val totalPayment: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val taxPaid: Double,
    val endingBalance: Double
)

data class YearlySummary(
    val yearNumber: Int,
    val principalPaid: Double,
    val interestPaid: Double,
    val taxPaid: Double,
    val totalPaid: Double,
    val endingBalance: Double
)

data class LoanResult(
    val baseMonthlyEmi: Double,
    val monthlyTax: Double,
    val totalMonthlyPayment: Double,
    val totalInterestPayable: Double,
    val totalTaxPayable: Double,
    val totalPayment: Double,
    val schedule: List<AmortizationRow>,
    val yearlySummary: List<YearlySummary>
)

data class ScenarioResult(
    val interestRate: Double,
    val monthlyPayment: Double,
    val totalPayable: Double
)

object LoanCalculator {
    fun calculate(
        principal: Double,
        annualRate: Double,
        tenureYears: Int,
        taxRatePercent: Double
    ): LoanResult {
        val totalMonths = tenureYears * 12
        val monthlyRate = (annualRate / 100.0) / 12.0

        val baseEmi = if (monthlyRate > 0) {
            val factor = (1.0 + monthlyRate).pow(totalMonths.toDouble())
            principal * monthlyRate * factor / (factor - 1.0)
        } else {
            principal / totalMonths
        }

        val monthlyTax = baseEmi * (taxRatePercent / 100.0)
        val totalMonthlyPayment = baseEmi + monthlyTax

        val schedule = mutableListOf<AmortizationRow>()
        var remainingBalance = principal
        var totalInterest = 0.0
        var totalTax = 0.0

        for (m in 1..totalMonths) {
            val begBalance = remainingBalance
            val interestForMonth = begBalance * monthlyRate
            // Principal paid is BaseEmi - Interest paid (interest paid is always covered first)
            var principalForMonth = baseEmi - interestForMonth
            
            if (principalForMonth > remainingBalance || m == totalMonths) {
                principalForMonth = remainingBalance
            }
            
            val taxForMonth = baseEmi * (taxRatePercent / 100.0)
            remainingBalance -= principalForMonth
            if (remainingBalance < 0.0) remainingBalance = 0.0

            totalInterest += interestForMonth
            totalTax += taxForMonth

            schedule.add(
                AmortizationRow(
                    monthNumber = m,
                    beginningBalance = begBalance,
                    totalPayment = baseEmi + taxForMonth,
                    principalPaid = principalForMonth,
                    interestPaid = interestForMonth,
                    taxPaid = taxForMonth,
                    endingBalance = remainingBalance
                )
            )
        }

        // Group by Year
        val yearlyList = mutableListOf<YearlySummary>()
        schedule.chunked(12).forEachIndexed { index, yearMonths ->
            val yearNum = index + 1
            val yrPrincipal = yearMonths.sumOf { it.principalPaid }
            val yrInterest = yearMonths.sumOf { it.interestPaid }
            val yrTax = yearMonths.sumOf { it.taxPaid }
            val yrTotal = yearMonths.sumOf { it.totalPayment }
            val yrEnding = yearMonths.last().endingBalance

            yearlyList.add(
                YearlySummary(
                    yearNumber = yearNum,
                    principalPaid = yrPrincipal,
                    interestPaid = yrInterest,
                    taxPaid = yrTax,
                    totalPaid = yrTotal,
                    endingBalance = yrEnding
                )
            )
        }

        return LoanResult(
            baseMonthlyEmi = baseEmi,
            monthlyTax = monthlyTax,
            totalMonthlyPayment = totalMonthlyPayment,
            totalInterestPayable = totalInterest,
            totalTaxPayable = totalTax,
            totalPayment = principal + totalInterest + totalTax,
            schedule = schedule,
            yearlySummary = yearlyList
        )
    }

    fun generateScenarios(
        principal: Double,
        baseRate: Double,
        tenureYears: Int,
        taxRatePercent: Double
    ): List<ScenarioResult> {
        // Generate scenarios around the base rate: e.g. baseRate - 2%, baseRate - 1%, baseRate, baseRate + 1%, baseRate + 2%
        // Ensure starting rate sits strictly above 0%
        val rates = listOf(
            (baseRate - 2.0).coerceAtLeast(1.0),
            (baseRate - 1.0).coerceAtLeast(1.0),
            baseRate,
            baseRate + 1.0,
            baseRate + 2.0
        ).distinct().sorted()

        return rates.map { rate ->
            val res = calculate(principal, rate, tenureYears, taxRatePercent)
            ScenarioResult(
                interestRate = rate,
                monthlyPayment = res.totalMonthlyPayment,
                totalPayable = res.totalPayment
            )
        }
    }
}
