package com.rentzy.baseclass.usecase

/**
 * A single-responsibility unit of business logic that takes a parameter of type
 * [P] and produces a result of type [R].
 *
 * Call it via the [invoke] operator: `useCase(params)`.
 * Use [NoParamUseCase] when the operation takes no input.
 */
abstract class BaseUseCase<in P, out R> {
    protected abstract suspend fun execute(params: P): R

    suspend operator fun invoke(params: P): R = execute(params)
}

/** A [BaseUseCase] variant for operations that require no parameters. */
abstract class NoParamUseCase<out R> {
    protected abstract suspend fun execute(): R

    suspend operator fun invoke(): R = execute()
}
