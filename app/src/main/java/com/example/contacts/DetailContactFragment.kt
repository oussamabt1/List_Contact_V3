package com.example.contacts

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import com.example.contacts.databinding.FragmentDetailContactBinding
import com.google.android.material.textfield.TextInputLayout
import java.io.File

class DetailContactFragment : Fragment(R.layout.fragment_detail_contact) {

    private val viewModel: ContactsViewModel by activityViewModels()

    private var _b: FragmentDetailContactBinding? = null
    private val b get() = _b!!

    private var contactId = -1
    private var current: Contact? = null

    /** Nouvelle photo choisie mais pas encore enregistrée. */
    private var pendingPhoto: String? = null
    private var cameraTmpPath: String? = null

    // ---- Activity Result API ----
    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) toast(R.string.msg_cancelled) else handleNewPhoto(uri)
        }

    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val tmp = cameraTmpPath?.let { File(it) }
            if (success && tmp != null && tmp.exists()) {
                handleNewPhoto(Uri.fromFile(tmp))
            } else {
                toast(R.string.msg_cancelled)
            }
            tmp?.delete()
            cameraTmpPath = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        contactId = requireArguments().getInt(ARG_ID)
        pendingPhoto = savedInstanceState?.getString(STATE_PENDING)
        cameraTmpPath = savedInstanceState?.getString(STATE_CAMERA_TMP)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentDetailContactBinding.bind(view)

        val contact = viewModel.getContact(contactId)
        if (contact == null) {
            toast(R.string.msg_not_found)
            parentFragmentManager.popBackStack()
            return
        }
        current = contact

        // Valeurs issues du modèle. En cas de rotation / retour de la carte, la restauration
        // automatique de l'état des vues réapplique ensuite les saisies en cours.
        b.etNom.setText(contact.nom)
        b.etPrenom.setText(contact.prenom)
        b.etTel.setText(contact.telephone)
        b.etEmail.setText(contact.email)
        b.etLat.setText(contact.latitude?.toString().orEmpty())
        b.etLon.setText(contact.longitude?.toString().orEmpty())
        b.ivPhoto.showContactPhoto(pendingPhoto ?: contact.photoPath)

        b.btnGallery.setOnClickListener { launchSafely(R.string.err_no_gallery) { pickImage.launch("image/*") } }
        b.btnCamera.setOnClickListener { openCamera() }
        b.btnCall.setOnClickListener { call() }
        b.btnEmail.setOnClickListener { sendEmail() }
        b.btnMap.setOnClickListener { openMap() }
        b.btnSave.setOnClickListener { save() }
        b.btnCancel.setOnClickListener { cancel() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PENDING, pendingPhoto)
        outState.putString(STATE_CAMERA_TMP, cameraTmpPath)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }

    // ---------------- Photo ----------------

    private fun openCamera() {
        val dir = File(requireContext().cacheDir, "camera").apply { mkdirs() }
        val tmp = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        cameraTmpPath = tmp.absolutePath
        val uri = FileProvider.getUriForFile(
            requireContext(), "${requireContext().packageName}.fileprovider", tmp
        )
        launchSafely(R.string.err_no_camera) { takePicture.launch(uri) }
    }

    private fun handleNewPhoto(source: Uri) {
        val saved = PhotoUtils.saveScaled(requireContext(), source)
        if (saved == null) {
            toast(R.string.err_photo)
            return
        }
        PhotoUtils.deleteQuietly(pendingPhoto) // remplace une précédente photo non enregistrée
        pendingPhoto = saved.absolutePath
        _b?.ivPhoto?.showContactPhoto(pendingPhoto)
    }

    // ---------------- Intents implicites ----------------

    private fun call() {
        val phone = b.etTel.text.toString().trim()
        if (phone.isEmpty()) {
            toast(R.string.err_no_phone)
            return
        }
        // ACTION_DIAL : ouvre le composeur, aucune permission requise.
        val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))
        launchSafely(R.string.err_no_dialer) { startActivity(intent) }
    }

    private fun sendEmail() {
        val mail = b.etEmail.text.toString().trim()
        if (mail.isEmpty()) {
            toast(R.string.err_no_email)
            return
        }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(mail))
        }
        launchSafely(R.string.err_no_mail_app) { startActivity(intent) }
    }

    /** Évite tout plantage si aucune application ne peut traiter l'Intent. */
    private inline fun launchSafely(errorRes: Int, block: () -> Unit) {
        try {
            block()
        } catch (e: ActivityNotFoundException) {
            toast(errorRes)
        }
    }

    // ---------------- Navigation ----------------

    private fun openMap() {
        parentFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.fragment_container, CarteContactFragment.newInstance(contactId))
            addToBackStack(null)
        }
    }

    private fun cancel() {
        PhotoUtils.deleteQuietly(pendingPhoto)
        pendingPhoto = null
        toast(R.string.msg_cancelled)
        parentFragmentManager.popBackStack()
    }

    // ---------------- Validation + enregistrement ----------------

    private fun save() {
        val old = current ?: return
        var valid = true

        fun required(il: TextInputLayout, value: String): Boolean {
            il.error = if (value.isEmpty()) getString(R.string.err_required) else null
            return value.isNotEmpty()
        }

        val nom = b.etNom.text.toString().trim()
        val prenom = b.etPrenom.text.toString().trim()
        val tel = b.etTel.text.toString().trim()
        val email = b.etEmail.text.toString().trim()
        val latS = b.etLat.text.toString().trim()
        val lonS = b.etLon.text.toString().trim()

        valid = required(b.ilNom, nom) and valid
        valid = required(b.ilPrenom, prenom) and valid
        valid = required(b.ilTel, tel) and valid

        if (email.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.ilEmail.error = getString(R.string.err_email)
            valid = false
        } else {
            b.ilEmail.error = null
        }

        val (lat, latOk) = parseCoord(latS, -90.0, 90.0, b.ilLat, lonS.isNotEmpty())
        val (lon, lonOk) = parseCoord(lonS, -180.0, 180.0, b.ilLon, latS.isNotEmpty())
        valid = latOk and lonOk and valid

        if (!valid) return

        // Photo : on garde l'ancienne si aucune nouvelle ; on supprime l'ancien fichier sinon.
        val photo = pendingPhoto ?: old.photoPath
        if (pendingPhoto != null && old.photoPath != null) PhotoUtils.deleteQuietly(old.photoPath)

        viewModel.update(
            old.copy(
                nom = nom, prenom = prenom, telephone = tel, email = email,
                photoPath = photo, latitude = lat, longitude = lon
            )
        )
        pendingPhoto = null
        toast(R.string.msg_saved)
        parentFragmentManager.popBackStack()
    }

    /** @return (valeur, estValide). Champ vide = valide (position absente) sauf si l'autre est rempli. */
    private fun parseCoord(
        text: String, min: Double, max: Double, il: TextInputLayout, otherFilled: Boolean
    ): Pair<Double?, Boolean> {
        il.error = null
        if (text.isEmpty()) {
            if (otherFilled) {
                il.error = getString(R.string.err_coord_pair)
                return null to false
            }
            return null to true
        }
        val v = text.replace(',', '.').toDoubleOrNull()
        if (v == null || !v.isFinite()) {
            il.error = getString(R.string.err_coord_nan)
            return null to false
        }
        if (v < min || v > max) {
            il.error = getString(R.string.err_coord_range, min.toInt(), max.toInt())
            return null to false
        }
        return v to true
    }

    private fun toast(res: Int) = Toast.makeText(requireContext(), res, Toast.LENGTH_SHORT).show()

    companion object {
        private const val ARG_ID = "contactId"
        private const val STATE_PENDING = "pendingPhoto"
        private const val STATE_CAMERA_TMP = "cameraTmpPath"

        fun newInstance(contactId: Int) = DetailContactFragment().apply {
            arguments = bundleOf(ARG_ID to contactId)
        }
    }
}
