package com.rentzy.finance_impl.data

import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.finance_api.model.ExpenseCategory
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExpenseMapperTest {
    private val mapper = ExpenseMapper()
    private val date = LocalDate(2026, 8, 23)

    @Test fun preset_key_maps_to_enum_no_custom_label() {
        val item = mapper.toListItem(
            ExpenseEntity(id = 1, propertyId = 5, category = "MAINTENANCE", amount = 450_000.0, date = date),
            propertyName = "Kos Melati",
        )
        assertEquals(ExpenseCategory.MAINTENANCE, item.category)
        assertNull(item.customLabel)
        assertEquals("Kos Melati", item.propertyName)
        assertEquals(450_000.0, item.amount)
    }

    @Test fun unknown_string_becomes_a_custom_label() {
        val item = mapper.toListItem(
            ExpenseEntity(id = 2, propertyId = null, category = "Kebersihan", amount = 90_000.0, date = date),
            propertyName = null,
        )
        assertNull(item.category)
        assertEquals("Kebersihan", item.customLabel)
        assertNull(item.propertyName)
    }
}
