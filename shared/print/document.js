// SATU-SATUNYA sumber format PDF invoice & laporan keuangan.
// Dipakai web (src/lib/print-document.ts) dan Android (InvoicePrinting.kt).
// Ubah tampilan di sini saja supaya semua platform tetap sama.

const SHOP = {
  name: 'NEW RAJAWALI MOTOR',
  address: 'Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia',
  phone: 'WhatsApp 0812-1342-9736',
}

const METHODS = {
  cash: 'Tunai', bank_transfer: 'Transfer bank', qris: 'QRIS',
  e_wallet: 'E-wallet', credit_card: 'Kartu kredit', other: 'Lainnya',
}

const esc = (value) => String(value ?? '').replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`)
const method = (value) => METHODS[value] || value || '—'
const num = (value) => {
  const n = Math.round(Number(value) || 0)
  const text = String(Math.abs(n)).replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  return n < 0 ? `(${text})` : text
}
const rp = (value) => `Rp ${num(value)}`
const sum = (rows) => rows.reduce((total, row) => total + Number(row.amount || 0), 0)

// Tanggal selalu dalam WIB, tidak tergantung bahasa/zona waktu perangkat.
const day = (value) => {
  if (!value) return ''
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) return value
  const time = Date.parse(value)
  return Number.isNaN(time) ? String(value).slice(0, 10) : new Date(time + 7 * 3600000).toISOString().slice(0, 10)
}
const MONTHS = ['Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni', 'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember']
const longDate = (value) => {
  const [y, m, d] = day(value).split('-').map(Number)
  return y ? `${d} ${MONTHS[m - 1]} ${y}` : '—'
}

const CSS = `
*{box-sizing:border-box;margin:0;padding:0;-webkit-print-color-adjust:exact;print-color-adjust:exact}
.doc{width:100%;max-width:210mm;margin:0 auto;background:#fff;color:#17202a;text-align:left;
  font:400 9pt/1.45 'RajawaliDoc',Arial,sans-serif;-webkit-text-size-adjust:100%;text-size-adjust:100%}
