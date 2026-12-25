package dev.tint.reference

import dev.tint.MorphClose
import dev.tint.TopBarStyle
import dev.tint.ReorderStyle
import dev.tint.ChoiceStyle
import dev.tint.PermissionStyle
import dev.tint.MessageStyle
import dev.tint.SearchStyle
import dev.tint.SkeletonStyle
import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.tint.Accent
import dev.tint.ColourStrength
import dev.tint.DarkStyle
import dev.tint.Density
import dev.tint.IconWeight
import dev.tint.Icons
import dev.tint.Motion
import dev.tint.NoticeState
import dev.tint.ShapeStyle
import dev.tint.TintConfig
import dev.tint.TintIcon
import dev.tint.TypeStyle

/* ---------------- sample content ---------------- */

data class Task(val title: String, val done: Boolean = false)

data class Thing(
    val id: Int,
    val title: String,
    val kind: String,
    val icon: TintIcon,
    val hue: Float,
    val detail: String,
    val tasks: List<Task> = emptyList(),
    val pinned: Boolean = false,
    val featured: Boolean = false,
) {
    val progress: Float get() = if (tasks.isEmpty()) 0f else tasks.count { it.done } / tasks.size.toFloat()
}

data class Message(val id: Int, val from: String, val initials: String, val hue: Float, val title: String, val preview: String, val time: String, val today: Boolean, val unread: Boolean, val mention: Boolean = false)

object Sample {
    val things = listOf(
        Thing(1, "Trip to Lisbon", "Trip", Icons.Folder, 35f, "12–18 March · 3 people", listOf(Task("Book flights", true), Task("Find a flat near Alfama", true), Task("Tram 28 tickets"), Task("Dinner at Taberna"), Task("Pack light")), featured = true),
        Thing(2, "Spring 10K plan", "Health", Icons.Pulse, 150f, "Week 4 of 8 · 3 runs left", listOf(Task("Easy 5K", true), Task("Intervals 6×400", true), Task("Long run 9K", true), Task("Rest day"), Task("Tempo 6K")), featured = true),
        Thing(3, "March budget", "Money", Icons.Card, 265f, "€1,240 of €1,800 spent", listOf(Task("Pay rent", true), Task("Move €200 to savings"), Task("Cancel old gym")), featured = true),
        Thing(4, "Reading list", "Books", Icons.Book, 320f, "2 of 6 read this year", listOf(Task("The Overstory", true), Task("Piranesi", true), Task("Tomorrow, and Tomorrow"), Task("Klara and the Sun"))),
        Thing(5, "Groceries", "List", Icons.Bag, 85f, "8 items · Saturday", listOf(Task("Oat milk"), Task("Lemons", true), Task("Sourdough"), Task("Tomatoes"), Task("Coffee beans"))),
        Thing(6, "Kitchen shelves", "Home", Icons.Layers, 200f, "Waiting on wood delivery", listOf(Task("Measure wall", true), Task("Order oak boards", true), Task("Buy brackets"), Task("Drill and mount"))),
        Thing(7, "Ideas", "Notes", Icons.Note, 5f, "14 notes · edited today", emptyList(), pinned = true),
    )

    val messages = listOf(
        Message(1, "Maya Chen", "MC", 35f, "Flat in Alfama", "Found one with a terrace, €96 a night. Want me to book?", "9:41", today = true, unread = true),
        Message(2, "Run club", "RC", 150f, "Saturday long run", "We meet 8:00 at the bridge. Bring water, it'll be warm.", "8:15", today = true, unread = true, mention = true),
        Message(6, "Maya Chen", "MC", 35f, "Tram tickets", "The 24-hour pass is €6.80. I'll grab three.", "7:52", today = true, unread = false),
        Message(3, "Jonas", "JB", 265f, "Shelves", "The boards arrive Thursday between 10 and 2.", "Yesterday", today = false, unread = false),
        Message(7, "Run club", "RC", 150f, "New route", "Trying the river loop next week, 9K with one hill.", "Yesterday", today = false, unread = false),
        Message(4, "Ana Ruiz", "AR", 320f, "Book swap", "I finished Piranesi, it was so good. Bringing it Friday.", "Mon", today = false, unread = false, mention = true),
        Message(8, "Jonas", "JB", 265f, "Brackets", "Get the black ones, the brass looked odd with oak.", "Mon", today = false, unread = false),
        Message(9, "Maya Chen", "MC", 35f, "Dinner plan", "Taberna takes bookings for 8 or 9:30. Which one?", "Mon", today = false, unread = false),
        Message(5, "Bank", "BK", 200f, "Monthly summary", "Your March statement is ready to view.", "Sun", today = false, unread = false),
        Message(10, "Ana Ruiz", "AR", 320f, "Next pick", "How about Klara and the Sun for April?", "Sat", today = false, unread = false),
        Message(11, "Bank", "BK", 200f, "Savings goal", "You moved €200 to Holiday. 64% of the way there.", "Fri", today = false, unread = false),
        Message(12, "Run club", "RC", 150f, "Kit order", "Club shirts are in. Pick yours up on Saturday.", "Thu", today = false, unread = false),
    )

