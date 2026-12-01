package com.example.data.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.RombelEntity
import com.example.data.local.SchoolProfileEntity
import com.example.data.local.StudentEntity

object PdfPrintHelper {

    private var activeWebView: WebView? = null

    fun printMonthlyAttendance(
        context: Context,
        profile: SchoolProfileEntity,
        rombel: RombelEntity,
        students: List<StudentEntity>,
        year: Int,
        monthIndex: Int,
        attendanceMap: Map<String, Map<Int, String>>, // studentId -> (day -> status)
        holidayDays: Map<Int, Boolean>,
        holidayNote: String
    ) {
        val monthName = CalendarUtils.NAMA_BULAN.getOrElse(monthIndex) { "Januari" }
        val daysCount = CalendarUtils.getDaysInMonth(year, monthIndex)

        var totalS = 0
        var totalI = 0
        var totalA = 0
        var effectiveDays = 0
        for (d in 1..daysCount) {
            if (!CalendarUtils.isDayHoliday(year, monthIndex, d, holidayDays)) effectiveDays++
        }

        val dayHeaders = buildString {
            for (d in 1..daysCount) {
                val isHol = CalendarUtils.isDayHoliday(year, monthIndex, d, holidayDays)
                if (isHol) {
                    append("<th class='hol-head'>$d</th>")
                } else {
                    append("<th>$d</th>")
                }
            }
            append("<th class='s-col'>S</th><th class='i-col'>I</th><th class='a-col'>A</th>")
        }

        val rowsHtml = buildString {
            students.forEachIndexed { index, student ->
                val stuMap = attendanceMap[student.id].orEmpty()
                var s = 0
                var i = 0
                var a = 0
                append("<tr>")
                append("<td class='center'>${index + 1}</td>")
                append("<td class='name'>${escapeHtml(student.nama)}</td>")
                for (d in 1..daysCount) {
                    val isHol = CalendarUtils.isDayHoliday(year, monthIndex, d, holidayDays)
                    if (isHol) {
                        append("<td class='hol-cell'></td>")
                    } else {
                        val st = stuMap[d].orEmpty()
                        when (st) {
                            "S" -> s++
                            "I" -> i++
                            "A" -> a++
                        }
                        val cls = when (st) {
                            "H" -> "st-h"
                            "S" -> "st-s"
                            "I" -> "st-i"
                            "A" -> "st-a"
                            else -> ""
                        }
                        val sym = if (st == "H") "&#10003;" else st.ifBlank { "&middot;" }
                        append("<td class='center $cls'>$sym</td>")
                    }
                }
                totalS += s
                totalI += i
                totalA += a
                append("<td class='center bold'>$s</td>")
                append("<td class='center bold'>$i</td>")
                append("<td class='center bold'>$a</td>")
                append("</tr>")
            }
        }

        val denominator = students.size * effectiveDays
        val totalAbsent = totalS + totalI + totalA
        val pctS = if (denominator > 0) CalendarUtils.formatPercent((totalS.toDouble() / denominator) * 100.0) else "0.00"
        val pctI = if (denominator > 0) CalendarUtils.formatPercent((totalI.toDouble() / denominator) * 100.0) else "0.00"
        val pctA = if (denominator > 0) CalendarUtils.formatPercent((totalA.toDouble() / denominator) * 100.0) else "0.00"
        val pctTot = if (denominator > 0) CalendarUtils.formatPercent((totalAbsent.toDouble() / denominator) * 100.0) else "0.00"
        val noteSuffix = if (holidayNote.isNotBlank()) " &bull; Ket. Libur: ${escapeHtml(holidayNote)}" else ""

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8"/>
            <style>
                @page { size: landscape; margin: 10mm; }
                body { font-family: sans-serif; color: #0f172a; font-size: 10px; }
                .kop { text-align: center; border-bottom: 2px solid #1e293b; padding-bottom: 8px; margin-bottom: 10px; }
                .kop h2 { margin: 0; font-size: 14px; text-transform: uppercase; }
                .kop p { margin: 2px 0; font-size: 11px; }
                table { width: 100%; border-collapse: collapse; margin-bottom: 12px; }
                th, td { border: 1px solid #334155; padding: 3px 2px; font-size: 9px; }
                th { background: #f1f5f9; font-weight: bold; }
                .year-th { background: #312e81; color: #fff; }
                .month-th { background: #1d4ed8; color: #fff; }
                .hol-head { background: #e11d48; color: #fff; }
                .hol-cell { background: #f43f5e; }
                .s-col { background: #fef3c7; }
                .i-col { background: #dbeafe; }
                .a-col { background: #ffe4e6; }
                .st-h { background: #d1fae5; color: #065f46; font-weight: bold; }
                .st-s { background: #fef3c7; color: #92400e; font-weight: bold; }
                .st-i { background: #dbeafe; color: #1e40af; font-weight: bold; }
                .st-a { background: #fecdd3; color: #881337; font-weight: bold; }
                .center { text-align: center; }
                .bold { font-weight: bold; }
                .name { text-align: left; padding-left: 5px; white-space: nowrap; }
                .recap-title { text-align: center; font-weight: bold; font-size: 11px; margin: 10px 0 4px; text-transform: uppercase; }
                .recap-table { width: 85%; margin: 0 auto 4px; }
                .recap-head { background: #ffedd5; }
                .sign-grid { display: flex; justify-content: space-between; margin-top: 22px; padding: 0 36px; font-size: 10px; }
                .sign-box { text-align: center; width: 42%; }
                .sign-space { height: 52px; }
            </style>
            </head>
            <body>
                <div class="kop">
                    <h2>DAFTAR HADIR PESERTA DIDIK - ${escapeHtml(profile.sekolah.uppercase())}</h2>
                    <p><strong>BULAN: ${monthName.uppercase()} $year &bull; TAHUN AJARAN ${escapeHtml(profile.tahunAjaran)}</strong></p>
                    <p>Rombel / Kelas: ${escapeHtml(rombel.nama)} &bull; ${escapeHtml(rombel.peran)}: ${escapeHtml(rombel.guruNama)}</p>
                </div>
                <table>
                    <thead>
                        <tr>
                            <th rowspan="3">No</th>
                            <th rowspan="3" style="text-align:left;padding-left:5px;">Nama Siswa</th>
                            <th colspan="$daysCount" class="year-th">TAHUN $year</th>
                            <th colspan="3" rowspan="2">Jumlah</th>
                        </tr>
                        <tr>
                            <th colspan="$daysCount" class="month-th">BULAN: ${monthName.uppercase()}</th>
                        </tr>
                        <tr>$dayHeaders</tr>
                    </thead>
                    <tbody>$rowsHtml</tbody>
                </table>
                <div class="recap-title">REKAPITULASI ABSENSI SISWA</div>
                <table class="recap-table">
                    <thead>
                        <tr class="recap-head">
                            <th rowspan="2">Bulan</th>
                            <th colspan="2">Sakit</th>
                            <th colspan="2">Ijin</th>
                            <th colspan="2">Alpa</th>
                            <th rowspan="2">Jumlah</th>
                            <th rowspan="2">Persentase %</th>
                        </tr>
                        <tr class="recap-head">
                            <th>Jml</th><th>%</th><th>Jml</th><th>%</th><th>Jml</th><th>%</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr>
                            <td class="bold">${escapeHtml(monthName)}</td>
                            <td class="center">$totalS</td><td class="center">$pctS</td>
                            <td class="center">$totalI</td><td class="center">$pctI</td>
                            <td class="center">$totalA</td><td class="center">$pctA</td>
                            <td class="center bold">$totalAbsent</td><td class="center bold">$pctTot</td>
                        </tr>
                    </tbody>
                </table>
                <p style="text-align:center;font-size:9px;color:#475569;">Hari Efektif: $effectiveDays hari &bull; Jumlah Siswa: ${students.size} siswa$noteSuffix</p>
                <div class="sign-grid">
                    <div class="sign-box">
                        <div>Mengetahui,</div>
                        <div><strong>Kepala Sekolah</strong></div>
                        <div class="sign-space"></div>
                        <div><u><strong>${escapeHtml(profile.kepsekNama.ifBlank { "............................................" })}</strong></u></div>
                        <div>NIP. ${escapeHtml(profile.kepsekNip.ifBlank { "............................................" })}</div>
                    </div>
                    <div class="sign-box">
                        <div>${escapeHtml(profile.kota.ifBlank { "Jakarta" })}, $daysCount $monthName $year</div>
                        <div><strong>${escapeHtml(rombel.peran.ifBlank { "Guru Kelas" })}</strong></div>
                        <div class="sign-space"></div>
                        <div><u><strong>${escapeHtml(rombel.guruNama.ifBlank { "............................................" })}</strong></u></div>
                        <div>NIP. ${escapeHtml(rombel.guruNip.ifBlank { "............................................" })}</div>
                    </div>
                </div>
            </body>
            </html>
        """.trimIndent()

        launchPrintJob(context, "Absensi_${rombel.nama}_${monthName}_$year", html)
    }

    fun printAnnualRecap(
        context: Context,
        profile: SchoolProfileEntity,
        rombel: RombelEntity,
        year: Int,
        rows: List<AnnualRecapExportRow>
    ) {
        val rowsHtml = buildString {
            rows.forEach { r ->
                append(
                    """
                    <tr>
                        <td class="center">${r.no}</td>
                        <td>${escapeHtml(r.nis.ifBlank { "-" })}</td>
                        <td><strong>${escapeHtml(r.nama)}</strong></td>
                        <td class="center">${escapeHtml(r.jk)}</td>
                        <td class="center bold">${r.hadir}</td>
                        <td class="center bold">${r.sakit}</td>
                        <td class="center bold">${r.izin}</td>
                        <td class="center bold">${r.alfa}</td>
                        <td class="center bold">${r.totalHari}</td>
                        <td class="center bold">${escapeHtml(r.persentase)}</td>
                    </tr>
                    """.trimIndent()
                )
            }
        }

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8"/>
            <style>
                @page { size: landscape; margin: 10mm; }
                body { font-family: sans-serif; color: #0f172a; font-size: 11px; }
                .kop { text-align: center; border-bottom: 2px solid #1e293b; padding-bottom: 8px; margin-bottom: 12px; }
                .kop h2 { margin: 0; font-size: 15px; text-transform: uppercase; }
                .kop p { margin: 3px 0; font-size: 11px; }
                table { width: 100%; border-collapse: collapse; margin-bottom: 18px; }
                th, td { border: 1px solid #334155; padding: 6px 5px; font-size: 10px; }
                th { background: #1e293b; color: #fff; text-transform: uppercase; }
                .center { text-align: center; }
                .bold { font-weight: bold; }
                .sign-grid { display: flex; justify-content: space-between; margin-top: 24px; padding: 0 36px; font-size: 11px; }
                .sign-box { text-align: center; width: 42%; }
                .sign-space { height: 54px; }
            </style>
            </head>
            <body>
                <div class="kop">
                    <h2>REKAPITULASI ABSENSI PESERTA DIDIK TAHUNAN</h2>
                    <p><strong>TAHUN $year &bull; TAHUN AJARAN ${escapeHtml(profile.tahunAjaran)} &bull; ${escapeHtml(profile.sekolah.uppercase())} (${escapeHtml(rombel.nama)} - ${escapeHtml(rombel.peran)})</strong></p>
                </div>
                <table>
                    <thead>
                        <tr>
                            <th>No</th><th>NIS / NISN</th><th>Nama Lengkap Siswa</th><th>L/P</th>
                            <th>Hadir (H)</th><th>Sakit (S)</th><th>Izin (I)</th><th>Alfa (A)</th>
                            <th>Total Hari</th><th>Kehadiran (%)</th>
                        </tr>
                    </thead>
                    <tbody>$rowsHtml</tbody>
                </table>
                <div class="sign-grid">
                    <div class="sign-box">
                        <div>Mengetahui,</div>
                        <div><strong>Kepala Sekolah</strong></div>
                        <div class="sign-space"></div>
                        <div><u><strong>${escapeHtml(profile.kepsekNama.ifBlank { "............................................" })}</strong></u></div>
                        <div>NIP. ${escapeHtml(profile.kepsekNip.ifBlank { "............................................" })}</div>
                    </div>
                    <div class="sign-box">
                        <div>${escapeHtml(profile.kota.ifBlank { "Jakarta" })}, 31 Desember $year</div>
                        <div><strong>${escapeHtml(rombel.peran.ifBlank { "Guru Kelas" })}</strong></div>
                        <div class="sign-space"></div>
                        <div><u><strong>${escapeHtml(rombel.guruNama.ifBlank { "............................................" })}</strong></u></div>
                        <div>NIP. ${escapeHtml(rombel.guruNip.ifBlank { "............................................" })}</div>
                    </div>
                </div>
            </body>
            </html>
        """.trimIndent()

        launchPrintJob(context, "Rekap_Tahunan_${rombel.nama}_$year", html)
    }

    private fun launchPrintJob(context: Context, jobName: String, htmlContent: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = false
            override fun onPageFinished(view: WebView, url: String) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null) {
                    val printAdapter = view.createPrintDocumentAdapter(jobName)
                    val attributes = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
                        .build()
                    printManager.print(jobName, printAdapter, attributes)
                }
                activeWebView = null
            }
        }
        activeWebView = webView
        webView.loadDataWithBaseURL(null, htmlContent, "text/HTML", "UTF-8", null)
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
