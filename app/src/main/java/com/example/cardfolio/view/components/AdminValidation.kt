package com.example.cardfolio.view.components

import com.example.cardfolio.R

private val identifier = Regex("[A-Za-z0-9][A-Za-z0-9_-]*")
private val digits = Regex("[0-9]+")

internal data class AdminIssue(val message: Int, val limit: Int? = null)

internal fun adminIssue(key: String, raw: String, card: Boolean): AdminIssue? {
    val value = raw.trim()
    if (key == "imageUrl") return if (value.isEmpty() || validAdminImage(value)) null
        else AdminIssue(R.string.admin_https_required)
    if (key == "types") return if (value.split(',').any { it.trim().length > 50 })
        AdminIssue(R.string.admin_type_error) else null
    if (value.isEmpty()) return AdminIssue(R.string.admin_required)
    if (key == "cardNumber") return if (digits.matches(value) && value.toIntOrNull() != null)
        null else AdminIssue(R.string.admin_number_error)
    val limit = when (key) {
        "id" -> 32
        "code", "expansionCode" -> 20
        "name" -> if (card) 150 else 100
        "category" -> 30
        "rarity" -> 60
        else -> return null
    }
    if (key == "id" || key == "code" || key == "expansionCode") {
        if (value.length > limit || !identifier.matches(value))
            return AdminIssue(R.string.admin_code_error, limit)
    }
    return if (value.length > limit) AdminIssue(R.string.admin_length_error, limit) else null
}
