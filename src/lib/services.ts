export type ServicePart = 'piston' | 'oil-filter' | 'brake-disc' | 'spark-plug' | 'battery' | 'shock' | 'ac' | 'modification' | 'paint'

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
      'Perbaikan tidak sekedar menebak',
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
  {
    id: 'ac-service',
    title: 'Servis AC Mobil',
    note: 'Kabin kembali dingin',
    description: 'Inspeksi, pengisian freon, dan perbaikan AC mobil.',
    longDescription: 'Pemeriksaan menyeluruh sistem AC mobil mulai dari kompresor, evaporator, dan condenser hingga filter kabin, disertai perbaikan bocor dan pengisian freon sesuai kondisi kendaraan.',
    part: 'ac',
    problems: [
      'AC tidak dingin atau hanya mengeluarkan angin',
      'Suhu kabin tidak turun meski AC dinyalakan lama',
      'Freon cepat habis karena kebocoran',
      'Kompresor berbunyi atau AC mati total',
    ],
    symptoms: [
      'Udara dari ventilasi terasa hangat',
      'Muncul bau apek dari AC',
      'Kompresor tidak berputar atau bersuara kasar',
      'Kaca mobil cepat berembun dari dalam',
    ],
    benefits: [
      'Suhu kabin kembali dingin dan stabil',
      'Sumber kebocoran freon ditemukan dan diperbaiki',
      'Performa kompresor diperiksa menyeluruh',
      'Udara kabin lebih bersih dengan filter yang layak',
    ],
    procedures: [
      'Inspeksi dan diagnosa sistem AC',
      'Pemeriksaan tekanan dan pengisian freon',
      'Deteksi dan perbaikan kebocoran',
      'Pembersihan evaporator dan condenser',
      'Pemeriksaan kompresor dan filter kabin',
      'Uji suhu akhir di kabin',
    ],
  },
  {
    id: 'car-modification',
    title: 'Modifikasi Mobil',
    note: 'Tampil beda, tetap aman',
    description: 'Modifikasi eksterior, interior, dan pencahayaan.',
    longDescription: 'Modifikasi kendaraan untuk tampilan dan fungsi, mulai dari eksterior dan interior hingga upgrade pencahayaan serta pemasangan aksesori dengan memperhatikan keamanan instalasi.',
    part: 'modification',
    problems: [
      'Tampilan kendaraan terasa standar dan membosankan',
      'Pencahayaan malam hari kurang terang',
      'Aksesori yang diinginkan belum terpasang',
      'Kenyamanan kabin ingin ditingkatkan',
    ],
    symptoms: [
      'Lampu bawaan terasa kurang terang di malam hari',
      'Interior terasa polos dan kurang fungsional',
      'Pemasangan aksesori pernah gagal atau longgar',
      'Tampilan mobil ingin dibedakan dari standar',
    ],
    benefits: [
      'Tampilan mobil lebih personal dan segar',
      'Pencahayaan dan visibilitas malam meningkat',
      'Aksesori terpasang rapi dan berfungsi baik',
      'Bodi dan kelistrikan diperiksa sebelum pemasangan',
    ],
    procedures: [
      'Konsultasi konsep dan kebutuhan modifikasi',
      'Pemeriksaan bodi dan kelistrikan kendaraan',
      'Penjelasan opsi pemasangan dan estimasi',
      'Pemasangan sesuai persetujuan',
      'Uji fungsi dan pengecekan akhir',
    ],
  },
  {
    id: 'body-repainting',
    title: 'Body Repair & Cat',
    note: 'Rapikan penampilan',
    description: 'Perbaikan bodi penyok dan pengecatan ulang.',
    longDescription: 'Perbaikan kerusakan bodi seperti penyok dan panel yang tidak rata, dilanjutkan pengecatan ulang dan restorasi cat agar tampilan kendaraan kembali rapi dan warnanya segar.',
    part: 'paint',
    problems: [
      'Bodi penyok atau panel tidak rata',
      'Cat baret, terkelupas, atau kusam',
      'Warna cat tidak seragam antar panel',
      'Tampilan kendaraan terlihat lelah dan tua',
    ],
    symptoms: [
      'Ada lekukan atau gelombang pada panel bodi',
      'Cat mengelupas sampai ke dasar',
      'Warna pudar karena usia dan cuaca',
      'Panel bergeser atau celah tidak sejajar',
    ],
    benefits: [
      'Permukaan bodi kembali rata dan rapi',
      'Warna cat segar dan lebih seragam',
      'Perlindungan bodi dari korosi meningkat',
      'Nilai tampilan kendaraan kembali naik',
    ],
    procedures: [
      'Inspeksi kerusakan bodi dan cat',
      'Perbaikan penyok dan panel sesuai kondisi',
      'Persiapan permukaan dan pendempulan',
      'Pengecatan dan penyelarasan warna',
      'Poles akhir dan inspeksi hasil',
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
