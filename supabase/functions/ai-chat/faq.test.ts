import assert from "node:assert/strict"
import test from "node:test"
import { replyToFaq } from "./faq.ts"
import { normalizeWhatsappNumber } from "../../../src/lib/payment-settings.ts"

test("answers opening hours and normalizes accented greetings", () => {
  assert.match(replyToFaq("Jam operasional bengkel?"), /Senin–Sabtu/)
  assert.match(replyToFaq("Pági"), /asisten NEW RAJAWALI MOTOR/)
})

test("provides the workshop address", () => {
  assert.match(replyToFaq("Di mana lokasi NEW RAJAWALI MOTOR?"), /Jl\. Kusuma No\. 79/)
})

test("answers the published vehicle and booking FAQs", () => {
  assert.match(replyToFaq("Kendaraan apa saja yang bisa diservis?"), /mobil pribadi.*bus/s)
  assert.match(replyToFaq("Servis apa saja yang tersedia?"), /servis mesin, ganti oli/)
  assert.match(replyToFaq("Apakah perlu booking sebelum datang?"), /Booking membantu kami menyiapkan slot/)
  assert.match(replyToFaq("Apa yang perlu disiapkan sebelum servis?"), /Siapkan data kendaraan/)
})

test("does not invent a service price", () => {
  assert.match(replyToFaq("Berapa harga servis?"), /tidak ingin menebak harga/)
})

test("explains that manual payments require verification", () => {
  assert.match(replyToFaq("Bagaimana pembayaran QRIS?"), /menunggu verifikasi admin/)
})

test("directs booking status questions to account history", () => {
  assert.match(replyToFaq("Cek status booking saya"), /riwayat booking/)
})

test("responds helpfully to greetings and unsupported questions", () => {
  assert.match(replyToFaq("Halo!"), /asisten NEW RAJAWALI MOTOR/)
  assert.match(replyToFaq("Pertanyaan lain"), /pertanyaan umum/)
})

test("normalizes common Indonesian WhatsApp number formats", () => {
  assert.equal(normalizeWhatsappNumber("0812 3456 7890"), "6281234567890")
  assert.equal(normalizeWhatsappNumber("+62 812-3456-7890"), "6281234567890")
  assert.equal(normalizeWhatsappNumber("0062 812 3456 7890"), "6281234567890")
  assert.equal(normalizeWhatsappNumber("123"), null)
})
