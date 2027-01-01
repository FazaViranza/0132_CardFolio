package com.example.cardfolio.view.components

import com.example.cardfolio.R

private val identifier = Regex("[A-Za-z0-9][A-Za-z0-9_-]*")
private val digits = Regex("[0-9]+")

private val categories = setOf("Pokemon", "Trainer", "Energy")
private val rarities = setOf("Character Holo Rare","Character Super Rare","Common","Double Rare","Holo Rare","Illustration Rare","Mega Hyper Rare","Radiant Rare","Rainbow Rare","Rare","Secret Rare","Shiny Rare","Shiny Ultra Rare","Special Illustration Rare","Triple Rare","Ultra Rare","Uncommon","Unlisted")
private val elements = setOf("Colorless","Darkness","Dragon","Fairy","Fighting","Fire","Grass","Lightning","Metal","Psychic","Water")

// Use the same API values for the picker and validation.
internal val adminChoices = mapOf(
    "category" to categories,
    "types" to elements,
    "rarity" to rarities,
)

internal data class AdminIssue(val message: Int, val limit: Int? = null)

internal fun adminIssue(key: String, raw: String, card: Boolean, fields: Map<String, String> = emptyMap()): AdminIssue? {
    val value = raw.trim()
    if (key == "imageUrl") return if (validAdminImage(value)) null
        else AdminIssue(R.string.admin_https_required)
    if (key == "types") {
        val types = if (value.isEmpty()) emptyList() else value.split(',').map { it.trim() }
        return if ((fields["category"]?.trim() == "Pokemon" && types.isEmpty()) ||
            types.any { it !in elements } || types.distinct().size != types.size)
            AdminIssue(R.string.admin_element_error) else null
    }
    if (value.isEmpty()) return AdminIssue(R.string.admin_required)
    if (key == "name" && !(card && value == "N" && fields["category"]?.trim() == "Trainer") &&
        (value.codePointCount(0, value.length) < 2 || value.none { it.isLetterOrDigit() }))
        return AdminIssue(R.string.admin_short)
    if (key == "code" && value.length < 2) return AdminIssue(R.string.admin_short)
    if (key == "category" && value !in categories)
        return AdminIssue(R.string.admin_category_error)
    if (key == "rarity" && value !in rarities) return AdminIssue(R.string.admin_rarity_error)
    if (key == "id") {
        val set = fields["expansionCode"].orEmpty().trim()
        val number = fields["cardNumber"]?.trim()?.toIntOrNull()
        val prefix = if (Regex("-(TG|GG|CC)$").containsMatchIn(set)) set else set + "-"
        val suffix = value.removePrefix(prefix)
        val special = Regex("-[RGB]$").containsMatchIn(set) && value == set && number == 0
        if (!special && (!value.startsWith(prefix) || !digits.matches(suffix) ||
                number == null || number <= 0 || suffix.toIntOrNull() != number))
            return AdminIssue(R.string.admin_id_format)
    }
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
