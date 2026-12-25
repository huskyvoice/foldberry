package com.foldberry.launcher.data

/** カバーの日付の行に流す曲名の文字(純粋。仕様書 §4.2。2026-12-25)。 */
object NowPlayingText {
    private val SPACES = Regex("\\s+")

    /** 「曲名 - アーティスト」。アーティストが無ければ曲名だけ、曲名が無ければ null(流さない)。1 行で流すので改行・連続空白は空白 1 つにする。 */
    fun line(title: String, artist: String): String? {
        val t = title.replace(SPACES, " ").trim()
        val a = artist.replace(SPACES, " ").trim()
        return when {
            t.isEmpty() -> null
            a.isEmpty() -> t
            else -> "$t - $a"
        }
    }
}
