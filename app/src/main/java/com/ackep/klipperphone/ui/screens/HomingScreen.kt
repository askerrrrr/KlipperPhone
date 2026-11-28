package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.MenuGrid
import com.ackep.klipperphone.ui.components.MenuItem

/**
 * Homing panel mirroring KlipperScreen's `[menu move homing]` items
 * (`config/move_menu.conf`). Buttons keep the panel open so several axes can
 * be homed in a row; Back returns to the Move panel.
 */
@Composable
fun HomingScreen(
    homedAxes: String,
    onHome: (String?) -> Unit,
) {
    val dimens = LocalKsDimens.current
    val homed = homedAxes.lowercase()
    val homedX = 'x' in homed
    val homedY = 'y' in homed
    val homedZ = 'z' in homed
    val items = listOf(
        MenuItem("home_x", "Home X", "home-x", 1, active = homedX),
        MenuItem("home_y", "Home Y", "home-y", 2, active = homedY),
        MenuItem("home_z", "Home Z", "home-z", 3, active = homedZ),
        MenuItem("home_all", "Home All", "home", 4, active = homedX && homedY && homedZ),
        MenuItem("home_xy", "Home XY", "home", 1, active = homedX && homedY),
    )

    MenuGrid(
        items = items,
        columns = 3,
        expandLast = false,
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing),
        onItem = { item ->
            when (item.key) {
                "home_x" -> onHome("X")
                "home_y" -> onHome("Y")
                "home_z" -> onHome("Z")
                "home_all" -> onHome(null)
                "home_xy" -> onHome("X Y")
            }
        },
    )
}
