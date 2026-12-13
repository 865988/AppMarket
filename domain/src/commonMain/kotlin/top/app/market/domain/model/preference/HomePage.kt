package top.app.market.domain.model.preference

/** The tab opened on launch. */
enum class HomePage(val token: String) {
    UPDATES("updates"),
    SEARCH("search"),
    TODAY("today"),
    GAMES("games"),
    APPS("apps"),
    SETTINGS("settings");

    companion object {
        /** Resolve from a persisted [token]; unknown/null falls back to [UPDATES]. */
        fun fromToken(token: String?): HomePage = entries.firstOrNull { it.token == token } ?: UPDATES
    }
}
