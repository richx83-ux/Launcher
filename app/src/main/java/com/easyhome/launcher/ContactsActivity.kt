package com.easyhome.launcher

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Outline
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.inputmethod.InputMethodManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.easyhome.launcher.apps.ContactBook
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.PhoneContact
import com.easyhome.launcher.apps.resolve
import com.easyhome.launcher.databinding.ActivityContactsBinding
import com.easyhome.launcher.databinding.ItemContactBinding
import com.easyhome.launcher.databinding.ItemContactSectionBinding
import com.easyhome.launcher.policy.CallConfirm
import com.easyhome.launcher.policy.ContactActions
import com.easyhome.launcher.policy.ContactBrowse
import com.easyhome.launcher.policy.ContactEditGesture
import com.easyhome.launcher.policy.ContactSearchInput
import com.easyhome.launcher.ui.launchExternal
import com.easyhome.launcher.ui.showNotice
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/** Everyday contacts. A tap expands the row. */
class ContactsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityContactsBinding
    private val book by lazy { ContactBook(this) }
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var generation = 0
    private var pendingCall: String? = null
    private var expandedId: Long? = null
    private var tapContactId: Long? = null
    private var tapCount = 0
    private var lastTapUptime = 0L
    private var loaded: List<PhoneContact> = emptyList()
    private var contactsLoaded = false
    private var confirmContactId: Long? = null
    private var confirmAction: String? = null
    private val adapter = ContactAdapter(
        expandedId = { expandedId },
        confirmContactId = { confirmContactId },
        confirmAction = { confirmAction },
        onHeaderTap = { contact -> onHeaderTap(contact) },
        onWhatsAppChat = { contact -> openWhatsAppChat(contact) },
        onMessages = { contact -> openMessages(contact) },
        onPhoneCall = { contact -> onPhoneCall(contact) },
        onWhatsAppCall = { contact -> openWhatsAppCall(contact) },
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
        binding.search.doAfterTextChanged { applyFilter() }
        binding.search.showSoftInputOnFocus = false
        binding.search.setOnClickListener { showSearchKeyboard() }
        binding.search.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) showSearchKeyboard()
        }
        ContactSearchKeyboard(
            root = binding.searchKeyboard,
            read = { binding.search.text?.toString().orEmpty() },
            write = { next -> setSearchText(next) },
            onDone = { hideSearchKeyboard() },
        ).bind()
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
        loaded = emptyList()
        contactsLoaded = false
        adapter.submit(emptyList())
        binding.search.isVisible = false
        hideSearchKeyboard()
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
        binding.search.isVisible = false
        hideSearchKeyboard()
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
                    loaded = rows
                    contactsLoaded = true
                    binding.search.isVisible = rows.isNotEmpty()
                    if (rows.isEmpty()) hideSearchKeyboard()
                    applyFilter()
                }
            }
        } catch (_: RejectedExecutionException) {
            // The screen is already closing.
        }
    }

    private fun onHeaderTap(contact: PhoneContact) {
        val now = SystemClock.uptimeMillis()
        val same = tapContactId == contact.id
        tapCount = ContactEditGesture.nextCount(tapCount, same, now - lastTapUptime)
        tapContactId = contact.id
        lastTapUptime = now
        if (ContactEditGesture.ready(tapCount)) {
            tapCount = 0
            openEditor(contact)
            return
        }
        hideSearchKeyboard()
        clearConfirm()
        expandedId = if (expandedId == contact.id) null else contact.id
        adapter.notifyDataSetChanged()
    }

    private fun showSearchKeyboard() {
        if (!binding.search.isVisible) return
        hideSystemKeyboard()
        binding.searchKeyboard.isVisible = true
    }

    private fun hideSearchKeyboard() {
        binding.searchKeyboard.isVisible = false
        binding.search.clearFocus()
        hideSystemKeyboard()
    }

    private fun hideSystemKeyboard() {
        val manager = getSystemService(InputMethodManager::class.java) ?: return
        manager.hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    private fun setSearchText(next: String) {
        val clipped = next.take(ContactSearchInput.MAX_LENGTH)
        binding.search.setText(clipped)
        binding.search.setSelection(clipped.length)
    }

    private fun applyFilter() {
        if (!contactsLoaded) return
        val query = binding.search.text?.toString().orEmpty()
        val favourites = ContactBrowse.favourites(loaded, { it.starred }, { it.name }, query)
        val others = ContactBrowse.others(loaded, { it.starred }, { it.name }, query)
        val rows = buildList {
            if (favourites.isNotEmpty()) {
                add(ContactListItem.Section(getString(R.string.contacts_favourites)))
                favourites.forEach { add(ContactListItem.Person(it)) }
            }
            if (others.isNotEmpty()) {
                if (favourites.isNotEmpty()) add(ContactListItem.Section(getString(R.string.contacts_all)))
                others.forEach { add(ContactListItem.Person(it)) }
            }
        }
        adapter.submit(rows)
        val empty = rows.isEmpty()
        binding.list.isVisible = !empty
        binding.message.isVisible = empty
        if (empty) {
            binding.message.setText(
                if (loaded.isEmpty()) R.string.contacts_empty else R.string.contacts_no_match,
            )
        }
    }

    private fun clearConfirm() {
        confirmContactId = null
        confirmAction = null
    }

    private fun askOrConfirm(contact: PhoneContact, action: String, start: () -> Unit) {
        if (CallConfirm.confirmed(confirmContactId, confirmAction, contact.id, action)) {
            clearConfirm()
            adapter.notifyDataSetChanged()
            start()
            return
        }
        confirmContactId = contact.id
        confirmAction = action
        adapter.notifyDataSetChanged()
    }

    private fun openEditor(contact: PhoneContact) {
        val uri = if (!contact.lookupKey.isNullOrBlank()) {
            ContactsContract.Contacts.getLookupUri(contact.id, contact.lookupKey)
        } else {
            ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id)
        }
        launchExternal(Intent(Intent.ACTION_EDIT).setDataAndType(uri, ContactsContract.Contacts.CONTENT_ITEM_TYPE))
    }

    private fun openWhatsAppChat(contact: PhoneContact) {
        val pkg = whatsAppPackage()
        if (pkg == null) {
            showNotice(getString(R.string.contacts_whatsapp_missing))
            return
        }
        val profileId = book.whatsAppDataId(contact.id, ContactActions.profileMime(pkg))
        if (profileId != null) {
            launchExternal(whatsAppDataIntent(pkg, profileId, ContactActions.profileMime(pkg)))
            return
        }
        val digits = whatsAppDigits(contact.callNumber)
        if (digits.isEmpty()) {
            showNotice(getString(R.string.launch_failed))
            return
        }
        val chat = Intent(Intent.ACTION_VIEW, Uri.parse(ContactActions.whatsAppChatUrl(digits))).setPackage(pkg)
        launchExternal(chat)
    }

    private fun openMessages(contact: PhoneContact) {
        launchExternal(Intent(Intent.ACTION_SENDTO, Uri.parse(ContactActions.smsUri(contact.callNumber))))
    }

    private fun onPhoneCall(contact: PhoneContact) {
        askOrConfirm(contact, ACTION_PHONE) { startPhoneCall(contact) }
    }

    private fun startPhoneCall(contact: PhoneContact) {
        val number = contact.callNumber
        if (hasPermission(Manifest.permission.CALL_PHONE)) {
            placeCall(number)
            return
        }
        pendingCall = number
        callPermission.launch(Manifest.permission.CALL_PHONE)
    }

    private fun openWhatsAppCall(contact: PhoneContact) {
        askOrConfirm(contact, ACTION_WHATSAPP_CALL) { startWhatsAppCall(contact) }
    }

    private fun startWhatsAppCall(contact: PhoneContact) {
        val pkg = whatsAppPackage()
        if (pkg == null) {
            showNotice(getString(R.string.contacts_whatsapp_missing))
            return
        }
        val voiceMime = ContactActions.voiceMime(pkg)
        val voiceId = book.whatsAppDataId(contact.id, voiceMime)
        if (voiceId != null) {
            val call = whatsAppDataIntent(pkg, voiceId, voiceMime)
            if (packageManager.resolve(call) != null) {
                launchExternal(call)
                return
            }
        }
        showNotice(getString(R.string.contacts_whatsapp_call_fallback))
        openWhatsAppChat(contact)
    }

    private fun whatsAppDataIntent(pkg: String, dataId: Long, mimeType: String): Intent {
        val uri = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, dataId)
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, mimeType).setPackage(pkg)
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

    private fun whatsAppPackage(): String? = HomeCatalog(packageManager).whatsAppPackage()

    private fun whatsAppDigits(number: String): String {
        val country = phoneCountry()
        val e164 = if (country.isNullOrBlank()) {
            null
        } else {
            PhoneNumberUtils.formatNumberToE164(number, country)
        }
        return ContactActions.digits(e164 ?: number)
    }

    private fun phoneCountry(): String? {
        val telephony = getSystemService(TelephonyManager::class.java)
        val sim = telephony?.simCountryIso?.takeIf { it.isNotBlank() }
        val network = telephony?.networkCountryIso?.takeIf { it.isNotBlank() }
        return (sim ?: network ?: Locale.getDefault().country)?.uppercase(Locale.US)
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private class ContactAdapter(
        private val expandedId: () -> Long?,
        private val confirmContactId: () -> Long?,
        private val confirmAction: () -> String?,
        private val onHeaderTap: (PhoneContact) -> Unit,
        private val onWhatsAppChat: (PhoneContact) -> Unit,
        private val onMessages: (PhoneContact) -> Unit,
        private val onPhoneCall: (PhoneContact) -> Unit,
        private val onWhatsAppCall: (PhoneContact) -> Unit,
        private val loadPhoto: (Long) -> android.graphics.Bitmap?,
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private val rows = mutableListOf<ContactListItem>()
        private val photos = HashMap<Long, android.graphics.Bitmap?>()
        private val mainHandler = Handler(Looper.getMainLooper())
        private val photoExecutor = Executors.newSingleThreadExecutor()

        fun submit(next: List<ContactListItem>) {
            rows.clear()
            rows.addAll(next)
            notifyDataSetChanged()
        }

        fun shutdown() {
            photoExecutor.shutdownNow()
        }

        override fun getItemCount(): Int = rows.size

        override fun getItemViewType(position: Int): Int {
            return when (rows[position]) {
                is ContactListItem.Section -> TYPE_SECTION
                is ContactListItem.Person -> TYPE_PERSON
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            if (viewType == TYPE_SECTION) {
                return SectionHolder(ItemContactSectionBinding.inflate(inflater, parent, false))
            }
            val binding = ItemContactBinding.inflate(inflater, parent, false)
            binding.photo.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
            binding.photo.clipToOutline = true
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val row = rows[position]) {
                is ContactListItem.Section -> (holder as SectionHolder).bind(row)
                is ContactListItem.Person -> (holder as Holder).bind(row.contact)
            }
        }

        private class SectionHolder(
            private val binding: ItemContactSectionBinding,
        ) : RecyclerView.ViewHolder(binding.root) {
            fun bind(row: ContactListItem.Section) {
                binding.sectionTitle.text = row.title
                if (Build.VERSION.SDK_INT >= 28) {
                    binding.sectionTitle.isAccessibilityHeading = true
                }
            }
        }

        inner class Holder(
            private val binding: ItemContactBinding,
        ) : RecyclerView.ViewHolder(binding.root) {
            fun bind(contact: PhoneContact) {
                val name = contact.name.ifBlank { binding.root.context.getString(R.string.contacts_no_name) }
                binding.name.text = name
                binding.number.text = contact.callNumber
                binding.header.contentDescription = binding.root.context.getString(
                    R.string.contacts_expand_cd,
                    name,
                )
                binding.header.setOnClickListener { onHeaderTap(contact) }
                val open = expandedId() == contact.id
                binding.actions.isVisible = open
                val pendingHere = confirmContactId() == contact.id
                val phonePending = pendingHere && confirmAction() == ACTION_PHONE
                val whatsPending = pendingHere && confirmAction() == ACTION_WHATSAPP_CALL
                binding.confirm.isVisible = open && (phonePending || whatsPending)
                binding.confirm.text = binding.root.context.getString(
                    if (whatsPending) R.string.contacts_confirm_whatsapp_call else R.string.contacts_confirm_call,
                    name,
                )
                binding.phoneCallLabel.setText(
                    if (phonePending) R.string.contacts_tap_again else R.string.contacts_phone_call,
                )
                binding.whatsappCallLabel.setText(
                    if (whatsPending) R.string.contacts_tap_again else R.string.contacts_whatsapp_call,
                )
                binding.whatsappChat.contentDescription = binding.root.context.getString(
                    R.string.contacts_whatsapp_cd,
                    name,
                )
                binding.messages.contentDescription = binding.root.context.getString(
                    R.string.contacts_messages_cd,
                    name,
                )
                binding.phoneCall.contentDescription = binding.root.context.getString(
                    R.string.contacts_call_cd,
                    name,
                    contact.callNumber,
                )
                binding.whatsappCall.contentDescription = binding.root.context.getString(
                    R.string.contacts_whatsapp_call_cd,
                    name,
                )
                binding.whatsappChat.setOnClickListener { onWhatsAppChat(contact) }
                binding.messages.setOnClickListener { onMessages(contact) }
                binding.phoneCall.setOnClickListener { onPhoneCall(contact) }
                binding.whatsappCall.setOnClickListener { onWhatsAppCall(contact) }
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
        const val ACTION_PHONE = "phone"
        const val ACTION_WHATSAPP_CALL = "whatsapp_call"
        const val TYPE_SECTION = 0
        const val TYPE_PERSON = 1
    }
}

private sealed interface ContactListItem {
    data class Section(val title: String) : ContactListItem
    data class Person(val contact: PhoneContact) : ContactListItem
}
