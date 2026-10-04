package com.rentzy.finance_impl.presentation

import com.rentzy.finance_api.model.FinanceReport
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.ktutil.format.formatCurrency

/**
 * Renders a [FinanceReport] to a self-contained A4 HTML document for PDF export — a port of
 * the "Rentzy Laporan PDF" design (specs/assets/rentzy-laporan-pdf.reference.html), minus the
 * ledger fields the app has no data for. Pure: no I/O, no clock. System fonts only, because the
 * PDF is rendered offline and cannot fetch web fonts.
 */
object FinanceReportHtml {

    fun build(report: FinanceReport, strings: FinanceStrings, currencyCode: String): String {
        val m = report.meta
        val s = report.summary
        fun money(amount: Double) = esc(formatCurrency(amount, currencyCode))

        val rows = if (report.entries.isEmpty()) {
            """<tr><td colspan="6" style="padding:14px 8px;text-align:center;color:#9A9AA2">${esc(strings.pdfNoTransactions)}</td></tr>"""
        } else {
            report.entries.joinToString("\n") { e ->
                val isIn = e.direction == LedgerDirection.IN
                val inCell = if (isIn) money(e.amount) else "&ndash;"
                val outCell = if (isIn) "&ndash;" else money(e.amount)
                val inColor = if (isIn) "#166534" else "#D0D0D6"
                val outColor = if (isIn) "#D0D0D6" else "#B42318"
                """<tr style="border-bottom:1px solid #F1F2F5">""" +
                    """<td style="padding:6.5px 8px;color:#6B6B72;white-space:nowrap">${esc(strings.shortDate(e.date))}</td>""" +
                    """<td style="padding:6.5px 8px;font-weight:600">${esc(e.description)}</td>""" +
                    """<td style="padding:6.5px 8px;color:#6B6B72">${esc(e.unitOrProperty)}</td>""" +
                    """<td style="padding:6.5px 8px;color:#6B6B72">${esc(e.category)}</td>""" +
                    """<td style="padding:6.5px 8px;text-align:right;font-weight:700;white-space:nowrap;color:$inColor">$inCell</td>""" +
                    """<td style="padding:6.5px 8px;text-align:right;font-weight:700;white-space:nowrap;color:$outColor">$outCell</td>""" +
                    "</tr>"
            }
        }

        val detail = m.propertyDetail?.let {
            """<div style="font-size:9.5px;font-weight:500;color:#6B6B72;margin-top:1px">${esc(it)}</div>"""
        }.orEmpty()

        val th = "padding:7px 8px;font-weight:700;font-size:8.5px;letter-spacing:.7px"
        val caps = "font-size:8.5px;font-weight:700;letter-spacing:1.1px;color:#9A9AA2"
        val value = "font-size:13.5px;font-weight:700;margin-top:3px"

        return """
<!DOCTYPE html>
<html><head><meta charset="utf-8"><meta name="viewport" content="width=595">
<style>
  /* Vertical margin lives on @page so every page gets it, not just the first/last (Android
     honours this; iOS insets UIPrintPageRenderer's printableRect by the same amount). */
  @page { size: A4; margin: 24pt 0; }
  * { box-sizing: border-box; }
  html, body { margin:0; background:#fff; }
  body { font-family:-apple-system,system-ui,"Helvetica Neue",Roboto,Arial,sans-serif; color:#1A1A1F; -webkit-print-color-adjust:exact; print-color-adjust:exact; }
  .doc { padding:8px 28px; }
  table { width:100%; border-collapse:collapse; font-size:9.8px; }
  tr { break-inside:avoid; page-break-inside:avoid; }
  thead { display:table-header-group; }
  tfoot { display:table-row-group; }
</style></head>
<body><div class="doc">

  <div style="display:flex;align-items:flex-end;justify-content:space-between;gap:24px;padding-bottom:12px;border-bottom:2.5px solid #FF3D6A">
    <div style="display:flex;align-items:center;gap:12px">
      <div style="width:44px;height:44px;border-radius:12px;background:linear-gradient(150deg,#FF4E7A,#EC3350);display:flex;align-items:center;justify-content:center;flex:none">$LOGO</div>
      <div>
        <div style="font-size:23px;font-weight:800;letter-spacing:-.7px;line-height:1">Rentzy</div>
        <div style="font-size:9.5px;font-weight:600;color:#8A8A94;letter-spacing:.3px;margin-top:2px">${esc(strings.pdfTagline)}</div>
      </div>
    </div>
    <div style="text-align:right">
      <div style="font-size:9px;font-weight:700;letter-spacing:1.6px;color:#FF3D6A">${esc(strings.pdfTitle)}</div>
      <div style="font-size:13px;font-weight:700;margin-top:2px">${esc(strings.pdfPeriod)} ${esc(m.periodLabel)}</div>
      <div style="font-size:9.5px;font-weight:500;color:#8A8A94;margin-top:1px">${esc(strings.pdfPrinted)} ${esc(m.printedLabel)}</div>
    </div>
  </div>

  <div style="display:flex;gap:1px;background:#E7E7EB;border:1px solid #E7E7EB;border-radius:10px;overflow:hidden;margin-top:18px">
    <div style="flex:1;background:#fff;padding:11px 14px">
      <div style="$caps">${esc(strings.propertyLabel)}</div>
      <div style="$value">${esc(m.propertyName)}</div>
      $detail
    </div>
    <div style="flex:1;background:#fff;padding:11px 14px">
      <div style="$caps">${esc(strings.pdfPeriodCaps)}</div>
      <div style="$value">${esc(m.periodLabel)}</div>
      <div style="font-size:9.5px;font-weight:500;color:#6B6B72;margin-top:1px">${esc(strings.pdfTransactionCount(m.transactionCount))}</div>
    </div>
    <div style="flex:1;background:#fff;padding:11px 14px">
      <div style="$caps">${esc(strings.pdfPrintedCaps)}</div>
      <div style="$value">${esc(m.printedLabel)}</div>
    </div>
  </div>

  <div style="display:flex;gap:10px;margin-top:10px">
    <div style="flex:1;border:1px solid #BBF7D0;background:#F0FDF4;border-radius:10px;padding:11px 13px">
      <div style="font-size:9px;font-weight:700;color:#15803D;letter-spacing:.4px">${esc(strings.pdfTotalIn)}</div>
      <div style="font-size:17px;font-weight:800;color:#166534;margin-top:2px">${money(s.income)}</div>
    </div>
    <div style="flex:1;border:1px solid #FECACA;background:#FEF2F2;border-radius:10px;padding:11px 13px">
      <div style="font-size:9px;font-weight:700;color:#B42318;letter-spacing:.4px">${esc(strings.pdfTotalOut)}</div>
      <div style="font-size:17px;font-weight:800;color:#991B1B;margin-top:2px">${money(s.expense)}</div>
    </div>
    <div style="flex:1;border-radius:10px;padding:11px 13px;background:linear-gradient(150deg,#FF4E7A,#EC3350);color:#fff">
      <div style="font-size:9px;font-weight:700;letter-spacing:.4px;opacity:.9">${esc(strings.pdfNet)}</div>
      <div style="font-size:17px;font-weight:800;margin-top:2px">${money(s.net)}</div>
    </div>
  </div>

  <div style="font-size:10px;font-weight:700;letter-spacing:1.4px;color:#FF3D6A;margin:22px 0 8px">${esc(strings.pdfDetails)}</div>

  <table>
    <thead>
      <tr style="background:#1A1A1F;color:#fff">
        <th style="text-align:left;$th;width:52px">${esc(strings.dateLabel)}</th>
        <th style="text-align:left;$th">${esc(strings.pdfColDescription)}</th>
        <th style="text-align:left;$th;width:120px">${esc(strings.pdfColUnit)}</th>
        <th style="text-align:left;$th;width:82px">${esc(strings.categoryLabel)}</th>
        <th style="text-align:right;$th;width:88px">${esc(strings.pdfColIn)}</th>
        <th style="text-align:right;$th;width:88px">${esc(strings.pdfColOut)}</th>
      </tr>
    </thead>
    <tbody>
$rows
    </tbody>
    <tfoot>
      <tr style="background:#F7F7F9;border-top:2px solid #1A1A1F">
        <td colspan="4" style="padding:9px 8px;font-weight:800;font-size:10px">${esc(strings.pdfTotal)} ${esc(m.periodLabel.uppercase())}</td>
        <td style="padding:9px 8px;text-align:right;font-weight:800;font-size:10.5px;white-space:nowrap;color:#166534">${money(s.income)}</td>
        <td style="padding:9px 8px;text-align:right;font-weight:800;font-size:10.5px;white-space:nowrap;color:#B42318">${money(s.expense)}</td>
      </tr>
    </tfoot>
  </table>

  <div style="margin-top:16px;border-left:3px solid #FF3D6A;padding:2px 0 2px 12px">
    <div style="font-size:9px;font-weight:700;letter-spacing:1.1px;color:#9A9AA2">${esc(strings.pdfNotesTitle)}</div>
    <div style="font-size:9.8px;font-weight:500;color:#4A4A52;line-height:1.55;margin-top:4px">${esc(strings.pdfNotes(currencyCode))}</div>
  </div>

  <div style="margin-top:18px;padding-top:8px;border-top:1px solid #E7E7EB;font-size:8.5px;font-weight:600;color:#9A9AA2">
    ${esc(strings.pdfFooter)} &middot; ${esc(m.propertyName)} &middot; ${esc(m.periodLabel)}
  </div>

</div></body></html>
        """.trimIndent()
    }

