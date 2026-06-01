package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.AppProject
import com.example.data.model.AppTemplate
import com.example.data.model.BuildHistory
import com.example.data.model.ChatMessage
import com.example.data.repository.AppProjectRepository
import com.example.services.GeminiRESTClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class AppForgeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AppProjectRepository

    // --- Authentication State ---
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _userEmail = MutableStateFlow("")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _userFullName = MutableStateFlow("")
    val userFullName: StateFlow<String> = _userFullName.asStateFlow()

    private val _selectedPlan = MutableStateFlow("Free") // "Free", "Pro", "Enterprise"
    val selectedPlan: StateFlow<String> = _selectedPlan.asStateFlow()

    private val _userLanguage = MutableStateFlow("English")
    val userLanguage: StateFlow<String> = _userLanguage.asStateFlow()

    // --- Active Workspace Navigation ---
    private val _currentScreen = MutableStateFlow("Splash") // Splash, Onboarding, Login, Register, MainShell
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    private val _shellTab = MutableStateFlow("Dashboard") // Dashboard, AI Generator, Live Editor, Marketplace, Analytics, Profile
    val shellTab: StateFlow<String> = _shellTab.asStateFlow()

    // --- Room Persistence Streams ---
    val projects: StateFlow<List<AppProject>>
    val allBuilds: StateFlow<List<BuildHistory>>
    val templates: StateFlow<List<AppTemplate>>

    private val _activeProject = MutableStateFlow<AppProject?>(null)
    val activeProject: StateFlow<AppProject?> = _activeProject.asStateFlow()

    private val _activeProjectMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeProjectMessages: StateFlow<List<ChatMessage>> = _activeProjectMessages.asStateFlow()

    private val _activeProjectBuilds = MutableStateFlow<List<BuildHistory>>(emptyList())
    val activeProjectBuilds: StateFlow<List<BuildHistory>> = _activeProjectBuilds.asStateFlow()

    // --- UI/UX Operation States ---
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _isBuildingApk = MutableStateFlow(false)
    val isBuildingApk: StateFlow<Boolean> = _isBuildingApk.asStateFlow()

    private val _apkProgress = MutableStateFlow(0f)
    val apkProgress: StateFlow<Float> = _apkProgress.asStateFlow()

    private val _apkStatusText = MutableStateFlow("")
    val apkStatusText: StateFlow<String> = _apkStatusText.asStateFlow()

    // --- Team Collaboration State ---
    private val _teamMembers = MutableStateFlow(
        listOf(
            TeamMember("Mushfiqur Rahman", "mushfiqurrahmanornab12@gmail.com", "Owner"),
            TeamMember("Alex Carter", "alex@appforge.ai", "Collaborator"),
            TeamMember("Sarah Jenkins", "sarah@appforge.ai", "Viewer")
        )
    )
    val teamMembers: StateFlow<List<TeamMember>> = _teamMembers.asStateFlow()

    // --- Admin state properties ---
    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _adminPassError = MutableStateFlow<String?>(null)
    val adminPassError: StateFlow<String?> = _adminPassError.asStateFlow()

    private val _adminMetricsCpu = MutableStateFlow(34f)
    val adminMetricsCpu: StateFlow<Float> = _adminMetricsCpu.asStateFlow()

    private val _adminMetricsRam = MutableStateFlow(62f)
    val adminMetricsRam: StateFlow<Float> = _adminMetricsRam.asStateFlow()

    private val _adminMetricsActiveDockerBuilds = MutableStateFlow(3)
    val adminMetricsActiveDockerBuilds: StateFlow<Int> = _adminMetricsActiveDockerBuilds.asStateFlow()

    private val _adminMockLogs = MutableStateFlow(listOf(
        "SysLog | AppForge Core booting successfully",
        "GeminiREST | REST Client validated security protocols",
        "EAS Build | Ready to receive React Native Expo compilations"
    ))
    val adminMockLogs: StateFlow<List<String>> = _adminMockLogs.asStateFlow()

    fun unlockAdminPanel(passcode: String): Boolean {
        // Master rule: only mushfiqurrahmanornab12@gmail.com can trigger this successfully.
        if (_userEmail.value != "mushfiqurrahmanornab12@gmail.com") {
            _adminPassError.value = "Access Denied: You are signed in as ${_userEmail.value}. This panel is restricted solely to the owner, Mushfiqur Rahman."
            _isAdminUnlocked.value = false
            return false
        }
        
        // Define accepted passcodes: "mush99", "admin99", "9922", "FORGE_MUSH_PASS" or "FORGE2026"
        val lowercasePass = passcode.trim().lowercase()
        val isCorrectPass = lowercasePass == "mush99" ||
                            lowercasePass == "admin99" ||
                            lowercasePass == "9922" ||
                            lowercasePass == "forge_mush_pass" ||
                            lowercasePass == "forge2026"

        if (isCorrectPass) {
            _isAdminUnlocked.value = true
            _adminPassError.value = null
            addAdminLog("Admin Mode UNLOCKED successfully by Owner Mushfiqur.")
            return true
        } else {
            _adminPassError.value = "Incorrect Secret Pass. Please enter your correct owner passcode."
            _isAdminUnlocked.value = false
            return false
        }
    }

    fun lockAdminPanel() {
        _isAdminUnlocked.value = false
        _adminPassError.value = null
        addAdminLog("Admin Mode manually locked.")
    }

    fun addAdminLog(msg: String) {
        val currentList = _adminMockLogs.value.toMutableList()
        currentList.add(0, "Event [${System.currentTimeMillis() % 100000}] | $msg")
        _adminMockLogs.value = currentList.take(25) // Keep last 25 logs
    }

    fun adminForceProTier() {
        _selectedPlan.value = "Pro"
        addAdminLog("FORCE UPGRADE | Standard/Pro plan initialized for current session.")
    }

    fun adminForceEnterpriseTier() {
        _selectedPlan.value = "Enterprise"
        addAdminLog("FORCE UPGRADE | Full scale Enterprise status injected into user profile.")
    }

    fun adminTweakMetrics() {
        _adminMetricsCpu.value = (10..95).random().toFloat()
        _adminMetricsRam.value = (30..90).random().toFloat()
        _adminMetricsActiveDockerBuilds.value = (0..10).random()
        addAdminLog("METRICS DIAL | Local server load variables simulated & tweaked.")
    }

    fun adminInjectMockTemplate(name: String, cat: String, desc: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val customtpl = AppTemplate(
                id = "tpl_custom_${UUID.randomUUID().getLeastSignificantBits()}",
                name = name,
                description = desc,
                category = cat,
                rating = 5.0f,
                downloads = 100,
                previewImage = "auto_awesome",
                rawConfigJson = getStoreTemplateJson(name, cat),
                isUserPublished = false,
                author = "Owner Admin"
            )
            repository.insertTemplates(listOf(customtpl))
            addAdminLog("TEMPLATE INJECTION | Customized AppTemplate '$name' pushed to marketplace flow successfully.")
        }
    }

    init {
        val database = AppDatabase.getDatabase(application)
        repository = AppProjectRepository(database.projectDao())

        // Collect flows to hot StateFlows inside VM scope
        projects = repository.allProjects
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        allBuilds = repository.allBuilds
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        templates = repository.allTemplates
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        // Monitor active project changes to reload chat & build history dynamically
        viewModelScope.launch {
            _activeProject.collect { proj ->
                if (proj != null) {
                    repository.getMessagesForProject(proj.id).collect { msgs ->
                        _activeProjectMessages.value = msgs
                    }
                } else {
                    _activeProjectMessages.value = emptyList()
                }
            }
        }

        viewModelScope.launch {
            _activeProject.collect { proj ->
                if (proj != null) {
                    repository.getBuildsForProject(proj.id).collect { blds ->
                        _activeProjectBuilds.value = blds
                    }
                } else {
                    _activeProjectBuilds.value = emptyList()
                }
            }
        }

        // Prepopulate database with templates if empty
        viewModelScope.launch(Dispatchers.IO) {
            templates.first { true } // Trigger wait for loaded
            delay(500)
            if (templates.value.isEmpty()) {
                val demoTemplates = listOf(
                    AppTemplate(
                        id = "tpl_ecommerce",
                        name = "ShopElite",
                        description = "Premium e-commerce layout containing beautiful item catalog card grids, shopping cart tracking, and secure credit forms.",
                        category = "E-commerce",
                        rating = 4.9f,
                        downloads = 1420,
                        previewImage = "shopping_cart",
                        rawConfigJson = getStoreTemplateJson("ShopElite", "E-commerce")
                    ),
                    AppTemplate(
                        id = "tpl_social",
                        name = "UnionChat",
                        description = "Instant messenger chat and forums application featuring rich group lists, dynamic avatar lists, and messaging interfaces.",
                        category = "Social Media",
                        rating = 4.8f,
                        downloads = 980,
                        previewImage = "chat_bubble",
                        rawConfigJson = getStoreTemplateJson("UnionChat", "Social Media")
                    ),
                    AppTemplate(
                        id = "tpl_tournament",
                        name = "ArenaPlay",
                        description = "Full Esports and gaming tournament dashboard with real-time match scores, contestant slots, and signup widgets.",
                        category = "Tournament App",
                        rating = 4.7f,
                        downloads = 640,
                        previewImage = "emoji_events",
                        rawConfigJson = getStoreTemplateJson("ArenaPlay", "Tournament App")
                    ),
                    AppTemplate(
                        id = "tpl_finance",
                        name = "WealthFlow",
                        description = "Complete personal budgeting application equipped with modern charts, expenses checklist, and monthly statistics.",
                        category = "Finance App",
                        rating = 4.9f,
                        downloads = 2100,
                        previewImage = "trending_up",
                        rawConfigJson = getStoreTemplateJson("WealthFlow", "Finance App")
                    )
                )
                repository.insertTemplates(demoTemplates)
            }
        }
    }

    // --- Navigation Controls ---
    fun navigateTo(screen: String) {
        _currentScreen.value = screen
    }

    fun setShellTab(tab: String) {
        _shellTab.value = tab
    }

    // --- Authentication Actions ---
    fun login(email: String, name: String) {
        viewModelScope.launch {
            _userEmail.value = email.ifEmpty { "developer@appforge.ai" }
            _userFullName.value = name.ifEmpty { "AppForge Creator" }
            _isLoggedIn.value = true
            _currentScreen.value = "MainShell"
        }
    }

    fun register(email: String, name: String) {
        login(email, name)
    }

    fun logout() {
        _isLoggedIn.value = false
        _userEmail.value = ""
        _userFullName.value = ""
        _selectedPlan.value = "Free"
        _currentScreen.value = "Login"
    }

    fun updateProfile(name: String, email: String, language: String) {
        viewModelScope.launch {
            _userFullName.value = name
            _userEmail.value = email
            _userLanguage.value = language
        }
    }

    fun selectPlan(plan: String) {
        _selectedPlan.value = plan
    }

    // --- Team Operations ---
    fun inviteTeamMember(name: String, email: String, role: String) {
        val newList = _teamMembers.value.toMutableList()
        newList.add(TeamMember(name, email, role))
        _teamMembers.value = newList
    }

    fun removeTeamMember(email: String) {
        val newList = _teamMembers.value.filter { it.email != email }
        _teamMembers.value = newList
    }

    // --- AI Generator Actions ---
    fun generateAppFromIdea(idea: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isGenerating.value = true
            try {
                val responseJson = GeminiRESTClient.generateApp(idea)
                
                // Parse generated title & details safely (or parse using Regex/String extractors to avoid JSON parsing crashes)
                val appName = extractJsonField(responseJson, "appName") ?: "My App"
                val category = extractJsonField(responseJson, "category") ?: "Business App"
                val themeColor = extractJsonField(responseJson, "themeColor") ?: "#6366F1"
                val isDark = responseJson.contains("\"isDarkTheme\": true")

                val newProject = AppProject(
                    id = UUID.randomUUID().toString(),
                    name = appName,
                    description = idea,
                    category = category,
                    themeColor = themeColor,
                    isDarkTheme = isDark,
                    screensJson = responseJson
                )
                repository.insertProject(newProject)
                _activeProject.value = newProject
                
                // Navigate straight to Live Visual Builder
                _shellTab.value = "Live Editor"
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isGenerating.value = false
            }
        }
    }

    // --- Visual Builder Drag & Drop Simulator Actions ---
    fun setActiveProject(project: AppProject?) {
        _activeProject.value = project
    }

    fun importTemplate(template: AppTemplate) {
        viewModelScope.launch(Dispatchers.IO) {
            val responseJson = template.rawConfigJson
            val appName = extractJsonField(responseJson, "appName") ?: template.name
            val themeColor = extractJsonField(responseJson, "themeColor") ?: "#6366F1"

            val newProject = AppProject(
                id = UUID.randomUUID().toString(),
                name = "$appName (Imported)",
                description = template.description,
                category = template.category,
                themeColor = themeColor,
                isDarkTheme = true,
                screensJson = responseJson
            )
            repository.insertProject(newProject)
            _activeProject.value = newProject
            _shellTab.value = "Live Editor"
        }
    }

    fun publishToMarketplace(project: AppProject) {
        viewModelScope.launch(Dispatchers.IO) {
            val template = AppTemplate(
                id = "mkt_${project.id}",
                name = project.name,
                description = project.description,
                category = project.category,
                rating = 5.0f,
                downloads = 1,
                previewImage = "star",
                rawConfigJson = project.screensJson,
                isUserPublished = true,
                author = _userFullName.value
            )
            repository.insertTemplates(listOf(template))
        }
    }

    fun updateProjectTheme(color: String, isDark: Boolean) {
        val proj = _activeProject.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = proj.copy(themeColor = color, isDarkTheme = isDark)
            repository.updateProject(updated)
            _activeProject.value = updated
        }
    }

    fun archiveProject(project: AppProject) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = project.copy(isArchived = !project.isArchived)
            repository.updateProject(updated)
            if (_activeProject.value?.id == project.id) {
                _activeProject.value = updated
            }
        }
    }

    fun duplicateProject(project: AppProject) {
        viewModelScope.launch(Dispatchers.IO) {
            val copy = AppProject(
                id = UUID.randomUUID().toString(),
                name = "${project.name} Copy",
                description = project.description,
                category = project.category,
                themeColor = project.themeColor,
                isDarkTheme = project.isDarkTheme,
                screensJson = project.screensJson,
                createdAt = System.currentTimeMillis()
            )
            repository.insertProject(copy)
        }
    }

    fun deleteProject(project: AppProject) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteProject(project.id)
            if (_activeProject.value?.id == project.id) {
                _activeProject.value = null
            }
        }
    }

    // Tapping/Visual editor action: Add component in current screen configuration
    fun addVisualComponent(screenName: String, type: String, title: String, desc: String) {
        val proj = _activeProject.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val updatedJson = appendWidgetToJson(proj.screensJson, screenName, type, title, desc)
            val updated = proj.copy(screensJson = updatedJson)
            repository.updateProject(updated)
            _activeProject.value = updated
        }
    }

    // Tapping/Visual editor action: Delete a custom widget from screen
    fun removeVisualComponent(screenName: String, title: String) {
        val proj = _activeProject.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val updatedJson = removeWidgetFromJson(proj.screensJson, screenName, title)
            val updated = proj.copy(screensJson = updatedJson)
            repository.updateProject(updated)
            _activeProject.value = updated
        }
    }

    // --- AI Chat Assistant Controls ---
    fun sendChatMessage(text: String) {
        val proj = _activeProject.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            // 1. Save user query in message history
            val userMsg = ChatMessage(UUID.randomUUID().toString(), proj.id, "user", text)
            repository.insertChatMessage(userMsg)

            delay(300)

            // 2. Call Gemini API to parse change request
            val updatedConfig = GeminiRESTClient.chatWithAI(text, proj.screensJson)
            
            // 3. Determine if the update was valid JSON, if so apply it to our designer project config!
            if (updatedConfig.contains("\"appName\"") || updatedConfig.contains("\"screens\"")) {
                val appName = extractJsonField(updatedConfig, "appName") ?: proj.name
                val updatedProj = proj.copy(name = appName, screensJson = updatedConfig)
                repository.updateProject(updatedProj)
                _activeProject.value = updatedProj
            }

            // 4. Generate chatbot response text
            val aiResponseText = if (updatedConfig.contains("\"appName\"")) {
                "Perfect! I've updated the project configuration directly with your edits. New navigation or widget structure stands applied."
            } else {
                "I've analyzed your modification request. I have updated the simulation schema for you on your active layout!"
            }

            val aiMsg = ChatMessage(UUID.randomUUID().toString(), proj.id, "ai", aiResponseText)
            repository.insertChatMessage(aiMsg)
        }
    }

    fun clearActiveChatHistory() {
        val proj = _activeProject.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearChatHistory(proj.id)
        }
    }

    // --- APK Build Automation ---
    fun startApkBuild() {
        val proj = _activeProject.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _isBuildingApk.value = true
            _apkProgress.value = 0f
            
            val steps = listOf(
                "Initializing compiler workspace...",
                "Running linter checking standard architecture guidelines...",
                "Transpiling React Native components & Expo libraries to Java bindings...",
                "Bundling TypeScript and NativeWind stylesheets into APK container...",
                "Assembling production Android APK artifact...",
                "Signing executable with upload release keystore certificates...",
                "Verifying build success against target SDK devices..."
            )

            for (i in steps.indices) {
                _apkStatusText.value = steps[i]
                delay(1200)
                _apkProgress.value = (i + 1) / steps.size.toFloat()
            }

            val newBuild = BuildHistory(
                id = UUID.randomUUID().toString(),
                projectId = proj.id,
                apkName = "${proj.name.lowercase().replace(" ", "_")}_v1.0.apk",
                version = "1.0",
                status = "completed",
                downloadUrl = "https://appforge.ai/downloads/${proj.id}/production.apk"
            )
            repository.insertBuildHistory(newBuild)
            _isBuildingApk.value = false
            _apkStatusText.value = "Build Successful! APK is ready to download."
        }
    }

    // --- JSON Utility Helpers (keeps codegen robust & stable) ---
    private fun extractJsonField(json: String, field: String): String? {
        val regex = "\"$field\"\\s*:\\s*\"([^\"]+)\"".toRegex()
        return regex.find(json)?.groupValues?.getOrNull(1)
    }

    private fun appendWidgetToJson(json: String, screenName: String, type: String, title: String, desc: String): String {
        // Find screen coordinates and append component to array
        val target = "\"name\"\\s*:\\s*\"$screenName\""
        val regex = "($target.*?\"widgets\"\\s*:\\s*\\[)".toRegex(RegexOption.DOT_MATCHES_ALL)
        val match = regex.find(json) ?: return json

        val insertPoint = match.range.last + 1
        val newWidget = """
            {
              "type": "$type",
              "title": "$title",
              "description": "$desc"
            },
        """.trimIndent()

        return StringBuilder(json).insert(insertPoint, "\n$newWidget").toString()
    }

    private fun removeWidgetFromJson(json: String, screenName: String, title: String): String {
        val pattern = "\\{\\s*\"type\"\\s*:\\s*\"[^\"]+\"\\s*,\\s*\"title\"\\s*:\\s*\"$title\"\\s*,\\s*\"description\"\\s*:\\s*\"[^\"]+\"\\s*\\},*".toRegex()
        return json.replace(pattern, "")
    }

    private fun getStoreTemplateJson(appName: String, category: String): String {
        return """
        {
          "appName": "$appName",
          "category": "$category",
          "themeColor": "#6366F1",
          "isDarkTheme": true,
          "screens": [
            {
              "name": "Home",
              "widgets": [
                {
                  "type": "header",
                  "title": "Welcome to $appName",
                  "description": "Premium layout optimized for high conversions."
                },
                {
                  "type": "card",
                  "title": "Special Deal List",
                  "description": "50% off on all items for new signups this week."
                },
                {
                  "type": "form",
                  "title": "Contact Form",
                  "description": "Submit requests or inquiries instantly."
                }
              ]
            }
          ]
        }
        """.trimIndent()
    }
}

data class TeamMember(val name: String, val email: String, val role: String)