    val hues = listOf(35f, 85f, 150f, 200f, 265f, 320f)
}

/* ---------------- navigation ---------------- */

sealed interface Route {
    data object Tabs : Route
    data class ThingPage(val id: Int) : Route
    data object Privacy : Route
    data object Calendar : Route
    data object Insights : Route
    data object Chat : Route
    data object Components : Route
}

/* ---------------- app state ---------------- */

@Stable
class AppState(private val prefs: android.content.SharedPreferences) {
    var config by mutableStateOf(loadConfig())
        private set
    var followSystem by mutableStateOf(prefs.getBoolean("followSystem", false))
        private set

    val things = mutableStateListOf<Thing>().apply { addAll(Sample.things) }
    val messages = mutableStateListOf<Message>().apply { addAll(Sample.messages) }
    val notices = NoticeState()

    var tab by mutableStateOf(0)
    var createOpen by mutableStateOf(false)
    var payOpen by mutableStateOf(false)
    var menuFor by mutableStateOf<Int?>(null)
    /** Where the thing menu opens from (window pixels); null opens it near the top. */
    var menuAnchor by mutableStateOf<androidx.compose.ui.unit.IntRect?>(null)
    fun openMenu(id: Int, anchor: androidx.compose.ui.unit.IntRect?) { menuAnchor = anchor; menuFor = id }

    /* --- profile and inbox preferences (saved) --- */
    var profileName by mutableStateOf(prefs.getString("profileName", null) ?: "Sam Rivera")
        private set
    fun rename(name: String) { val n = name.trim().ifEmpty { "Sam Rivera" }; profileName = n; prefs.edit().putString("profileName", n).apply() }
    /** 0 = by day, 1 = by sender. */
    var inboxGroup by mutableStateOf(prefs.getInt("inboxGroup", 0))
        private set
    fun groupInbox(by: Int) { inboxGroup = by; prefs.edit().putInt("inboxGroup", by).apply() }
    fun markAllRead() {
        val n = messages.count { it.unread }
        if (n == 0) return
        val before = messages.toList()
        messages.indices.forEach { i -> if (messages[i].unread) messages[i] = messages[i].copy(unread = false) }
        notices.show("All read", if (n == 1) "1 message" else "$n messages", userHueForNotices, Icons.Check) { messages.clear(); messages.addAll(before) }
    }
    private val userHueForNotices get() = config.userHue
    var signOutOpen by mutableStateOf(false)
    var lockOpen by mutableStateOf(false)

    /* --- page stack (Tint's PageStack, shown by StackHost) --- */
    val pages = dev.tint.PageStack<Route>(Route.Tabs)
    val stack get() = pages.entries
    /** Cards and rows that pages grow out of. */
    val origins get() = pages.origins
    fun push(route: Route, origin: String? = null) = pages.push(route, origin)
    fun pop() = pages.pop()

    /* --- pretend updates for the dock's line-up; they go on while you move around the app --- */
    var work by mutableStateOf(emptyList<dev.tint.DockWork>())
    /** Counts starts, so starting again restarts it: null until the first one. */
    var workRun by mutableStateOf<Pair<Int, Boolean>?>(null)
        private set
    fun startWork(fails: Boolean) { workRun = ((workRun?.first ?: 0) + 1) to fails }

