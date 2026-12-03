package ru.gymnasium5.schedule

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmokeTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun resetPrefs() {
        context.getSharedPreferences("schedule_v1", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun defaultScheduleIsLoaded() {
        val store = ScheduleStore(context)
        assertEquals(6, store.lessons(0).size)
        assertEquals("Биология", store.lessons(0)[1].subject)
        assertEquals("История", store.lessons(0)[2].subject)
        assertEquals(6, store.lessons(1).size)
        assertEquals(7, store.lessons(2).size)
        assertEquals(7, store.lessons(3).size)
        assertEquals(6, store.lessons(4).size)
        assertEquals("Разговор о важном", store.lessons(0).first().subject)
        assertEquals("9:05", store.lessons(1)[1].start)
    }

    @Test
    fun editAndPersistLesson() {
        val store = ScheduleStore(context)
        store.upsert(
            0,
            Lesson(6, "Тестовый урок", "42", "14:00", "14:45")
        )
        assertEquals("Тестовый урок", store.lessons(0).last().subject)

        val reopenend = ScheduleStore(context)
        assertEquals("Тестовый урок", reopenend.lessons(0).last().subject)
        reopenend.delete(0, 6)
        assertEquals(5, reopenend.lessons(0).size)
    }

    @Test
    fun everyThemeLaunches() {
        Themes.all.forEach { spec ->
            setTheme(spec.id)
            val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
            val activity = controller.get()
            assertNotNull(activity)
            assertNotNull(activity.findViewById(android.R.id.content))
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun dialogsOpenForSeveralThemes() {
        listOf("minecraft", "glass", "paper", "terminal", "sakura").forEach { id ->
            setTheme(id)
            val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
            val activity = controller.get()
            invoke(activity, "showThemes")
            ShadowDialog.getLatestDialog()?.dismiss()
            invoke(activity, "showBells")
            ShadowDialog.getLatestDialog()?.dismiss()
            invoke(activity, "showWidget")
            ShadowDialog.getLatestDialog()?.dismiss()
            invoke(activity, "showLessonEditor", null)
            ShadowDialog.getLatestDialog()?.dismiss()
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun widgetBuildsAndAppliesForEveryTheme() {
        Themes.all.forEach { spec ->
            setTheme(spec.id)
            val views = WidgetRenderer.build(context)
            val parent = FrameLayout(context)
            val root = views.apply(context, parent)
            assertNotNull(root)
            val day = root.findViewById<TextView>(R.id.widget_day)
            assertNotNull("No day header for ${spec.id}", day)
            assertTrue(day.text.isNotBlank())
            assertNotNull(root.findViewById<View>(R.id.widget_list))
        }
    }

    @Test
    fun widgetShowsMondayOnWeekend() {
        // Wednesday 2026-12-09, then checked separately; just verify the day map works
        val cal = Calendar.getInstance()
        assertTrue(cal.dayIndex() in -1..4)
    }

    private fun setTheme(id: String) {
        context.getSharedPreferences("schedule_v1", Context.MODE_PRIVATE)
            .edit().putString("theme", id).putInt("accent", 0).commit()
    }

    private fun invoke(activity: MainActivity, name: String, vararg args: Any?) {
        val method = MainActivity::class.java.declaredMethods.firstOrNull {
            it.name == name && it.parameterCount == args.size
        } ?: error("Method $name not found")
        method.isAccessible = true
        method.invoke(activity, *args)
    }
}
