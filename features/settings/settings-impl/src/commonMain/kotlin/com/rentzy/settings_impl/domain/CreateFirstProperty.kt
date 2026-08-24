package com.rentzy.settings_impl.domain

import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.entity.PropertyEntity

/** Inserts the landlord's first property during onboarding. Fakeable in tests. */
fun interface CreateFirstProperty {
    /** @return the new property id. */
    suspend operator fun invoke(name: String, address: String): Long
}

class DefaultCreateFirstProperty(
    private val propertyDao: PropertyDao,
) : CreateFirstProperty {
    override suspend fun invoke(name: String, address: String): Long =
        propertyDao.upsert(PropertyEntity(name = name.trim(), address = address.trim()))
}
