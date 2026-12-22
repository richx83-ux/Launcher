package com.easyhome.launcher

import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import com.easyhome.launcher.policy.ContactSearchInput

/** Large letter keys for the contacts search. Used only on that screen. */
class ContactSearchKeyboard(
    private val root: LinearLayout,
    private val read: () -> String,
    private val write: (String) -> Unit,
    private val onDone: () -> Unit,
) {
    fun bind() {
        if (root.childCount > 0) return
        root.contentDescription = root.context.getString(R.string.contacts_keyboard_cd)
        val inflater = LayoutInflater.from(root.context)
        LETTER_ROWS.forEach { letters ->
            root.addView(letterRow(inflater, letters))
        }
        root.addView(actionRow(inflater))
        root.addView(doneRow(inflater))
    }

    private fun letterRow(inflater: LayoutInflater, letters: String): LinearLayout {
        val row = row()
        letters.forEach { letter ->
            row.addView(key(inflater, letter.toString()) {
                write(ContactSearchInput.append(read(), letter))
            })
        }
        repeat(COLUMNS - letters.length) {
            row.addView(spacer())
        }
        return row
    }

    private fun actionRow(inflater: LayoutInflater): LinearLayout {
        val row = row()
        val space = key(inflater, root.context.getString(R.string.contacts_key_space)) {
            write(ContactSearchInput.space(read()))
        }
        space.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f)
        val delete = key(inflater, root.context.getString(R.string.contacts_key_delete)) {
            write(ContactSearchInput.delete(read()))
        }
        delete.contentDescription = root.context.getString(R.string.contacts_key_delete_cd)
        delete.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f)
        row.addView(space)
        row.addView(delete)
        return row
    }

    private fun doneRow(inflater: LayoutInflater): LinearLayout {
        val row = row()
        val done = key(inflater, root.context.getString(R.string.contacts_key_done), onDone)
        done.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        row.addView(done)
        return row
    }

    private fun row(): LinearLayout {
        return LinearLayout(root.context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
    }

    private fun key(inflater: LayoutInflater, label: String, onTap: () -> Unit): Button {
        val button = inflater.inflate(R.layout.item_search_key, root, false) as Button
        button.text = label
        button.contentDescription = label
        button.setOnClickListener { onTap() }
        return button
    }

    private fun spacer(): android.view.View {
        return android.view.View(root.context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
        }
    }

    private companion object {
        const val COLUMNS = 5
        val LETTER_ROWS = listOf("ABCDE", "FGHIJ", "KLMNO", "PQRST", "UVWXY", "Z")
    }
}
