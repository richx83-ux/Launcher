package com.easyhome.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Outline
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.easyhome.launcher.apps.ContactBook
import com.easyhome.launcher.apps.PhoneContact
import com.easyhome.launcher.databinding.ActivityContactsBinding
import com.easyhome.launcher.databinding.ItemContactBinding
import com.easyhome.launcher.ui.launchExternal
import com.easyhome.launcher.ui.showNotice
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/** Everyday contacts. A tap calls that person. */
class ContactsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityContactsBinding
    private val book by lazy { ContactBook(this) }
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var generation = 0
    private var pendingCall: String? = null
    private val adapter = ContactAdapter(
        onCall = { contact -> onContactTap(contact) },
        loadPhoto = { id -> book.photo(id, PHOTO_SIDE) },
    )

    private val contactsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) loadContacts() else showNeedContacts()
    }

    private val callPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val number = pendingCall
        pendingCall = null
        if (number == null) return@registerForActivityResult
        if (granted) placeCall(number) else openDialer(number)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContactsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (Build.VERSION.SDK_INT >= 28) {
            binding.title.isAccessibilityHeading = true
        }
        binding.back.setOnClickListener { finish() }
        binding.allow.setOnClickListener { askForContacts() }
        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter
        binding.list.itemAnimator = null
        if (!hasPermission(Manifest.permission.READ_CONTACTS)) askForContacts()
    }

    override fun onResume() {
        super.onResume()
        if (hasPermission(Manifest.permission.READ_CONTACTS)) {
            loadContacts()
        } else {
            showNeedContacts()
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        adapter.shutdown()
        super.onDestroy()
    }

    private fun askForContacts() {
        showNeedContacts()
        contactsPermission.launch(Manifest.permission.READ_CONTACTS)
    }

    private fun showNeedContacts() {
        adapter.submit(emptyList())
        binding.list.isVisible = false
        binding.message.isVisible = true
        binding.message.setText(R.string.contacts_need_permission)
        binding.allow.isVisible = true
    }

    private fun loadContacts() {
        binding.allow.isVisible = false
        binding.message.isVisible = true
        binding.message.setText(R.string.loading)
        binding.list.isVisible = false
        val ticket = ++generation
        try {
            executor.execute {
                val rows = try {
                    book.contacts()
                } catch (_: SecurityException) {
                    null
                } catch (_: RuntimeException) {
                    emptyList()
                }
                mainHandler.post {
                    if (isDestroyed || ticket != generation) return@post
                    if (rows == null) {
                        showNeedContacts()
                        return@post
                    }
                    adapter.submit(rows)
                    val empty = rows.isEmpty()
                    binding.list.isVisible = !empty
                    binding.message.isVisible = empty
                    if (empty) binding.message.setText(R.string.contacts_empty)
                }
            }
        } catch (_: RejectedExecutionException) {
            // The screen is already closing.
        }
    }

    private fun onContactTap(contact: PhoneContact) {
        val number = contact.callNumber
        if (hasPermission(Manifest.permission.CALL_PHONE)) {
            placeCall(number)
            return
        }
        pendingCall = number
        callPermission.launch(Manifest.permission.CALL_PHONE)
    }

    private fun placeCall(number: String) {
        val call = Intent(Intent.ACTION_CALL, Uri.fromParts("tel", number, null))
        try {
            startActivity(call)
        } catch (_: SecurityException) {
            openDialer(number)
        } catch (_: RuntimeException) {
            showNotice(getString(R.string.contacts_call_failed))
        }
    }

    private fun openDialer(number: String) {
        launchExternal(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private class ContactAdapter(
        private val onCall: (PhoneContact) -> Unit,
        private val loadPhoto: (Long) -> android.graphics.Bitmap?,
    ) : RecyclerView.Adapter<ContactAdapter.Holder>() {
        private val rows = mutableListOf<PhoneContact>()
        private val photos = HashMap<Long, android.graphics.Bitmap?>()
        private val mainHandler = Handler(Looper.getMainLooper())
        private val photoExecutor = Executors.newSingleThreadExecutor()

        fun submit(next: List<PhoneContact>) {
            rows.clear()
            rows.addAll(next)
            notifyDataSetChanged()
        }

        fun shutdown() {
            photoExecutor.shutdownNow()
        }

        override fun getItemCount(): Int = rows.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemContactBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            binding.photo.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
            binding.photo.clipToOutline = true
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            holder.bind(rows[position])
        }

        inner class Holder(
            private val binding: ItemContactBinding,
        ) : RecyclerView.ViewHolder(binding.root) {
            fun bind(contact: PhoneContact) {
                val name = contact.name.ifBlank { binding.root.context.getString(R.string.contacts_no_name) }
                binding.name.text = name
                binding.number.text = contact.callNumber
                binding.root.contentDescription = binding.root.context.getString(
                    R.string.contacts_call_cd,
                    name,
                    contact.callNumber,
                )
                binding.root.setOnClickListener { onCall(contact) }
                binding.photo.setImageResource(R.drawable.ic_contacts)
                val cached = photos[contact.id]
                if (photos.containsKey(contact.id)) {
                    if (cached != null) binding.photo.setImageBitmap(cached)
                    return
                }
                binding.photo.tag = contact.id
                try {
                    photoExecutor.execute {
                        val picture = try {
                            loadPhoto(contact.id)
                        } catch (_: RuntimeException) {
                            null
                        }
                        photos[contact.id] = picture
                        mainHandler.post {
                            if (binding.photo.tag == contact.id && picture != null) {
                                binding.photo.setImageBitmap(picture)
                            }
                        }
                    }
                } catch (_: RejectedExecutionException) {
                    // The screen is already closing.
                }
            }
        }
    }

    private companion object {
        const val PHOTO_SIDE = 192
    }
}
