package io.github.gautamcoder4019k.sharekit.data.models

import kotlin.test.Test
import kotlin.test.assertEquals

class NetworkInviteTest {
    @Test
    fun plainNamesAreWrittenAsIs() {
        assertEquals("WIFI:T:WPA;S:DIRECT-iP-ShareKit;P:zNjYXjXGL5Bhfksm;;", NetworkInvite("DIRECT-iP-ShareKit", "zNjYXjXGL5Bhfksm").qrText)
    }

    @Test
    fun specialCharactersAreEscaped() {
        assertEquals("""WIFI:T:WPA;S:a\;b\,c;P:p\:q\\r\";;""", NetworkInvite("a;b,c", "p:q\\r\"").qrText)
    }
}
