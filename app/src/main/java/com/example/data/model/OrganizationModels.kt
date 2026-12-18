package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class TodoSortMode { CUSTOM, PINNED, PRIORITY, DUE_DATE, TITLE, STATUS }

enum class TodoGroupMode { NONE, CATEGORY, PRIORITY, DATE, STATUS }

enum class TodoViewStyle { CARDS, COMPACT, BOARD }

enum class PlannerViewStyle { CARDS, SCHEDULE, TABLE }

data class PinnedItem(
    val key: String,
    val kind: String, // TODO, PLANNER, TRACKER_HUB, CUSTOM_TABLE, CUSTOM_ROW, REPORT, AI_PROMPT, REVISION, TUTORING, MEDIA, CASHFLOW, BUDGET_RULE, FITNESS, JAPAN, HABIT
    val targetTab: String, // HOME, AI, TASKS, TRACKERS, REPORTS, SETTINGS
    val trackerRoute: String = "", // HUB, JAPAN, BUDGET, FITNESS, TUTORING, REVISION, HABIT, MEDIA, CUSTOM
    val targetId: String = "",
    val title: String,
    val subtitle: String = "",
    val pinnedAtMillis: Long = System.currentTimeMillis()
)

data class TodoSubtask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val done: Boolean = false
)

data class SavedAiPrompt(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val prompt: String
)

object OrganizationCodec {

    val DEFAULT_TODO_CATEGORIES = listOf("Study", "Finance", "Teaching", "Health", "Travel", "Personal")
    val DEFAULT_PLANNER_TAGS = listOf("General", "Study", "Finance", "Teaching", "Health", "Travel")
    val DEFAULT_PLANNER_VIEWS = listOf("Daily", "Weekly", "Exam")

    val DEFAULT_NAV_TAB_ORDER = listOf("HOME", "AI", "TASKS", "TRACKERS", "REPORTS", "SETTINGS")
    val DEFAULT_HOME_SECTION_ORDER = listOf(
        "HERO",
        "PINNED",
        "AI_BRIEF",
        "QUICK_ACTIONS",
        "KPIS",
        "GOALS",
        "DEADLINES",
        "CASHFLOW_CHART",
        "MILESTONES",
        "TASKS",
        "STUDY",
        "RECENT_ACTIVITY"
    )
    val DEFAULT_BUILTIN_TRACKERS_ORDER = listOf(
        "japan",
        "budget",
        "fitness",
        "tutoring",
        "revision",
        "habit",
        "media"
    )

    fun parsePinnedItems(json: String): List<PinnedItem> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = o.optString("key").trim()
                    val title = o.optString("title").trim()
                    val targetTab = o.optString("targetTab", "HOME")
                    if (key.isNotBlank() && title.isNotBlank()) {
                        add(
                            PinnedItem(
                                key = key,
                                kind = o.optString("kind", "ITEM"),
                                targetTab = targetTab,
                                trackerRoute = o.optString("trackerRoute", ""),
                                targetId = o.optString("targetId", ""),
                                title = title,
                                subtitle = o.optString("subtitle", ""),
                                pinnedAtMillis = o.optLong("pinnedAtMillis", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodePinnedItems(items: List<PinnedItem>): String {
        val arr = JSONArray()
        val seen = HashSet<String>()
        items.forEach { item ->
            if (item.key.isNotBlank() && seen.add(item.key)) {
                arr.put(JSONObject().apply {
                    put("key", item.key)
                    put("kind", item.kind)
                    put("targetTab", item.targetTab)
                    put("trackerRoute", item.trackerRoute)
                    put("targetId", item.targetId)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    put("pinnedAtMillis", item.pinnedAtMillis)
                })
            }
        }
        return arr.toString()
    }

    fun togglePinnedItem(currentJson: String, item: PinnedItem): Pair<String, Boolean> {
        val list = parsePinnedItems(currentJson).toMutableList()
        val idx = list.indexOfFirst { it.key == item.key }
        return if (idx >= 0) {
            list.removeAt(idx)
            encodePinnedItems(list) to false
        } else {
            list.add(0, item)
            encodePinnedItems(list) to true
        }
    }

    fun movePinnedItem(currentJson: String, key: String, delta: Int): String {
        val list = parsePinnedItems(currentJson).toMutableList()
        val idx = list.indexOfFirst { it.key == key }
        if (idx < 0) return currentJson
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return currentJson
        val moved = list.removeAt(idx)
        list.add(target, moved)
        return encodePinnedItems(list)
    }

    fun renamePinnedItem(currentJson: String, key: String, newTitle: String): String {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return currentJson
        val list = parsePinnedItems(currentJson).map {
            if (it.key == key) it.copy(title = trimmed) else it
        }
        return encodePinnedItems(list)
    }

    fun parseSubtasksJson(json: String): List<TodoSubtask> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim()
                    if (title.isNotBlank()) {
                        add(
                            TodoSubtask(
                                id = o.optString("id").ifBlank { "${i}_${title.hashCode()}" },
                                title = title,
                                done = o.optBoolean("done", false)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeSubtasksJson(items: List<TodoSubtask>): String {
        val arr = JSONArray()
        items.filter { it.title.isNotBlank() }.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id.ifBlank { UUID.randomUUID().toString() })
                put("title", s.title.trim())
                put("done", s.done)
            })
        }
        return arr.toString()
    }

    fun parseSavedAiPrompts(json: String): List<SavedAiPrompt> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val prompt = o.optString("prompt").trim()
                    if (prompt.isNotBlank()) {
                        add(
                            SavedAiPrompt(
                                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                                title = o.optString("title").trim().ifBlank { prompt.take(36) },
                                prompt = prompt
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeSavedAiPrompts(items: List<SavedAiPrompt>): String {
        val arr = JSONArray()
        items.filter { it.prompt.isNotBlank() }.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id.ifBlank { UUID.randomUUID().toString() })
                put("title", item.title.trim().ifBlank { item.prompt.take(36) })
                put("prompt", item.prompt.trim())
            })
        }
        return arr.toString()
    }

    fun parseStringMap(json: String): Map<String, String> {
        return runCatching {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k).trim()
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            val trimmed = v.trim()
            if (k.isNotBlank() && trimmed.isNotBlank()) {
                obj.put(k, trimmed)
            }
        }
        return obj.toString()
    }

    fun normalizeOrderedKeys(saved: List<String>, defaults: List<String>): List<String> {
        val validDefaults = defaults.toSet()
        val result = saved.filter { it in validDefaults }.distinct().toMutableList()
        defaults.forEach { if (it !in result) result.add(it) }
        return result
    }

    fun moveKeyInOrder(current: List<String>, key: String, delta: Int): List<String> {
        val list = current.toMutableList()
        val idx = list.indexOf(key)
        if (idx < 0) return current
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return current
        val item = list.removeAt(idx)
        list.add(target, item)
        return list
    }

    fun moveStringIdWithSeed(currentOrder: List<String>, visibleIds: List<String>, targetId: String, delta: Int): List<String> {
        val merged = (currentOrder.filter { it in visibleIds } + visibleIds.filter { it !in currentOrder }).toMutableList()
        val idx = merged.indexOf(targetId)
        if (idx < 0) return merged
        val targetIdx = (idx + delta).coerceIn(0, merged.lastIndex)
        if (targetIdx == idx) return merged
        val moved = merged.removeAt(idx)
        merged.add(targetIdx, moved)
        return merged
    }
}
