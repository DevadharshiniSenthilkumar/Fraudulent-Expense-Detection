package com.example

import com.example.domain.ClaimInput
import com.example.domain.ExpenseCategory
import com.example.domain.HybridRiskEngine
import com.example.domain.RiskBucket
import com.example.domain.SyntheticDataGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridRiskEngineTest {

    @Test
    fun `ghost vendor with shared bank and missing receipt scores HIGH risk`() {
        val claim = ClaimInput(
            claimId = "CLM-TEST-1",
            employeeId = "EMP-104",
            employeeName = "Aarav Mehta",
            department = "Sales",
            grade = "L2",
            approverId = "APR-11",
            approverName = "S. Krishnan",
            vendorId = "VND-901",
            vendorName = "Apex Zenith Consultancy",
            category = ExpenseCategory.CLIENT_ENTERTAINMENT,
            amountInr = 25000.0,
            description = "Advisory payout",
            claimDateLabel = "2026-11-15 (Sun)",
            isWeekendOrHoliday = true,
            submitLagDays = 14,
            hasReceipt = false,
            vendorDistinctEmployees = 1,
            vendorAgeDays = 10,
            vendorEmployeeSpendShare = 0.85,
            sharedBankAccountFlag = true,
            pairApprovalCount = 22,
            approverApprovalRate = 0.99,
            hasFuzzyDuplicateMatch = true,
            exactHashMatchCount = 0,
            rolling30dClaimCount = 12,
            rolling30dSumInr = 95000.0
        )

        val result = HybridRiskEngine.scoreClaim(claim)
        assertEquals(RiskBucket.HIGH, result.bucket)
        assertTrue(result.riskScore >= 70.0)
        assertTrue(result.topReasons.isNotEmpty())
    }

    @Test
    fun `normal compliant weekday meal claim scores LOW risk`() {
        val claim = ClaimInput(
            claimId = "CLM-TEST-2",
            employeeId = "EMP-179",
            employeeName = "Ananya Sharma",
            department = "Finance",
            grade = "L2",
            approverId = "APR-24",
            approverName = "M. Bhatia",
            vendorId = "VND-105",
            vendorName = "BlueTokai Catering",
            category = ExpenseCategory.MEALS,
            amountInr = 1350.0,
            description = "Working lunch with audit team",
            claimDateLabel = "2026-11-18 (Wed)",
            isWeekendOrHoliday = false,
            submitLagDays = 2,
            hasReceipt = true,
            vendorDistinctEmployees = 55,
            vendorAgeDays = 620,
            vendorEmployeeSpendShare = 0.12,
            sharedBankAccountFlag = false,
            pairApprovalCount = 4,
            approverApprovalRate = 0.78,
            hasFuzzyDuplicateMatch = false,
            exactHashMatchCount = 0,
            rolling30dClaimCount = 3,
            rolling30dSumInr = 4100.0
        )

        val result = HybridRiskEngine.scoreClaim(claim)
        assertEquals(RiskBucket.LOW, result.bucket)
        assertTrue(result.riskScore < 40.0)
    }

    @Test
    fun `synthetic generator produces requested batch size`() {
        val batch = SyntheticDataGenerator.generateBatch(count = 25, startIndex = 1, fraudRate = 0.20, seed = 42L)
        assertEquals(25, batch.size)
        assertTrue(batch.all { it.amountInr > 0.0 })
    }
}
