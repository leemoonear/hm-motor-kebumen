const normalize = (value: string) =>
  value
    .normalize("NFKD")
    .replace(/\p{Diacritic}/gu, "")
    .toLowerCase()
    .trim()

export function replyToFaq(message: string): string {
  const text = normalize(message)

  if (/^(halo|hai|hi|hello|pagi|siang|sore|malam)[!. ]*$/.test(text)) {
    return "Halo! Saya asisten NEW RAJAWALI MOTOR. Saya bisa membantu informasi booking, servis, pembayaran, lokasi, dan jam operasional. Ada yang ingin ditanyakan?"
  }

  if (/\b(kendaraan apa saja|kendaraan yang bisa|jenis kendaraan|mobil apa saja|melayani kendaraan)\b/.test(text)) {
    return "Kami melayani mobil pribadi, mobil niaga, truk ringan maupun berat, bus, dan kendaraan armada perusahaan."
  }

  if (/\b(servis apa saja|layanan apa saja|jenis servis|layanan tersedia)\b/.test(text)) {
    return "Layanan NEW RAJAWALI MOTOR meliputi servis mesin, ganti oli, rem dan transmisi, tune up, kelistrikan, serta kaki-kaki."
  }

  if (/\b(perlu booking|harus booking|wajib booking|sebelum datang|booking dulu)\b/.test(text)) {
    return "Booking membantu kami menyiapkan slot dan mekanik. Anda tetap bisa menghubungi kami untuk menanyakan ketersediaan hari ini."
  }

  if (/\b(sebelum servis|persiapan servis|disiapkan sebelum|perlu disiapkan)\b/.test(text)) {
    return "Siapkan data kendaraan, nomor WhatsApp aktif, dan ceritakan keluhannya saat booking. Teknisi akan mengonfirmasi pemeriksaan dan estimasi sebelum pengerjaan."
  }

  if (/\b(jam|buka|operasional|tutup)\b/.test(text)) {
    return "NEW RAJAWALI MOTOR buka Senin–Sabtu, pukul 08.00–17.00 WIB. Pada hari Minggu bengkel tutup."
  }

  if (/\b(alamat|lokasi|maps|google maps|dimana|rute|arah)\b/.test(text)) {
    return "Lokasi NEW RAJAWALI MOTOR: Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia. Buka peta: https://www.google.com/maps/search/?api=1&query=-7.665361,109.661494"
  }

  if (/\b(harga|biaya|tarif|ongkos|estimasi harga|harganya)\b/.test(text)) {
    return "Harga bergantung pada jenis servis dan kondisi kendaraan. Saya tidak ingin menebak harga; silakan lihat layanan di aplikasi atau hubungi admin NEW RAJAWALI MOTOR untuk estimasi."
  }

  if (/\b(bayar|pembayaran|qris|transfer|invoice|tagihan|lunas|rekening|midtrans|metode pembayaran)\b/.test(text)) {
    return "Buka tagihan di aplikasi untuk melihat metode pembayaran yang tersedia. Pembayaran transfer/QRIS menunggu verifikasi admin; status baru menjadi lunas setelah pembayaran dikonfirmasi."
  }

  if (/\b(status|progress|progres|selesai)\b/.test(text)) {
    return "Untuk melihat status servis, masuk ke akun pelanggan lalu buka riwayat booking. Saya tidak dapat melihat status kendaraan atau transaksi secara langsung. Jika perlu bantuan, hubungi admin NEW RAJAWALI MOTOR."
  }

  if (/\b(booking|reservasi|pesan|jadwal|servis|service|bengkel)\b/.test(text)) {
    return "Untuk booking, pilih layanan dan jadwal di aplikasi, lalu isi data kendaraan serta nomor WhatsApp. Booking tersimpan di riwayat akun setelah Anda masuk."
  }

  if (/\b(admin|cs|wa|whatsapp|hubungi|kontak|petugas|manusia)\b/.test(text)) {
    return "Untuk bantuan langsung, gunakan tombol WhatsApp/Hubungi Admin di aplikasi. Tim NEW RAJAWALI MOTOR dapat membantu pertanyaan khusus tentang kendaraan dan transaksi."
  }

  return "Saya bisa membantu pertanyaan umum tentang jenis kendaraan, booking, pembayaran, lokasi, dan jam operasional NEW RAJAWALI MOTOR. Untuk pertanyaan khusus, gunakan tombol WhatsApp di aplikasi."
}
