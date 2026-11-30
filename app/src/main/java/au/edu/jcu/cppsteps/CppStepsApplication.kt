package au.edu.jcu.cppsteps

import android.app.Application
import androidx.room.Room
import au.edu.jcu.cppsteps.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

class CppStepsApplication : Application() {
    val container by lazy { AppContainer(this) }
}
class AppContainer(application: Application) {
    private val database = Room.databaseBuilder(application, LearningDatabase::class.java, "cppsteps.db").build()
    private val client = OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS).callTimeout(25, TimeUnit.SECONDS).build()
    private val api = Retrofit.Builder().baseUrl("https://raw.githubusercontent.com/exercism/cpp/main/")
        .client(client).build().create(ChallengeApi::class.java)
    val repository: LearningRepository = RoomLearningRepository(database, ExercismChallengeSource(api),
        seedLoader = { withContext(Dispatchers.IO) { SeedQuestions.read(application) } })
    val preferences: PreferenceStore = DataStorePreferences(application)
}
