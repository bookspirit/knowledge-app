package io.github.bookspirit.knowledge.ui.tag

import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.qiita.TagSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class FollowedTagsController(
    scope: CoroutineScope,
    private val source: TagSource,
    private val sessions: StateFlow<SessionState>,
) {
    private val tags = PagingList<QiitaTagSummary>(scope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val state = tags.state
    private val _ownerId = MutableStateFlow<String?>(null)
    val ownerId = _ownerId.asStateFlow()

    init {
        scope.launch {
            sessions.map { (it as? SessionState.LoggedIn)?.user?.id }.distinctUntilChanged().collect { switchAccount(it) }
        }
    }

    private fun accountId(): String? = (sessions.value as? SessionState.LoggedIn)?.user?.id

    private fun switchAccount(accountId: String?) {
        if (_ownerId.value == accountId) return
        tags.clear()
        _ownerId.value = accountId
        if (accountId != null) {
            tags.start { page ->
                val result = source.getFollowingTags(accountId, page)
                kotlin.coroutines.coroutineContext.ensureActive()
                result
            }
        }
    }

    /** Called on resume as well as pull-to-refresh, so returning from unfollow is fresh. */
    fun refresh() {
        val account = accountId()
        if (account != _ownerId.value) switchAccount(account) else if (account != null) tags.refresh()
    }

    fun retry() {
        if (accountId() != _ownerId.value) switchAccount(accountId()) else tags.retry()
    }

    fun loadMore() {
        if (accountId() == _ownerId.value && accountId() != null) tags.loadMore()
    }
}
