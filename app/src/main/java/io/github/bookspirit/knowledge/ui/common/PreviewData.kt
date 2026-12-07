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

package io.github.bookspirit.knowledge.ui.common

import io.github.bookspirit.knowledge.qiita.QiitaComment
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaTag
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.qiita.QiitaUser

object PreviewData {

    val user = QiitaUser(
        id = "kodama",
        name = "Kodama",
        description = "Android / Kotlin / Compose",
        followersCount = 1280,
        followeesCount = 86,
        itemsCount = 42,
    )

    val articles = listOf(
        QiitaItem(
            id = "a1",
            title = "Compose の副作用 API の選び方：LaunchedEffect・DisposableEffect・SideEffect",
            body = "# はじめに\n\nCompose の副作用 API は、用途ごとに使い分けると読みやすくなります。\n\n```kotlin\nLaunchedEffect(key) {\n    // suspend 処理\n}\n```\n\n| API | 用途 |\n|---|---|\n| LaunchedEffect | コルーチン |\n| DisposableEffect | 後始末 |",
            createdAt = "2026-11-14T08:30:00+00:00",
            tags = listOf(QiitaTag("Android"), QiitaTag("Kotlin"), QiitaTag("Compose")),
            user = user,
            likesCount = 128,
            commentsCount = 12,
            stocksCount = 74,
            url = "https://qiita.com/kodama/items/a1",
        ),
        QiitaItem(
            id = "a2",
            title = "Room から DataStore まで：小さなアプリのローカル永続化を整理する",
            body = "ローカル永続化の選択肢を整理します。",
            createdAt = "2026-11-13T12:10:00+00:00",
            tags = listOf(QiitaTag("Android"), QiitaTag("Room")),
            user = QiitaUser(id = "haru", name = "Haru"),
            likesCount = 64,
            commentsCount = 4,
            stocksCount = 31,
            url = "https://qiita.com/haru/items/a2",
        ),
        QiitaItem(
            id = "a3",
            title = "Kotlin Coroutines の例外処理を図で理解する",
            body = "CoroutineExceptionHandler と supervisorScope の違い。",
            createdAt = "2026-11-11T02:00:00+00:00",
            tags = listOf(QiitaTag("Kotlin"), QiitaTag("Coroutines")),
            user = QiitaUser(id = "sora", name = "Sora"),
            likesCount = 240,
            commentsCount = 18,
            stocksCount = 190,
            url = "https://qiita.com/sora/items/a3",
        ),
    )

    val comments = listOf(
        QiitaComment(
            id = "c1",
            body = "とても分かりやすかったです。ありがとうございます！",
            createdAt = "2026-11-14T09:10:00+00:00",
            user = QiitaUser(id = "mika", name = "Mika"),
        ),
        QiitaComment(
            id = "c2",
            body = "`DisposableEffect` の例が助かりました。",
            createdAt = "2026-11-14T10:00:00+00:00",
            user = QiitaUser(id = "ren", name = "Ren"),
        ),
    )

    val tags = listOf(
        QiitaTagSummary(id = "Android", itemsCount = 12000),
        QiitaTagSummary(id = "Kotlin", itemsCount = 9000),
        QiitaTagSummary(id = "Compose", itemsCount = 4200),
        QiitaTagSummary(id = "Jetpack", itemsCount = 2100),
        QiitaTagSummary(id = "Coroutines", itemsCount = 1500),
    )
}
