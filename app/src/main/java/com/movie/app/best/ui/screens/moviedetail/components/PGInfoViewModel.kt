package com.movie.app.best.ui.screens.moviedetail.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.app.best.data.model.CertificateEntry
import com.movie.app.best.data.model.ParentsGuideCategory
import com.movie.app.best.data.remote.ImdxApiService
import com.movie.app.best.data.translate.SerpTranslator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PGInfoViewModel @Inject constructor(
    private val imdxApi: ImdxApiService,
    private val translator: SerpTranslator
) : ViewModel() {

    data class TranslateState(
        val isLoading: Boolean = false,
        val text: String? = null,
        val error: Boolean = false
    )

    data class State(
        val isLoading: Boolean = false,
        val error: String? = null,
        val categories: List<ParentsGuideCategory> = emptyList(),
        val rating: String? = null,
        val ratingCountry: String? = null,
        /** original -> translation state. Every string is mapped once translated. */
        val translations: Map<String, TranslateState> = emptyMap(),
        /** which original strings are currently shown as translated. */
        val revealed: Set<String> = emptySet(),
        /** full-guide "translate all" in progress. */
        val translatingAll: Boolean = false,
        /** every review string of this title, used for the single batched call. */
        val allReviews: List<String> = emptyList()
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var currentId: String? = null

    fun open(imdbId: String) {
        if (imdbId.isBlank()) {
            _state.value = State(error = "No title id")
            return
        }
        if (imdbId == currentId) {
            val s = _state.value
            if (s.isLoading || s.error == null) return
        }
        load(imdbId)
    }

    fun retry() {
        currentId?.let { load(it) }
    }

    fun release() {
        translator.release()
    }

    /**
     * Translates a single snippet, but runs the WHOLE guide through AI in one
     * call and maps every string; only [text] is revealed. Later taps hit the
     * cache/mapping and never call the API again.
     */
    fun translate(text: String) {
        if (text.isBlank()) return
        val s = _state.value
        if (s.translations[text]?.isLoading == true || s.translations[text]?.text != null) return
        val id = currentId ?: return
        if (s.allReviews.isEmpty()) return

        setTranslation(text, TranslateState(isLoading = true))
        viewModelScope.launch {
            val map = translator.translateAll(id, s.allReviews)
            if (map == null) {
                setTranslation(text, TranslateState(error = true))
            } else {
                applyMap(map, reveal = setOf(text))
            }
        }
    }

    /** Translates the entire guide in one batched call and reveals everything. */
    fun translateAll() {
        val id = currentId ?: return
        val all = _state.value.allReviews
        if (all.isEmpty() || _state.value.translatingAll) return
        _state.update { it.copy(translatingAll = true) }
        viewModelScope.launch {
            val map = translator.translateAll(id, all)
            if (map != null) applyMap(map, reveal = all.toSet())
            _state.update { it.copy(translatingAll = false) }
        }
    }

    private fun applyMap(map: Map<String, String>, reveal: Set<String>) {
        _state.update { st ->
            val merged = st.translations.toMutableMap()
            map.forEach { (k, v) -> if (v.isNotBlank()) merged[k] = TranslateState(text = v) }
            st.copy(translations = merged, revealed = st.revealed + reveal)
        }
    }

    private fun setTranslation(key: String, value: TranslateState) {
        _state.update { it.copy(translations = it.translations + (key to value)) }
    }

    private fun load(imdbId: String) {
        currentId = imdbId
        _state.value = State(isLoading = true)
        viewModelScope.launch {
            val guideDeferred = async {
                runCatching { imdxApi.getParentsGuide(imdbId) }.getOrNull()
            }
            val certDeferred = async {
                runCatching { imdxApi.getCertificates(imdbId) }.getOrNull()
            }
            val guide = guideDeferred.await()
            val certs = certDeferred.await()

            val pick = pickRating(certs?.certificates.orEmpty())
            val categories = guide?.parentsGuide
                .orEmpty()
                .filter { it.reviews.isNotEmpty() || it.severityBreakdowns.isNotEmpty() }
            val allReviews = categories.flatMap { it.reviews }.map { it.text }.filter { it.isNotBlank() }

            if (guide == null) {
                _state.value = State(
                    isLoading = false,
                    error = "Couldn't load parents guide",
                    rating = pick?.rating,
                    ratingCountry = pick?.country
                )
            } else {
                _state.value = State(
                    isLoading = false,
                    categories = categories,
                    rating = pick?.rating,
                    ratingCountry = pick?.country,
                    allReviews = allReviews
                )
            }
        }
    }

    private data class RatingPick(val rating: String, val country: String)

    /**
     * India first, then UK (BBFC — closest to India's CBFC style). If neither
     * exists the badge stays empty. Within a country, prefer the theatrical
     * ("cinema rating"), then "original rating", then the earliest year.
     */
    private fun pickRating(entries: List<CertificateEntry>): RatingPick? {
        fun pickFor(code: String): RatingPick? {
            val list = entries.filter { it.country?.code == code && it.rating.isNotBlank() }
            if (list.isEmpty()) return null
            val chosen =
                list.firstOrNull { it.attributes?.contains("cinema rating") == true }
                    ?: list.firstOrNull { it.attributes?.contains("original rating") == true }
                    ?: list.minByOrNull { entry ->
                        entry.attributes?.firstNotNullOfOrNull { it.toIntOrNull() } ?: Int.MAX_VALUE
                    }
                    ?: list.first()
            return RatingPick(pretty(chosen.rating), code)
        }
        return pickFor("IN") ?: pickFor("GB")
    }

    private fun pretty(rating: String): String = when (rating.uppercase()) {
        "UA" -> "U/A"
        else -> rating
    }
}
