package com.example.contacts

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.contacts.databinding.FragmentListeContactsBinding

class ListeContactsFragment : Fragment(R.layout.fragment_liste_contacts) {

    private val viewModel: ContactsViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListeContactsBinding.bind(view)

        val adapter = ContactAdapter { contact -> openDetail(contact.id) }
        b.rvContacts.layoutManager = LinearLayoutManager(requireContext())
        b.rvContacts.adapter = adapter

        // Restaure la saisie (retour depuis le détail, rotation) AVANT d'attacher l'écouteur.
        b.etSearch.setText(viewModel.query)
        b.etSearch.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }

        viewModel.filtered.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            b.tvEmpty.isVisible = list.isEmpty()
            b.rvContacts.isVisible = list.isNotEmpty()
        }
    }

    private fun openDetail(contactId: Int) {
        parentFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragment_container, DetailContactFragment.newInstance(contactId))
            addToBackStack(null)
        }
    }
}
