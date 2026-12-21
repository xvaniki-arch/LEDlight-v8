package com.personal.ledcontrol.ble

import android.content.Context

class LedPrefs(context: Context) {
    private val sp = context.getSharedPreferences("led_control_prefs", Context.MODE_PRIVATE)

    var selectedAddress: String?
        get() = sp.getString("sel_addr", null)
        set(v) { sp.edit().putString("sel_addr", v).apply() }

    var selectedName: String
        get() = sp.getString("sel_name", "Комната") ?: "Комната"
        set(v) { sp.edit().putString("sel_name", v).apply() }

    var protocolId: String
        get() = sp.getString("protocol_id", LedProtocol.ELK_BLEDOB.id) ?: LedProtocol.ELK_BLEDOB.id
        set(v) { sp.edit().putString("protocol_id", v).apply() }

    var colorOrder: ColorOrder
        get() = runCatching {
            ColorOrder.valueOf(sp.getString("color_order", "RGB") ?: "RGB")
        }.getOrDefault(ColorOrder.RGB)
        set(v) { sp.edit().putString("color_order", v.name).apply() }

    fun getProtocolFor(address: String): String? = sp.getString("proto_$address", null)

    fun setProtocolFor(address: String, protoId: String, manual: Boolean) {
        sp.edit()
            .putString("proto_$address", protoId)
            .putBoolean("manual_proto_$address", manual)
            .apply()
    }

    fun isManualProtocol(address: String): Boolean = sp.getBoolean("manual_proto_$address", false)

    fun clearManualProtocol(address: String) {
        sp.edit().putBoolean("manual_proto_$address", false).apply()
    }

    fun getColorOrderFor(address: String): ColorOrder = runCatching {
        ColorOrder.valueOf(sp.getString("order_$address", "RGB") ?: "RGB")
    }.getOrDefault(ColorOrder.RGB)

    fun setColorOrderFor(address: String, order: ColorOrder) {
        sp.edit().putString("order_$address", order.name).apply()
    }

    var isOn: Boolean
        get() = sp.getBoolean("is_on", false)
        set(v) { sp.edit().putBoolean("is_on", v).apply() }

    var brightness: Int
        get() = sp.getInt("brightness", 80).coerceIn(1, 100)
        set(v) { sp.edit().putInt("brightness", v.coerceIn(1, 100)).apply() }

    var colorHex: Int
        get() = sp.getInt("color_hex", 0xFFEAB08C.toInt())
        set(v) { sp.edit().putInt("color_hex", v).apply() }

    var autoConnect: Boolean
        get() = sp.getBoolean("auto_connect", true)
        set(v) { sp.edit().putBoolean("auto_connect", v).apply() }

    var isAsync: Boolean
        get() = sp.getBoolean("is_async", false)
        set(v) { sp.edit().putBoolean("is_async", v).apply() }

    var useDynamicColor: Boolean
        get() = sp.getBoolean("use_dynamic", true)
        set(v) { sp.edit().putBoolean("use_dynamic", v).apply() }

    var bgEffect: String
        get() = sp.getString("bg_effect", "none") ?: "none"
        set(v) { sp.edit().putString("bg_effect", v).apply() }

    var widgetStyle: String
        get() = sp.getString("w_style", "dark") ?: "dark" // dark | glass | clear
        set(v) { sp.edit().putString("w_style", v).apply() }

    var widgetShowColor: Boolean
        get() = sp.getBoolean("w_show_color", true)
        set(v) { sp.edit().putBoolean("w_show_color", v).apply() }

    var widgetShowFavMode: Boolean
        get() = sp.getBoolean("w_show_fav", false)
        set(v) { sp.edit().putBoolean("w_show_fav", v).apply() }

    var widgetShowSub: Boolean
        get() = sp.getBoolean("w_show_sub", true)
        set(v) { sp.edit().putBoolean("w_show_sub", v).apply() }

    var widgetFavModeCode: Int
        get() = sp.getInt("w_fav_code", 0x8A)
        set(v) { sp.edit().putInt("w_fav_code", v).apply() }

    var widgetFavModeName: String
        get() = sp.getString("w_fav_name", "Перелив") ?: "Перелив"
        set(v) { sp.edit().putString("w_fav_name", v).apply() }
}