    private fun esc(s: String): String = buildString {
        for (c in s) when (c) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            else -> append(c)
        }
    }

    /** Inline Rentzy mark (white), from specs/assets/rentzy-mark-white.svg, sized to 29px. */
    private const val LOGO =
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 982.9 1000" style="width:29px;height:auto;display:block"><path d="M463.3 10.4L470.0 14.7L581.4 169.5L571.6 166.5L473.7 106.5L466.3 105.3L466.3 584.5L361.7 648.7L361.1 255.8L356.8 255.8L249.7 321.9L235.0 328.6L233.8 151.2Z M498.2 157.9L550.8 187.3L860.5 374.5L861.7 581.4L466.3 830.5L465.1 990.2L276.0 990.2L274.2 987.8L275.4 738.1L688.5 480.4L683.6 474.9L496.9 362.9Z M325.6 309.7L330.5 311.5L331.1 321.3L330.5 668.3L243.6 723.4L243.6 989.0L11.6 990.2L9.8 987.1L11.0 955.9L101.6 955.3L101.6 446.8Z M708.7 714.8L716.0 720.9L880.0 954.1L881.9 955.9L971.8 955.9L973.1 988.4L971.2 990.2L687.3 990.2L684.8 987.8L560.0 809.1Z" fill="#ffffff"></path></svg>"""
}
