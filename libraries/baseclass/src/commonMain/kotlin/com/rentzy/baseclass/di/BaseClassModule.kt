package com.rentzy.baseclass.di

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.coroutine.DefaultCoroutineDispatchers
import org.koin.dsl.module

val baseClassModule = module {
    single<CoroutineDispatchers> { DefaultCoroutineDispatchers() }
}
