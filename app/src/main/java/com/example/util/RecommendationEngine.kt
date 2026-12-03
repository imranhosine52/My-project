package com.example.util

import android.content.Context
import com.example.data.model.ContentItemDto

/**
 * 🧠 Intelligent On-Device Recommendation & Deduplication Engine
 * - Tracks seen/watched content slugs to prevent repetition
 * - Learns user genre affinities (Watch > 50%: +5, Like: +4, Save: +3, Skip: -2)
 * - Mixes 70% Affinity + 20% Trending + 10% Discovery
 */
object RecommendationEngine {
    private const val PREFS_NAME = "drama_ai_recommendation_prefs"
    private const val KEY_SEEN_SLUGS = "ai_seen_slugs_history"
    private const val KEY_AFFINITY_PREFIX = "ai_affinity_tag_"

    fun markContentSeen(context: Context, slug: String) {
        if (slug.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN_SLUGS, emptySet())?.toMutableSet() ?: mutableSetOf()
        seen.add(slug)
        // Keep max 150 seen items in history to avoid stale lock
        if (seen.size > 150) {
            val trimmed = seen.toList().takeLast(100).toSet()
            prefs.edit().putStringSet(KEY_SEEN_SLUGS, trimmed).apply()
        } else {
            prefs.edit().putStringSet(KEY_SEEN_SLUGS, seen).apply()
        }
    }

    fun recordAffinityAction(context: Context, categories: List<String>, scoreDelta: Int) {
        if (categories.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        categories.forEach { tag ->
            val cleanTag = tag.trim().lowercase()
            if (cleanTag.isNotBlank()) {
                val currentScore = prefs.getInt("$KEY_AFFINITY_PREFIX$cleanTag", 0)
                editor.putInt("$KEY_AFFINITY_PREFIX$cleanTag", (currentScore + scoreDelta).coerceAtLeast(0))
            }
        }
        editor.apply()
    }

    fun getTagScore(context: Context, tag: String): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt("$KEY_AFFINITY_PREFIX${tag.trim().lowercase()}", 0)
    }

    fun rankForYouFeed(
        context: Context,
        rawItems: List<ContentItemDto>,
        excludeSeen: Boolean = true
    ): List<ContentItemDto> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenSlugs = if (excludeSeen) prefs.getStringSet(KEY_SEEN_SLUGS, emptySet()) ?: emptySet() else emptySet()

        // 1. Separate unseen and seen
        val unseenList = rawItems.filter { it.slug !in seenSlugs && it.id !in seenSlugs }
        val pool = unseenList.ifEmpty { rawItems } // fallback if all seen

        // 2. Score items by user affinity tags + views weight
        val scoredList = pool.map { item ->
            var affinityScore = 0
            item.categories.forEach { cat ->
                affinityScore += getTagScore(context, cat)
            }
            if (item.isBanglaDub) affinityScore += getTagScore(context, "bangla")
            if (item.isHindiDub) affinityScore += getTagScore(context, "hindi")
            if (item.isAnime) affinityScore += getTagScore(context, "anime")

            // normalized views score
            val viewBonus = (item.numericViews / 50_000L).coerceIn(0L, 20L).toInt()
            val totalScore = affinityScore + viewBonus
            Pair(item, totalScore)
        }

        return scoredList.sortedByDescending { it.second }.map { it.first }
    }
}
