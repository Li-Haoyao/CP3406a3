package au.edu.jcu.cppsteps.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import au.edu.jcu.cppsteps.model.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val LocalLanguage = staticCompositionLocalOf { Language.EN }
@Composable fun tr(english: String, chinese: String): String = LocalLanguage.current.choose(english, chinese)
fun problemText(p: Problem, lang: Language): String = lang.choose(when (p) {
    Problem.NETWORK -> "Connection failed. Saved content is still available. Please try again."
    Problem.RATE_LIMIT -> "The content service has limited requests. Try again later. Saved content is still available."
    Problem.SERVICE -> "The online service is unavailable. Saved content is still available."
    Problem.CONTENT -> "The downloaded content could not be validated. The saved copy was kept."
    Problem.STORAGE -> "The operation could not be saved. Please retry."
    Problem.NO_QUESTIONS -> "There are no matching questions yet. Try another difficulty or topic."
}, when (p) {
    Problem.NETWORK -> "连接失败，已保存的内容仍可阅读，请稍后重试。"
    Problem.RATE_LIMIT -> "内容服务限制了请求次数，请稍后重试，已保存的内容仍可阅读。"
    Problem.SERVICE -> "在线服务暂不可用，已保存的内容仍可阅读。"
    Problem.CONTENT -> "下载内容未通过验证，已保留原来的缓存。"
    Problem.STORAGE -> "操作未能保存，请重试。"
    Problem.NO_QUESTIONS -> "目前没有符合条件的题目，请选择其他难度或主题。"
})
fun noticeText(n: NoticeType, lang: Language): String = lang.choose(when (n) {
    NoticeType.LESSON_SAVED -> "Lesson marked as read."
    NoticeType.PROGRESS_CLEARED -> "Learning history has been cleared from this device."
    NoticeType.DOWNLOADS_CLEARED -> "Downloaded challenges have been cleared."
    NoticeType.DOWNLOAD_SAVED -> "Online challenge updated and saved for offline reading."
}, when (n) {
    NoticeType.LESSON_SAVED -> "已标记本课为已读。"
    NoticeType.PROGRESS_CLEARED -> "已清除此设备上的学习记录。"
    NoticeType.DOWNLOADS_CLEARED -> "已清除下载的练习说明。"
    NoticeType.DOWNLOAD_SAVED -> "在线练习已更新并缓存，可离线阅读。"
})
fun dateLabel(millis: Long, language: Language): String = DateTimeFormatter.ofPattern("MMM d, HH:mm",
    if (language == Language.ZH) Locale.SIMPLIFIED_CHINESE else Locale.UK)
    .withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(millis))

@Composable fun CppTheme(preferences: LearningPreferences, content: @Composable () -> Unit) {
    val dark = when (preferences.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.DARK -> true; ThemeMode.LIGHT -> false
    }
    val colors = if (dark) darkColorScheme(primary = Color(0xFF9EDBCD), onPrimary = Color(0xFF00382F),
        primaryContainer = Color(0xFF134E46), onPrimaryContainer = Color(0xFFB9EEE1),
        background = Color(0xFF101A1D), surface = Color(0xFF152126), onSurface = Color(0xFFE3EAEB))
    else lightColorScheme(primary = Color(0xFF00685D), onPrimary = Color.White,
        primaryContainer = Color(0xFFD3EEE6), onPrimaryContainer = Color(0xFF123A36),
        secondary = Color(0xFF405F78), background = Color(0xFFFAFBF7), surface = Color(0xFFFAFBF7),
        onSurface = Color(0xFF1A2D32))
    CompositionLocalProvider(LocalLanguage provides preferences.language) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
@Composable fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
}
@Composable fun CodeBlock(code: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
        SelectionContainer {
            Text(code, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(16.dp), softWrap = false)
        }
    }
}
@Composable fun Metric(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
@Composable fun TopicCard(topic: Topic, read: Boolean, onClick: () -> Unit) {
    val lang = LocalLanguage.current
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(lang.choose(topic.title, topic.titleZh), style = MaterialTheme.typography.titleMedium)
            Text(lang.choose(topic.summary, topic.summaryZh), style = MaterialTheme.typography.bodyMedium)
            Text(if (read) tr("Read · revisit any time", "已读 · 随时可复习") else tr("Read lesson", "阅读课程"),
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
    }
}
