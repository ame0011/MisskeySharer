package com.amesingularity.misskeysharer

/** Misskeyノートの公開範囲 */
enum class Visibility(val value: String) {
    PUBLIC("public"),
    HOME("home"),
    FOLLOWERS("followers");

    companion object {
        fun fromStoredValue(value: String?): Visibility =
            entries.firstOrNull { it.value == value } ?: HOME
    }
}
