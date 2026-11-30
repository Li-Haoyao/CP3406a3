package au.edu.jcu.cppsteps.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import au.edu.jcu.cppsteps.data.LearningRepository
import au.edu.jcu.cppsteps.model.*

private data class MainDestination(val route: String, val en: String, val zh: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun CppStepsApp(vm: LearningViewModel, repository: LearningRepository) {
    val data by vm.state.collectAsStateWithLifecycle()
    val preferences by vm.preferences.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val loadingTopic by vm.loadingTopic.collectAsStateWithLifecycle()
    val failed by vm.initialisationFailed.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route ?: "home"
    val lang = LocalLanguage.current
    val latestLanguage by rememberUpdatedState(lang)
    val snackbar = remember { SnackbarHostState() }
    val destinations = listOf(
        MainDestination("home", "Home", "首页", Icons.Outlined.Home),
        MainDestination("learn", "Learn", "学习", Icons.Outlined.School),
        MainDestination("stats", "Statistics", "统计", Icons.Outlined.Insights),
        MainDestination("settings", "Settings", "设置", Icons.Outlined.Tune))
    val mainDestination = destinations.firstOrNull { it.route == current }
    fun goMain(route: String) { nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true; restoreState = true
    } }
    LaunchedEffect(vm) {
        vm.events.collect { event -> when (event) {
            is LearningEvent.OpenQuiz -> nav.navigate("quiz/${event.id}") { launchSingleTop = true }
            is LearningEvent.Error -> snackbar.showSnackbar(problemText(event.problem, latestLanguage))
            is LearningEvent.Notice -> snackbar.showSnackbar(noticeText(event.type, latestLanguage))
        } }
    }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(mainDestination?.let { lang.choose(it.en, it.zh) }
                ?: if (current.startsWith("lesson")) tr("Lesson", "课程") else tr("Practice", "练习")) },
                navigationIcon = {
                    if (mainDestination == null) IconButton(onClick = { nav.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Back", "返回"))
                    }
                })
        },
        bottomBar = {
            if (mainDestination != null) NavigationBar {
                destinations.forEach { d ->
                    NavigationBarItem(selected = current == d.route, onClick = { goMain(d.route) },
                        icon = { Icon(d.icon, contentDescription = null) }, label = { Text(lang.choose(d.en, d.zh)) },
                        modifier = Modifier.testTag("nav_${d.route}"))
                }
            }
        }, snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            if (data.questions.isEmpty()) {
                Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (failed) {
                        Text(tr("The learning catalogue could not be opened.", "学习目录未能打开。"))
                        Button(onClick = vm::initialise) { Text(tr("Retry", "重试")) }
                    } else { CircularProgressIndicator(); Text(tr("Preparing lessons…", "正在准备课程…")) }
                }
            } else {
                NavHost(navController = nav, startDestination = "home", modifier = Modifier.widthIn(max = 900.dp).fillMaxSize()) {
                    composable("home") { HomeScreen(data, busy, onStart = { vm.start() }, onReview = { vm.start(reviewOnly = true) },
                        onResume = { nav.navigate("quiz/$it") }, onLesson = { nav.navigate("lesson/$it") }) }
                    composable("learn") { LearnScreen(data) { nav.navigate("lesson/$it") } }
                    composable("stats") { StatisticsScreen(data, onReview = { vm.start(reviewOnly = true) }, onLearn = { goMain("learn") }) }
                    composable("settings") { SettingsScreen(preferences, busy || loadingTopic != null, vm::changePreferences, vm::clearProgress, vm::clearDownloads) }
                    composable("lesson/{topic}", arguments = listOf(navArgument("topic") { type = NavType.StringType })) { backStack ->
                        val id = backStack.arguments?.getString("topic").orEmpty()
                        val topic = Topics.find(id)
                        if (topic != null) LessonScreen(topic, data, busy, loadingTopic == id, { vm.markLesson(id) },
                            { vm.start(topicId = id) }, { vm.refreshChallenge(id) })
                        else Text(tr("Lesson not found.", "未找到课程。"), modifier = Modifier.padding(24.dp))
                    }
                    composable("quiz/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { backStack ->
                        val id = backStack.arguments?.getString("id").orEmpty()
                        val quiz: QuizViewModel = viewModel(factory = QuizViewModel.factory(repository, id))
                        val quizState by quiz.state.collectAsStateWithLifecycle()
                        val quizBusy by quiz.busy.collectAsStateWithLifecycle()
                        val quizError by quiz.error.collectAsStateWithLifecycle()
                        QuizScreen(quizState, quizBusy, quizError, quiz::submit, quiz::advance, quiz::abandon,
                            onHome = { goMain("home") }, onStats = { goMain("stats") })
                    }
                }
            }
        }
    }
}
