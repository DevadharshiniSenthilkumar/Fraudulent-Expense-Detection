package com.example.domain

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Simulates Stage 2 (generate_synthetic.py):
 * Produces correlated relational claim records across 5 entities
 * (employees, vendors, approvers, policies, claims) with configurable 3-5% fraud injection
 * spanning all 8 enterprise fraud typologies.
 */
object SyntheticDataGenerator {

    private val employees = listOf(
        Triple("EMP-104", "Aarav Mehta", "Sales" to "L2"),
        Triple("EMP-118", "Priya Nair", "Engineering" to "L3"),
        Triple("EMP-132", "Rohan Kulkarni", "Marketing" to "L2"),
        Triple("EMP-147", "Sneha Iyer", "Operations" to "L1"),
        Triple("EMP-163", "Vikram Desai", "Sales" to "L3"),
        Triple("EMP-179", "Ananya Sharma", "Finance" to "L2"),
        Triple("EMP-195", "Kabir Verma", "Engineering" to "L4"),
        Triple("EMP-208", "Divya Menon", "Sales" to "L1")
    )

    private val approvers = listOf(
        "APR-11" to "S. Krishnan",
        "APR-24" to "M. Bhatia",
        "APR-39" to "N. Kapoor",
        "APR-52" to "R. Chatterjee"
    )

    private val legitimateVendors = listOf(
        "VND-101" to "IndiGo Corporate",
        "VND-102" to "Taj Business Stays",
        "VND-103" to "JetBrains Enterprise",
        "VND-104" to "Staples Office Hub",
        "VND-105" to "BlueTokai Catering",
        "VND-106" to "Marriott Executive",
        "VND-107" to "AWS Cloud Billing",
        "VND-108" to "Uber For Business"
    )

    private val ghostVendors = listOf(
        "VND-901" to "Apex Zenith Consultancy",
        "VND-904" to "Kestrel Logistics LLP",
        "VND-908" to "NovaEdge Supplies Co",
        "VND-912" to "Orion Tech Ventures"
    )

