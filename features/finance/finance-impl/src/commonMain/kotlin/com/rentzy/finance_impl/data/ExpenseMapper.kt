package com.rentzy.finance_impl.data

import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ExpenseListItem

/** Pure map from an [ExpenseEntity] (+ resolved property name) to an [ExpenseListItem]. */
class ExpenseMapper {

    fun toListItem(entity: ExpenseEntity, propertyName: String?): ExpenseListItem {
        val preset = ExpenseCategory.entries.firstOrNull { it.name == entity.category }
        return ExpenseListItem(
            id = entity.id,
            category = preset,
            customLabel = if (preset == null) entity.category else null,
            propertyName = propertyName,
            amount = entity.amount,
            date = entity.date,
        )
    }
}
