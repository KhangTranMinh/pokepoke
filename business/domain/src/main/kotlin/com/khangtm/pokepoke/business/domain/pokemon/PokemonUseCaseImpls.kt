package com.khangtm.pokepoke.business.domain.pokemon

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.common.DataSnapshot
import com.khangtm.pokepoke.core.common.FetchOutcome
import com.khangtm.pokepoke.core.common.networkFirst
import com.khangtm.pokepoke.core.common.runNetworkFirst
import com.khangtm.pokepoke.core.common.toAppError
import com.khangtm.pokepoke.core.common.toAppResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

// The offline check lives in `refresh*` of the data layer (it returns Network.NoConnection immediately), so the
// helpers are called with `isOnline = { true }`.

internal class ObservePokemonListUseCaseImpl @Inject constructor(
    private val repository: PokemonRepository,
) : ObservePokemonListUseCase {
    override fun invoke(limit: Int): Flow<AppResult<List<PokemonSummary>>> =
        repository.observeList(limit).toAppResult()
}

internal class LoadPokemonPageUseCaseImpl @Inject constructor(
    private val repository: PokemonRepository,
) : LoadPokemonPageUseCase {
    override suspend fun invoke(offset: Int): AppResult<PageResult> {
        val outcome = runNetworkFirst({ true }) { repository.refreshPage(offset, POKEMON_PAGE_SIZE) }
        if (outcome is FetchOutcome.Failed) return AppResult.Failure(outcome.error.toAppError())
        val target = offset + POKEMON_PAGE_SIZE
        val endReached = when (val total = repository.observeTotalCount().first()) {
            is DataResult.Success -> total.value.let { it != null && target >= it }
            is DataResult.Failure -> return AppResult.Failure(total.error.toAppError())
        }
        return when (outcome) {
            FetchOutcome.Fetched -> AppResult.Success(PageResult(target, isOffline = false, endReached = endReached))
            FetchOutcome.Offline -> when (val cached = repository.observeList(target).first()) {
                is DataResult.Success ->
                    if (cached.value.size > offset) {
                        AppResult.Success(PageResult(target, isOffline = true, endReached = endReached))
                    } else {
                        AppResult.Failure(AppError.NoConnection)
                    }
                is DataResult.Failure -> AppResult.Failure(cached.error.toAppError())
            }
            is FetchOutcome.Failed -> AppResult.Failure(outcome.error.toAppError())
        }
    }
}

internal class SearchPokemonUseCaseImpl @Inject constructor(
    private val repository: PokemonRepository,
) : SearchPokemonUseCase {
    override suspend fun invoke(query: String): AppResult<SearchOutcome> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return AppResult.Success(SearchOutcome.NotFound)
        return when (val refreshed = repository.refreshSearch(normalized)) {
            is DataResult.Success ->
                if (refreshed.value.isEmpty()) AppResult.Success(SearchOutcome.NotFound) else readRanked(refreshed.value)
            is DataResult.Failure -> when (val error = refreshed.error) {
                // Confirmed offline or too slow: use the cache (same rule as `runNetworkFirst`).
                DataError.Network.NoConnection, DataError.Network.Timeout -> readOffline(normalized)
                DataError.NotFound -> AppResult.Success(SearchOutcome.NotFound)
                // A query the backend does not accept (e.g. punctuation) cannot match anything.
                is DataError.Network.Http ->
                    if (error.code == HTTP_BAD_REQUEST && error.errorCode == INVALID_PARAMETER) {
                        AppResult.Success(SearchOutcome.NotFound)
                    } else {
                        AppResult.Failure(error.toAppError())
                    }
                else -> AppResult.Failure(error.toAppError())
            }
        }
    }

    private suspend fun readRanked(ids: List<Int>): AppResult<SearchOutcome> =
        when (val read = repository.observeSummaries(ids).first()) {
            is DataResult.Success ->
                if (read.value.isEmpty()) {
                    AppResult.Success(SearchOutcome.NotFound)
                } else {
                    AppResult.Success(SearchOutcome.Found(read.value, isOffline = false))
                }
            is DataResult.Failure -> AppResult.Failure(read.error.toAppError())
        }

    private suspend fun readOffline(query: String): AppResult<SearchOutcome> =
        when (val read = repository.observeSearchLocal(query, POKEMON_SEARCH_LIMIT).first()) {
            is DataResult.Success ->
                if (read.value.isEmpty()) {
                    // Nothing cached matches, but offline we cannot know whether the server has something.
                    AppResult.Failure(AppError.NoConnection)
                } else {
                    AppResult.Success(SearchOutcome.Found(read.value, isOffline = true))
                }
            is DataResult.Failure -> AppResult.Failure(read.error.toAppError())
        }

    private companion object {
        const val HTTP_BAD_REQUEST = 400
        const val INVALID_PARAMETER = "invalid_parameter"
    }
}

internal class ObservePokemonDetailUseCaseImpl @Inject constructor(
    private val repository: PokemonRepository,
) : ObservePokemonDetailUseCase {
    override fun invoke(id: Int): Flow<AppResult<DataSnapshot<PokemonDetail>>> = networkFirst(
        isOnline = { true },
        fetch = { repository.refreshDetail(id) },
        observe = { repository.observeDetail(id) },
    )
}
