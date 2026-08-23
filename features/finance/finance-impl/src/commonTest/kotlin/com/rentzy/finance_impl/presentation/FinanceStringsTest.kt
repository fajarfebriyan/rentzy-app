package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.finance_api.model.CategoryBreakdown
import com.rentzy.finance_api.model.ExpenseCategory
import kotlin.test.Test
import kotlin.test.assertEquals

class FinanceStringsTest {

    @Test fun preset_labels_localize() {
        val id = FinanceStrings(AppLanguage.ID)
        val en = FinanceStrings(AppLanguage.EN)
        assertEquals("Perbaikan", id.categoryLabel(ExpenseCategory.MAINTENANCE))
        assertEquals("Maintenance", en.categoryLabel(ExpenseCategory.MAINTENANCE))
        assertEquals("Listrik & air", id.categoryLabel(ExpenseCategory.UTILITIES))
    }

    @Test fun remainder_bucket_label_is_other() {
        val en = FinanceStrings(AppLanguage.EN)
        val bar = CategoryBreakdown(null, null, isRemainder = true, amount = 1.0, pct = 1f, color = "#000")
        assertEquals("Other", en.categoryLabel(bar))
    }

    @Test fun custom_bar_label_uses_its_text() {
        val en = FinanceStrings(AppLanguage.EN)
        val bar = CategoryBreakdown(null, "Kebersihan", isRemainder = false, amount = 1.0, pct = 1f, color = "#000")
        assertEquals("Kebersihan", en.categoryLabel(bar))
    }
}
