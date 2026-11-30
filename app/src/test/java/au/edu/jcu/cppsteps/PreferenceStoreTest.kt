package au.edu.jcu.cppsteps

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import au.edu.jcu.cppsteps.data.DataStorePreferences
import au.edu.jcu.cppsteps.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PreferenceStoreTest {
    @Test fun languageDifficultyCountAndThemeAreReadBackByAnotherStoreFacade() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val first = DataStorePreferences(context)
        val chosen = LearningPreferences(Language.ZH, Difficulty.INTERMEDIATE, 10, ThemeMode.DARK)
        first.save(chosen)
        assertEquals(chosen, DataStorePreferences(context).preferences.first())
    }
}
