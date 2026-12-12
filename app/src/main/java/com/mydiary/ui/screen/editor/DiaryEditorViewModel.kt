package com.mydiary.ui.screen.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.DiaryEntity
import com.mydiary.data.db.TagEntity
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.data.settings.SettingsDataStore
import com.mydiary.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.regex.Pattern
import javax.inject.Inject

data class EditorState(
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val date: String = DateUtils.today(),
    val mood: String = "",
    val weather: String = "",
    val selectedTagIds: Set<Long> = emptySet(),
    val isLoaded: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false,
    /** 相对打开时的内容有改动（含草稿恢复），退出前需要确认 */
    val isDirty: Boolean = false,
    /** 当前内容来自上次没保存的草稿 */
    val draftRestored: Boolean = false,
    /** 用户已选择放弃改动，界面据此退出 */
    val isDiscarded: Boolean = false
)

/** 落盘的编辑器快照 */
private data class EditorDraft(
    val title: String,
    val content: String,
    val date: String,
    val mood: String,
    val weather: String,
    val tagIds: Set<Long>,
    val updatedAt: Long
)

@HiltViewModel
class DiaryEditorViewModel @Inject constructor(
    private val repository: DiaryRepository,
    private val settingsDataStore: SettingsDataStore,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private companion object {
        /** 停止输入多久后把草稿落盘，避免每敲一个字就写一次 DataStore */
        const val DRAFT_WRITE_DELAY_MS = 800L
        val DATE_PATTERN: Pattern = Pattern.compile("""\d{4}-\d{2}-\d{2}""")
    }

    private val diaryId: Long = savedStateHandle.get<Long>("diaryId") ?: -1L
    private val date: String = savedStateHandle.get<String>("date") ?: ""

    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    val allTags: StateFlow<List<TagEntity>> = repository.getAllTags()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    /** 打开时的内容快照，用来判断是否有未保存改动 */
    private var baseline: EditorState? = null

    /** 自动写草稿的协程；保存 / 放弃 / 删除时取消，否则旧快照会把刚清掉的草稿写回来 */
    private var draftJob: Job? = null

    /** 磁盘上是否可能有草稿，没有就不必重复写清空操作 */
    private var draftOnDisk = false

    init {
        loadDiary()
        startDraftAutoSave()
    }

    private fun loadDiary() {
        viewModelScope.launch {
            val saved = if (diaryId > 0) repository.getDiaryById(diaryId) else null
            val base = if (saved != null) {
                EditorState(
                    id = saved.diary.id,
                    title = saved.diary.title,
                    content = saved.diary.content,
                    date = saved.diary.date,
                    mood = saved.diary.mood,
                    weather = saved.diary.weather,
                    selectedTagIds = saved.tags.map { it.id }.toSet()
                )
            } else {
                EditorState(date = date.ifEmpty { DateUtils.today() })
            }
            baseline = base

            // 草稿必须不比已保存的版本旧：保存成功时草稿会被清掉，这里只是兜底防过期草稿
            val savedUpdatedAt = saved?.diary?.updatedAt ?: 0L
            val draft = readDraft()
            val restored = draft
                ?.takeIf { it.updatedAt >= savedUpdatedAt && !it.matches(base) }
                ?.applyTo(base)

            if (restored != null) {
                // 草稿里的标签可能已经被删掉，过滤掉再比对，避免存库时外键报错
                val validTagIds = repository.getAllTags().first().map { it.id }.toSet()
                val merged = restored.copy(selectedTagIds = restored.selectedTagIds.intersect(validTagIds))
                if (merged.sameContentAs(base)) {
                    _state.value = base.copy(isLoaded = true)
                    clearDraftIfPresent()
                } else {
                    _state.value = merged.copy(isLoaded = true, isDirty = true, draftRestored = true)
                }
            } else {
                _state.value = base.copy(isLoaded = true)
                if (draft != null) clearDraftIfPresent()
            }
        }
    }

    // ── 草稿 ─────────────────────────────────────────────────

    private fun startDraftAutoSave() {
        draftJob = viewModelScope.launch {
            _state.collectLatest { current ->
                if (!current.isLoaded) return@collectLatest
                delay(DRAFT_WRITE_DELAY_MS)
                if (current.isDirty) writeDraft(current) else clearDraftIfPresent()
            }
        }
    }

    private suspend fun writeDraft(current: EditorState) {
        val json = JSONObject().apply {
            put("title", current.title)
            put("content", current.content)
            put("date", current.date)
            put("mood", current.mood)
            put("weather", current.weather)
            put("tagIds", JSONArray(current.selectedTagIds.toList()))
            put("updatedAt", System.currentTimeMillis())
        }.toString()
        settingsDataStore.setDraft(diaryId, json)
        draftOnDisk = true
    }

    private suspend fun readDraft(): EditorDraft? {
        val raw = settingsDataStore.getDraft(diaryId) ?: return null
        draftOnDisk = true
        return try {
            val obj = JSONObject(raw)
            val tagIds = buildSet {
                val array = obj.optJSONArray("tagIds") ?: return@buildSet
                for (index in 0 until array.length()) add(array.optLong(index))
            }
            EditorDraft(
                title = obj.optString("title"),
                content = obj.optString("content"),
                date = obj.optString("date"),
                mood = obj.optString("mood"),
                weather = obj.optString("weather"),
                tagIds = tagIds,
                updatedAt = obj.optLong("updatedAt", 0L)
            )
        } catch (_: Exception) {
            // 草稿损坏：直接丢掉，避免下次打开反复解析失败
            clearDraftIfPresent()
            null
        }
    }

    private suspend fun clearDraftIfPresent() {
        if (!draftOnDisk) return
        settingsDataStore.clearDraft(diaryId)
        draftOnDisk = false
    }

    private fun EditorDraft.matches(state: EditorState): Boolean =
        title == state.title &&
            content == state.content &&
            date == state.date &&
            mood == state.mood &&
            weather == state.weather &&
            tagIds == state.selectedTagIds

    private fun EditorDraft.applyTo(state: EditorState): EditorState = state.copy(
        title = title,
        content = content,
        // 日期格式非法时沿用打开时的日期，避免界面显示与日期选择器出错
        date = date.takeIf { DATE_PATTERN.matcher(it).matches() } ?: state.date,
        mood = mood,
        weather = weather,
        selectedTagIds = tagIds
    )

    // ── 编辑 ─────────────────────────────────────────────────

    private fun edit(update: (EditorState) -> EditorState) {
        val base = baseline ?: return
        val next = update(_state.value)
        _state.value = next.copy(
            isDirty = !next.sameContentAs(base),
            isSaved = false
        )
    }

    private fun EditorState.sameContentAs(other: EditorState): Boolean =
        title == other.title &&
            content == other.content &&
            date == other.date &&
            mood == other.mood &&
            weather == other.weather &&
            selectedTagIds == other.selectedTagIds

    fun updateTitle(title: String) = edit { it.copy(title = title) }

    fun updateContent(content: String) = edit { it.copy(content = content) }

    fun updateDate(date: String) = edit { it.copy(date = date) }

    fun updateMood(mood: String) = edit {
        it.copy(mood = if (it.mood == mood) "" else mood)
    }

    fun updateWeather(weather: String) = edit {
        it.copy(weather = if (it.weather == weather) "" else weather)
    }

    fun toggleTag(tagId: Long) = edit {
        val current = it.selectedTagIds
        it.copy(selectedTagIds = if (tagId in current) current - tagId else current + tagId)
    }

    // ── 保存 / 放弃 / 删除 ───────────────────────────────────

    fun save() {
        val current = _state.value
        if (current.title.isBlank() && current.content.isBlank()) return

        draftJob?.cancel()
        viewModelScope.launch {
            val diary = DiaryEntity(
                id = current.id,
                title = current.title.trim(),
                content = current.content.trim(),
                date = current.date,
                mood = current.mood,
                weather = current.weather,
                createdAt = if (current.id == 0L) System.currentTimeMillis() else current.id.let {
                    repository.getDiaryById(it)?.diary?.createdAt ?: System.currentTimeMillis()
                },
                updatedAt = System.currentTimeMillis()
            )
            repository.saveDiary(diary, current.selectedTagIds.toList())
            clearDraftIfPresent()
            _state.value = _state.value.copy(isSaved = true, isDirty = false, draftRestored = false)
        }
    }

    /** 放弃未保存的改动并清掉草稿，界面收到 isDiscarded 后退出 */
    fun discardChanges() {
        draftJob?.cancel()
        viewModelScope.launch {
            clearDraftIfPresent()
            _state.value = _state.value.copy(isDiscarded = true, isDirty = false, draftRestored = false)
        }
    }

    /** 丢弃恢复出来的草稿，回到打开时的内容 */
    fun discardRestoredDraft() {
        val base = baseline ?: return
        viewModelScope.launch {
            clearDraftIfPresent()
            _state.value = base.copy(isLoaded = true)
        }
    }

    fun delete() {
        draftJob?.cancel()
        viewModelScope.launch {
            if (_state.value.id > 0) {
                // 软删除：先进回收站，可在「设置 → 回收站」恢复
                repository.softDeleteDiary(_state.value.id)
            }
            clearDraftIfPresent()
            _state.value = _state.value.copy(isDeleted = true, isDirty = false, draftRestored = false)
        }
    }
}
