package com.rentzy.baseclass.domain

/**
 * Shared domain vocabulary used across features and persistence.
 * Kept in the base (shared kernel) module so neither the database layer nor a
 * feature's `-api` needs to depend on the other to reference these types.
 */

/** How often rent is billed for a unit or lease. */
enum class BillingPeriod { MONTHLY, YEARLY, CUSTOM }

/** Whether a unit is currently rented. */
enum class UnitStatus { VACANT, OCCUPIED }

/** Lifecycle of a lease/contract. */
enum class LeaseStatus { ACTIVE, ENDED }

/** Settlement status of a single bill. */
enum class BillStatus { UNPAID, PARTIAL, PAID, LATE }

/** Whether a bill was generated automatically from a schedule or added manually. */
enum class BillSource { AUTO, MANUAL }

/** Supported UI languages. */
enum class AppLanguage { EN, ID }
