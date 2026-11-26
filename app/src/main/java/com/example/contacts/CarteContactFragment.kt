package com.example.contacts

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.contacts.databinding.FragmentCarteContactBinding
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class CarteContactFragment : Fragment(R.layout.fragment_carte_contact) {

    private val viewModel: ContactsViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentCarteContactBinding.bind(view)
        b.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }

        val contact = viewModel.getContact(requireArguments().getInt(ARG_ID))
        val lat = contact?.latitude
        val lon = contact?.longitude

        val message = when {
            contact == null -> getString(R.string.msg_not_found)
            lat == null || lon == null -> getString(R.string.map_no_coords)
            lat !in -90.0..90.0 || lon !in -180.0..180.0 -> getString(R.string.map_invalid_coords)
            else -> null
        }

        if (message != null) {
            b.mapContainer.isVisible = false
            b.tvMapMessage.text = message
            b.tvMapMessage.isVisible = true
            return
        }

        val position = LatLng(lat!!, lon!!)
        val name = contact!!.displayName
        val mapFragment = childFragmentManager.findFragmentById(R.id.mapContainer) as SupportMapFragment
        mapFragment.getMapAsync { map ->
            map.addMarker(MarkerOptions().position(position).title(name))
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(position, ZOOM))
        }
    }

    companion object {
        private const val ARG_ID = "contactId"
        private const val ZOOM = 14f

        fun newInstance(contactId: Int) = CarteContactFragment().apply {
            arguments = bundleOf(ARG_ID to contactId)
        }
    }
}
