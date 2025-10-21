package com.example.habbittrackerapp.ui.mood

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.lifecycle.lifecycleScope
import com.example.habbittrackerapp.database.repositories.MoodEntryRepository
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.MoodEntry
import com.example.habbittrackerapp.data.MoodStore
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.*

class MoodFragment : Fragment(R.layout.fragment_mood) {

    private lateinit var store: MoodStore
    private lateinit var adapter: MoodAdapter
    private lateinit var repo: MoodEntryRepository

    private lateinit var header: View
    private lateinit var tvDate: TextView
    private lateinit var tvWeeklyAvg: TextView
    private lateinit var stripWeek: LinearLayout
    private lateinit var weekChart: MoodWeekChart
    private lateinit var btnShare: Button
    private lateinit var btnLog: Button
    private lateinit var btnFilter: Button
    private lateinit var rowPresets: LinearLayout
    private lateinit var empty: TextView
    private lateinit var rv: RecyclerView

    private var entries = mutableListOf<MoodEntry>()
    private var settings = MoodStore.MoodSettings()

    private val todayKey by lazy { store.dayKey() }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
    store = MoodStore(requireContext())
    repo = MoodEntryRepository(requireContext())

        // views
        header = view.findViewById(R.id.header)
        tvDate = view.findViewById(R.id.tvDate)
        tvWeeklyAvg = view.findViewById(R.id.tvWeeklyAvg)
        stripWeek = view.findViewById(R.id.stripWeek)
        weekChart = view.findViewById(R.id.weekChart)
        btnShare = view.findViewById(R.id.btnShare)
        btnLog = view.findViewById(R.id.btnLogMood)
        btnFilter = view.findViewById(R.id.btnFilter)
        rowPresets = view.findViewById(R.id.rowPresets)
        empty = view.findViewById(R.id.empty)
        rv = view.findViewById(R.id.rvMood)

