package com.campusconnect.iiitg.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object RebateUtils {

    fun computeRebateDays(from: String, to: String): Long? {
        return runCatching {
            val start = LocalDate.parse(from.trim())
            val end = LocalDate.parse(to.trim())
            val days = ChronoUnit.DAYS.between(start, end) + 1
            if (days >= 1) days else null
        }.getOrNull()
    }

    fun buildApprovedRebatesCsv(rebates: List<Map<String, Any>>): String {
        val approved = rebates.filter { (it["status"]?.toString() ?: "") == "Approved" }
        val sb = StringBuilder("Student Email,From Date,To Date,Days,Reason,Reviewed By\n")
        approved.forEach { item ->
            val email = item["userEmail"]?.toString().orEmpty().replace(",", " ")
            val from = item["from"]?.toString().orEmpty()
            val to = item["to"]?.toString().orEmpty()
            val days = computeRebateDays(from, to)?.toString() ?: ""
            val reason = item["reason"]?.toString().orEmpty().replace(",", " ").replace("\n", " ")
            val reviewer = item["reviewedBy"]?.toString().orEmpty().replace(",", " ")
            sb.append("$email,$from,$to,$days,$reason,$reviewer\n")
        }
        return sb.toString()
    }
}
