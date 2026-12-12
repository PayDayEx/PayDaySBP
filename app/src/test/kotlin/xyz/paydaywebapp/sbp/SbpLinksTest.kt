package xyz.paydaywebapp.sbp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SbpLinksTest {

    private val id = "AD10006M0OA6RPU48IBQ1MIU2GVTB4S6"

    private fun payment(check: LinkCheck): SbpPayment {
        assertTrue("expected payment, got $check", check is LinkCheck.Payment)
        return (check as LinkCheck.Payment).payment
    }

    @Test
    fun parsesDynamicLinkWithSum() {
        val link = "https://qr.nspk.ru/$id?type=02&bank=100000000111&sum=100000&cur=RUB&crc=AB12"
        val p = payment(SbpLinks.parse(link))
        assertEquals(id, p.id)
        assertEquals(100000L, p.sumKopecks)
        assertEquals(link, p.link)
        assertEquals("qr_${id}_100000", p.startPayload)
        assertEquals("https://qr.nspk.ru/$id", p.canonicalLink)
    }

    @Test
    fun parsesBareLink() {
        val p = payment(SbpLinks.parse("https://qr.nspk.ru/$id"))
        assertNull(p.sumKopecks)
        assertEquals("qr_$id", p.startPayload)
    }

    @Test
    fun parsesStaticLinkWithoutSum() {
        val p = payment(SbpLinks.parse("https://qr.nspk.ru/BS2A007PQFSVB24H8JNRJ80MT5JDH51P?type=01&bank=100000000008&crc=F80C"))
        assertEquals("BS2A007PQFSVB24H8JNRJ80MT5JDH51P", p.id)
        assertNull(p.sumKopecks)
    }

    @Test
    fun acceptsHttpUpperCaseHostAndTrailingSlash() {
        assertEquals(id, payment(SbpLinks.parse("http://QR.NSPK.RU/$id/")).id)
    }

    @Test
    fun normalizesIdToUpperCase() {
        assertEquals(id, payment(SbpLinks.parse("https://qr.nspk.ru/${id.lowercase()}")).id)
    }

    @Test
    fun ignoresInvalidSums() {
        listOf("abc", "0", "-5", "1234567890123", "", "10.5").forEach { sum ->
            assertNull(sum, payment(SbpLinks.parse("https://qr.nspk.ru/$id?sum=$sum")).sumKopecks)
        }
        assertEquals(999999999999L, payment(SbpLinks.parse("https://qr.nspk.ru/$id?SUM=999999999999")).sumKopecks)
    }

    @Test
    fun rejectsForeignHostsAndShapes() {
        listOf(
            "https://qr.nspk.ru.example.com/$id",
            "https://evilqr.nspk.ru/$id",
            "https://nspk.ru/$id",
            "https://qr.nspk.ru@example.com/$id",
            "https://user@qr.nspk.ru/$id",
            "https://qr.nspk.ru:8443/$id",
            "ftp://qr.nspk.ru/$id",
            "bank100000000111://qr.nspk.ru/$id",
            "https://qr.nspk.ru/",
            "https://qr.nspk.ru/proxyapp/c2bmembers.json",
            "https://qr.nspk.ru/${id}X",
            "https://qr.nspk.ru/${id.drop(1)}",
            "https://qr.nspk.ru/$id/extra",
            "not a link",
            "https://qr.nspk.ru/ AD1",
        ).forEach { assertEquals(it, LinkCheck.Unsupported, SbpLinks.parse(it)) }
    }

    @Test
    fun bankSchemeLinksNeedPermission() {
        val link = "bank100000000111://qr.nspk.ru/$id?type=02&bank=100000000111&sum=125050&cur=RUB"
        assertEquals(LinkCheck.Unsupported, SbpLinks.parse(link))
        val asked = mutableListOf<String>()
        val p = payment(SbpLinks.parse(link) { asked += it; true })
        assertEquals(listOf("bank100000000111"), asked)
        assertEquals(id, p.id)
        assertEquals(125050L, p.sumKopecks)
        assertEquals("https://qr.nspk.ru/$id?type=02&bank=100000000111&sum=125050&cur=RUB", p.link)
        assertEquals(id, payment(SbpLinks.parse("BANK100000000111://QR.NSPK.RU/$id") { true }).id)
        assertEquals(LinkCheck.Unsupported, SbpLinks.parse(link) { false })
    }

    @Test
    fun bankSchemeLinksKeepTheSameChecks() {
        val allowAll: (String) -> Boolean = { true }
        assertEquals(
            LinkCheck.Subscription("https://sub.nspk.ru/$id?type=01"),
            SbpLinks.parse("bank100000000111://sub.nspk.ru/$id?type=01", allowAll),
        )
        listOf(
            "bank100000000111://example.com/$id",
            "bank100000000111://qr.nspk.ru:1/$id",
            "bank100000000111://user@qr.nspk.ru/$id",
            "bank100000000111://qr.nspk.ru/",
            "bank100000000111:$id",
            "bank1000000001://qr.nspk.ru/$id",
            "banking://qr.nspk.ru/$id",
            "tg://qr.nspk.ru/$id",
        ).forEach { assertEquals(it, LinkCheck.Unsupported, SbpLinks.parse(it, allowAll)) }
        assertTrue(SbpLinks.isBankScheme("bank100000000111"))
        assertFalse(SbpLinks.isBankScheme("bank10000000011"))
        assertFalse(SbpLinks.isBankScheme(null))
    }

    @Test
    fun recognisesSubscriptionLinks() {
        val link = "https://sub.nspk.ru/BS1A0035Q7V8GK3P9T1E2OQ6SNA3FMH0?type=01"
        assertEquals(LinkCheck.Subscription(link), SbpLinks.parse(link))
    }

    @Test
    fun findsLinkInSharedText() {
        val text = "Оплатите заказ №17: https://qr.nspk.ru/$id?type=02&sum=35000&cur=RUB. Спасибо!"
        val p = payment(SbpLinks.find(text))
        assertEquals(id, p.id)
        assertEquals(35000L, p.sumKopecks)
        assertEquals("https://qr.nspk.ru/$id?type=02&sum=35000&cur=RUB", p.link)
    }

    @Test
    fun findsLinkWithoutSchemeOrWithBankScheme() {
        assertEquals(id, payment(SbpLinks.find("qr.nspk.ru/$id")).id)
        val p = payment(SbpLinks.find("bank100000000111://qr.nspk.ru/$id?sum=500"))
        assertEquals(500L, p.sumKopecks)
        assertEquals("https://qr.nspk.ru/$id?sum=500", p.link)
    }

    @Test
    fun findsFirstOfSeveralLinks() {
        val other = "BD20107J1TE7NAQH8UNPS5IQBQHP6UOJ"
        assertEquals(id, payment(SbpLinks.find("https://qr.nspk.ru/$id и https://qr.nspk.ru/$other")).id)
    }

    @Test
    fun ignoresLookalikesInText() {
        listOf(
            "https://evilqr.nspk.ru/$id",
            "https://x.qr.nspk.ru/$id",
            "https://example.com/qr.nspk.ru/$id",
            "user@qr.nspk.ru/$id",
            "qr.nspk.ru/${id}X",
            "qr.nspk.ru/${id.drop(2)}",
            "просто текст",
        ).forEach { assertEquals(it, LinkCheck.Unsupported, SbpLinks.find(it)) }
    }

    @Test
    fun findsSubscriptionInText() {
        val check = SbpLinks.find("Подписка: sub.nspk.ru/BS1A0035Q7V8GK3P9T1E2OQ6SNA3FMH0")
        assertEquals(LinkCheck.Subscription("https://sub.nspk.ru/BS1A0035Q7V8GK3P9T1E2OQ6SNA3FMH0"), check)
    }

    @Test
    fun payloadFitsTelegramLimits() {
        val p = payment(SbpLinks.parse("https://qr.nspk.ru/$id?sum=999999999999"))
        assertTrue(p.startPayload.length <= 64)
        assertTrue(Regex("[A-Za-z0-9_-]+").matches(p.startPayload))
    }
}
