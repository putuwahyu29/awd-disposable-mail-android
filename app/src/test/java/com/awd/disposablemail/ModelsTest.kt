package com.awd.disposablemail

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    @Test
    fun normalizeServerUrlAcceptsCommonForms() {
        assertEquals(
            "https://mail.example.com",
            normalizeServerUrl("mail.example.com")
        )
        assertEquals(
            "https://mail.example.com",
            normalizeServerUrl("https://mail.example.com/")
        )
        assertEquals(
            "https://mail.example.com:8443",
            normalizeServerUrl("  https://mail.example.com:8443  ")
        )
        assertEquals(
            "http://localhost:8787",
            normalizeServerUrl("http://localhost:8787")
        )
    }

    @Test
    fun normalizeServerUrlRejectsUnsafeOrInvalid() {
        assertNull(normalizeServerUrl(""))
        assertNull(normalizeServerUrl("http://mail.example.com")) // http publik ditolak
        assertNull(normalizeServerUrl("https://mail.example.com/path"))
        assertNull(normalizeServerUrl("https://user:pass@mail.example.com"))
        assertNull(normalizeServerUrl("bukan alamat"))
        assertNull(normalizeServerUrl("https://tanpadot"))
    }

    @Test
    fun parseAliasAndAddress() {
        val alias = parseAlias(
            JSONObject(
                """
                {"id":"a1","prefix":"belanja","domain":"example.com","type":"permanent",
                 "status":"active","forwardingAddress":null,"forwardingEnabled":true,
                 "expiresAt":null,"createdAt":"2026-12-30T00:00:00.000Z","emailCount":3}
                """.trimIndent()
            )
        )
        assertEquals("belanja@example.com", alias.address)
        assertFalse(alias.isDisposable)
        assertTrue(alias.isActive)
        assertNull(alias.forwardingAddress)
        assertEquals(3, alias.emailCount)
    }

    @Test
    fun parseMessageDetailWithAttachments() {
        val detail = parseMessageDetail(
            JSONObject(
                """
                {"metadata":{"id":"m1","aliasId":"a1","messageId":"<x@y>","from":"a@b.com",
                  "to":"c@d.com","subject":"Halo","receivedAt":"2026-12-30T01:00:00.000Z",
                  "size":123,"hasAttachments":true,"attachmentCount":1,
                  "isSuspicious":false,"suspiciousReason":null,"isRead":false},
                 "body":{"html":"<p>Halo</p>","text":"Halo"},
                 "attachments":[{"id":"att1","filename":"nota.pdf",
                   "mimeType":"application/pdf","size":2048}]}
                """.trimIndent()
            )
        )
        assertEquals("Halo", detail.meta.subject)
        assertEquals(1, detail.attachments.size)
        assertEquals("nota.pdf", detail.attachments[0].filename)
        assertEquals(2048L, detail.attachments[0].size)
    }

    @Test
    fun parseMessageDetailWithoutAttachmentsField() {
        // Server lama tidak mengembalikan attachments.
        val detail = parseMessageDetail(
            JSONObject(
                """
                {"metadata":{"id":"m1","aliasId":"a1","from":"a@b.com","to":"c@d.com",
                  "subject":"","receivedAt":"2026-12-30T01:00:00.000Z","size":1,
                  "hasAttachments":true,"attachmentCount":2,"isSuspicious":true,
                  "suspiciousReason":"SPF","isRead":true},
                 "body":{"html":null,"text":"isi"}}
                """.trimIndent()
            )
        )
        assertTrue(detail.attachments.isEmpty())
        assertEquals("isi", detail.text)
        assertTrue(detail.meta.isSuspicious)
    }

    @Test
    fun remainingAndRelativeFormatting() {
        val now = parseIsoToMillis("2026-12-30T12:00:00.000Z")!!
        val remaining = remainingMillis("2026-12-30T14:15:00.000Z", now)!!
        assertEquals(2 * 3600_000L + 15 * 60_000L, remaining)
        assertEquals("sisa 2j 15m", formatRemaining(remaining, "id"))
        assertEquals("2h 15m left", formatRemaining(remaining, "en"))
        assertEquals("kedaluwarsa", formatRemaining(-1, "id"))
        assertNull(remainingMillis(null, now))

        assertEquals(
            "5 mnt lalu",
            formatRelativeTime("2026-12-30T11:55:00.000Z", now, "id")
        )
        assertEquals(
            "3 jam lalu",
            formatRelativeTime("2026-12-30T09:00:00.000Z", now, "id")
        )
    }

    @Test
    fun prefixAndEmailValidation() {
        assertTrue(isValidPrefix("belanja.2026"))
        assertFalse(isValidPrefix("ab"))
        assertFalse(isValidPrefix("-belanja"))
        assertFalse(isValidPrefix("be..lanja"))
        assertFalse(isValidPrefix("belanja!"))

        assertTrue(isValidEmail("user@example.com"))
        assertFalse(isValidEmail("user@example"))
        assertFalse(isValidEmail("user example.com"))
    }

    @Test
    fun parseAliasesArray() {
        val list = parseAliases(
            JSONArray(
                """[{"id":"1","prefix":"a","domain":"x.com","type":"disposable",
                    "status":"expired","expiresAt":"2026-01-01T00:00:00.000Z",
                    "createdAt":"2025-12-31T00:00:00.000Z","emailCount":0}]"""
            )
        )
        assertEquals(1, list.size)
        assertTrue(list[0].isDisposable)
        assertFalse(list[0].isActive)
    }

    private fun meta(id: String, aliasId: String, receivedAt: String) = MessageMeta(
        id = id, aliasId = aliasId, messageId = "", from = "a@b.com", to = "c@d.com",
        subject = "s", receivedAt = receivedAt, size = 1, hasAttachments = false,
        attachmentCount = 0, isSuspicious = false, suspiciousReason = null, isRead = false
    )

    @Test
    fun mergeInboxSortsNewestFirstAndDedupes() {
        val merged = mergeInboxMessages(
            listOf(
                listOf(
                    meta("1", "a1", "2026-12-30T10:00:00.000Z"),
                    meta("2", "a1", "2026-12-30T12:00:00.000Z"),
                ),
                listOf(
                    meta("3", "a2", "2026-12-30T11:00:00.000Z"),
                    meta("2", "a1", "2026-12-30T12:00:00.000Z"), // duplikat
                    meta("4", "a2", "bukan-tanggal"),
                )
            )
        )
        assertEquals(listOf("2", "3", "1", "4"), merged.map { it.id })
    }

    @Test
    fun serverCheckClassification() {
        assertEquals(ServerCheck.IDLE, classifyServerInput("").first)
        assertEquals(ServerCheck.IDLE, classifyServerInput("   ").first)
        assertEquals(ServerCheck.INVALID, classifyServerInput("http://mail.example.com").first)
        assertEquals(ServerCheck.INVALID, classifyServerInput("bukan alamat").first)
        val (status, url) = classifyServerInput("mail.example.com")
        assertEquals(ServerCheck.CHECKING, status)
        assertEquals("https://mail.example.com", url)

        assertEquals(ServerCheck.ACTIVE, serverCheckFromHealth("active"))
        assertEquals(ServerCheck.UNREACHABLE, serverCheckFromHealth("unreachable"))
        assertEquals(ServerCheck.NOT_SERVER, serverCheckFromHealth("not_server"))
        assertEquals(ServerCheck.NOT_SERVER, serverCheckFromHealth("lainnya"))
    }

    @Test
    fun senderNameInitialsAndColor() {
        assertEquals("Budi Santoso", senderDisplayName("Budi Santoso <budi@example.com>"))
        assertEquals("budi@example.com", senderAddress("Budi Santoso <budi@example.com>"))
        assertEquals("BS", avatarInitials("Budi Santoso <budi@example.com>"))
        assertEquals("B", avatarInitials("budi@example.com"))
        assertEquals("budi@example.com", senderDisplayName("budi@example.com"))
        val idx = avatarColorIndex("Budi <budi@example.com>", 8)
        assertTrue(idx in 0 until 8)
        assertEquals(idx, avatarColorIndex("budi@example.com", 8))
    }

    @Test
    fun parseBackupAndPasskey() {
        val backups = parseBackups(
            JSONArray(
                """[{"key":"backups/backup_1.sql","name":"backup_1","size":1024,
                    "createdAt":"2026-12-30T10:00:00.000Z"},
                   {"key":"backups/backup_2.sql","name":"backup_2","size":2048,
                    "createdAt":"2026-12-30T12:00:00.000Z"}]"""
            )
        )
        assertEquals(2, backups.size)
        assertEquals("backup_2", backups[0].name) // terbaru dulu
        assertEquals(2048L, backups[0].size)

        val passkeys = parsePasskeys(
            JSONArray(
                """[{"id":"p1","deviceName":"Pixel","createdAt":"2026-12-30T10:00:00.000Z"},
                   {"id":"p2","deviceName":null,"createdAt":"2026-12-29T10:00:00.000Z"}]"""
            )
        )
        assertEquals("Pixel", passkeys[0].deviceName)
        assertNull(passkeys[1].deviceName)
    }

    @Test
    fun aliasStatsParsed() {
        val alias = parseAlias(
            JSONObject(
                """{"id":"a1","prefix":"x","domain":"example.com","type":"permanent",
                    "status":"active","emailCount":10,"handledCount":12,
                    "forwardedCount":7,"repliedCount":2,"blockedCount":1}"""
            )
        )
        assertEquals(7, alias.forwardedCount)
        assertEquals(2, alias.repliedCount)
        assertEquals(1, alias.blockedCount)
    }

    @Test
    fun formatSizeWorks() {
        assertEquals("512 B", formatSize(512))
        assertEquals("2.0 KB", formatSize(2048))
        assertEquals("1.5 MB", formatSize(1572864))
    }

    private fun aliasOf(id: String, type: String, status: String) = Alias(
        id = id, prefix = id, domain = "example.com", type = type, status = status,
        forwardingAddress = null, forwardingEnabled = true, expiresAt = null,
        createdAt = "2026-12-30T00:00:00.000Z", emailCount = 0
    )

    @Test
    fun aliasesSplitByTypeLikeWeb() {
        val all = listOf(
            aliasOf("p1", "permanent", "active"),
            aliasOf("d1", "disposable", "active"),
            aliasOf("d2", "disposable", "expired"),
            aliasOf("p2", "permanent", "inactive"),
        )
        assertEquals(listOf("p1", "p2"), aliasesOfType(all, "permanent").map { it.id })
        assertEquals(listOf("d1", "d2"), aliasesOfType(all, "disposable").map { it.id })
        // Halaman Email Sementara hanya sesi aktif.
        assertEquals(listOf("d1"), activeDisposableAliases(all).map { it.id })
        val unread = mapOf("p1" to 2, "d1" to 3, "d2" to 5)
        assertEquals(2, unreadForType(all, unread, "permanent"))
        assertEquals(8, unreadForType(all, unread, "disposable"))
    }

    @Test
    fun createPayloadRandomVsCustomLikeWeb() {
        // Acak permanen: tanpa prefix, forwarding wajib ikut.
        val randomPermanent = buildCreateAliasPayload(
            type = "permanent", custom = false, prefix = "diabaikan",
            forwardingAddress = "tujuan@example.com", durationMinutes = 1440
        )
        assertEquals("permanent", randomPermanent.getString("type"))
        assertFalse(randomPermanent.has("prefix"))
        assertEquals("tujuan@example.com", randomPermanent.getString("forwardingAddress"))
        assertFalse(randomPermanent.has("duration"))

        // Kustom permanen: prefix sendiri, dinormalisasi huruf kecil.
        val customPermanent = buildCreateAliasPayload(
            type = "permanent", custom = true, prefix = " Belanja.2026 ",
            forwardingAddress = "tujuan@example.com", durationMinutes = null
        )
        assertEquals("belanja.2026", customPermanent.getString("prefix"))

        // Kustom sementara: prefix sendiri + durasi, tanpa forwarding.
        val customTemp = buildCreateAliasPayload(
            type = "disposable", custom = true, prefix = "Promo-Toko",
            forwardingAddress = "tujuan@example.com", durationMinutes = 60
        )
        assertEquals("disposable", customTemp.getString("type"))
        assertEquals("promo-toko", customTemp.getString("prefix"))
        assertEquals(60, customTemp.getInt("duration"))
        assertFalse(customTemp.has("forwardingAddress"))

        // Acak sementara: tanpa prefix.
        val randomTemp = buildCreateAliasPayload(
            type = "disposable", custom = false, prefix = "",
            forwardingAddress = null, durationMinutes = 15
        )
        assertFalse(randomTemp.has("prefix"))
        assertEquals(15, randomTemp.getInt("duration"))
        assertEquals(listOf(15, 60, 1440, 10080), DISPOSABLE_DURATIONS)
    }

    @Test
    fun prefixValidationMatchesServer() {
        assertTrue(isValidPrefix("a.b-c9"))
        assertTrue(isValidPrefix("abc"))
        assertFalse(isValidPrefix("ab"))
        assertFalse(isValidPrefix("a".repeat(65)))
        assertFalse(isValidPrefix(".abc"))
        assertFalse(isValidPrefix("abc-"))
        assertFalse(isValidPrefix("a..b"))
        assertFalse(isValidPrefix("a--b"))
        assertFalse(isValidPrefix("a_b"))
        assertFalse(isValidPrefix("a b"))
    }

    @Test
    fun updateVersionComparison() {
        assertTrue(compareVersions("v1.0.1", "1.0.0") > 0)
        assertTrue(compareVersions("1.1.0", "1.0.9") > 0)
        assertTrue(compareVersions("2.0.0", "1.9.9") > 0)
        assertEquals(0, compareVersions("v1.0.0", "1.0.0"))
        assertTrue(compareVersions("1.0.0", "1.0.1") < 0)
        assertEquals(0, compareVersions("1.0", "1.0.0"))
    }

    @Test
    fun releaseNotesCleanedFromMarkdown() {
        val cleaned = cleanReleaseNotes(
            "## Baru\n- **Alias** dan `Temp` terpisah\n- Lihat [panduan](https://example.com)\n\n\n> catatan"
        )
        assertFalse(cleaned.contains("##"))
        assertFalse(cleaned.contains("**"))
        assertFalse(cleaned.contains("`"))
        assertTrue(cleaned.contains("• Alias dan Temp terpisah"))
        assertTrue(cleaned.contains("panduan"))
        assertFalse(cleaned.contains("https://example.com"))
    }

    @Test
    fun parseLatestReleasePicksApkAsset() {
        val json = """
            {"tag_name":"v1.1.0","name":"Rilis","body":"## Baru\n- Fitur",
             "assets":[
               {"name":"source.zip","size":10,
                "browser_download_url":"https://example.com/source.zip"},
               {"name":"AwdMail-v1.1.0.apk","size":2600000,
                "browser_download_url":"https://example.com/AwdMail-v1.1.0.apk",
                "digest":"sha256:abc"},
               {"name":"lain.apk","size":20,
                "browser_download_url":"https://example.com/lain.apk"}]}
        """.trimIndent()
        val result = parseLatestRelease(json, "1.0.0")
        assertTrue(result is UpdateChecker.Result.Available)
        val info = (result as UpdateChecker.Result.Available).info
        assertEquals("1.1.0", info.version)
        assertEquals("AwdMail-v1.1.0.apk", info.assetName)
        assertEquals(2600000L, info.assetSize)
        assertTrue(info.notes.contains("Fitur"))
        assertFalse(info.notes.contains("##"))

        val upToDate = parseLatestRelease(json, "1.1.0")
        assertTrue(upToDate is UpdateChecker.Result.UpToDate)
        assertNull(parseLatestRelease("bukan json", "1.0.0"))
    }

    @Test
    fun htmlClassificationForDetailView() {
        assertTrue(isSimpleHtml("<p>Halo</p>"))
        assertFalse(isSimpleHtml("<table><tr><td>Halo</td></tr></table>"))
        assertFalse(isSimpleHtml("<p style=\"color:red\">Halo</p>"))
        assertTrue(hasRemoteImages("<img src=\"https://example.com/a.png\">"))
        assertFalse(hasRemoteImages("<p>Tanpa gambar</p>"))
    }

    @Test
    fun senderNameOnlyWhenDistinct() {
        assertNull(senderNameIfDistinct("a@example.com"))
        assertEquals(
            "Budi",
            senderNameIfDistinct("Budi <budi@example.com>"),
        )
    }

    @Test
    fun diagnosticsLogSanitizesSecrets() {
        val log = Diagnostics.sanitize(
            "gagal ke https://mail.contoh.id/api untuk budi@contoh.id " +
                "Bearer abc.def.ghi password=hunter2 token: xyz"
        )
        assertFalse(log.contains("mail.contoh.id"))
        assertFalse(log.contains("budi@contoh.id"))
        assertFalse(log.contains("abc.def.ghi"))
        assertFalse(log.contains("hunter2"))
        assertFalse(log.contains("xyz"))
    }
}
