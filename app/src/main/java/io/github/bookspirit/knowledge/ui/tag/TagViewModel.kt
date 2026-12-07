/*
 * Copyright 2026 bookspirit
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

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
