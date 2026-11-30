package au.edu.jcu.cppsteps.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import au.edu.jcu.cppsteps.model.*

private val pagePadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp)

@Composable fun HomeScreen(data: LearningState, busy: Boolean, onStart: () -> Unit,
    onReview: () -> Unit, onResume: (String) -> Unit, onLesson: (String) -> Unit) {
    val summary = data.summary
    LazyColumn(contentPadding = pagePadding, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("C++ Steps", style = MaterialTheme.typography.headlineLarge)
                    Text(tr("Build your C++ foundations", "循序渐进学习C++"), style = MaterialTheme.typography.titleMedium)
                    Text(tr("Predict the result, check your reasoning and learn from each explanation.",
                        "预测结果、检验思路，再通过解析理解原因。"))
                    Button(onClick = { data.active?.let { onResume(it.id) } ?: onStart() }, enabled = !busy,
                        modifier = Modifier.fillMaxWidth().testTag("home_start")) {
                        Text(if (data.active == null) tr("Start practice", "开始练习") else tr("Resume practice", "继续练习"))
                    }
                    Text(tr("No timer. You choose the pace.", "没有倒计时，由你决定学习节奏。"), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric(summary.answered.toString(), tr("Answered", "已答题"), Modifier.weight(1f))
                Metric(summary.accuracy?.let { "$it%" } ?: "—", tr("Accuracy", "正确率"), Modifier.weight(1f))
                Metric("${data.lessons.size}/6", tr("Lessons read", "已读课程"), Modifier.weight(1f))
            }
        }
        item {
            OutlinedButton(onClick = onReview, enabled = summary.mistakes.isNotEmpty() && data.active == null && !busy,
                modifier = Modifier.fillMaxWidth().testTag("home_review")) {
                Text(tr("Review latest mistakes", "复习当前错题") + " (${summary.mistakes.size})")
            }
            if (data.active != null) Text(tr("Finish or end your current practice before starting a mistake review.", "请先完成或结束当前练习，再开始错题复习。"), style = MaterialTheme.typography.bodySmall)
        }
        item { SectionTitle(tr("Choose a topic", "选择学习主题")) }
        items(Topics.all, key = { it.id }) { topic ->
            TopicCard(topic, topic.id in data.lessons) { onLesson(topic.id) }
        }
        item {
            Text(tr("Your answers and progress stay on this device. Online challenges load only when you request them.",
                "答题和进度仅保存在本机。在线练习说明仅在你主动请求时下载。"),
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable fun LearnScreen(data: LearningState, onLesson: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val lang = LocalLanguage.current
    val topics = Topics.all.filter { query.isBlank() || (it.title + it.titleZh + it.summary + it.summaryZh)
        .contains(query.trim(), ignoreCase = true) }
    LazyColumn(contentPadding = pagePadding, verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.testTag("learn_screen")) {
        item { Text(tr("Short lessons for university students learning C++20. Read, trace the example, then practise.",
            "为大学初学者设计的C++20短课程：阅读概念、追踪示例，再完成练习。")) }
        item {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text(tr("Search topics", "搜索主题")) },
                singleLine = true, modifier = Modifier.fillMaxWidth().testTag("topic_search"))
        }
        if (topics.isEmpty()) item { Text(tr("No matching topics. Try another word.", "没有匹配主题，请尝试其他关键词。")) }
        items(topics, key = { it.id }) { topic ->
            TopicCard(topic, topic.id in data.lessons) { onLesson(topic.id) }
        }
        item { Text(lang.choose("Online practice is adapted to the topic. Instructions are from Exercism and may use English.",
            "每个主题提供相关在线编程练习，原始说明来自Exercism，可能使用英文。"), style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable fun LessonScreen(topic: Topic, data: LearningState, busy: Boolean, loading: Boolean,
    onMark: () -> Unit, onPractice: () -> Unit, onRefresh: () -> Unit) {
    val lang = LocalLanguage.current
    val paragraphs = if (lang == Language.ZH) topic.paragraphsZh else topic.paragraphs
    val cached = data.challenges.firstOrNull { it.topicId == topic.id }
    val uriHandler = LocalUriHandler.current
    var sourceError by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = pagePadding, verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.testTag("lesson_screen")) {
        item { SectionTitle(lang.choose(topic.title, topic.titleZh)) }
        items(paragraphs) { Text(it, style = MaterialTheme.typography.bodyLarge) }
        item { CodeBlock(topic.code) }
        item {
            OutlinedButton(onClick = onMark, enabled = !busy && topic.id !in data.lessons,
                modifier = Modifier.fillMaxWidth().testTag("mark_read")) {
                Text(if (topic.id in data.lessons) tr("Marked as read", "已标记为已读") else tr("Mark lesson as read", "标记本课为已读"))
            }
        }
        item {
            Button(onClick = onPractice, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("lesson_practice")) {
                Text(if (data.active != null) tr("Resume unfinished practice", "继续未完成的练习") else tr("Practise this topic", "练习本主题"))
            }
        }
        item { HorizontalDivider() }
        item { SectionTitle(tr("An open-source challenge", "开源编程挑战")) }
        item {
            Text(tr("Load an Exercism problem and try solving it in C++. This sends a content request to GitHub. Your answers and learning history are not included. The English source text stays in its original language.",
                "下载Exercism题目后，尝试使用C++实现。此操作会向GitHub发送内容请求，不会附带你的答题或学习记录。英文源文保持原语言。"))
        }
        item {
            Button(onClick = onRefresh, enabled = !loading, modifier = Modifier.fillMaxWidth().testTag("download_challenge")) {
                Text(if (loading) tr("Loading…", "正在加载…") else if (cached == null)
                    tr("Load online challenge", "加载在线挑战") else tr("Refresh online challenge", "刷新在线挑战"))
            }
            if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
        if (cached != null) {
            item { Text(tr("Saved for offline reading", "已缓存，可离线阅读") + " · " + dateLabel(cached.fetchedAt, lang),
                style = MaterialTheme.typography.labelLarge) }
            item { Text(cached.title.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleLarge) }
            item { SelectionContainer { Text(cached.body, style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.testTag("challenge_body")) } }
            item {
                Text(tr("Source: Exercism contributors · MIT licence. Original Markdown text.", "来源：Exercism贡献者 · MIT许可。以上为原始Markdown文本。"),
                    style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { sourceError = runCatching { uriHandler.openUri(cached.sourceUrl) }.isFailure }) {
                    Text(tr("Open original source", "打开原始来源"))
                }
                if (sourceError) Text(tr("No browser is available on this device.", "此设备没有可用浏览器。"))
            }
        }
    }
}

@Composable fun StatisticsScreen(data: LearningState, onReview: () -> Unit, onLearn: () -> Unit) {
    val lang = LocalLanguage.current
    val summary = data.summary
    LazyColumn(contentPadding = pagePadding, verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.testTag("statistics_screen")) {
        item { SectionTitle(tr("Your learning record", "你的学习记录")) }
        item { Text(tr("Accuracy includes submitted answers from completed and unfinished sessions. Reading a lesson is recorded separately.",
            "正确率包含已完成和未完成练习中的已提交答案，课程阅读记录单独统计。")) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric("${summary.correct}/${summary.answered}", tr("Correct answers", "正确题数"), Modifier.weight(1f))
                Metric(summary.accuracy?.let { "$it%" } ?: "—", tr("Accuracy", "正确率"), Modifier.weight(1f))
            }
        }
        item { Text(tr("Completed sessions: ", "已完成练习：") + summary.completedSessions,
            modifier = Modifier.testTag("completed_count"), style = MaterialTheme.typography.titleMedium) }
        if (summary.answered == 0) item {
            Text(tr("No answers yet. Choose a lesson and try a short practice session.", "目前没有答题记录，先选一节课并完成短练习。"))
            Button(onClick = onLearn) { Text(tr("Explore lessons", "浏览课程")) }
        }
        item {
            OutlinedButton(onClick = onReview, enabled = summary.mistakes.isNotEmpty() && data.active == null, modifier = Modifier.fillMaxWidth().testTag("stats_review")) {
                Text(tr("Review latest mistakes", "复习当前错题") + " (${summary.mistakes.size})")
            }
            if (data.active != null) Text(tr("Finish or end your current practice before starting a mistake review.", "请先完成或结束当前练习，再开始错题复习。"), style = MaterialTheme.typography.bodySmall)
        }
        item { SectionTitle(tr("By topic", "分主题统计")) }
        items(Topics.all, key = { it.id }) { topic ->
            val attempts = data.answers.filter { it.topicId == topic.id }
            val correct = attempts.count { it.correct }
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(lang.choose(topic.title, topic.titleZh), style = MaterialTheme.typography.titleMedium)
                    Text(if (attempts.isEmpty()) tr("Not practised yet", "尚未练习") else
                        tr("Correct: ", "正确：") + "$correct/${attempts.size}")
                    if (attempts.isNotEmpty()) LinearProgressIndicator(progress = { correct.toFloat() / attempts.size }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item { SectionTitle(tr("Recent sessions", "最近的练习")) }
        items(data.sessions.take(8), key = { it.id }) { session ->
            val answers = data.answers.filter { it.sessionId == session.id }
            val status = when (session.status) {
                SessionStatus.ACTIVE -> tr("In progress", "进行中")
                SessionStatus.COMPLETED -> tr("Completed", "已完成")
                SessionStatus.ABANDONED -> tr("Ended early", "提前结束")
            }
            Text("${dateLabel(session.startedAt, lang)}\n$status · ${answers.count { it.correct }}/${session.questionIds.size}",
                style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable fun SettingsScreen(preferences: LearningPreferences, busy: Boolean,
    onChange: ((LearningPreferences) -> LearningPreferences) -> Unit, onClear: () -> Unit, onDownloads: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf("") }
    var notices by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    LazyColumn(contentPadding = pagePadding, verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.testTag("settings_screen")) {
        item { SectionTitle(tr("Language", "语言")) }
        item {
            ChoiceRow("English", preferences.language == Language.EN, "language_en") { onChange { it.copy(language = Language.EN) } }
            ChoiceRow("简体中文", preferences.language == Language.ZH, "language_zh") { onChange { it.copy(language = Language.ZH) } }
        }
        item { SectionTitle(tr("Practice difficulty", "练习难度")) }
        item {
            ChoiceRow(tr("Foundation", "基础"), preferences.difficulty == Difficulty.FOUNDATION, "difficulty_foundation") { onChange { it.copy(difficulty = Difficulty.FOUNDATION) } }
            ChoiceRow(tr("Intermediate", "进阶"), preferences.difficulty == Difficulty.INTERMEDIATE, "difficulty_intermediate") { onChange { it.copy(difficulty = Difficulty.INTERMEDIATE) } }
            Text(tr("Changes apply to new sessions. Mistake review includes both levels.", "设置应用于新练习；错题复习包含两种难度。"), style = MaterialTheme.typography.bodySmall)
        }
        item { SectionTitle(tr("Questions per session", "每次练习题量")) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(5, 10).forEach { count -> FilterChip(selected = preferences.questionCount == count,
                    onClick = { onChange { it.copy(questionCount = count) } }, label = { Text(count.toString()) }) }
            }
            Text(tr("A topic may have fewer matching questions. All available matches will be used.", "某主题的符合条件题目可能较少，将使用全部可用题目。"), style = MaterialTheme.typography.bodySmall)
        }
        item { SectionTitle(tr("Appearance", "外观")) }
        item {
            ThemeMode.entries.forEach { mode ->
                val label = when (mode) { ThemeMode.SYSTEM -> tr("Follow device", "跟随系统"); ThemeMode.LIGHT -> tr("Light", "浅色"); ThemeMode.DARK -> tr("Dark", "深色") }
                ChoiceRow(label, preferences.theme == mode, "theme_${mode.name}") { onChange { it.copy(theme = mode) } }
            }
        }
        item { HorizontalDivider() }
        item { SectionTitle(tr("Privacy & control", "隐私与自主控制")) }
        item { Text(tr("No account, advertising SDK or location tracking. Answers and preferences stay in private device storage. Device backup is disabled for this app. Downloads contact GitHub only when requested; the provider still receives ordinary connection information such as your IP address.",
            "本应用不要求账户，不包含广告SDK或定位追踪。答案和偏好保存在设备私有存储中，并关闭了应用备份。仅在主动下载时连接GitHub；服务方仍会收到IP地址等正常连接信息。")) }
        item { Text(tr("The interface follows your device text size and supports screen readers. Practice has no countdown or streak penalty.",
            "界面跟随系统字号并支持读屏；练习没有倒计时或连续学习惩罚。")) }
        item { OutlinedButton(onClick = { confirm = "progress" }, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("clear_progress")) { Text(tr("Clear learning history", "清除学习记录")) } }
        item { OutlinedButton(onClick = { confirm = "downloads" }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(tr("Clear downloaded challenges", "清除下载的练习说明")) } }
        item { TextButton(onClick = { notices = true }) { Text(tr("Content sources & licence", "内容来源与许可")) } }
        item { Text("C++ Steps 1.0 · CP3406", style = MaterialTheme.typography.bodySmall) }
    }
    if (confirm.isNotEmpty()) AlertDialog(onDismissRequest = { confirm = "" },
        title = { Text(tr("Clear data from this device?", "清除此设备的数据？")) },
        text = { Text(if (confirm == "progress") tr("This removes all answers, sessions and lesson-read markers. Lessons, preferences and downloaded challenges are kept.",
            "这会删除全部答案、练习和课程阅读标记，保留课程、偏好与已下载的练习说明。") else tr("This removes cached online text. You can download it again when connected.", "这会删除缓存的在线文本，联网后可以重新下载。")) },
        confirmButton = { TextButton(onClick = { if (confirm == "progress") onClear() else onDownloads(); confirm = "" }, modifier = Modifier.testTag("confirm_clear")) { Text(tr("Clear", "清除")) } },
        dismissButton = { TextButton(onClick = { confirm = "" }) { Text(tr("Cancel", "取消")) } })
    if (notices) AlertDialog(onDismissRequest = { notices = false }, title = { Text(tr("Content & attribution", "内容与署名")) },
        text = {
            Column(Modifier.heightIn(max = 390.dp).verticalScroll(rememberScrollState())) {
                Text(tr("Built-in lessons and questions were prepared for this project with AI assistance. Core C++ references are listed in README. Online challenge text comes from exercism/cpp under the MIT licence and remains in its source language. The app is not an official Exercism product.",
                    "内置课程和题目在AI辅助下为本项目编写，C++参考资料列于README。在线挑战文本来自MIT许可的exercism/cpp，保留原语言。本应用并非Exercism官方产品。"))
                Spacer(Modifier.height(12.dp))
                val licence = remember { context.assets.open("EXERCISM_LICENSE.txt").bufferedReader().use { it.readText() } }
                Text(licence, style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(onClick = { notices = false }) { Text(tr("Close", "关闭")) } })
}

@Composable private fun ChoiceRow(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag)
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(10.dp)); Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable fun QuizScreen(state: QuizState, busy: Boolean, error: Problem?, onSubmit: (String, Int) -> Unit,
    onNext: () -> Unit, onEnd: () -> Unit, onHome: () -> Unit, onStats: () -> Unit) {
    val lang = LocalLanguage.current
    var endDialog by rememberSaveable { mutableStateOf(false) }
    if (state.loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    val detail = state.detail
    if (detail == null) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(tr("This practice session is not available.", "此练习记录不可用。")); Button(onClick = onHome) { Text(tr("Go home", "返回首页")) }
        }; return
    }
    if (detail.session.status != SessionStatus.ACTIVE) {
        LazyColumn(contentPadding = pagePadding, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item { SectionTitle(if (detail.session.status == SessionStatus.COMPLETED) tr("Practice completed", "练习已完成") else tr("Session ended", "练习已结束")) }
            item { Text("${detail.score} / ${detail.questions.size}", style = MaterialTheme.typography.displayMedium, modifier = Modifier.testTag("quiz_result")) }
            item { Text(tr("Your submitted answers are saved. Revisit explanations and review mistakes at your own pace.", "已提交答案已经保存，随时可以阅读解析并复习错题。")) }
            item { Button(onClick = onStats, modifier = Modifier.fillMaxWidth().testTag("result_statistics")) { Text(tr("View learning statistics", "查看学习统计")) } }
            item { OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth()) { Text(tr("Back to home", "返回首页")) } }
            items(detail.questions, key = { it.id }) { q ->
                val answer = detail.answers.firstOrNull { it.questionId == q.id }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(lang.choose(q.prompt, q.promptZh), style = MaterialTheme.typography.titleMedium)
                        if (q.code.isNotBlank()) CodeBlock(q.code)
                        Text(tr("Correct answer: ", "正确答案：") + (if (lang == Language.ZH) q.optionsZh else q.options)[q.correctIndex])
                        Text(if (answer == null) tr("Not answered", "未作答") else if (answer.correct) tr("Your answer was correct", "你的答案正确") else tr("Review this explanation", "请复习这条解析"))
                        Text(lang.choose(q.explanation, q.explanationZh))
                    }
                }
            }
        }; return
    }
    val question = detail.question ?: return
    val answer = detail.currentAnswer
    var selected by rememberSaveable(detail.session.id, question.id) { mutableStateOf<Int?>(null) }
    val options = if (lang == Language.ZH) question.optionsZh else question.options
    val listState = rememberLazyListState()
    LaunchedEffect(question.id) { listState.scrollToItem(0) }
    LazyColumn(state = listState, contentPadding = pagePadding, verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.testTag("quiz_screen")) {
        item {
            Text(tr("Question ", "题目 ") + "${detail.session.position + 1} / ${detail.questions.size}", style = MaterialTheme.typography.labelLarge)
            LinearProgressIndicator(progress = { detail.session.position.toFloat() / detail.questions.size }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        }
        item { Text(lang.choose(question.prompt, question.promptZh), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() }) }
        if (question.code.isNotBlank()) {
            item { Text(tr("Assume standard headers, using namespace std, and C++20.", "假设已包含标准头文件、using namespace std，并使用C++20。"), style = MaterialTheme.typography.bodySmall) }
            item { CodeBlock(question.code) }
        }
        item {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                options.forEachIndexed { index, option ->
                    val chosen = answer?.selectedIndex ?: selected
                    val correctLabel = answer != null && index == question.correctIndex
                    OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(if (chosen == index || correctLabel) 2.dp else 1.dp,
                        if (correctLabel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).testTag("option_$index")
                            .selectable(chosen == index, enabled = answer == null && !busy, role = Role.RadioButton, onClick = { selected = index })
                            .padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = chosen == index, onClick = null, enabled = answer == null && !busy)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(option, style = MaterialTheme.typography.bodyLarge)
                                if (correctLabel) Text(tr("Correct answer", "正确答案"), style = MaterialTheme.typography.labelMedium)
                                else if (answer != null && answer.selectedIndex == index) Text(tr("Your answer", "你的答案"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
        if (error != null) item { Text(problemText(error, lang), color = MaterialTheme.colorScheme.error) }
        if (answer == null) item {
            Button(onClick = { selected?.let { onSubmit(question.id, it) } }, enabled = selected != null && !busy,
                modifier = Modifier.fillMaxWidth().testTag("submit_answer")) { Text(tr("Check answer", "检查答案")) }
        } else {
            item {
                Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("answer_feedback"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (answer.correct) tr("Your reasoning was correct", "你的答案正确") else tr("Let’s review the reasoning", "一起看看解题思路"), style = MaterialTheme.typography.titleLarge)
                    Text(lang.choose(question.explanation, question.explanationZh), style = MaterialTheme.typography.bodyLarge)
                }
            }
            item { Button(onClick = onNext, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("next_question")) {
                Text(if (detail.session.position + 1 == detail.questions.size) tr("Finish practice", "完成练习") else tr("Next question", "下一题"))
            } }
        }
        item { TextButton(onClick = { endDialog = true }, enabled = !busy) { Text(tr("End this session", "结束本次练习")) } }
    }
    if (endDialog) AlertDialog(onDismissRequest = { endDialog = false }, title = { Text(tr("End practice early?", "提前结束练习？")) },
        text = { Text(tr("Submitted answers stay in your statistics. Unanswered questions do not affect accuracy. You can also use Back to leave and resume later.",
            "已提交答案保留在统计中，未答题不影响正确率。也可以直接返回，稍后继续本次练习。")) },
        confirmButton = { TextButton(onClick = { endDialog = false; onEnd() }) { Text(tr("End session", "结束练习")) } },
        dismissButton = { TextButton(onClick = { endDialog = false }) { Text(tr("Keep learning", "继续学习")) } })
}
