package com.easyhome.launcher.policy

/**
 * Admin long-press on a home icon. Everyday use has no menu.
 * Sound off can be moved. Its height is fixed and it cannot leave the home screen.
 */
object IconPressMenu {
    enum class Action {
        MOVE,
        MAKE_HALF,
        MAKE_FULL,
        HIDE,
    }

    fun actions(admin: Boolean, key: String, half: Boolean): List<Action> {
        if (!admin) return emptyList()
        if (key == HomePins.SOUND_OFF) return listOf(Action.MOVE)
        val height = if (half) Action.MAKE_FULL else Action.MAKE_HALF
        return listOf(Action.MOVE, height, Action.HIDE)
    }
}
