package com.ioslauncher.home.helpers

import android.content.Context
import org.fossify.commons.helpers.BaseConfig
import com.ioslauncher.home.R

class Config(context: Context) : BaseConfig(context) {
    companion object {
        fun newInstance(context: Context) = Config(context)
    }

    var wasHomeScreenInit: Boolean
        get() = prefs.getBoolean(WAS_HOME_SCREEN_INIT, false)
        set(wasHomeScreenInit) = prefs.edit().putBoolean(WAS_HOME_SCREEN_INIT, wasHomeScreenInit).apply()

    var wasIosGlassMigrated: Boolean
        get() = prefs.getBoolean(WAS_IOS_GLASS_MIGRATED, false)
        set(value) = prefs.edit().putBoolean(WAS_IOS_GLASS_MIGRATED, value).apply()

    var homeColumnCount: Int
        get() = prefs.getInt(HOME_COLUMN_COUNT, COLUMN_COUNT)
        set(homeColumnCount) = prefs.edit().putInt(HOME_COLUMN_COUNT, homeColumnCount).apply()

    var homeRowCount: Int
        get() = prefs.getInt(HOME_ROW_COUNT, ROW_COUNT)
        set(homeRowCount) = prefs.edit().putInt(HOME_ROW_COUNT, homeRowCount).apply()

    var drawerColumnCount: Int
        get() = prefs.getInt(DRAWER_COLUMN_COUNT, context.resources.getInteger(R.integer.portrait_column_count))
        set(drawerColumnCount) = prefs.edit().putInt(DRAWER_COLUMN_COUNT, drawerColumnCount).apply()

    var showSearchBar: Boolean
        get() = prefs.getBoolean(SHOW_SEARCH_BAR, true)
        set(showSearchBar) = prefs.edit().putBoolean(SHOW_SEARCH_BAR, showSearchBar).apply()

    var closeAppDrawer: Boolean
        get() = prefs.getBoolean(CLOSE_APP_DRAWER, false)
        set(closeAppDrawer) = prefs.edit().putBoolean(CLOSE_APP_DRAWER, closeAppDrawer).apply()

    var autoShowKeyboardInAppDrawer: Boolean
        get() = prefs.getBoolean(AUTO_SHOW_KEYBOARD_IN_APP_DRAWER, false)
        set(autoShowKeyboardInAppDrawer) = prefs.edit()
            .putBoolean(AUTO_SHOW_KEYBOARD_IN_APP_DRAWER, autoShowKeyboardInAppDrawer).apply()

    var showDrawerAppLabels: Boolean
        get() = prefs.getBoolean(SHOW_DRAWER_APP_LABELS, true)
        set(showDrawerAppLabels) = prefs.edit().putBoolean(SHOW_DRAWER_APP_LABELS, showDrawerAppLabels).apply()

    var showHomeAppLabels: Boolean
        get() = prefs.getBoolean(SHOW_HOME_APP_LABELS, true)
        set(showHomeAppLabels) = prefs.edit().putBoolean(SHOW_HOME_APP_LABELS, showHomeAppLabels).apply()

    var homeIconSizeScale: Int
        get() = prefs.getInt(HOME_ICON_SIZE_SCALE, DEFAULT_ICON_SIZE_SCALE)
        set(value) = prefs.edit().putInt(HOME_ICON_SIZE_SCALE, value).apply()

    var dockIconCount: Int
        get() = prefs.getInt(DOCK_ICON_COUNT, DEFAULT_DOCK_ICON_COUNT)
        set(value) = prefs.edit().putInt(DOCK_ICON_COUNT, value).apply()

    var selectedIconPack: String
        get() = prefs.getString(SELECTED_ICON_PACK, "") ?: ""
        set(value) = prefs.edit().putString(SELECTED_ICON_PACK, value).apply()

    var iconShape: Int
        get() = prefs.getInt(ICON_SHAPE, ICON_SHAPE_SQUIRCLE)
        set(value) = prefs.edit().putInt(ICON_SHAPE, value).apply()
}