    fun generateBatch(
        count: Int,
        startIndex: Int,
        fraudRate: Double = 0.25, // Higher default in interactive batches so auditors see rich signals, or 0.05 for realistic POC
        seed: Long = System.currentTimeMillis()
    ): List<ClaimInput> {
        val rng = Random(seed)
        val categories = ExpenseCategory.entries
        val results = mutableListOf<ClaimInput>()

        for (i in 0 until count) {
            val idx = startIndex + i
            val claimId = "CLM-${10000 + idx}"
            val emp = employees[rng.nextInt(employees.size)]
            val dept = emp.third.first
            val grade = emp.third.second
            val category = categories[rng.nextInt(categories.size)]
            val gradeMult = category.gradeMultiplier(grade)
            val baseMedian = category.medianByGradeL1 * gradeMult
            val approvalLimit = category.approvalLimit * gradeMult

            val apr = approvers[rng.nextInt(approvers.size)]
            val vnd = legitimateVendors[rng.nextInt(legitimateVendors.size)]

            val isFraud = rng.nextDouble() < fraudRate
            val pattern = if (isFraud) {
                val fraudTypes = FraudPattern.entries.filter { it != FraudPattern.NONE }
                fraudTypes[rng.nextInt(fraudTypes.size)]
            } else {
                FraudPattern.NONE
            }

            var amount = (baseMedian * (0.65 + rng.nextDouble() * 0.65)).roundToInt().toDouble()
            if (amount % 500.0 == 0.0) amount += 37.0 // realistic non-round baseline
            var vendorId = vnd.first
            var vendorName = vnd.second
            var vendorDistinct = rng.nextInt(14, 95)
            var vendorAge = rng.nextInt(180, 1200)
            var vendorShare = 0.08 + rng.nextDouble() * 0.22
            var sharedBank = false
            var pairCount = rng.nextInt(2, 11)
            var approverRate = 0.72 + rng.nextDouble() * 0.16
            var isWeekend = rng.nextDouble() < 0.10
            var hasReceipt = true
            var fuzzyDup = false
            var exactHashCount = 0
            var rollingCount = rng.nextInt(2, 8)
            var description = "${category.displayName} expense for Q4 client deliverable"

            when (pattern) {
                FraudPattern.NONE -> Unit
                FraudPattern.DUPLICATE_SHIFTED -> {
                    fuzzyDup = true
                    exactHashCount = if (rng.nextBoolean()) 1 else 0
                    description = "Re-submitted ${category.displayName} invoice (shifted date +2d)"
                }
                FraudPattern.INFLATED_AMOUNT -> {
                    val mult = 1.9 + rng.nextDouble() * 1.1
                    amount = (baseMedian * mult).roundToInt().toDouble()
                    hasReceipt = rng.nextBoolean()
                    description = "Urgent ${category.displayName} booking upgrade"
                }
                FraudPattern.ROUND_NUMBER -> {
                    amount = ((baseMedian * 1.7 / 1000.0).roundToInt().coerceAtLeast(3)) * 1000.0
                    hasReceipt = false
                    description = "Miscellaneous ${category.displayName} settlement"
                }
                FraudPattern.GHOST_VENDOR -> {
                    val gv = ghostVendors[rng.nextInt(ghostVendors.size)]
                    vendorId = gv.first
                    vendorName = gv.second
                    vendorDistinct = 1
                    vendorAge = rng.nextInt(4, 21)
                    vendorShare = 0.78
                    amount = (baseMedian * 1.65).roundToInt().toDouble()
                    description = "Advisory & ${category.displayName} retainer"
                }
                FraudPattern.SPLIT_LIMIT_HUGGING -> {
                    amount = (approvalLimit * (0.96 + rng.nextDouble() * 0.03)).roundToInt().toDouble()
                    rollingCount = 13
                    description = "Split tranche #2 - ${category.displayName} order"
                }
                FraudPattern.COLLUSION_PAIR -> {
                    pairCount = rng.nextInt(18, 34)
                    approverRate = 0.99
                    amount = (baseMedian * 1.75).roundToInt().toDouble()
                    description = "Fast-track approved ${category.displayName} claim"
                }
                FraudPattern.WEEKEND_OFFICE -> {
                    val officeCat = if (rng.nextBoolean()) ExpenseCategory.OFFICE_SUPPLIES else ExpenseCategory.SOFTWARE
                    isWeekend = true
                    amount = (officeCat.medianByGradeL1 * gradeMult * 1.55).roundToInt().toDouble()
                    hasReceipt = false
                    description = "Sunday procurement for ${officeCat.displayName}"
                    // Override category below via copy
                    val dayOffset = rng.nextInt(1, 28)
                    val claimDateLabel = "2026-11-${dayOffset.toString().padStart(2, '0')} (Sun)"
                    results += ClaimInput(
                        claimId = claimId,
                        employeeId = emp.first,
                        employeeName = emp.second,
                        department = dept,
                        grade = grade,
                        approverId = apr.first,
                        approverName = apr.second,
                        vendorId = vendorId,
                        vendorName = vendorName,
                        category = officeCat,
                        amountInr = amount,
                        description = description,
                        claimDateLabel = claimDateLabel,
                        isWeekendOrHoliday = true,
                        submitLagDays = rng.nextInt(1, 14),
                        hasReceipt = hasReceipt,
                        vendorDistinctEmployees = vendorDistinct,
                        vendorAgeDays = vendorAge,
                        vendorEmployeeSpendShare = vendorShare,
                        sharedBankAccountFlag = sharedBank,
                        pairApprovalCount = pairCount,
                        approverApprovalRate = approverRate,
                        hasFuzzyDuplicateMatch = fuzzyDup,
                        exactHashMatchCount = exactHashCount,
                        rolling30dClaimCount = rollingCount,
                        rolling30dSumInr = amount * 2.8,
                        injectedPattern = pattern
                    )
                    continue
                }
                FraudPattern.SHARED_BANK_ACCOUNT -> {
                    val gv = ghostVendors[rng.nextInt(ghostVendors.size)]
                    vendorId = gv.first
                    vendorName = gv.second
                    vendorDistinct = 1
                    vendorAge = 19
                    sharedBank = true
                    amount = (baseMedian * 1.5).roundToInt().toDouble()
                    description = "Vendor payout (bank account matches payroll)"
                }
            }

            val dayOffset = rng.nextInt(1, 28)
            val dow = if (isWeekend) "Sat" else listOf("Mon", "Tue", "Wed", "Thu", "Fri")[rng.nextInt(5)]
            val claimDateLabel = "2026-11-${dayOffset.toString().padStart(2, '0')} ($dow)"

            results += ClaimInput(
                claimId = claimId,
                employeeId = emp.first,
                employeeName = emp.second,
                department = dept,
                grade = grade,
                approverId = apr.first,
                approverName = apr.second,
                vendorId = vendorId,
                vendorName = vendorName,
                category = category,
                amountInr = amount,
                description = description,
                claimDateLabel = claimDateLabel,
                isWeekendOrHoliday = isWeekend,
                submitLagDays = if (pattern == FraudPattern.INFLATED_AMOUNT) rng.nextInt(12, 32) else rng.nextInt(1, 9),
                hasReceipt = hasReceipt,
                vendorDistinctEmployees = vendorDistinct,
                vendorAgeDays = vendorAge,
                vendorEmployeeSpendShare = vendorShare,
                sharedBankAccountFlag = sharedBank,
                pairApprovalCount = pairCount,
                approverApprovalRate = approverRate,
                hasFuzzyDuplicateMatch = fuzzyDup,
                exactHashMatchCount = exactHashCount,
                rolling30dClaimCount = rollingCount,
                rolling30dSumInr = amount * (1.8 + rng.nextDouble() * 2.0),
                injectedPattern = pattern
            )
        }
        return results
    }
}
