package com.draxilmotion.liftarm.ui

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.draxilmotion.liftarm.data.*
import com.draxilmotion.liftarm.R
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.RequestOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.draxilmotion.liftarm.util.CollectionParser
import com.draxilmotion.liftarm.util.NetworkUtils
import kotlin.time.Duration.Companion.milliseconds

class RebrickableViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ProjectRepository
    private val prefs = application.getSharedPreferences("ai_prefs", android.content.Context.MODE_PRIVATE)
    private val AI_LIMIT = 3

    private val rawApiKey = com.draxilmotion.liftarm.BuildConfig.REBRICKABLE_API_KEY
    private val apiKey: String
        get() = if (rawApiKey.startsWith("key ")) rawApiKey else "key $rawApiKey"

    private fun isOnline(): Boolean {
        return NetworkUtils.isNetworkAvailable(getApplication())
    }

    suspend fun loadColorTable(): List<LegoColor>? {
        if (!isOnline()) return null
        return try { apiService.getColors(apiKey).results } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; null }
    }

    private val transfer by lazy { CollectionTransfer(apiService, { apiKey }, repository) }
    private var imageJob: Job? = null

    fun exportCollection(uri: Uri, context: android.content.Context, kind: ExportKind) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            withContext(Dispatchers.Main) {
                showExportStatusDialog = true
                exportStatusMessage = app.getString(R.string.collection_export_running)
            }
            val message = try {
                val output = transfer.buildExport(kind)
                context.contentResolver.openOutputStream(uri)?.use { it.write(output.toByteArray()) }
                app.getString(R.string.collection_export_done, getFileName(uri, context.contentResolver) ?: kind.fileName)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                app.getString(R.string.collection_export_failed, e.message ?: "")
            }
            withContext(Dispatchers.Main) { exportStatusMessage = message }
        }
    }

    private var currentSearchPage = 1
    private var searchJob: Job? = null

    private val apiService: RebrickableApiService by lazy {
        val httpClient = okhttp3.OkHttpClient.Builder()
            .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(45, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://rebrickable.com/")
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RebrickableApiService::class.java)
    }

    private val generativeModel by lazy {
        GenerativeModel(
            modelName = "gemini-3.1-flash-lite",
            apiKey = com.draxilmotion.liftarm.BuildConfig.GEMINI_API_KEY,
            requestOptions = RequestOptions(apiVersion = "v1")
        )
    }

    var searchResult by mutableStateOf<List<LegoSet>>(emptyList())
        private set

    var partsSearchResult by mutableStateOf<List<PartUsageSearch>>(emptyList())
        private set

    var isMoreAvailable by mutableStateOf(false)
        private set

    var searchMode by mutableStateOf("Sets")
        private set

    var themes by mutableStateOf<List<Theme>>(emptyList())
        private set

    var partCategories by mutableStateOf<List<Theme>>(emptyList())
        private set

    var legoColors by mutableStateOf<List<LegoColor>>(emptyList())
    var themeStats = MutableStateFlow<List<ThemeStat>>(emptyList())
        private set

    var aiIdeas by mutableStateOf<List<String>>(emptyList())
        private set

    var aiRawResponse by mutableStateOf<String?>(null)
        private set

    var isAiLoading by mutableStateOf(false)
        private set

    var isGeneratingMore by mutableStateOf(false)
        private set

    var isThemesLoading by mutableStateOf(false)
        private set

    var sortOrder by mutableStateOf("-num_parts")
        private set

    var yearFilter by mutableStateOf<String?>(null)
        private set

    var themeFilter by mutableStateOf<Int?>(null)
        private set

    var selectedSetParts by mutableStateOf<List<PartUsage>>(emptyList())
        private set

    var selectedSetImages by mutableStateOf<List<String>>(emptyList())
        private set

    var selectedSet by mutableStateOf<LegoSet?>(null)
        private set

    var selectedTheme by mutableStateOf<Theme?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var isNextPageLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var isDetailLoading by mutableStateOf(false)
        private set

    var showSearchFilters by mutableStateOf(false)

    var partColors by mutableStateOf<List<LegoColor>>(emptyList())
        private set

    var isPartColorsLoading by mutableStateOf(false)
        private set

    var detailErrorMessage by mutableStateOf<String?>(null)
        private set

    var collectionAllParts by mutableStateOf<List<PartUsage>>(emptyList())
        private set

    var isCollectionPartsLoading by mutableStateOf(false)
        private set

    var isSyncing by mutableStateOf(false)
    var syncStatusText by mutableStateOf("")
    var syncProgress by mutableIntStateOf(0)
    var syncTotal by mutableIntStateOf(0)
    var syncEta by mutableStateOf("")

    var showUnsupportedFileDialog by mutableStateOf(false)
    var unsupportedFileName by mutableStateOf("")
    var showExportStatusDialog by mutableStateOf(false)
    var exportStatusMessage by mutableStateOf("")
    var showExportOptionsDialog by mutableStateOf(false)
    var selectedExportKind by mutableStateOf(ExportKind.LIFTARM_CSV)
    var pendingImport by mutableStateOf<com.draxilmotion.liftarm.util.ParsedCollection?>(null)
    var importReport by mutableStateOf<ImportReport?>(null)
    var importError by mutableStateOf<String?>(null)
    var imagesLeft by mutableIntStateOf(0)

    private val _aiUsageCount = MutableStateFlow(0)
    val aiUsageCount: StateFlow<Int> = _aiUsageCount.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _cooldownSeconds = MutableStateFlow(0)
    val cooldownSeconds: StateFlow<Int> = _cooldownSeconds.asStateFlow()

    val ownedSets: StateFlow<List<LegoSet>>

    val ownedSetQuantities: StateFlow<Map<String, Int>>
    val totalPartsCount: StateFlow<Int>
    val uniqueLotsCount: StateFlow<Int>
    val totalSetsCount: StateFlow<Int>
    val topColors: StateFlow<List<ColorStat>>

    init {
        val dao = AppDatabase.getDatabase(application).projectDao()
        repository = ProjectRepository(dao)

        ownedSets = repository.allOwnedSets
            .flowOn(Dispatchers.IO)
            .map { list ->
                list.map {
                    LegoSet(it.setNum, it.name, it.year, it.themeId, it.numParts, it.setImgUrl)
                }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        ownedSetQuantities = repository.allOwnedSets
            .map { list -> list.associate { it.setNum to it.quantity.coerceAtLeast(1) } }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

        totalPartsCount = repository.totalPartsCount
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

        uniqueLotsCount = repository.uniqueLotsCount
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
        totalSetsCount = repository.totalSetsCount
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
        topColors = repository.topColors
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        fetchThemes()
        fetchColors()
        startPartImages()
        checkAndResetAiQuota()

        viewModelScope.launch {
            combine(repository.allOwnedSets, repository.allUserParts, snapshotFlow { themes }) { sets, parts, themesList ->
                val themeMap = themesList.associateBy { it.id }
                sets.groupBy { it.themeId }.map { (themeId, setList) ->
                    val themeName = themeMap[themeId]?.name ?: getApplication<Application>().getString(R.string.online_theme_fallback, themeId)
                    val setCount = setList.sumOf { it.quantity.coerceAtLeast(1) }
                    val partCount = setList.sumOf { it.numParts * it.quantity.coerceAtLeast(1) }
                    ThemeStat(themeName, setCount, partCount)
                }.sortedByDescending { it.setCount }
            }.flowOn(Dispatchers.Default)
             .collect { themeStats.value = it }
        }

        viewModelScope.launch {
            searchQuery
                .debounce(500)
                .collectLatest { query ->

                    searchSets(query)
                }
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun toggleSearchMode(mode: String) {
        searchMode = mode
        themeFilter = null
        yearFilter = null
        sortOrder = if (mode == "Sets") "-num_parts" else "name"
        searchSets(_searchQuery.value)
    }

    fun fetchThemes() {
        if (apiKey.isBlank()) return
        if (!isOnline()) {
            val app = getApplication<Application>()
            if (com.draxilmotion.liftarm.util.CatalogManager.info(app) == null) {
                errorMessage = app.getString(R.string.online_no_internet)
                return
            }
            viewModelScope.launch {
                val all = withContext(Dispatchers.IO) { com.draxilmotion.liftarm.util.CatalogManager.themes(app) }
                themes = all.map { theme ->
                    val parent = all.find { it.id == theme.parentId }
                    theme.copy(name = if (parent != null) "${parent.name} > ${theme.name}" else theme.name)
                }.sortedBy { it.name }
                partCategories = withContext(Dispatchers.IO) { com.draxilmotion.liftarm.util.CatalogManager.partCategories(app) }
            }
            return
        }
        viewModelScope.launch {
            isThemesLoading = true
            try {
                val themesResponse = withContext(Dispatchers.IO) { apiService.getThemes(apiKey) }
                themes = withContext(Dispatchers.Default) {
                    themesResponse.results.map { theme ->
                        val parent = themesResponse.results.find { it.id == theme.parentId }
                        theme.copy(name = if (parent != null) "${parent.name} > ${theme.name}" else theme.name)
                    }.sortedBy { it.name }
                }
                partCategories = withContext(Dispatchers.IO) {
                    apiService.getPartCategories(apiKey).results.sortedBy { it.name }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                errorMessage = getApplication<Application>().getString(R.string.online_err_categories)
            } finally {
                isThemesLoading = false
            }
        }
    }

    fun fetchColors() {
        if (apiKey.isBlank()) return
        if (!isOnline()) {
            val app = getApplication<Application>()
            viewModelScope.launch {
                val local = withContext(Dispatchers.IO) { com.draxilmotion.liftarm.util.CatalogManager.colors(app) }
                if (local.isNotEmpty()) legoColors = local
            }
            return
        }
        viewModelScope.launch {
            try {
                val response = withContext(Dispatchers.IO) { apiService.getColors(apiKey) }
                legoColors = withContext(Dispatchers.Default) {
                    response.results.sortedBy { it.name }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            }
        }
    }

    fun fetchPartColors(partNum: String) {
        if (apiKey.isBlank()) return
        if (!isOnline()) {
            detailErrorMessage = getApplication<Application>().getString(R.string.online_no_internet)
            return
        }

        partColors = emptyList()
        isPartColorsLoading = true

        viewModelScope.launch {
            if (partNum.startsWith("CUSTOM_")) {
                partColors = emptyList()
                isPartColorsLoading = false
                return@launch
            }
            try {
                val response = withContext(Dispatchers.IO) { apiService.getPartColors(apiKey, partNum) }

                if (legoColors.isEmpty()) {
                    fetchColors()
                }
                partColors = response.results.mapNotNull { pc ->
                    legoColors.find { it.id == pc.colorId }
                }.sortedBy { it.name }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                partColors = emptyList()
            } finally {
                isPartColorsLoading = false
            }
        }
    }

    fun searchSets(query: String, loadMore: Boolean = false) {
        if (apiKey.isBlank()) return
        if (!isOnline()) {
            if (com.draxilmotion.liftarm.util.CatalogManager.info(getApplication()) == null) {
                errorMessage = getApplication<Application>().getString(R.string.online_no_internet)
                return
            }
            searchOffline(query, loadMore)
            return
        }

        if (!loadMore) searchJob?.cancel()

        searchJob = viewModelScope.launch {
            if (loadMore) { isNextPageLoading = true; currentSearchPage++ }
            else { isLoading = true; errorMessage = null; currentSearchPage = 1 }

            try {
                if (searchMode == "Sets") {
                    val res = withContext(Dispatchers.IO) { apiService.searchSets(apiKey, query.ifBlank { null }, sortOrder, yearFilter?.toIntOrNull(), yearFilter?.toIntOrNull(), themeFilter, currentSearchPage) }
                    val rawResults = res.results

                    val sorted = when (sortOrder) {
                        "year" -> rawResults.sortedBy { it.year }
                        "-year" -> rawResults.sortedByDescending { it.year }
                        "num_parts" -> rawResults.sortedBy { it.numParts }
                        "-num_parts" -> rawResults.sortedByDescending { it.numParts }
                        "set_num" -> rawResults.sortedBy { it.setNum }
                        else -> rawResults
                    }.toList()

                    if (loadMore) {
                        searchResult = (searchResult + sorted).toList()
                    } else {
                        searchResult = sorted
                    }
                    isMoreAvailable = res.next != null
                } else {
                    val res = withContext(Dispatchers.IO) { apiService.searchParts(apiKey, query.ifBlank { null }, themeFilter, sortOrder, currentSearchPage) }
                    val results = res.results

                    val sortedResults = when (sortOrder) {
                        "name" -> results.sortedBy { it.name }
                        "-name" -> results.sortedByDescending { it.name }
                        "part_num" -> results.sortedBy { it.partNum.padStart(10, '0') }
                        "-year_from" -> results.sortedByDescending { it.yearFrom ?: 0 }
                        "year_from" -> results.sortedBy { it.yearFrom ?: 9999 }
                        else -> results
                    }.toList()

                    if (loadMore) {
                        partsSearchResult = (partsSearchResult + sortedResults).toList()
                    } else {
                        partsSearchResult = sortedResults
                    }
                    isMoreAvailable = res.next != null
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (!loadMore) errorMessage = getApplication<Application>().getString(R.string.online_err_search)
            } finally {
                isLoading = false; isNextPageLoading = false
            }
        }
    }

    private fun searchOffline(query: String, loadMore: Boolean) {
        if (!loadMore) searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (loadMore) { isNextPageLoading = true; currentSearchPage++ }
            else { isLoading = true; errorMessage = null; currentSearchPage = 1 }
            try {
                val app = getApplication<Application>()
                val catalog = com.draxilmotion.liftarm.util.CatalogManager
                if (searchMode == "Sets") {
                    val res = withContext(Dispatchers.IO) { catalog.searchSets(app, query, themeFilter, yearFilter?.toIntOrNull(), sortOrder, currentSearchPage) }
                    searchResult = if (loadMore) searchResult + res else res
                    isMoreAvailable = res.size == catalog.PAGE_SIZE
                } else {
                    val res = withContext(Dispatchers.IO) { catalog.searchParts(app, query, themeFilter, sortOrder, currentSearchPage) }
                    partsSearchResult = if (loadMore) partsSearchResult + res else res
                    isMoreAvailable = res.size == catalog.PAGE_SIZE
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (!loadMore) errorMessage = getApplication<Application>().getString(R.string.online_err_search)
            } finally {
                isLoading = false; isNextPageLoading = false
            }
        }
    }

    fun performSearch() {
        searchSets(_searchQuery.value)
    }

    fun loadMore() {
        if (isMoreAvailable && !isNextPageLoading) searchSets(_searchQuery.value, true)
    }

    fun updateFilters(newSortOrder: String, newYear: String?, newThemeId: Int?) {
        sortOrder = newSortOrder
        yearFilter = newYear
        themeFilter = newThemeId
        searchSets(_searchQuery.value)
    }

    fun selectSet(legoSet: LegoSet) {
        selectedSet = legoSet
        selectedSetParts = emptyList()
        selectedSetImages = emptyList()
        selectedTheme = null

        if (!isOnline()) {
            viewModelScope.launch {
                isDetailLoading = true
                detailErrorMessage = null
                val app = getApplication<Application>()
                val parts = withContext(Dispatchers.IO) { com.draxilmotion.liftarm.util.CatalogManager.setParts(app, legoSet.setNum) }
                if (parts != null) {
                    selectedSetParts = parts
                    selectedTheme = withContext(Dispatchers.IO) { com.draxilmotion.liftarm.util.CatalogManager.theme(app, legoSet.themeId) }
                } else {
                    detailErrorMessage = app.getString(R.string.catalog_set_needs_internet)
                }
                isDetailLoading = false
            }
            return
        }

        viewModelScope.launch {
            isDetailLoading = true
            detailErrorMessage = null
            try {
                val partsResponse = withContext(Dispatchers.IO) { apiService.getSetParts(apiKey, legoSet.setNum) }
                if (partsResponse.isSuccessful) {
                    selectedSetParts = partsResponse.body()?.results ?: emptyList()
                } else {
                    detailErrorMessage = getApplication<Application>().getString(R.string.online_err_parts, partsResponse.message())
                }

                try {
                    selectedSetImages = withContext(Dispatchers.IO) { apiService.getSetImages(apiKey, legoSet.setNum).results.map { it.imageUrl } }
                    selectedTheme = withContext(Dispatchers.IO) { apiService.getTheme(apiKey, legoSet.themeId) }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                detailErrorMessage = getApplication<Application>().getString(R.string.online_err_load, e.localizedMessage.orEmpty())
            } finally {
                isDetailLoading = false
            }
        }
    }

    fun clearSelection() {
        selectedSet = null
        detailErrorMessage = null
    }

    fun clearAiIdeas() {
        aiIdeas = emptyList()
        aiRawResponse = null
    }

    private fun checkAndResetAiQuota() {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val lastUsed = prefs.getString("ai_last_used_date", "")
        if (today != lastUsed) {
            prefs.edit().putString("ai_last_used_date", today).putInt("ai_usage_count", 0).apply()
            _aiUsageCount.value = 0
        } else {
            _aiUsageCount.value = prefs.getInt("ai_usage_count", 0)
        }
    }

    private fun incrementAiUsage() {
        val newCount = _aiUsageCount.value + 1
        prefs.edit().putInt("ai_usage_count", newCount).apply()
        _aiUsageCount.value = newCount
    }

    fun setOwnedSetQuantity(setNum: String, quantity: Int) {
        viewModelScope.launch { repository.updateOwnedSetQuantity(setNum, quantity.coerceAtLeast(1)) }
    }

    fun addSetToCollection(legoSet: LegoSet, copies: Int) {
        viewModelScope.launch {
            if (ownedSets.value.any { it.setNum == legoSet.setNum }) return@launch
            repository.insertOwnedSet(
                OwnedLegoSet(legoSet.setNum, legoSet.name, legoSet.year, legoSet.themeId, legoSet.numParts, legoSet.setImgUrl, quantity = copies.coerceAtLeast(1))
            )
            unpackSet(legoSet.setNum)
        }
    }

    fun toggleSetInCollection(legoSet: LegoSet) {
        viewModelScope.launch {
            val owned = OwnedLegoSet(legoSet.setNum, legoSet.name, legoSet.year, legoSet.themeId, legoSet.numParts, legoSet.setImgUrl)
            if (ownedSets.value.any { it.setNum == legoSet.setNum }) {
                repository.deleteOwnedSet(owned)
            } else {
                repository.insertOwnedSet(owned)
                unpackSet(legoSet.setNum)
            }
        }
    }

    private suspend fun fetchSetPartsWithoutSpares(setNum: String): List<PartUsage>? {
        if (!isOnline()) {
            return withContext(Dispatchers.IO) { com.draxilmotion.liftarm.util.CatalogManager.setParts(getApplication(), setNum) }?.filter { !it.isSpare }
        }
        return fetchSetPartsPages(setNum, withMinifigs = true)
            ?: fetchSetPartsPages(setNum, withMinifigs = false)
    }

    private suspend fun fetchSetPartsPages(setNum: String, withMinifigs: Boolean): List<PartUsage>? {
        return try {
            val all = mutableListOf<PartUsage>()
            var page = 1
            while (page <= 30) {
                var response = withContext(Dispatchers.IO) {
                    apiService.getSetParts(apiKey, setNum, page = page, incMinifigParts = if (withMinifigs) 1 else 0)
                }
                if (response.code() == 429) {
                    kotlinx.coroutines.delay(2000)
                    response = withContext(Dispatchers.IO) {
                        apiService.getSetParts(apiKey, setNum, page = page, incMinifigParts = if (withMinifigs) 1 else 0)
                    }
                }
                if (!response.isSuccessful) {
                    return null
                }
                val body = response.body()
                if (body == null) {
                    return null
                }
                all.addAll(body.results)
                if (body.next == null) break
                page++
                kotlinx.coroutines.delay(300)
            }

            val usable = all.filter { line ->
                val part = line.part as Part?
                val color = line.color as ColorInfo?
                part != null && color != null && (part.partNum as String?) != null && (part.name as String?) != null
            }
            val result = usable.filter { !it.isSpare }
            result
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            null
        }
    }

    fun unpackSet(setNum: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (repository.getSetPartCount(setNum) > 0) return@launch

                val setParts = (fetchSetPartsWithoutSpares(setNum) ?: emptyList()).map { item ->
                    SetPart(
                        setNum = setNum,
                        partNum = item.part.partNum,
                        colorId = item.color.id,
                        colorName = item.color.name,
                        quantity = item.quantity,
                        imageUrl = item.part.partImgUrl,
                        name = item.part.name
                    )
                }

                if (setParts.isNotEmpty()) {
                    repository.insertSetParts(setParts)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun calculateAllParts(userParts: List<UserPart>) {
        if (isCollectionPartsLoading) return
        viewModelScope.launch {
            isCollectionPartsLoading = true
            try {
                val aggregatedMap = mutableMapOf<String, PartUsage>()

                userParts.forEach { userPart ->
                    val key = "${userPart.partNum}_${userPart.colorId}"
                    val existing = aggregatedMap[key]
                    if (existing != null) {
                        aggregatedMap[key] = existing.copy(
                            quantity = existing.quantity + userPart.quantity,

                            isColorError = existing.isColorError && userPart.isColorError
                        )
                    } else {
                        aggregatedMap[key] = PartUsage(
                            part = Part(userPart.partNum, userPart.name, userPart.imageUrl),
                            color = ColorInfo(userPart.colorId.toIntOrNull() ?: 0, userPart.colorName, userPart.colorRgb),
                            quantity = userPart.quantity,
                            elementId = userPart.elementId,
                            isColorError = userPart.isColorError
                        )
                    }
                }

                val copies = repository.allOwnedSets.first().associate { it.setNum to it.quantity.coerceAtLeast(1) }
                ownedSets.value.forEach { ownedSet ->
                    try {
                        val setParts = fetchSetPartsWithoutSpares(ownedSet.setNum)
                        val times = copies[ownedSet.setNum] ?: 1
                        if (setParts != null) {
                            setParts.forEach { setPart ->
                                val key = "${setPart.part.partNum}_${setPart.color.id}"
                                val existing = aggregatedMap[key]
                                if (existing != null) {
                                    aggregatedMap[key] = existing.copy(quantity = existing.quantity + setPart.quantity * times)
                                } else {
                                    aggregatedMap[key] = setPart.copy(quantity = setPart.quantity * times)
                                }
                            }
                        }
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                    }
                }

                collectionAllParts = aggregatedMap.values.toList().sortedWith(compareBy({ it.part.name }, { it.color.name }))
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            } finally {
                isCollectionPartsLoading = false
            }
        }
    }

    fun getMocIdeas(extra: String = "", userParts: List<UserPart> = emptyList(), isAppend: Boolean = false) {
        if (!isOnline()) {
            aiRawResponse = getApplication<Application>().getString(R.string.online_no_internet)
            return
        }
        viewModelScope.launch {
            checkAndResetAiQuota()
            if (_aiUsageCount.value >= AI_LIMIT) {
                aiRawResponse = getApplication<Application>().getString(R.string.ai_err_limit)
                return@launch
            }
            if (ownedSets.value.isEmpty() && userParts.isEmpty()) {
                aiRawResponse = getApplication<Application>().getString(R.string.ai_err_empty)
                return@launch
            }

            if (isAppend) isGeneratingMore = true else isAiLoading = true
            aiRawResponse = null
            if (!isAppend) aiIdeas = emptyList()

            try {
                val sets = ownedSets.value.joinToString(", ") { "${it.name} (${it.setNum})" }
                val totalSetPieces = ownedSets.value.sumOf { it.numParts * (ownedSetQuantities.value[it.setNum] ?: 1) }
                val totalStandalonePieces = userParts.sumOf { it.quantity }
                val grandTotalPieces = totalSetPieces + totalStandalonePieces

                val inventoryDetail = withContext(Dispatchers.Default) {
                    if (collectionAllParts.isNotEmpty()) {
                        "INVENTORY ([PartID]:[Color]:[Qty]): " + collectionAllParts.take(20000).joinToString(", ") {
                            "${it.part.partNum}:${it.color.name}:${it.quantity}"
                        }
                    } else {
                        val standalone = userParts.take(20000).joinToString(", ") {
                            "${it.partNum}:${it.colorName}:${it.quantity}"
                        }
                        "SETS: $sets. PARTS: $standalone"
                    }
                }

                val prompt = """
                    SYSTEM RULES (STRICT ENFORCEMENT):
                    1. ABSOLUTE INVENTORY LIMIT: You are strictly limited to the EXACT parts provided in the user's list. You must ONLY generate build ideas that can be built using the user's provided inventory.
                    2. NO FICTIONAL PARTS: You are strictly forbidden from inventing fictional elements or parts outside the user's list.
                    3. MINIMAL DEFICIT RULE: If an excellent build requires minor missing parts, you must explicitly limit this to a maximum 10% part deficit. If you do this, you MUST list the exact missing parts clearly and warn the user.
                    4. STRICT MATH & QUANTITIES: Pay close attention to the 'Quantity' of each part. If the inventory lists "Quantity: 2" for a specific brick, you may use up to 2 of THAT EXACT brick (same ID, same color).
                    5. NO ASSUMPTIONS: Do not suggest common connection pieces (like Technic pins, axles, or plates) UNLESS they are explicitly written in the provided inventory list.

                    USER DATA (LOCALIZED DIGITAL INVENTORY):
                    $inventoryDetail
                    TOTAL PIECES AVAILABLE IN ENTIRE COLLECTION: $grandTotalPieces.

                    Your task is to act as a LEGO Master Builder and suggest highly detailed and creative MOC (My Own Creation) ideas.

                    STRICT CONSTRAINT 1: You MUST generate EXACTLY ONE (1) MOC idea per request.
                    STRICT CONSTRAINT 2: The generated "Piece Count" for each MOC MUST BE LESS THAN OR EQUAL TO $grandTotalPieces.

                    For each idea, you MUST provide a response formatted in clean Markdown:
                    1. Use '#' for a catchy title.
                    2. Use '## Description' for a long, evocative description of the model.
                    3. Use '## Key Parts' and bullet points for a list of key LEGO parts/elements needed.
                    4. Use '## Missing Parts (Max 10% Deficit)' - List any parts used that are NOT in the inventory (must be < 10% total). If 100% can be built, write "None".
                    5. Use '## Piece Count' for an estimated total piece count (REMEMBER: <= $grandTotalPieces).
                    6. Use '## Build Strategy' for a brief conceptual build strategy.
                    7. IMPORTANT: Include exactly one visual reference image: ![Alt Text](https://image.pollinations.ai/prompt/[URL_ENCODED_PROMPT])

                    Important: DO NOT include any intro or outro text.
                    $extra
                """.trimIndent()

                val res = generativeModel.generateContent(prompt).text ?: ""
                aiRawResponse = res
                aiIdeas = (aiIdeas + res.split("|||").map { it.trim().replace("**", "") }.filter { it.isNotBlank() }).toList()
                incrementAiUsage()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                aiRawResponse = getApplication<Application>().getString(R.string.ai_err_failed, e.localizedMessage.orEmpty())
            } finally {
                isAiLoading = false
                isGeneratingMore = false
                startCooldown()
            }
        }
    }

    suspend fun syncImportedSets() {
        withContext(Dispatchers.IO) {
            val setsToSync = repository.allOwnedSets.first().filter { it.numParts == 0 || it.setImgUrl.isNullOrBlank() }
            syncTotal = setsToSync.size
            if (syncTotal == 0) return@withContext

            isSyncing = true
            syncProgress = 0
            setsToSync.forEachIndexed { index, set ->
                syncProgress = index + 1
                syncStatusText = getApplication<Application>().getString(R.string.sync_status, set.setNum)
                val remaining = syncTotal - syncProgress
                val totalRemainingSeconds = (remaining * 1.5).toInt()
                val minutes = totalRemainingSeconds / 60
                val seconds = totalRemainingSeconds % 60
                syncEta = String.format(java.util.Locale.getDefault(), "%02d:%02d", minutes, seconds)

                try {
                    val details = withContext(Dispatchers.IO) { apiService.getSet(apiKey, set.setNum) }
                    val updatedSet = set.copy(
                        name = details.name,
                        year = details.year,
                        themeId = details.themeId,
                        numParts = details.numParts,
                        setImgUrl = details.setImgUrl
                    )
                    repository.insertOwnedSet(updatedSet)
                    unpackSet(set.setNum)
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                }
                delay(1000.milliseconds)
            }
        }
    }

    fun startPartImages() {
        if (imageJob?.isActive == true || !isOnline()) return
        imageJob = viewModelScope.launch(Dispatchers.IO) {
            imagesLeft = transfer.pendingImages()
            while (imagesLeft > 0 && isOnline()) {
                if (!transfer.nextPartImage()) break
                imagesLeft = transfer.pendingImages()
                delay(600.milliseconds)
            }
            imagesLeft = 0
        }
    }

    private fun startCooldown() {
        viewModelScope.launch {
            _cooldownSeconds.value = 15
            while (_cooldownSeconds.value > 0) {
                delay(1000.milliseconds)
                _cooldownSeconds.value -= 1
            }
        }
    }

    fun importFile(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch(Dispatchers.IO) {
            val fileName = getFileName(uri, contentResolver) ?: ""
            val parsed = try {
                contentResolver.openInputStream(uri)?.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        if (out.size() > 64 * 1024 * 1024) throw IllegalArgumentException("File too large")
                    }
                    out.toByteArray()
                }?.let { CollectionParser.parse(it) }
            } catch (e: Exception) {
                null
            } catch (e: OutOfMemoryError) {
                null
            }
            withContext(Dispatchers.Main) {
                if (parsed == null) {
                    unsupportedFileName = fileName
                    showUnsupportedFileDialog = true
                } else pendingImport = parsed
            }
        }
    }

    fun importText(text: String): Boolean {
        val parsed = CollectionParser.parseText(text) ?: return false
        pendingImport = parsed
        return true
    }

    fun confirmImport(replace: Boolean) {
        val parsed = pendingImport ?: return
        pendingImport = null
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            withContext(Dispatchers.Main) {
                isSyncing = true
                syncProgress = 0
                syncTotal = 0
                syncEta = ""
                syncStatusText = app.getString(R.string.collection_import_colours)
            }
            try {
                if (!isOnline()) throw IllegalStateException(app.getString(R.string.collection_import_offline))
                val started = System.currentTimeMillis()
                val report = transfer.importItems(parsed.items, replace) { done, total, label ->
                    withContext(Dispatchers.Main) {
                        syncProgress = done
                        syncTotal = total
                        syncStatusText = if (label.isBlank()) "" else app.getString(R.string.collection_import_checking, label)
                        if (done > 0 && total > done) {
                            val left = ((System.currentTimeMillis() - started) / done * (total - done) / 1000).toInt()
                            syncEta = String.format(java.util.Locale.ROOT, "%02d:%02d", left / 60, left % 60)
                        } else syncEta = ""
                    }
                }
                withContext(Dispatchers.Main) { syncStatusText = app.getString(R.string.collection_import_sets) }
                syncImportedSets()
                withContext(Dispatchers.Main) { importReport = report }
                startPartImages()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                withContext(Dispatchers.Main) { importError = e.message ?: "" }
            } finally {
                withContext(Dispatchers.Main) { isSyncing = false }
            }
        }
    }

    private fun getFileName(uri: Uri, contentResolver: ContentResolver): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (index != -1) result = it.getString(index)
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) result = result?.substring(cut + 1)
        }
        return result
    }
}
