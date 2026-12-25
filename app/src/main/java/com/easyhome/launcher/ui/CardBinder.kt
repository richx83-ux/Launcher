package com.easyhome.launcher.ui

import android.graphics.drawable.Drawable
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import com.easyhome.launcher.databinding.ItemAdminAppBinding
import com.easyhome.launcher.databinding.ItemAppCardBinding

object CardBinder {
    fun bind(
        card: ItemAppCardBinding,
        label: String,
        subtitle: String?,
        icon: Drawable?,
        openDescription: String?,
        actionLabel: String?,
        actionDescription: String?,
        onOpen: (() -> Unit)?,
        onAction: (() -> Unit)?,
        openLabel: String? = null,
        heightLabel: String? = null,
        heightDescription: String? = null,
        onHeight: (() -> Unit)? = null,
    ) {
        bind(
            AppCard(card.label, card.subtitle, card.icon, card.open, card.height, card.action),
            label, subtitle, icon, openDescription, actionLabel, actionDescription,
            onOpen, onAction, openLabel, heightLabel, heightDescription, onHeight,
        )
    }

    fun bind(
        card: ItemAdminAppBinding,
        label: String,
        subtitle: String?,
        icon: Drawable?,
        openDescription: String?,
        actionLabel: String?,
        actionDescription: String?,
        onOpen: (() -> Unit)?,
        onAction: (() -> Unit)?,
        openLabel: String? = null,
        heightLabel: String? = null,
        heightDescription: String? = null,
        onHeight: (() -> Unit)? = null,
    ) {
        bind(
            AppCard(card.label, card.subtitle, card.icon, card.open, card.height, card.action),
            label, subtitle, icon, openDescription, actionLabel, actionDescription,
            onOpen, onAction, openLabel, heightLabel, heightDescription, onHeight,
        )
    }

    private fun bind(
        card: AppCard,
        label: String,
        subtitle: String?,
        icon: Drawable?,
        openDescription: String?,
        actionLabel: String?,
        actionDescription: String?,
        onOpen: (() -> Unit)?,
        onAction: (() -> Unit)?,
        openLabel: String?,
        heightLabel: String?,
        heightDescription: String?,
        onHeight: (() -> Unit)?,
    ) {
        card.label.text = label
        if (subtitle.isNullOrBlank()) {
            card.subtitle.visibility = View.GONE
        } else {
            card.subtitle.visibility = View.VISIBLE
            card.subtitle.text = subtitle
        }
        if (icon == null) {
            card.icon.visibility = View.GONE
            card.icon.setImageDrawable(null)
        } else {
            card.icon.visibility = View.VISIBLE
            card.icon.setImageDrawable(icon)
        }
        if (onOpen == null) {
            card.open.visibility = View.GONE
            card.open.setOnClickListener(null)
        } else {
            card.open.visibility = View.VISIBLE
            if (!openLabel.isNullOrBlank()) card.open.text = openLabel
            card.open.contentDescription = openDescription ?: openLabel ?: label
            card.open.setOnClickListener { onOpen() }
        }
        if (heightLabel.isNullOrBlank() || onHeight == null) {
            card.height.visibility = View.GONE
            card.height.setOnClickListener(null)
        } else {
            card.height.visibility = View.VISIBLE
            card.height.text = heightLabel
            card.height.contentDescription = heightDescription ?: heightLabel
            card.height.setOnClickListener { onHeight() }
        }
        if (actionLabel.isNullOrBlank() || onAction == null) {
            card.action.visibility = View.GONE
            card.action.setOnClickListener(null)
        } else {
            card.action.visibility = View.VISIBLE
            card.action.text = actionLabel
            card.action.contentDescription = actionDescription ?: actionLabel
            card.action.setOnClickListener { onAction() }
        }
    }

    private class AppCard(
        val label: TextView,
        val subtitle: TextView,
        val icon: ImageView,
        val open: Button,
        val height: Button,
        val action: Button,
    )
}
