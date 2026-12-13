export type ServicePart = 'piston' | 'oil-filter' | 'brake-disc' | 'spark-plug' | 'battery' | 'shock'

export type ServiceDefinition = {
  id: string
  title: string
  note: string
  description: string
  longDescription: string
  part: ServicePart
  problems: string[]
  symptoms: string[]
  benefits: string[]
  procedures: string[]
}

/**
 * Single source of truth for the workshop service catalog.
 * Pricing and duration are intentionally omitted because the workshop has no
 * published price list or duration data; both are confirmed by the admin during
 * booking. Do not add invented figures here.
 */
export const services: ServiceDefinition[] = [
  {
    id: 'servis-mesin',
    title: 'Servis Mesin',
    note: 'Performa prima',
    description: 'Diagnosa dan perbaikan mesin untuk performa optimal.',
    longDescription: 'Pemeriksaan menyeluruh pada sistem mesin untuk menemukan sumber keluhan, lalu perbaikan disesuaikan dengan hasil diagnosa dan persetujuan Anda.',
    part: 'piston',
    problems: [
      'Mesin sulit menyala atau starter bekerja berat',
      'Tenaga mesin menurun dan akselerasi lemah',
      'Suara mesin kasar, bergetar, atau tidak stabil',
      'Konsumsi bahan bakar meningkat tanpa sebab jelas',
    ],
    symptoms: [
      'Lampu indikator mesin menyala',
      'Asap knalpot berwarna tidak normal',
      'Mesin sering mati saat berhenti',
      'Getaran terasa di kabin saat idle',
    ],
    benefits: [
      'Diagnosa terarah sebelum penggantian part',
      'Performa dan respons mesin kembali normal',
      'Pemakaian bahan bakar lebih terkendali',
      'Temuan dan tindakan dijelaskan lebih dulu',
    ],
    procedures: [
      'Konsultasi keluhan dan riwayat perawatan',
      'Pemeriksaan mesin dan sistem pendukung',
      'Penjelasan temuan serta estimasi pekerjaan',
      'Perbaikan dan penyetelan sesuai persetujuan',
      'Uji jalan dan pengecekan akhir',
    ],
  },
  {
    id: 'tune-up',
    title: 'Tune Up',
    note: 'Lebih responsif',
    description: 'Penyetelan menyeluruh untuk kendaraan yang responsif.',
    longDescription: 'Tune up mengembalikan kenyamanan dan respons kendaraan melalui pemeriksaan komponen pembakaran, filter, cairan, dan penyetelan dasar.',
    part: 'spark-plug',
    problems: [
      'Kendaraan terasa lambat merespons gas',
      'Mesin bergetar atau berjalan tidak halus',
      'Konsumsi bahan bakar naik',
      'Perawatan berkala sudah waktunya dilakukan',
    ],
    symptoms: [
      'Tarikan kendaraan terasa berat',
      'Mesin idle tidak stabil',
      'Sulit menyalakan mesin saat dingin',
      'Getaran terasa saat berakselerasi',
    ],
    benefits: [
      'Respons gas lebih baik',
      'Mesin bekerja lebih halus',
      'Perawatan berkala tercatat rapi',
      'Komponen bermasalah ditemukan lebih awal',
    ],
    procedures: [
      'Pemeriksaan kondisi mesin dan komponen tune up',
      'Pengecekan filter, busi, dan cairan',
      'Penyetelan dasar sesuai kondisi kendaraan',
      'Uji jalan singkat',
      'Ringkasan pekerjaan dan saran perawatan',
    ],
  },
  {
    id: 'ganti-oli',
    title: 'Ganti Oli',
    note: 'Perawatan rutin',
    description: 'Perawatan berkala dengan oli berkualitas dan tepat.',
    longDescription: 'Penggantian oli dan filter oli sesuai kebutuhan kendaraan, dengan pengecekan kebocoran dan level cairan agar mesin terlindungi.',
    part: 'oil-filter',
    problems: [
      'Jadwal ganti oli sudah terlewati',
      'Oli mesin terlihat gelap atau berkurang',
      'Mesin terasa lebih kasar saat bekerja',
      'Ingin perawatan rutin sebelum perjalanan jauh',
    ],
    symptoms: [
      'Lampu oli menyala saat idle',
      'Suara mesin lebih kasar dari biasanya',
      'Ada tetesan oli di area parkir',
      'Oli terasa encer atau berbau tidak normal',
    ],
    benefits: [
      'Mesin terlindungi dari keausan',
      'Sirkulasi pelumasan tetap optimal',
      'Kebocoran dapat ditemukan lebih awal',
      'Riwayat perawatan rutin lebih tertata',
    ],
    procedures: [
      'Pengecekan level dan kondisi oli',
      'Penggantian oli dan filter oli',
      'Pemeriksaan kebocoran dan baut pembuangan',
      'Pengecekan level cairan pendukung',
      'Uji mesin dan pengecekan akhir',
    ],
  },
  {
    id: 'rem-transmisi',
    title: 'Rem & Transmisi',
    note: 'Aman di jalan',
    description: 'Pemeriksaan sistem pengereman dan perpindahan gigi.',
    longDescription: 'Pemeriksaan rem dan transmisi untuk memastikan kendaraan berhenti dengan aman dan perpindahan gigi bekerja halus.',
    part: 'brake-disc',
    problems: [
      'Rem berbunyi atau terasa bergetar',
      'Jarak pengereman terasa memanjang',
      'Perpindahan gigi tidak halus',
      'Kendaraan sulit masuk gigi tertentu',
    ],
    symptoms: [
      'Pedal rem terasa dalam atau kenyal',
      'Getaran saat mengerem',
      'Suara mendesis atau berdecit',
      'Putaran mesin naik tanpa percepatan',
    ],
    benefits: [
      'Pengereman lebih aman dan konsisten',
      'Perpindahan gigi lebih halus',
      'Keausan komponen terpantau',
      'Risiko masalah lebih besar dicegah',
    ],
    procedures: [
      'Pemeriksaan sistem rem dan kondisinya',
      'Pengecekan transmisi dan perpindahan gigi',
      'Penjelasan temuan dan rekomendasi',
      'Perbaikan atau penggantian sesuai persetujuan',
      'Uji jalan dan pengecekan keamanan',
    ],
  },
  {
    id: 'kelistrikan',
    title: 'Kelistrikan',
    note: 'Diagnosa akurat',
    description: 'Deteksi dan perbaikan kelistrikan kendaraan.',
    longDescription: 'Diagnosa sistem kelistrikan kendaraan, termasuk aki, pengisian, starter, dan komponen elektrik yang memengaruhi keandalan kendaraan.',
    part: 'battery',
    problems: [
      'Kendaraan sulit atau tidak mau menyala',
      'Lampu dan komponen listrik tidak berfungsi',
      'Aki cepat habis atau lemah',
      'Indikator kelistrikan menyala tidak wajar',
    ],
    symptoms: [
      'Starter hanya berbunyi klik',
      'Lampu meredup saat mesin idle',
      'Aki perlu jump start berulang',
      'Sekring sering putus',
    ],
    benefits: [
      'Sumber gangguan listrik ditemukan lebih tepat',
      'Sistem pengisian diperiksa menyeluruh',
      'Risiko mogok berkurang',
      'Perbaikan tidak sekadar menebak',
    ],
    procedures: [
      'Wawancara gejala dan riwayat kelistrikan',
      'Pemeriksaan aki, pengisian, dan starter',
      'Pengukuran dan penelusuran rangkaian',
      'Perbaikan atau penggantian sesuai persetujuan',
      'Pengecekan fungsi kelistrikan akhir',
    ],
  },
  {
    id: 'kaki-kaki',
    title: 'Kaki-kaki',
    note: 'Berkendara nyaman',
    description: 'Perbaikan suspensi, roda, dan stabilitas berkendara.',
    longDescription: 'Pemeriksaan kaki-kaki kendaraan untuk mengatasi bunyi, getaran, dan ketidakstabilan dengan tindakan yang sesuai kondisi komponen.',
    part: 'shock',
    problems: [
      'Bunyi dari area roda atau suspensi',
      'Kendaraan terasa tidak stabil',
      'Setir bergetar atau berbelok tidak lurus',
      'Bannya aus tidak merata',
    ],
    symptoms: [
      'Bunyi saat melewati jalan bergelombang',
      'Getaran di setir atau kabin',
      'Kendaraan memantul berlebihan',
      'Ban depan terkikis di sisi tertentu',
    ],
    benefits: [
      'Berkendara lebih nyaman dan stabil',
      'Bunyi dan getaran berkurang',
      'Keausan ban lebih merata',
      'Komponen paling bermasalah diprioritaskan',
    ],
    procedures: [
      'Pemeriksaan suspensi, roda, dan lengan kaki-kaki',
      'Pengecekan kemudi dan kestabilan kendaraan',
      'Penjelasan temuan dan prioritas perbaikan',
      'Perbaikan atau penggantian sesuai persetujuan',
      'Uji jalan dan pengecekan akhir',
    ],
  },
]

export function findService(id: string | null | undefined): ServiceDefinition | null {
  if (!id) return null
  return services.find((service) => service.id === id) ?? null
}

export function findServiceByTitle(title: string): ServiceDefinition | null {
  return services.find((service) => service.title === title) ?? null
}

export const serviceTitles = services.map((service) => service.title)
