package com.foldberry.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NowPlayingTextTest {
    @Test
    fun 曲名とアーティストをつなぐ() {
        assertEquals("Yesterday - The Beatles", NowPlayingText.line("Yesterday", "The Beatles"))
    }

    @Test
    fun アーティストが無ければ曲名だけ() {
        assertEquals("動画のタイトル", NowPlayingText.line("動画のタイトル", " "))
    }

    @Test
    fun 曲名が無ければ流さない() {
        assertNull(NowPlayingText.line(" \n", "The Beatles"))
    }

    @Test
    fun 改行と連続空白は空白1つにする() {
        assertEquals("A B - C D", NowPlayingText.line(" A\n  B ", "C\t D"))
    }
}
