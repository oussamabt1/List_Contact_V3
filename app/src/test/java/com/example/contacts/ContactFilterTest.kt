package com.example.contacts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactFilterTest {

    private val list = listOf(
        Contact(1, "Ben Ali", "Ahmed", "+216 20 123 456"),
        Contact(2, "Dupont", "Marie", "+33 6 12 34 56 78"),
        Contact(3, "Éloi", "Amélie", "+33 6 55 44 33 22")
    )

    @Test fun filtreParNom() = assertEquals(listOf(2), ContactFilter.filter(list, "dup").map { it.id })

    @Test fun filtreParPrenomSansCasse() = assertEquals(listOf(1), ContactFilter.filter(list, "AHMED").map { it.id })

    @Test fun filtreParTelephoneAvecEspaces() = assertEquals(listOf(2), ContactFilter.filter(list, "6 12 34").map { it.id })

    @Test fun accentsIgnores() = assertEquals(listOf(3), ContactFilter.filter(list, "eloi").map { it.id })

    @Test fun aucunResultat() = assertTrue(ContactFilter.filter(list, "zzz").isEmpty())

    @Test fun requeteVideRenvoieTout() = assertEquals(3, ContactFilter.filter(list, "  ").size)

    @Test fun identifiantConserveApresFiltre() =
        assertEquals(3, ContactFilter.filter(list, "amel").first().id) // l'id, pas l'indice
}
