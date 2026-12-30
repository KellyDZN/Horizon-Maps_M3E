package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsOnlyTest {
    @Test fun looksStay() {
        for ((k, v) in listOf("apppreset" to "dark_lava", "maintextsize" to "95", "customsaved" to "[{\"n\":\"Mine\",\"land\":\"#0a0b0c\"}]", "pacecard" to "120", "keysplace" to "0.4123"))
            assertTrue(k, SettingsOnly.keep(k, v))
    }
    @Test fun whoAndWhereGo() {
        for ((k, v) in listOf("place_home" to "{}", "places_contacts" to "[]", "places_recent" to "[]", "trips" to "[]", "apikey" to "x", "mbtoken" to "x", "livekey" to "x", "livenow" to "x", "livegone" to "x",
            "lastlat" to "48", "parkedspot" to "", "linkcode" to "1", "habits" to "", "autobackupdir" to "x", "etanum" to "1")) assertFalse(k, SettingsOnly.keep(k, v))
    }
    @Test fun whatLooksPrivateGoesWhateverItsName() {
        for (v in listOf("{\"n\":\"x\",\"la\":48.5,\"lo\":8.6}", "48.51234,8.61234", "content://tree/x", "ghp_abc", "pk.eyJ1", "+491701234567", "me@mail.de")) assertFalse(v, SettingsOnly.keep("somethingnew", v))
    }
}
