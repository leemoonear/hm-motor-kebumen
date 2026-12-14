package com.rajawalimotor.app

internal fun matchesAdminSearch(query: String, vararg fields: String): Boolean {
    val normalizedQuery = query.trim()
    return normalizedQuery.isEmpty() || fields.any { field ->
        field.contains(normalizedQuery, ignoreCase = true)
    }
}