        tvDate.text = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())

        rv.layoutManager = LinearLayoutManager(requireContext())
        adapter = MoodAdapter(
            onRelogToday = { reLogToday(it) },
            onEdit = { openPicker(editing = it) },
            onDelete = { confirmDelete(it) }
        )
        rv.adapter = adapter

        // data
        settings = store.loadSettings()
        entries = store.load()

        btnLog.setOnClickListener { openPicker() }
        btnFilter.setOnClickListener { toggleFilter() }
        btnShare.setOnClickListener { shareWeek() }

        buildPresetChips()
        setupWeekChart()

        attachSwipeToDelete()
        refreshUI()
    }

    // ---------- UI ----------
    private fun refreshUI() {
        // Apply filter if any
        val filtered = entries.filter { e ->
            val tagOk = settings.lastFilterTag?.let { e.tags.contains(it) } ?: true
            val scoreOk = settings.lastFilterScore?.let { e.score == it } ?: true
            val textOk = settings.lastFilterText?.let { t ->
                e.note?.contains(t, ignoreCase = true) == true
            } ?: true
            tagOk && scoreOk && textOk
        }

        adapter.replaceAll(filtered)
        empty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE

        // Weekly avg + header tint + strip
        val (start, end) = store.weekRange()
        val weekList = store.entriesForWeek(entries, start, end)
        val avg = store.weeklyAverageSmart(weekList)
        tvWeeklyAvg.text = "Avg this week: ${store.scoreToEmoji(avg.coerceIn(1.0,5.0).toInt())} ${"%.1f".format(avg)}"

        header.setBackgroundColor(colorForAverage(avg))

        // Update the chart with mood data for the week
        updateWeekChart()
        
        // Keep the old strip for fallback (hidden by default)
        stripWeek.removeAllViews()
        val dayCal = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY }
        dayCal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        repeat(7) {
            val dk = store.dayKey(dayCal.timeInMillis)
            val emoji = weekList.firstOrNull { it.date == dk }?.emoji ?: "·"
            val tv = TextView(requireContext()).apply {
                text = emoji
                textSize = 16f
                setPadding(6, 2, 6, 2)
                contentDescription = "Day ${it+1} $emoji"
            }
            stripWeek.addView(tv)
            dayCal.add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    private fun colorForAverage(avg: Double): Int {
        // simple gradient red->amber->green
        val clamped = avg.coerceIn(1.0, 5.0)
        val t = (clamped - 1.0) / 4.0 // 0..1
        val r = (255 * (1 - t)).toInt()
        val g = (200 * t).toInt() + 55
        val b = 200
        return android.graphics.Color.rgb(r, g, b)
    }

    private fun setupWeekChart() {
        // Custom chart doesn't need setup - it's handled in the view itself
        // The chart will be configured when data is set
    }

    private fun updateWeekChart() {
        val (start, end) = store.weekRange()
        val weekList = store.entriesForWeek(entries, start, end)
        
        val moodScores = mutableListOf<Float>()
        val dayLabels = mutableListOf<String>()
        
        val calendar = Calendar.getInstance().apply { 
            firstDayOfWeek = Calendar.MONDAY 
        }
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        
        for (i in 0..6) {
            val dayKey = store.dayKey(calendar.timeInMillis)
            val moodEntry = weekList.firstOrNull { it.date == dayKey }
            
            // Add score to chart (use 0 if no mood logged for that day)
            val score = moodEntry?.score?.toFloat() ?: 0f
            moodScores.add(score)
            
            // Add day label (short form)
            val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(calendar.time)
            dayLabels.add(dayName)
            
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        
        // Update custom chart with data
        weekChart.setMoodScores(moodScores, dayLabels)
    }

    private fun buildPresetChips() {
        rowPresets.removeAllViews()
        settings.last3Emojis.forEach { emo ->
            val b = Button(requireContext()).apply {
                text = emo
                textSize = 18f
                minHeight = 48
                setOnClickListener { quickLog(emo) }
            }
            rowPresets.addView(b)
        }
    }

    // ---------- Picker ----------
    fun openPicker(editing: MoodEntry? = null) {
        val dialog = BottomSheetDialog(requireContext())
        val v = layoutInflater.inflate(R.layout.bottom_sheet_mood_picker, null)

        val grid = v.findViewById<GridLayout>(R.id.gridEmojis)
        val rowTags = v.findViewById<LinearLayout>(R.id.rowTags)
        val etNote = v.findViewById<EditText>(R.id.etNote)
        val cbRetro = v.findViewById<CheckBox>(R.id.cbRetro)
        val btnDate = v.findViewById<Button>(R.id.btnPickDate)
        val btnSave = v.findViewById<Button>(R.id.btnSave)
        val btnCancel = v.findViewById<Button>(R.id.btnCancel)

        // emojis to show
        val emojis = listOf("😢","😕","🙂","😃","🤩")
        var selectedEmoji = editing?.emoji ?: "🙂"
        var selectedDate = editing?.date ?: todayKey
        var selectedTags = editing?.tags ?: emptyList<String>()

        // grid
        grid.removeAllViews()
        emojis.forEach { e ->
            val b = Button(requireContext()).apply {
                text = e; textSize = 22f; minHeight = 64
                isAllCaps = false
                setOnClickListener {
                    selectedEmoji = e
                    // tiny bounce
                    animate().scaleX(1.1f).scaleY(1.1f).setDuration(80).withEndAction {
                        animate().scaleX(1f).scaleY(1f).setDuration(80).start()
                    }.start()
                }
            }
            grid.addView(b)
        }

        // tags chips (simple toggle buttons)
        val allTags = settings.quickTags
        selectedTags = selectedTags.toMutableList()
        rowTags.removeAllViews()
        allTags.forEach { tag ->
            val t = ToggleButton(requireContext()).apply {
                textOn = tag; textOff = tag; text = tag
                isChecked = selectedTags.contains(tag)
                setOnCheckedChangeListener { _, checked ->
                    selectedTags = selectedTags.toMutableList().apply {
                        if (checked && !contains(tag)) add(tag)
                        else if (!checked) remove(tag)
                    }
                }
            }
            rowTags.addView(t)
        }

        // retro log date
        cbRetro.setOnCheckedChangeListener { _, checked -> btnDate.isEnabled = checked }
        btnDate.setOnClickListener {
            val cal = Calendar.getInstance().apply { time = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(selectedDate) ?: Date() }
            DatePickerDialog(requireContext(), { _, y, m, d ->
                val c = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }
                selectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(c.time)
                btnDate.text = selectedDate
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        // preload edit
        etNote.setText(editing?.note ?: "")

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            val score = store.emojiToScore(selectedEmoji)
            val note = etNote.text.toString().trim().ifBlank { null }

            if (editing == null) {
                val entry = MoodEntry(
                    id = UUID.randomUUID().toString(),
                    date = if (cbRetro.isChecked) selectedDate else todayKey,
                    emoji = selectedEmoji,
                    score = score,
                    note = note,
                    tags = selectedTags
                )
                entries = store.add(entry, store.loadSettings().singleEntryPerDay)
                viewLifecycleOwner.lifecycleScope.launch { repo.upsert(entry) }
                // update presets (last3)
                settings = store.loadSettings()
                settings.last3Emojis.remove(selectedEmoji)
                settings.last3Emojis.add(0, selectedEmoji)
                while (settings.last3Emojis.size > 3) settings.last3Emojis.removeAt(settings.last3Emojis.lastIndex)
                store.saveSettings(settings)
                buildPresetChips()

                Snackbar.make(requireView(), "Mood saved", Snackbar.LENGTH_LONG)
                    .setAction("UNDO") {
                        store.delete(entry.id)
                        entries = store.load()
                        refreshUI()
                    }.show()
            } else {
                val updated = store.update(editing.id) {
                    it.emoji = selectedEmoji
                    it.score = score
                    it.note = note
                    if (cbRetro.isChecked) it.date = selectedDate
                    it.tags = selectedTags
                }
                updated?.let { u ->
                    viewLifecycleOwner.lifecycleScope.launch { repo.upsert(u) }
                }
                entries = store.load()
                Snackbar.make(requireView(), "Mood updated", Snackbar.LENGTH_LONG)
                    .setAction("UNDO") {
                        // simple undo: not storing deep copy; reload last saved snapshot if needed
                    }.show()
            }

            refreshUI()
            dialog.dismiss()
        }

        dialog.setContentView(v)
        dialog.show()
    }

    // quick-tap preset
    private fun quickLog(emoji: String) {
        val e = MoodEntry(
            id = UUID.randomUUID().toString(),
            date = todayKey,
            emoji = emoji,
            score = store.emojiToScore(emoji),
            source = "preset"
        )
    entries = store.add(e, store.loadSettings().singleEntryPerDay)
    viewLifecycleOwner.lifecycleScope.launch { repo.upsert(e) }
        refreshUI()
        Snackbar.make(requireView(), "Logged $emoji", Snackbar.LENGTH_SHORT)
            .setAction("UNDO") { store.delete(e.id); entries = store.load(); refreshUI() }
            .show()
    }

    // one-tap re-log
    private fun reLogToday(src: MoodEntry) {
        val e = MoodEntry(
            id = UUID.randomUUID().toString(),
            date = todayKey,
            emoji = src.emoji,
            score = src.score,
            note = src.note,
            tags = src.tags,
            source = "relog"
        )
        entries = store.add(e, store.loadSettings().singleEntryPerDay)
        refreshUI()
        Snackbar.make(requireView(), "Re-logged ${src.emoji}", Snackbar.LENGTH_SHORT)
            .setAction("UNDO") { store.delete(e.id); entries = store.load(); refreshUI() }
            .show()
    }

    private fun confirmDelete(e:  MoodEntry) {
        val removed = store.delete(e.id)
        if (removed != null) {
            viewLifecycleOwner.lifecycleScope.launch { repo.deleteById(removed.id) }
            entries = store.load()
            refreshUI()
            Snackbar.make(requireView(), "Deleted", Snackbar.LENGTH_LONG)
                .setAction("UNDO") {
                    entries = store.load().toMutableList().apply { add(0, removed) }
                    store.save(entries)
                    viewLifecycleOwner.lifecycleScope.launch { repo.upsert(removed) }
                    refreshUI()
                }.show()
        }
    }

    private fun attachSwipeToDelete() {
        val callback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false
            override fun onSwiped(vh: RecyclerView.ViewHolder, dir: Int) {
                val e = adapter.current()[vh.bindingAdapterPosition]
                confirmDelete(e)
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(rv)
    }

    // ---------- Filter (basic) ----------
    private fun toggleFilter() {
        val tags = settings.quickTags.toMutableList().apply { add(0, "All") }
        val scores = arrayOf("Any","1","2","3","4","5")
        val v = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(24,24,24,0) }

        val spTag = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, tags)
            setSelection(settings.lastFilterTag?.let { tags.indexOf(it).takeIf { i -> i>=0 } ?: 0 } ?: 0)
        }
        val spScore = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, scores)
            setSelection(settings.lastFilterScore?.toString()?.let { scores.indexOf(it) } ?: 0)
        }
        val etText = EditText(requireContext()).apply {
            hint = "contains text…"; setText(settings.lastFilterText ?: "")
        }

        v.addView(TextView(requireContext()).apply { text = "Tag" }); v.addView(spTag)
        v.addView(TextView(requireContext()).apply { text = "Score" }); v.addView(spScore)
        v.addView(TextView(requireContext()).apply { text = "Text" }); v.addView(etText)

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Filter")
            .setView(v)
            .setPositiveButton("Apply") { d,_ ->
                settings.lastFilterTag = spTag.selectedItem.toString().takeIf { it!="All" }
                settings.lastFilterScore = scores[spScore.selectedItemPosition].toIntOrNull()
                settings.lastFilterText = etText.text.toString().trim().ifBlank { null }
                store.saveSettings(settings)
                refreshUI()
                d.dismiss()
            }
            .setNegativeButton("Clear") { d,_ ->
                settings.lastFilterTag = null; settings.lastFilterScore = null; settings.lastFilterText = null
                store.saveSettings(settings); refreshUI(); d.dismiss()
            }
            .show()
    }

    // ---------- Share ----------
    private fun shareWeek() {
        val (start, end) = store.weekRange()
        val week = store.entriesForWeek(entries, start, end)
        val avg = store.weeklyAverageSmart(week)
        val byDay = week.groupBy { it.date }
        val fmt = StringBuilder("Digi-Care — My week in moods\n")
        fmt.append("Range: $start to $end\n")
        fmt.append("Avg: ${"%.1f".format(avg)}\n\n")
        byDay.toSortedMap().forEach { (d, list) ->
            val emoji = list.maxByOrNull { it.timeMillis }?.emoji ?: "·"
            fmt.append("$d  $emoji\n")
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, fmt.toString())
        }
        startActivity(Intent.createChooser(send, "Share week"))
    }
}
