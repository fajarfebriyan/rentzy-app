package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_api.model.PaymentMethod
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class BillsStringsTest {
    @Test fun indonesian_labels() {
        val s = BillsStrings(AppLanguage.ID)
        assertEquals("Tagihan", s.title)
        assertEquals("Belum bayar", s.filterLabel(BillFilter.UNPAID))
        assertEquals("Telat", s.statusLabel(BillStatus.LATE))
        assertEquals("Transfer", s.methodLabel(PaymentMethod.TRANSFER))
        assertEquals("Catat bayar", s.recordPayment)
    }

    @Test fun english_labels() {
        val s = BillsStrings(AppLanguage.EN)
        assertEquals("Bills", s.title)
        assertEquals("Unpaid", s.filterLabel(BillFilter.UNPAID))
        assertEquals("Aug 2026", s.periodLabel(LocalDate(2026, 8, 1)))
    }
}
