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

package io.github.bookspirit.knowledge.ui.create

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.data.SessionState
import kotlinx.coroutines.flow.StateFlow

class CreateViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as KnowledgeApplication).container

    val controller = DraftEditorController(
        scope = viewModelScope,
        store = container.drafts,
        publish = { title, body, tags, private ->
            container.repository.postItem(title, body, tags, private)
        },
        update = { itemId, title, body, tags, private ->
            container.repository.updateItem(itemId, title, body, tags, private)
        },
        load = { itemId -> container.repository.getItem(itemId) },
    )

    val drafts: StateFlow<List<io.github.bookspirit.knowledge.data.ArticleDraft>> = container.drafts.drafts
    val session: StateFlow<SessionState> = container.session.state

    fun deleteDraft(localId: String) = container.drafts.delete(localId)
}
