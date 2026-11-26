package com.example.contacts

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

/**
 * ViewModel PARTAGÉ (portée Activity) : source unique de vérité pour tous les fragments.
 * Il survit aux rotations et notifie automatiquement la liste après une modification.
 */
class ContactsViewModel : ViewModel() {

    private val _contacts = MutableLiveData(demoContacts())
    private val _query = MutableLiveData("")

    val query: String get() = _query.value.orEmpty()

    /** Liste affichée = contacts filtrés par la requête courante. */
    val filtered: LiveData<List<Contact>> = MediatorLiveData<List<Contact>>().apply {
        fun refresh() {
            value = ContactFilter.filter(_contacts.value.orEmpty(), _query.value.orEmpty())
        }
        addSource(_contacts) { refresh() }
        addSource(_query) { refresh() }
    }

    fun setQuery(q: String) {
        if (q != _query.value) _query.value = q
    }

    /** Recherche par IDENTIFIANT (jamais par position de ligne). */
    fun getContact(id: Int): Contact? = _contacts.value.orEmpty().firstOrNull { it.id == id }

    fun update(updated: Contact) {
        _contacts.value = _contacts.value.orEmpty().map { if (it.id == updated.id) updated else it }
    }

    private fun demoContacts() = listOf(
        Contact(1, "Ben Ali", "Ahmed", "+216 20 123 456", "ahmed.benali@example.com", null, 36.8065, 10.1815),
        Contact(2, "Trabelsi", "Salma", "+216 22 987 654", "salma.trabelsi@example.com", null, 35.8256, 10.6084),
        Contact(3, "Haddad", "Karim", "+216 55 111 222", "karim.haddad@example.com", null, 34.7406, 10.7603),
        Contact(4, "Dupont", "Marie", "+33 6 12 34 56 78", "marie.dupont@example.com", null, 48.8566, 2.3522),
        Contact(5, "Martin", "Lucas", "+33 7 98 76 54 32", "lucas.martin@example.com", null, null, null),
        Contact(6, "Gharbi", "Yasmine", "+216 98 765 432", "yasmine.gharbi@example.com", null, 37.2744, 9.8739),
        Contact(7, "Mansour", "Omar", "+216 50 321 654", "omar.mansour@example.com", null, 35.7643, 10.8113),
        Contact(8, "Éloi", "Amélie", "+33 6 55 44 33 22", "amelie.eloi@example.com", null, null, null)
    )
}
