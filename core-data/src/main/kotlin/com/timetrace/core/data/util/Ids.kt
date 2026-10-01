package com.timetrace.core.data.util

import java.util.UUID

/** UUID primary keys keep a row's identity stable across devices and WebDAV sync. */
object Ids {
    fun newId(): String = UUID.randomUUID().toString()
}
