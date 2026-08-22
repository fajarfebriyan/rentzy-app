package com.rentzy.database

import androidx.room.TypeConverter
import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.baseclass.domain.UnitStatus
import kotlinx.datetime.LocalDate

/**
 * Room type converters. Dates are stored as ISO-8601 strings and enums as their
 * [Enum.name] so the schema stays human-readable and version-stable.
 */
class RentzyConverters {

    @TypeConverter
    fun localDateToString(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun stringToLocalDate(value: String?): LocalDate? =
        value?.let { LocalDate.parse(it) }

    @TypeConverter
    fun billingPeriodToString(value: BillingPeriod?): String? = value?.name

    @TypeConverter
    fun stringToBillingPeriod(value: String?): BillingPeriod? =
        value?.let { BillingPeriod.valueOf(it) }

    @TypeConverter
    fun unitStatusToString(value: UnitStatus?): String? = value?.name

    @TypeConverter
    fun stringToUnitStatus(value: String?): UnitStatus? =
        value?.let { UnitStatus.valueOf(it) }

    @TypeConverter
    fun leaseStatusToString(value: LeaseStatus?): String? = value?.name

    @TypeConverter
    fun stringToLeaseStatus(value: String?): LeaseStatus? =
        value?.let { LeaseStatus.valueOf(it) }

    @TypeConverter
    fun billStatusToString(value: BillStatus?): String? = value?.name

    @TypeConverter
    fun stringToBillStatus(value: String?): BillStatus? =
        value?.let { BillStatus.valueOf(it) }

    @TypeConverter
    fun billSourceToString(value: BillSource?): String? = value?.name

    @TypeConverter
    fun stringToBillSource(value: String?): BillSource? =
        value?.let { BillSource.valueOf(it) }
}
