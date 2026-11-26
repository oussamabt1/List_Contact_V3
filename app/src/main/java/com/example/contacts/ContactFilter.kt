package com.example.contacts

import java.text.Normalizer
import java.util.Locale

/** Logique de filtrage pure (sans dépendance Android) : facile à tester. */
object ContactFilter {

    private val DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")

    /** Minuscules + suppression des accents + trim. */
    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(DIACRITICS, "")
            .trim()

    /** Supprime espaces et séparateurs usuels d'un numéro : "06 12-34" -> "0612 34" -> "061234". */
    private fun compactPhone(s: String): String = s.filter { it.isDigit() || it == '+' }

    fun matches(contact: Contact, rawQuery: String): Boolean {
        val q = normalize(rawQuery)
        if (q.isEmpty()) return true
        val nom = normalize(contact.nom)
        val prenom = normalize(contact.prenom)
        if (nom.contains(q) || prenom.contains(q)) return true
        if ("$prenom $nom".contains(q) || "$nom $prenom".contains(q)) return true
        val qPhone = compactPhone(q)
        return qPhone.isNotEmpty() && compactPhone(contact.telephone).contains(qPhone)
    }

    fun filter(contacts: List<Contact>, query: String): List<Contact> =
        if (query.isBlank()) contacts else contacts.filter { matches(it, query) }
}
