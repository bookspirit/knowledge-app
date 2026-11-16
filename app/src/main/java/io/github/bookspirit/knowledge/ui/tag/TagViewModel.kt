package io.github.bookspirit.knowledge.ui.tag

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R

class TagViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as KnowledgeApplication).container
    val controller = TagController(
        scope = viewModelScope,
        source = container.repository,
        sessions = container.session.state,
        notFound = application.getString(R.string.error_not_found),
    )
    val session = container.session.state
}

class FollowedTagsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as KnowledgeApplication).container
    val controller = FollowedTagsController(viewModelScope, container.repository, container.session.state)
    val session = container.session.state
}