/* Margin halaman dibuat di dalam dokumen: thead/tfoot diulang di tiap halaman. */
table{font:inherit;color:inherit}
.sheet{width:100%;border-collapse:collapse;table-layout:fixed}
.sheet>thead>tr>td,.sheet>tfoot>tr>td{height:14mm}
.sheet>tbody>tr>td{padding:0 14mm;vertical-align:top}
.head{display:block;padding:0 0 2mm;border-bottom:2px solid #17202a}
.head .shop{display:flex;justify-content:center;margin-bottom:2mm}
.head .shop img{height:62px;width:auto}
.head .kop{text-align:center}
.head .kop-line{font-size:14pt;line-height:1.2;white-space:nowrap}
.head .kop-line strong{color:#C40023;font-weight:800}
.head .kop-line b{color:#17202a;font-weight:800}
.head .kop-meta{display:flex;justify-content:center;flex-wrap:wrap;gap:0 5px;margin-top:2px;font-size:8pt;line-height:1.4;color:#59636e}
.head .kop-meta span + span::before{content:'·';margin-right:5px}
.head .contact{margin-top:8mm;font-size:8pt;line-height:1.4;color:#59636e}
.meta{margin:10px 0;display:grid;grid-template-columns:38mm 1fr;row-gap:2px}
.meta span{color:#59636e}
.cards{display:flex;gap:8px;margin:10px 0}
.cards div{flex:1;border:1px solid #d9dee4;border-left:3px solid #17202a;border-radius:4px;padding:6px 9px}
.cards span{display:block;font-size:7pt;font-weight:700;color:#59636e;text-transform:uppercase}
.cards strong{font-size:12pt}
h2{font-size:9.5pt;margin:12px 0 5px;padding-left:6px;border-left:3px solid #C40023;text-transform:uppercase;break-after:avoid}
.data{width:100%;border-collapse:collapse}
.data th,.data td{border:1px solid #d9dee4;padding:4px 6px;vertical-align:top;overflow-wrap:anywhere}
.data th{background:#1f2a3a;color:#fff;font-size:7pt;text-transform:uppercase;text-align:center}
.data thead{display:table-header-group}
.data tr{break-inside:avoid}
.data td.r{text-align:right;font-variant-numeric:tabular-nums}
.data .n{width:8mm;text-align:center}
.data .empty{text-align:center;font-style:italic;color:#59636e;padding:8px}
.data .total td{font-weight:800;background:#edf1f5}
.data small{display:block;color:#7a828c}
.keep{break-inside:avoid}
.sign{margin-top:14px}
.sign .place{text-align:right;margin-bottom:6px}
.sign .cols{display:flex;gap:10mm;text-align:center}
.sign .cols div{flex:1}
.sign .line{margin-top:18mm;border-top:1px solid #17202a;padding-top:2px;color:#59636e}
.note{margin-top:12px;padding-top:6px;border-top:1px solid #d9dee4;font-size:7.5pt;color:#59636e}
.totals{margin:10px 0 0 auto;width:80mm}
.totals div{display:flex;justify-content:space-between;padding:2px 0}
.totals .grand{border-top:2px solid #17202a;margin-top:4px;padding-top:5px;font-size:11pt;font-weight:800}
p{margin-top:8px}
`

// columns: [judul, kelas]; rows: array sel (sudah berupa teks aman/di-escape).
const table = (columns, rows, emptyText, foot) => `<table class="data">
<thead><tr>${columns.map(([label, cls]) => `<th class="${cls || ''}">${label}</th>`).join('')}</tr></thead>
<tbody>${rows.length
    ? rows.map((row) => `<tr>${row.map((cell, i) => `<td class="${columns[i][1] || ''}">${cell}</td>`).join('')}</tr>`).join('') + (foot || '')
    : `<tr><td class="empty" colspan="${columns.length}">${emptyText}</td></tr>`}</tbody></table>`

const header = (logoUrl, title, lines) => `<div class="head">
<div class="shop"><img src="${esc(logoUrl)}" alt=""></div>
<div class="kop"><div class="kop-line"><strong>${title}</strong> <b>RAJAWALI MOTOR KEBUMEN</b></div>
<div class="kop-meta">${lines.map((line) => `<span>${line}</span>`).join('')}</div></div>
<div class="contact">${SHOP.address} · ${SHOP.phone}</div>
</div>`

const group = (rows, key) => {
  const map = new Map()
  rows.forEach((row) => {
    const item = map.get(row[key]) || { count: 0, amount: 0 }
    item.count += 1
    item.amount += Number(row.amount || 0)
    map.set(row[key], item)
  })
  return [...map.entries()].sort((a, b) => b[1].amount - a[1].amount)
}

function financeBody(data) {
  const { startDate, endDate, balances } = data
  const inRange = (row) => day(row.date) >= startDate && day(row.date) <= endDate
  const byDate = (a, b) => String(a.date).localeCompare(String(b.date))
  const paidExpenses = data.expenses.filter((row) => !row.voided && !row.unpaid)
  const income = data.payments.filter(inRange).sort(byDate)
  const expenses = paidExpenses.filter(inRange).sort(byDate)
  const totalIn = sum(income)
  const totalOut = sum(expenses)

  const days = [...new Set([...income, ...expenses].map((row) => day(row.date)))].sort()
  const daily = days.map((date) => {
    const a = income.filter((row) => day(row.date) === date)
    const b = expenses.filter((row) => day(row.date) === date)
    return [longDate(date), num(sum(a)), a.length, num(sum(b)), b.length, num(sum(a) - sum(b))]
  })

  // Saldo yang dikirim dashboard adalah saldo AKHIR pada endDate.
  // Saldo awal = saldo akhir - pemasukan periode + pengeluaran periode,
  // sehingga transaksi setelah periode tidak pernah ikut mengurangi saldo awal.
  const total = balances
    ? ['cash', 'bank', 'qris', 'ewallet', 'other'].reduce((t, k) => t + Number(balances[k] || 0), 0)
    : null
  const opening = balances ? total - totalIn + totalOut : null
  const bal = (value) => (value === null ? '—' : num(value))

  const two = [['Uraian'], ['Nominal (Rp)', 'r']]
  const position = balances ? [
    ['Saldo kas (tunai)', num(balances.cash)],
    ['Saldo bank (transfer / kartu)', num(balances.bank)],
    ['Saldo QRIS', num(balances.qris)],
    ['Saldo e-wallet', num(balances.ewallet)],
    ['Saldo lainnya', num(balances.other)],
    ['<b>TOTAL SALDO</b>', `<b>${num(total)}</b>`],
    ['Piutang pelanggan (tagihan belum lunas)', num(balances.receivable)],
    ['Utang supplier belum dibayar', num(balances.payable)],
  ] : []

  return header(data.logoUrl, 'LAPORAN KEUANGAN', [
    `No. Dokumen: LK/${esc(startDate.replace(/-/g, ''))}-${esc(endDate.replace(/-/g, ''))}`,
    'Mata uang: Rupiah (IDR)',
  ]) + `
<div class="meta"><span>Periode laporan</span><b>: ${longDate(startDate)} s/d ${longDate(endDate)}</b>
<span>Dasar pencatatan</span><div>: Kas (pembayaran terverifikasi dan pengeluaran yang sudah dibayar)</div>
<span>Zona waktu</span><div>: Asia/Jakarta (WIB)</div>
<span>Dicetak pada</span><div>: ${longDate(data.printedAt)}</div></div>
<div class="cards"><div><span>Total pemasukan</span><strong>${rp(totalIn)}</strong></div>
<div><span>Total pengeluaran</span><strong>${rp(totalOut)}</strong></div>
<div><span>Laba kas periode</span><strong>${rp(totalIn - totalOut)}</strong></div></div>
<h2>A. Ringkasan harian</h2>
${table([['Tanggal'], ['Pemasukan (Rp)', 'r'], ['Trx', 'r'], ['Pengeluaran (Rp)', 'r'], ['Trx', 'r'], ['Bersih (Rp)', 'r']], daily, 'Tidak ada transaksi pada periode ini.')}
<h2>B. Rincian pemasukan terverifikasi</h2>
${table([['No', 'n'], ['Tanggal'], ['Invoice / No. transaksi'], ['Pelanggan'], ['Metode'], ['Nominal (Rp)', 'r']],
    income.map((row, i) => [i + 1, longDate(row.date), esc(row.invoice || '—'), esc(row.customer || '—'), esc(method(row.method)), num(row.amount)]),
    'Tidak ada pemasukan terverifikasi pada periode ini.')}
<h2>C. Rincian pengeluaran, gaji, dan belanja</h2>
${table([['No', 'n'], ['Tanggal bayar'], ['Kategori'], ['Uraian / Penerima'], ['Metode'], ['Nominal (Rp)', 'r']],
    expenses.map((row, i) => [i + 1, longDate(row.date), esc(row.category), esc([row.description, row.recipient].filter(Boolean).join(' / ')), esc(method(row.method)), num(row.amount)]),
    'Tidak ada pengeluaran terbayar pada periode ini.')}
<h2>D. Rekap pengeluaran per kategori</h2>
${table([['Kategori'], ['Trx', 'r'], ['Nominal (Rp)', 'r'], ['Porsi', 'r']],
    group(expenses, 'category').map(([name, g]) => [esc(name), g.count, num(g.amount), totalOut ? `${(g.amount / totalOut * 100).toFixed(1).replace('.', ',')}%` : '—']),
    'Belum ada pengeluaran terbayar.')}
<h2>E. Rekap pemasukan per metode pembayaran</h2>
${table([['Metode'], ['Trx', 'r'], ['Nominal (Rp)', 'r']],
    group(income, 'method').map(([name, g]) => [esc(method(name)), g.count, num(g.amount)]), 'Belum ada pemasukan.')}
<div class="keep"><h2>F. Rekonsiliasi saldo kas</h2>
${table(two, [
    [`Saldo awal periode (${longDate(startDate)})`, bal(opening)],
    ['Ditambah: total pemasukan', num(totalIn)],
    ['Dikurangi: total pengeluaran terbayar', num(totalOut)],
    [`<b>SALDO AKHIR PERIODE (${longDate(endDate)})</b>`, `<b>${bal(opening === null ? null : opening + totalIn - totalOut)}</b>`],
  ])}</div>
<div class="keep"><h2>G. Posisi keuangan per ${longDate(endDate)}</h2>
${table([['Pos'], ['Nominal (Rp)', 'r']], position, 'Data saldo tidak tersedia.')}</div>
<div class="keep"><div class="sign"><div class="place">Kebumen, ${longDate(data.printedAt)}</div>
<div class="cols">${['Dibuat oleh', 'Diperiksa oleh', 'Disetujui oleh'].map((label) => `<div><b>${label}</b><div class="line">Nama / Jabatan</div></div>`).join('')}</div></div>
<div class="note">Dokumen dihasilkan otomatis oleh sistem ${SHOP.name}. Nilai dalam Rupiah (IDR); angka dalam kurung bernilai negatif. Pengeluaran void tidak dihitung; pengeluaran belum dibayar tidak masuk arus kas.</div></div>`
}

function invoiceBody(data) {
  const items = data.items
  const total = (type) => items.filter((item) => item.type === type).reduce((t, item) => t + Number(item.total), 0)
  const subtotal = items.filter((item) => item.type !== 'discount' && item.type !== 'tax').reduce((t, item) => t + Number(item.total), 0)
  const line = (label, value, cls) => `<div class="${cls || ''}"><span>${label}</span><span>${value}</span></div>`
  return header(data.logoUrl, 'INVOICE SERVIS', [`No. ${esc(data.number)}`, 'Mata uang: Rupiah (IDR)']) + `
<div class="meta"><span>Tanggal terbit</span><b>: ${longDate(data.date)}</b>
<span>Jatuh tempo</span><div>: ${data.dueDate ? longDate(data.dueDate) : '—'}</div>
<span>Booking</span><div>: ${esc(data.bookingCode || '—')}</div>
<span>Ditagihkan kepada</span><b>: ${esc(data.customer || 'Pelanggan')}</b>
<span>Telepon</span><div>: ${esc(data.phone || '—')}</div>
<span>Alamat</span><div>: ${esc(data.address || '—')}</div>
<span>Kendaraan</span><div>: ${esc(data.vehicle || '—')}</div></div>
<p>${esc(data.description)}</p>
<h2>Rincian</h2>
${table([['No', 'n'], ['Uraian'], ['Kategori'], ['Satuan'], ['Jumlah', 'r'], ['Harga (Rp)', 'r'], ['Total (Rp)', 'r']],
    items.map((item, i) => [i + 1, `${esc(item.description)}<small>${esc(item.type)}</small>`, esc(item.category || '—'), esc(item.unit || '—'), String(Number(item.qty)).replace('.', ','), num(item.price), num(item.total)]),
    'Tidak ada rincian.')}
<div class="keep totals">${line('Subtotal', rp(subtotal))}${line('Diskon', rp(-Math.abs(total('discount'))))}${line('Pajak', rp(total('tax')))}
${line('Total tagihan', `<b>${rp(data.amount)}</b>`)}${line('Uang muka', rp(data.deposit))}${line('Sudah dibayar', rp(data.paidAmount))}
${line('Sisa tagihan', rp(Math.max(0, data.amount - data.paidAmount)), 'grand')}${line('Status', esc(data.status))}</div>
<h2>Riwayat pembayaran</h2>
${table([['Tanggal'], ['No. transaksi'], ['Metode'], ['Keterangan'], ['Nominal (Rp)', 'r']],
    data.payments.map((row) => [longDate(row.date), esc(row.number || '—'), esc(method(row.method)), esc([row.reference, row.notes].filter(Boolean).join(' · ') || '—'), num(row.amount)]),
    'Belum ada pembayaran tercatat.')}
<div class="keep">${data.bank ? `<p>Pembayaran: ${esc(data.bank)}</p>` : ''}${data.instructions ? `<p>${esc(data.instructions)}</p>` : ''}${data.issuer ? `<p>Diterbitkan oleh: ${esc(data.issuer)}</p>` : ''}
<div class="note">Terima kasih telah mempercayakan perawatan kendaraan kepada ${SHOP.name}. Hubungi ${SHOP.phone} untuk bantuan pembayaran.</div></div>`
}

// Bukti transaksi manual/walk-in. Bukan invoice booking aplikasi: nomornya
// memakai seri RJW-MAN dan tidak terhubung ke invoices.
function receiptBody(data) {
  const items = data.items || []
  const payments = data.payments || []
  const line = (label, value, cls) => `<div class="${cls || ''}"><span>${label}</span><span>${value}</span></div>`
  const status = data.status === 'voided'
    ? `Dibatalkan${data.voidReason ? `: ${esc(data.voidReason)}` : ''}`
    : data.paymentStatus === 'paid' ? 'Lunas' : data.paymentStatus === 'partial' ? 'Pembayaran sebagian' : 'Belum dibayar'
  return header(data.logoUrl, data.kind === 'income' ? 'BUKTI TRANSAKSI' : 'BUKTI PENGELUARAN', [
    `No. ${esc(data.number)}`,
    'Mata uang: Rupiah (IDR)',
  ]) + `
<div class="meta"><span>Tanggal</span><b>: ${longDate(data.date)}</b>
<span>Jenis</span><div>: ${data.kind === 'income' ? 'Pemasukan' : 'Pengeluaran'} · ${data.source === 'adjustment' ? 'Penyesuaian' : 'Manual / Walk-in'}</div>
<span>Pelanggan</span><div>: ${esc(data.customer || 'Walk-in')}</div>
<span>Telepon</span><div>: ${esc(data.phone || '—')}</div>
<span>Alamat</span><div>: ${esc(data.address || '—')}</div>
<span>Kendaraan</span><div>: ${esc(data.vehicle || '—')}</div>
<span>Status pembayaran</span><div>: ${esc(status)}</div></div>
<p>${esc(data.description)}</p>
<h2>Rincian</h2>
${table([['No', 'n'], ['Uraian'], ['Kategori'], ['Jumlah', 'r'], ['Harga (Rp)', 'r'], ['Diskon (Rp)', 'r'], ['Pajak (Rp)', 'r'], ['Total (Rp)', 'r']],
    items.map((item, i) => [i + 1, esc(item.description), esc(item.category || '—'), String(Number(item.qty)).replace('.', ','), num(item.price), num(item.discount), num(item.tax), num(item.total)]),
    'Tidak ada rincian.')}
<div class="keep totals">${line('Total transaksi', rp(data.total))}${line('Sudah dibayar', rp(data.paid))}
${line('Sisa tagihan', rp(data.remaining), 'grand')}${line('Status', esc(status))}</div>
<h2>Riwayat pembayaran</h2>
${table([['Tanggal'], ['No. transaksi'], ['Metode'], ['Keterangan'], ['Nominal (Rp)', 'r']],
    payments.map((row) => [longDate(row.date), esc(row.number || '—'), esc(method(row.method)), esc(row.notes || '—'), num(row.amount)]),
    'Belum ada pembayaran tercatat.')}
<div class="keep"><div class="sign"><div class="place">Kebumen, ${longDate(data.printedAt || new Date().toISOString())}</div>
<div class="cols">${['Dibuat oleh', 'Diterima oleh'].map((label) => `<div><b>${label}</b><div class="line">Nama / Jabatan</div></div>`).join('')}</div></div>
<div class="note">Bukti transaksi manual ${SHOP.name}. Nomor RJW-MAN bukan nomor invoice booking aplikasi. Simpan bukti ini untuk keperluan pembukuan; nilai dalam Rupiah (IDR).</div></div>`
}

/** pageCss harus dipasang di level dokumen; css + body boleh di dalam shadow root. */
export function renderDocument(kind, data) {
  const body = kind === 'invoice'
    ? invoiceBody(data)
    : kind === 'receipt'
      ? receiptBody(data)
      : financeBody(data)
  return {
    pageCss: `@font-face{font-family:'RajawaliDoc';src:url('${data.fontUrl}') format('truetype');font-weight:200 800}
@page{size:A4;margin:0}`,
    css: CSS,
    body: `<div class="doc"><table class="sheet"><thead><tr><td></td></tr></thead><tfoot><tr><td></td></tr></tfoot><tbody><tr><td>${body}</td></tr></tbody></table></div>`,
  }
}