    /* --- things --- */
    fun thing(id: Int) = things.firstOrNull { it.id == id }
    fun update(id: Int, f: (Thing) -> Thing) {
        val i = things.indexOfFirst { it.id == id }
        if (i >= 0) things[i] = f(things[i])
    }
    fun toggleTask(id: Int, index: Int) = update(id) { t -> t.copy(tasks = t.tasks.mapIndexed { i, task -> if (i == index) task.copy(done = !task.done) else task }) }

    fun archive(id: Int) {
        val i = things.indexOfFirst { it.id == id }
        if (i < 0) return
        val removed = things.removeAt(i)
        notices.show("Archived", removed.title, removed.hue, Icons.Archive) { things.add(i.coerceAtMost(things.size), removed) }
    }

    fun create(title: String, kind: String, hue: Float, icon: TintIcon) {
        val id = (things.maxOfOrNull { it.id } ?: 0) + 1
        things.add(0, Thing(id, title, kind, icon, hue, "Just now", emptyList(), featured = true))
        notices.show("Created", title, hue, icon) { things.removeAll { it.id == id } }
    }

    fun archiveMessage(id: Int) {
        val i = messages.indexOfFirst { it.id == id }
        if (i < 0) return
        val m = messages.removeAt(i)
        notices.show("Message archived", m.title, m.hue, Icons.Archive) { messages.add(i.coerceAtMost(messages.size), m) }
    }

    /* --- settings --- */
    fun applyConfig(c: TintConfig) { config = c; saveConfig(c) }
    fun applyFollowSystem(v: Boolean) { followSystem = v; prefs.edit().putBoolean("followSystem", v).apply() }

    private fun loadConfig(): TintConfig {
        val d = TintConfig()
        fun <E : Enum<E>> e(key: String, def: E, values: Array<E>): E = values.firstOrNull { it.name == prefs.getString(key, null) } ?: def
        return TintConfig(
            dark = prefs.getBoolean("dark", d.dark),
            darkStyle = e("darkStyle", d.darkStyle, DarkStyle.entries.toTypedArray()),
            accent = e("accent", d.accent, Accent.entries.toTypedArray()),
            userHue = prefs.getFloat("userHue", d.userHue),
            density = e("density", d.density, Density.entries.toTypedArray()),
            shape = e("shape", d.shape, ShapeStyle.entries.toTypedArray()),
            motion = e("motion", d.motion, Motion.entries.toTypedArray()),
            icons = e("icons", d.icons, IconWeight.entries.toTypedArray()),
            strength = e("strength", d.strength, ColourStrength.entries.toTypedArray()),
            type = e("type", d.type, TypeStyle.entries.toTypedArray()),
            skeleton = e("skeleton", d.skeleton, SkeletonStyle.entries.toTypedArray()),
            search = e("search", d.search, SearchStyle.entries.toTypedArray()),
            message = e("message", d.message, MessageStyle.entries.toTypedArray()),
            permission = e("permission", d.permission, PermissionStyle.entries.toTypedArray()),
            choice = e("choice", d.choice, ChoiceStyle.entries.toTypedArray()),
            reorder = e("reorder", d.reorder, ReorderStyle.entries.toTypedArray()),
            morphClose = e("morphClose", d.morphClose, MorphClose.entries.toTypedArray()),
            topBar = e("topBar", d.topBar, TopBarStyle.entries.toTypedArray()),
        )
    }

    private fun saveConfig(c: TintConfig) {
        prefs.edit()
            .putBoolean("dark", c.dark)
            .putString("darkStyle", c.darkStyle.name)
            .putString("accent", c.accent.name)
            .putFloat("userHue", c.userHue)
            .putString("density", c.density.name)
            .putString("shape", c.shape.name)
            .putString("motion", c.motion.name)
            .putString("icons", c.icons.name)
            .putString("strength", c.strength.name)
            .putString("type", c.type.name)
            .putString("skeleton", c.skeleton.name)
            .putString("search", c.search.name)
            .putString("message", c.message.name)
            .putString("permission", c.permission.name)
            .putString("choice", c.choice.name)
            .putString("reorder", c.reorder.name)
            .putString("morphClose", c.morphClose.name)
            .putString("topBar", c.topBar.name)
            .apply()
    }

    companion object {
        fun create(context: Context) = AppState(context.getSharedPreferences("tint", Context.MODE_PRIVATE))
    }
}
