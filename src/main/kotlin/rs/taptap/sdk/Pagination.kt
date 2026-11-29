package rs.taptap.sdk

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import taptap.common.v1.Page.PageResponse

/** One page of items plus the server's pagination response. */
public data class Page<T>(
    val items: List<T>,
    val page: PageResponse?,
)

/**
 * Walks every page of a List endpoint as a `Flow<Page<T>>`. The fetch
 * lambda receives a cursor `pageToken` (empty string for the first page)
 * and returns items + `PageResponse`. Errors from the fetch lambda
 * surface as Flow exceptions.
 *
 * Example:
 * ```kotlin
 * iter { pageToken ->
 *   val resp = client.subvendors.listSubvendors(
 *     SubvendorServiceOuterClass.ListSubvendorsRequest.newBuilder()
 *       .setPage(PageRequest.newBuilder().setPageToken(pageToken).setPageSize(100).build())
 *       .build(),
 *     emptyMap(),
 *   )
 *   when (resp) {
 *     is ResponseMessage.Success -> resp.message.subvendorsList to resp.message.page
 *     is ResponseMessage.Failure -> throw resp.cause
 *   }
 * }.collect { page -> page.items.forEach { println(it.id) } }
 * ```
 */
public fun <T> iter(
    fetch: suspend (pageToken: String) -> Pair<List<T>, PageResponse?>,
): Flow<Page<T>> = flow {
    var pageToken = ""
    while (true) {
        val (items, page) = fetch(pageToken)
        emit(Page(items, page))
        if (page == null || page.nextPageToken.isEmpty()) return@flow
        pageToken = page.nextPageToken
    }
}

/**
 * Flattens a paged Flow to one item at a time. Useful when you don't
 * need the per-page meta:
 * ```kotlin
 * items(iter(fetch)).collect { link -> println(link.id) }
 * ```
 */
public fun <T> items(pages: Flow<Page<T>>): Flow<T> = flow {
    pages.collect { page -> page.items.forEach { emit(it) } }
}
