package com.easyhome.launcher.apps

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.ContactsContract
import com.easyhome.launcher.policy.ContactList
import com.easyhome.launcher.policy.ContactNumber

data class PhoneContact(
    val id: Long,
    val lookupKey: String?,
    val name: String,
    val numbers: List<ContactNumber>,
    val callNumber: String,
    val starred: Boolean,
)

/** Reads contacts that have a phone number. Needs READ_CONTACTS. */
class ContactBook(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    fun contacts(): List<PhoneContact> {
        val grouped = LinkedHashMap<Long, MutableContact>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.STARRED,
        )
        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val lookupCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
            val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val primaryCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY)
            val starredCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.STARRED)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val lookup = cursor.getString(lookupCol)
                val name = ContactList.displayName(cursor.getString(nameCol))
                val number = cursor.getString(numberCol).orEmpty()
                val primary = cursor.getInt(primaryCol) != 0
                val starred = cursor.getInt(starredCol) != 0
                val row = grouped.getOrPut(id) { MutableContact(id, lookup, name) }
                if (row.name.isBlank() && name.isNotBlank()) row.name = name
                if (row.lookupKey.isNullOrBlank() && !lookup.isNullOrBlank()) row.lookupKey = lookup
                if (starred) row.starred = true
                row.numbers += ContactNumber(number, primary)
            }
        }
        return grouped.values.mapNotNull { row ->
            val call = ContactList.callNumber(row.numbers) ?: return@mapNotNull null
            PhoneContact(
                id = row.id,
                lookupKey = row.lookupKey,
                name = row.name,
                numbers = ContactList.usableNumbers(row.numbers),
                callNumber = call,
                starred = row.starred,
            )
        }.sortedWith { a, b -> a.name.compareTo(b.name, ignoreCase = true) }
    }

    /** WhatsApp data row for this contact, or null when WhatsApp has not synced that action. */
    fun whatsAppDataId(contactId: Long, mimeType: String): Long? {
        return try {
            resolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data._ID),
                "${ContactsContract.Data.CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
                arrayOf(contactId.toString(), mimeType),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        } catch (_: RuntimeException) {
            null
        }
    }

    fun photo(contactId: Long, maxSide: Int): Bitmap? {
        val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
        return try {
            ContactsContract.Contacts.openContactPhotoInputStream(resolver, uri, true)?.use { stream ->
                val decoded = BitmapFactory.decodeStream(stream) ?: return null
                scale(decoded, maxSide)
            }
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun scale(source: Bitmap, maxSide: Int): Bitmap {
        val side = maxOf(source.width, source.height)
        if (side <= maxSide || maxSide <= 0) return source
        val scale = maxSide.toFloat() / side.toFloat()
        val width = (source.width * scale).toInt().coerceAtLeast(1)
        val height = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, width, height, true)
    }

    private class MutableContact(
        val id: Long,
        var lookupKey: String?,
        var name: String,
        var starred: Boolean = false,
        val numbers: MutableList<ContactNumber> = mutableListOf(),
    )
}
