package dev.ftch.colors

import java.awt.GraphicsEnvironment
import java.awt.Toolkit

// Java tells this only on GNOME. On macOS and Windows an app can provide a MotionDurationScale of 0.
internal actual fun systemReducesMotion(): Boolean =
    !GraphicsEnvironment.isHeadless() &&
        Toolkit.getDefaultToolkit().getDesktopProperty("gnome.Gtk/EnableAnimations") == 0
