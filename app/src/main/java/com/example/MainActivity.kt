package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppProject
import com.example.data.model.AppTemplate
import com.example.data.model.BuildHistory
import com.example.data.model.ChatMessage
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppForgeViewModel
import com.example.ui.viewmodel.TeamMember
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppForgePlatformApp()
                }
            }
        }
    }
}

@Composable
fun AppForgePlatformApp() {
    val viewModel: AppForgeViewModel = viewModel()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        when (currentScreen) {
            "Splash" -> SplashScreen(onTimeout = { viewModel.navigateTo("Onboarding") })
            "Onboarding" -> OnboardingScreen(onFinished = { viewModel.navigateTo("Login") })
            "Login" -> LoginScreen(
                onLoginSuccess = { email, name -> viewModel.login(email, name) },
                onNavigateToRegister = { viewModel.navigateTo("Register") }
            )
            "Register" -> RegisterScreen(
                onRegisterSuccess = { email, name -> viewModel.register(email, name) },
                onNavigateToLogin = { viewModel.navigateTo("Login") }
            )
            "MainShell" -> MainWorkspaceShell(viewModel = viewModel)
            else -> SplashScreen(onTimeout = {})
        }
    }
}

// ------------------------------------------
// 1. SPLASH SCREEN (Premium Anvil Visual Effect)
// ------------------------------------------
@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val currentOnTimeout by rememberUpdatedState(onTimeout)
    val infiniteTransition = rememberInfiniteTransition(label = "SplashGlow")
    
    val ringGlowProgress by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowScale"
    )

    LaunchedEffect(Unit) {
        delay(2200)
        currentOnTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF030303), Color(0xFF0C0720))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(160.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF6366F1).copy(alpha = 0.25f * ringGlowProgress), Color.Transparent),
                                radius = size.minDimension * ringGlowProgress
                            ),
                            radius = size.minDimension * 0.8f
                        )
                    }
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = "Anvil Logo",
                    tint = Color(0xFF818CF8),
                    modifier = Modifier.size(72.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "APPFORGE AI",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 4.sp
            )
            
            Text(
                text = "The No-Code Android AI Engine",
                fontSize = 14.sp,
                color = Color(0xFF9E9EAF),
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 60.dp)
        ) {
            CircularProgressIndicator(
                color = Color(0xFFEC4899),
                strokeWidth = 3.dp,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

// ------------------------------------------
// 2. ONBOARDING SCREEN
// ------------------------------------------
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val stepTitle = listOf(
        "Describe Your App Idea",
        "Simulate in Real-Time",
        "Generate a Safe APK"
    )
    val stepDesc = listOf(
        "Enter a natural language description. AppForge AI immediately provisions pages, UI elements, structure, and database schemas.",
        "Use the visual editor toolbar to edit, delete, or append widgets in our modern sandbox, seeing styling mockups update immediately.",
        "Run the robust build manager to compile React Native Expo packages directly. Track step progress and download your finished executable instantly."
    )
    val stepIcon = listOf(
        Icons.Default.Bolt,
        Icons.Default.PlayArrow,
        Icons.Default.GetApp
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF030303), Color(0xFF0F0E17))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onFinished) {
                    Text("SKIP", color = Color(0xFF9E9EAF), fontSize = 14.sp)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(180.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xFF161522))
                        .border(1.dp, Color(0xFF2E2D44), RoundedCornerShape(32.dp))
                ) {
                    Icon(
                        imageVector = stepIcon[step],
                        contentDescription = stepTitle[step],
                        tint = Color(0xFF6366F1),
                        modifier = Modifier.size(80.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(40.dp))
                
                Text(
                    text = stepTitle[step],
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("onboarding_title")
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = stepDesc[step],
                    fontSize = 15.sp,
                    color = Color(0xFF9E9EAF),
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 0..2) {
                        Box(
                            modifier = Modifier
                                .size(if (i == step) 16.dp else 8.dp, 8.dp)
                                .clip(CircleShape)
                                .background(if (i == step) Color(0xFFEC4899) else Color(0xFF2E2D44))
                        )
                    }
                }

                Button(
                    onClick = {
                        if (step < 2) {
                            step += 1
                        } else {
                            onFinished()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("onboarding_action_button")
                ) {
                    Text(
                        text = if (step == 2) "GET STARTED" else "NEXT",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// ------------------------------------------
// 3. LOGIN & REGISTER SCREENS
// ------------------------------------------
@Composable
fun LoginScreen(
    onLoginSuccess: (String, String) -> Unit,
    onNavigateToRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030303)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(300.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFEC4899).copy(alpha = 0.08f), Color.Transparent),
                            radius = size.minDimension
                        )
                    )
                }
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
                .border(1.dp, Color(0xFF212030), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF09080E)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Welcome to AppForge",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Sign in to compile apps dynamically",
                    fontSize = 13.sp,
                    color = Color(0xFF9E9EAF),
                    modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                )

                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Display Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF6366F1),
                        unfocusedBorderColor = Color(0xFF2A2A3B)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("username_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF6366F1),
                        unfocusedBorderColor = Color(0xFF2A2A3B)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF6366F1),
                        unfocusedBorderColor = Color(0xFF2A2A3B)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { onLoginSuccess(email, nickname) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_button")
                ) {
                    Text("SIGN IN", fontWeight = FontWeight.Bold, color = Color.White)
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = { onLoginSuccess("mushfiqurrahmanornab12@gmail.com", "Mushfiqur Rahman") },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = "Google Icon",
                        tint = Color(0xFFEC4899),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("Continue with Google")
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("First time here?", color = Color(0xFF9E9EAF), fontSize = 13.sp)
                    TextButton(onClick = onNavigateToRegister) {
                        Text("Create free account", color = Color(0xFFEC4899), fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onRegisterSuccess: (String, String) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030303)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
                .border(1.dp, Color(0xFF212030), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF09080E)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "AppForge AI Platform",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Create creative workspace in seconds",
                    fontSize = 13.sp,
                    color = Color(0xFF9E9EAF),
                    modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF6366F1),
                        unfocusedBorderColor = Color(0xFF2A2A3B)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF6366F1),
                        unfocusedBorderColor = Color(0xFF2A2A3B)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF6366F1),
                        unfocusedBorderColor = Color(0xFF2A2A3B)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { onRegisterSuccess(email, name) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("REGISTER", fontWeight = FontWeight.Bold, color = Color.White)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Already registered?", color = Color(0xFF9E9EAF), fontSize = 13.sp)
                    TextButton(onClick = onNavigateToLogin) {
                        Text("Login here", color = Color(0xFF6366F1), fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ------------------------------------------
// 4. MAIN WORKSPACE SHELL & NAVIGATION RAIL
// ------------------------------------------
@Composable
fun MainWorkspaceShell(viewModel: AppForgeViewModel) {
    val activeTab by viewModel.shellTab.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("workspace_scaffold"),
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF07070F),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .border(0.5.dp, Color(0xFF1E1E2F), RoundedCornerShape(0.dp))
                    .testTag("bottom_nav_bar")
            ) {
                val tabs = mutableListOf(
                    TabData("Dashboard", Icons.Default.Dashboard),
                    TabData("AI Generator", Icons.Default.AutoAwesome),
                    TabData("Live Editor", Icons.Default.DesignServices),
                    TabData("AI Chat", Icons.Default.ChatBubbleOutline),
                    TabData("Marketplace", Icons.Default.Storefront),
                    TabData("Analytics", Icons.Default.ShowChart),
                    TabData("Profile", Icons.Default.Person)
                )
                val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
                if (userEmail == "mushfiqurrahmanornab12@gmail.com") {
                    tabs.add(TabData("Admin", Icons.Default.Security))
                }

                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab.name,
                        onClick = { viewModel.setShellTab(tab.name) },
                        icon = { Icon(imageVector = tab.icon, contentDescription = tab.name) },
                        label = { Text(tab.name, fontSize = 9.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Color.White,
                            indicatorColor = Color(0xFF6366F1),
                            unselectedIconColor = Color(0xFF6D6C84),
                            unselectedTextColor = Color(0xFF6D6C84)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF030303))
        ) {
            when (activeTab) {
                "Dashboard" -> DashboardTab(viewModel)
                "AI Generator" -> GeneratorTab(viewModel)
                "Live Editor" -> EditorTab(viewModel)
                "AI Chat" -> ChatTab(viewModel)
                "Marketplace" -> MarketplaceTab(viewModel)
                "Analytics" -> AnalyticsTab()
                "Profile" -> ProfileTab(viewModel)
                "Admin" -> AdminTab(viewModel)
            }
        }
    }
}

data class TabData(val name: String, val icon: ImageVector)

// ------------------------------------------
// 5. DASHBOARD TAB SCREEN
// ------------------------------------------
@Composable
fun DashboardTab(viewModel: AppForgeViewModel) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val username by viewModel.userFullName.collectAsStateWithLifecycle()
    val currentPlan by viewModel.selectedPlan.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Welcome back, $username!",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Role: Owner  •  Plan: $currentPlan",
                    fontSize = 13.sp,
                    color = Color(0xFF6366F1)
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEC4899)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (username.isNotEmpty()) username.take(1).uppercase() else "A",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            onClick = { viewModel.setShellTab("AI Generator") },
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, Color(0xFF33334A), RoundedCornerShape(20.dp))
                .testTag("ai_generator_quickstart"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F1A))
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF6366F1)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Idea Icon",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Build with AI AppForge",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Describe your concept, we construct pages.",
                        fontSize = 13.sp,
                        color = Color(0xFF9E9EAF)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Active Workspace Projects",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (projects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .border(1.dp, Color(0xFF1A1A24), RoundedCornerShape(16.dp))
                    .background(Color(0xFF08080C)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "Empty Folder",
                        tint = Color(0xFF4C4B5E),
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "No drafts generated yet.",
                        color = Color(0xFF4C4B5E),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                projects.forEach { proj ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF1B1B2A), RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF09090F)),
                        onClick = {
                            viewModel.setActiveProject(proj)
                            viewModel.setShellTab("Live Editor")
                        }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val safeColor = try {
                                        Color(android.graphics.Color.parseColor(proj.themeColor))
                                    } catch (e: Exception) {
                                        Color(0xFF6366F1)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(safeColor)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = proj.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                
                                Row {
                                    IconButton(onClick = { viewModel.duplicateProject(proj) }) {
                                        Icon(
                                            imageVector = Icons.Default.CopyAll,
                                            contentDescription = "Duplicate",
                                            tint = Color(0xFF9E9EAF),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteProject(proj) }) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = Color(0xFFEC4899),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Category: ${proj.category}",
                                fontSize = 12.sp,
                                color = Color(0xFF6366F1),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = proj.description,
                                fontSize = 13.sp,
                                color = Color(0xFF9E9EAF),
                                maxLines = 2,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Premium Features & Subscription",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TextButton(onClick = { viewModel.setShellTab("Profile") }) {
                Text("Manage", color = Color(0xFFEC4899))
            }
        }
        
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF222B1E), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF10160F))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Pro Icon",
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Unlock Ultra-Modern Components",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Upgrade AppForge plan limit and generate compiled Expo APK structures instantly.",
                        color = Color(0xFF9E9EAF),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

// ------------------------------------------
// 6. AI APP GENERATOR TAB SCREEN
// ------------------------------------------
@Composable
fun GeneratorTab(viewModel: AppForgeViewModel) {
    var promptInput by remember { mutableStateOf("") }
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Text(
                text = "What app block are you building?",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "AppForge AI will immediately parse inputs, formulate layout schemas, assign specific color codes and organize screens.",
                fontSize = 13.sp,
                color = Color(0xFF9E9EAF),
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            OutlinedTextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                placeholder = {
                    Text(
                        text = "e.g., A boutique clothes shopping app with product lists and dark pink theme...",
                        color = Color(0xFF5A5A6D)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .testTag("app_idea_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0xFF07070F),
                    unfocusedContainerColor = Color(0xFF07070F),
                    focusedBorderColor = Color(0xFF6366F1),
                    unfocusedBorderColor = Color(0xFF1E1E2C)
                ),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Suggested Modules",
                fontSize = 14.sp,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            
            val tags = listOf(
                "E-Commerce Boutique", "Esports Bracket Manager", "Recipe Catalog Book",
                "Personal Gym Tracker", "Budget Ledger Tracker", "Chat Platform"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tags) { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(30.dp))
                            .background(Color(0xFF181825))
                            .border(0.5.dp, Color(0xFF333348), RoundedCornerShape(30.dp))
                            .clickable { promptInput = "Create a fully functional $tag app with detailed screen configurations." }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(tag, color = Color(0xFF818CF8), fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            Button(
                onClick = {
                    if (promptInput.isEmpty()) {
                        Toast.makeText(context, "Please enter your app idea first!", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.generateAppFromIdea(promptInput)
                    }
                },
                enabled = !isGenerating,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("generate_app_button")
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Spark",
                        tint = Color.White,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("BUILD SCHEMAS WITH AI", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (isGenerating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color(0xFF6366F1), modifier = Modifier.size(56.dp))
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "AppForge AI is forging your custom app...",
                        fontSize = 16.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Structuring database, drawing Material components & linking routes...",
                        fontSize = 12.sp,
                        color = Color(0xFF9E9EAF),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

// ------------------------------------------
// 7. LIVE EDITOR / VISUAL SANDBOX BUILDER
// ------------------------------------------
@Composable
fun EditorTab(viewModel: AppForgeViewModel) {
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val isBuildingApk by viewModel.isBuildingApk.collectAsStateWithLifecycle()
    val apkStatusText by viewModel.apkStatusText.collectAsStateWithLifecycle()
    val apkProgress by viewModel.apkProgress.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (activeProject == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = "No active",
                    tint = Color(0xFF323244),
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No draft selected in workspace",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 16.sp
                )
                Text(
                    text = "Generate a new app using the AI tab, or choose a template to load in the editor.",
                    color = Color(0xFF9E9EAF),
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp)
                )
            }
        }
        return
    }

    val project = activeProject!!
    var selectedSimulatorScreen by remember { mutableStateOf("Home") }
    var showWidgetSheet by remember { mutableStateOf(false) }

    val widgetsList = remember(project.screensJson, selectedSimulatorScreen) {
        getWidgetsForScreen(project.screensJson, selectedSimulatorScreen)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = project.name,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 20.sp
                )
                Text(
                    text = "Theme Primary: ${project.themeColor}",
                    color = Color(0xFFEC4899),
                    fontSize = 12.sp
                )
            }

            Row {
                IconButton(
                    onClick = { viewModel.startApkBuild() },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF6366F1))
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = "Build APK",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { 
                        viewModel.publishToMarketplace(project)
                        Toast.makeText(context, "Published layout to global gallery!", Toast.LENGTH_SHORT).show() 
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF33334A))
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val screensList = listOf("Home", "Dashboard", "Profile")
            screensList.forEach { sc ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selectedSimulatorScreen == sc) Color(0xFFEC4899) else Color(0xFF151522))
                        .clickable { selectedSimulatorScreen = sc }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(sc, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Sandbox Environment Preview",
            fontSize = 15.sp,
            color = Color(0xFF9E9EAF),
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, Color(0xFF222233), RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(if (project.isDarkTheme) Color(0xFF07070F) else Color(0xFFF1F1F6))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "9:41", 
                    color = if (project.isDarkTheme) Color.White else Color.Black, 
                    fontSize = 12.sp, 
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .size(60.dp, 16.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black)
                )
                Icon(
                    imageVector = Icons.Default.BatteryChargingFull,
                    contentDescription = "Battery",
                    tint = if (project.isDarkTheme) Color.White else Color.Black,
                    modifier = Modifier.size(16.dp)
                )
            }

            if (widgetsList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No visual elements on screen. Click 'Add Component'.", color = Color.Gray, fontSize = 12.sp)
                }
            } else {
                widgetsList.forEach { wd ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .border(1.dp, Color(0x3BFFFFFF), RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF11111F))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val icon = when (wd.type) {
                                        "header" -> Icons.Default.Title
                                        "button" -> Icons.Default.SmartButton
                                        "input" -> Icons.Default.Input
                                        "image" -> Icons.Default.Image
                                        "form" -> Icons.Default.DynamicForm
                                        else -> Icons.Default.CropLandscape
                                    }
                                    val safeColor = try {
                                        Color(android.graphics.Color.parseColor(project.themeColor))
                                    } catch (e: Exception) {
                                        Color(0xFF6366F1)
                                    }
                                    Icon(
                                        imageVector = icon, 
                                        contentDescription = wd.type, 
                                        tint = safeColor, 
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(wd.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                
                                IconButton(
                                    onClick = { viewModel.removeVisualComponent(selectedSimulatorScreen, wd.title) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close, 
                                        contentDescription = "Remove", 
                                        tint = Color.Red, 
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(wd.desc, color = Color(0xFF9E9EAF), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val buttonColor = try {
                Color(android.graphics.Color.parseColor(project.themeColor))
            } catch (e: Exception) {
                Color(0xFF6366F1)
            }
            Button(
                onClick = { showWidgetSheet = true },
                colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_component_button")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                Text("ADD MOCK COMPONENT", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF1C273C), RoundedCornerShape(18.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF091223))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.ChatBubbleOutline, contentDescription = "Chat", tint = Color(0xFF3B82F6))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("AI Conversational Assistant", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                }
                Text(
                    text = "Request layout, screens, navigation tweaks or asset generation in plain English.",
                    color = Color(0xFF9E9EAF),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.setShellTab("AI Chat") },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("LAUNCH COPILOT CHAT")
                }
            }
        }

        if (isBuildingApk) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .border(1.dp, Color(0xFF6366F1), RoundedCornerShape(18.dp))
                    .background(Color(0xFF090A1C))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Compiling Production APK...", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${(apkProgress * 100).toInt()}%", color = Color(0xFFEC4899), fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { apkProgress },
                        color = Color(0xFFEC4899),
                        trackColor = Color(0xFF1E214A),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    )
                    Text(apkStatusText, color = Color(0xFF818CF8), fontSize = 12.sp)
                }
            }
        }
    }

    if (showWidgetSheet) {
        AlertDialog(
            onDismissRequest = { showWidgetSheet = false },
            containerColor = Color(0xFF0D0D19),
            title = { Text("Append Custom Visual Component", color = Color.White) },
            text = {
                Column {
                    val elements = listOf(
                        WidgetPayload("header", "Grid Header Title", "Topmost application layout anchor bar"),
                        WidgetPayload("button", "Interactive Form Button", "Launches specific secondary callback"),
                        WidgetPayload("input", "Text Edit Field Box", "User typing interface endpoint"),
                        WidgetPayload("form", "Feedback DB Signup Container", "Captures Firestore variables safely"),
                        WidgetPayload("image", "Feature Image showcase banner", "Direct responsive asset container"),
                        WidgetPayload("card", "Informational Statistics board", "Display summaries elegantly")
                    )
                    elements.forEach { el ->
                        Card(
                            onClick = {
                                viewModel.addVisualComponent(selectedSimulatorScreen, el.type, el.title, el.desc)
                                showWidgetSheet = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF141426))
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AddCircle, contentDescription = "Add", tint = Color(0xFFEC4899))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(el.title, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                    Text(el.desc, color = Color.Gray, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWidgetSheet = false }) {
                    Text("CLOSE", color = Color.Red)
                }
            }
        )
    }
}

data class WidgetPayload(val type: String, val title: String, val desc: String)

fun getWidgetsForScreen(json: String, screenName: String): List<WdItem> {
    val itemsList = mutableListOf<WdItem>()
    try {
        val obj = JSONObject(json)
        val screens = obj.getJSONArray("screens")
        for (i in 0 until screens.length()) {
            val sc = screens.getJSONObject(i)
            if (sc.getString("name").equals(screenName, ignoreCase = true)) {
                val widgets = sc.getJSONArray("widgets")
                for (j in 0 until widgets.length()) {
                    val wd = widgets.getJSONObject(j)
                    itemsList.add(
                        WdItem(
                            type = wd.getString("type"),
                            title = wd.getString("title"),
                            desc = wd.getString("description")
                        )
                    )
                }
            }
        }
    } catch (e: Exception) {
        itemsList.add(WdItem("header", "Workspace Welcome Dashboard", "Default sandbox presentation element"))
    }
    return itemsList
}

data class WdItem(val type: String, val title: String, val desc: String)

// ------------------------------------------
// 8. AI CHAT ASSISTANT COPILOT TAB
// ------------------------------------------
@Composable
fun ChatTab(viewModel: AppForgeViewModel) {
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val chatMessages by viewModel.activeProjectMessages.collectAsStateWithLifecycle()
    var userMessageText by remember { mutableStateOf("") }

    if (activeProject == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = "No project selected",
                    tint = Color(0xFF323244),
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "AI Chat Assistant Ready",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 16.sp
                )
                Text(
                    text = "Please select or generate an active draft project first to start the helper conversation.",
                    color = Color(0xFF9E9EAF),
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        return
    }

    val project = activeProject!!

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Design Assistant Copilot",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 18.sp
                )
                Text(
                    text = "Syncing with '${project.name}' layout model",
                    color = Color(0xFF3B82F6),
                    fontSize = 12.sp
                )
            }
            IconButton(onClick = { viewModel.clearActiveChatHistory() }) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Clear Chat", tint = Color.Gray)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(1.dp, Color(0xFF1B1B2A), RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF08080E))
                .padding(12.dp)
        ) {
            if (chatMessages.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome, 
                            contentDescription = "AI Waiting", 
                            tint = Color(0xFF6366F1), 
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Say: 'Add custom catalog element to main screen' or 'change design theme to light dark' to initiate edits!",
                            color = Color(0xFF4C4B5E),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(chatMessages) { msg ->
                        val isUser = msg.sender == "user"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isUser) 16.dp else 4.dp,
                                            bottomEnd = if (isUser) 4.dp else 16.dp
                                        )
                                    )
                                    .background(if (isUser) Color(0xFF3B82F6) else Color(0xFF1B1B2A))
                                    .padding(12.dp)
                                    .widthIn(max = 240.dp)
                            ) {
                                Text(msg.content, color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = userMessageText,
                onValueChange = { userMessageText = it },
                placeholder = { Text("Ask AI to format screens, add buttons...", color = Color.Gray, fontSize = 13.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, 
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFF6366F1)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (userMessageText.isNotEmpty()) {
                        viewModel.sendChatMessage(userMessageText)
                        userMessageText = ""
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFEC4899))
            ) {
                Icon(imageVector = Icons.Default.Send, contentDescription = "Send Message", tint = Color.White)
            }
        }
    }
}

// ------------------------------------------
// 9. TEMPLATES & MARKETPLACE STORE TAB
// ------------------------------------------
@Composable
fun MarketplaceTab(viewModel: AppForgeViewModel) {
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "Ready-made App Templates",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Download templates containing custom configuration setups with one click.",
            fontSize = 13.sp,
            color = Color(0xFF9E9EAF),
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
        )

        templates.forEach { tpl ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .border(1.dp, Color(0xFF1F1F2F), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0B12))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tpl.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF33334A))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(tpl.category, fontSize = 11.sp, color = Color(0xFF818CF8))
                        }
                    }
                    Text(tpl.description, color = Color(0xFF9E9EAF), fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star, 
                                contentDescription = "Reviews", 
                                tint = Color(0xFFFFB300), 
                                modifier = Modifier.size(16.dp)
                            )
                            Text(" ${tpl.rating}  •  ${tpl.downloads} downloads", color = Color.Gray, fontSize = 12.sp)
                        }
                        
                        Button(
                            onClick = {
                                viewModel.importTemplate(tpl)
                                Toast.makeText(context, "Template successfully imported!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("IMPORT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------
// 10. ANALYTICS PERFORMANCE GRAPH DRAWING
// ------------------------------------------
@Composable
fun AnalyticsTab() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "Global AppForge Dashboard",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Total active apps running: 14,203  •  Total downloads: 1.4M",
            fontSize = 13.sp,
            color = Color(0xFF818CF8),
            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF1E1E2F), RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF090911))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Monthly Active Users (Growth Graph)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(20.dp))
                
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    val points = listOf(
                        Offset(0f, 150f),
                        Offset(150f, 130f),
                        Offset(300f, 80f),
                        Offset(450f, 110f),
                        Offset(600f, 40f),
                        Offset(750f, 20f),
                        Offset(900f, 10f)
                    )
                    
                    val path = Path().apply {
                        moveTo(points[0].x, points[0].y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(colors = listOf(Color(0xFF6366F1), Color(0xFFEC4899))),
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    
                    points.forEach { pt ->
                        drawCircle(color = Color(0xFFEC4899), radius = 6f, center = pt)
                    }
                }
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("Nov", "Dec", "Jan", "Feb", "Mar", "Apr", "May").forEach { m ->
                        Text(m, color = Color.Gray, fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        listOf(
            MetricItem("Active Conversions", "98.4%", Icons.Default.TrendingUp, Color(0xFF10B981)),
            MetricItem("Total Premium Revenue", "$4,290.00", Icons.Default.AttachMoney, Color(0xFFFFB300)),
            MetricItem("APK Downloads Success Rate", "99.8%", Icons.Default.CheckCircle, Color(0xFF3B82F6))
        ).forEach { m ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .border(1.dp, Color(0xFF1E1E2F), RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF09090F))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(m.color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = m.icon, contentDescription = m.label, tint = m.color)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(m.label, color = Color.Gray, fontSize = 12.sp)
                        Text(m.valStr, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

data class MetricItem(val label: String, val valStr: String, val icon: ImageVector, val color: Color)

// ------------------------------------------
// 11. PROFILE, TEAM COLLABORATION & SUBSCRIPTIONS
// ------------------------------------------
@Composable
fun ProfileTab(viewModel: AppForgeViewModel) {
    val username by viewModel.userFullName.collectAsStateWithLifecycle()
    val email by viewModel.userEmail.collectAsStateWithLifecycle()
    val currentPlan by viewModel.selectedPlan.collectAsStateWithLifecycle()
    val teamMembers by viewModel.teamMembers.collectAsStateWithLifecycle()
    val currentLanguage by viewModel.userLanguage.collectAsStateWithLifecycle()
    
    var showMemberDialog by remember { mutableStateOf(false) }
    var showPlanDialog by remember { mutableStateOf(false) }
    
    var inputName by remember { mutableStateOf(username) }
    var inputEmail by remember { mutableStateOf(email) }
    var inputLang by remember { mutableStateOf(currentLanguage) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "Creator Command Center",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF1E1E2C), RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF09090F))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Edit Profile Credentials", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(14.dp))
                
                OutlinedTextField(
                    value = inputName,
                    onValueChange = { inputName = it },
                    label = { Text("Display Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, 
                        unfocusedTextColor = Color.White, 
                        focusedBorderColor = Color(0xFF6366F1)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = inputEmail,
                    onValueChange = { inputEmail = it },
                    label = { Text("Developer Email") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, 
                        unfocusedTextColor = Color.White, 
                        focusedBorderColor = Color(0xFF6366F1)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = inputLang,
                    onValueChange = { inputLang = it },
                    label = { Text("Workspace Language") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, 
                        unfocusedTextColor = Color.White, 
                        focusedBorderColor = Color(0xFF6366F1)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                
                Button(
                    onClick = { viewModel.updateProfile(inputName, inputEmail, inputLang) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
                ) {
                    Text("SAVE PROFILE DETAILS")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("Billing Plan Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFEC4899), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF150B10))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("AppForge Plan Level", color = Color.Gray, fontSize = 12.sp)
                    Text("$currentPlan VIP Tier", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Button(
                    onClick = { showPlanDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899))
                ) {
                    Text("CHANGE PLAN")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Shared Team Members", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            IconButton(onClick = { showMemberDialog = true }) {
                Icon(Icons.Default.AddCircle, contentDescription = "Invite", tint = Color(0xFF10B981))
            }
        }

        teamMembers.forEach { mem ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F14))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(mem.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(mem.email, color = Color.Gray, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF2E2E3C))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(mem.role, color = Color(0xFFFFB300), fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = { viewModel.logout() },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF33141F)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("LOG OUT FROM WORKSPACE", color = Color.Red, fontWeight = FontWeight.Bold)
        }
    }

    if (showMemberDialog) {
        var inviteName by remember { mutableStateOf("") }
        var inviteEmail by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showMemberDialog = false },
            containerColor = Color(0xFF0C0C14),
            title = { Text("Invite Workspace Partner", color = Color.White) },
            text = {
                Column {
                    OutlinedTextField(
                        value = inviteName,
                        onValueChange = { inviteName = it },
                        label = { Text("Partner Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, 
                            unfocusedTextColor = Color.White, 
                            focusedBorderColor = Color(0xFF6366F1)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inviteEmail,
                        onValueChange = { inviteEmail = it },
                        label = { Text("Email Address") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, 
                            unfocusedTextColor = Color.White, 
                            focusedBorderColor = Color(0xFF6366F1)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inviteName.isNotEmpty() && inviteEmail.isNotEmpty()) {
                            viewModel.inviteTeamMember(inviteName, inviteEmail, "Collaborator")
                        }
                        showMemberDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
                ) {
                    Text("SEND NVITE")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMemberDialog = false }) {
                    Text("CANCEL", color = Color.Gray)
                }
            }
        )
    }

    if (showPlanDialog) {
        AlertDialog(
            onDismissRequest = { showPlanDialog = false },
            containerColor = Color(0xFF0C0C14),
            title = { Text("Change Plan Limit Level", color = Color.White) },
            text = {
                Column {
                    listOf(
                        PlanItem("Free Tier", "Start parsing configurations and preview draft simulation models for free.", "$0.00"),
                        PlanItem("Pro Tier", "Unlock full APK building tracking, template catalog imports and shared rosters.", "$49.00/mo"),
                        PlanItem("Enterprise VIP", "Unlimited projects limit, dedicated priority compilation speed support.", "$199.00/mo")
                    ).forEach { p ->
                        Card(
                            onClick = {
                                viewModel.selectPlan(p.level.replace(" Tier", "").replace(" VIP", ""))
                                showPlanDialog = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF141426))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(p.level, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text(p.price, color = Color(0xFFEC4899), fontWeight = FontWeight.Bold)
                                }
                                Text(p.desc, color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

data class PlanItem(val level: String, val desc: String, val price: String)

// ------------------------------------------
// ADMIN TAB SCREEN (For Mushfiqur Rahman ONLY)
// ------------------------------------------
@Composable
fun AdminTab(viewModel: AppForgeViewModel) {
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val adminPassError by viewModel.adminPassError.collectAsStateWithLifecycle()
    
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    
    // Safety guard. Double check email
    if (userEmail != "mushfiqurrahmanornab12@gmail.com") {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Access Blocked",
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "403 - Restricted Access",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 20.sp
                )
                Text(
                    text = "This terminal is exclusively reserved for the platform creator: mushfiqurrahmanornab12@gmail.com.",
                    color = Color(0xFF6B7280),
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        return
    }

    if (!isAdminUnlocked) {
        // Render Passcode Gate Screen
        var passInput by remember { mutableStateOf("") }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF09080E)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Shield Secret Lock",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "AppForge Admin Security Gate",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Authentication required. Enter your secret passcode ('mush99' or '9922') to verify console ownership.",
                        color = Color(0xFF9E9EAF),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    OutlinedTextField(
                        value = passInput,
                        onValueChange = { passInput = it },
                        label = { Text("Owner Secret Pass") },
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFEF4444),
                            unfocusedBorderColor = Color(0xFF2A2A3B)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_passcode_input")
                    )

                    if (adminPassError != null) {
                        Text(
                            text = adminPassError ?: "",
                            color = Color(0xFFEF4444),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { viewModel.unlockAdminPanel(passInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("verify_admin_pass_button")
                    ) {
                        Text("VERIFY SECRET PASS", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    } else {
        // Render Full System Overlord Panel
        val cpu by viewModel.adminMetricsCpu.collectAsStateWithLifecycle()
        val ram by viewModel.adminMetricsRam.collectAsStateWithLifecycle()
        val activeDocker by viewModel.adminMetricsActiveDockerBuilds.collectAsStateWithLifecycle()
        val logs by viewModel.adminMockLogs.collectAsStateWithLifecycle()

        var tplName by remember { mutableStateOf("") }
        var tplCategory by remember { mutableStateOf("E-commerce") }
        var tplDesc by remember { mutableStateOf("") }

        val context = LocalContext.current

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AppForge Core System Admin",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Super-owner terminal logged as Mushfiqur Rahman",
                        fontSize = 12.sp,
                        color = Color(0xFFEF4444),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = { viewModel.lockAdminPanel() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Lock",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("LOCK", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 1. ENGINE METRICS CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0C10))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Live Server Resources Status", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                        IconButton(onClick = { viewModel.adminTweakMetrics() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Simulate load",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // CPU Metric
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Simulated Core CPU Usage", color = Color.Gray, fontSize = 12.sp)
                        Text("${cpu.toInt()}%", color = if (cpu > 75) Color.Red else Color.Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { cpu / 100f },
                        color = if (cpu > 75) Color.Red else Color(0xFFEF4444),
                        trackColor = Color(0xFF221111),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // RAM Metric
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Docker Engine RAM Utilization", color = Color.Gray, fontSize = 12.sp)
                        Text("${ram.toInt()}%", color = if (ram > 80) Color.Red else Color(0xFF818CF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { ram / 100f },
                        color = Color(0xFFEC4899),
                        trackColor = Color(0xFF221111),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Active Docker count
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active compilation pipelines initialized", color = Color.Gray, fontSize = 12.sp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFEF4444).copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("$activeDocker Active Nodes", color = Color(0xFFFF8A8A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. PRIVILEGE & SUBSCRIPTION OVERLORD SWITCHERS
            Text("Subscription Plan Control Bypass", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF1F1F2F), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF09090F))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Modify your platform subscription tier instantaneously for visual simulation rendering tests.",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { 
                                viewModel.adminForceProTier()
                                Toast.makeText(context, "Session status upgraded to PRO plan successfully!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("FORCE PRO", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { 
                                viewModel.adminForceEnterpriseTier()
                                Toast.makeText(context, "Session status upgraded to ENTERPRISE VIP successfully!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("FORCE ENTERPRISE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. INJECT CUSTOM APP TEMPLATE
            Text("Inject Custom Market App Templates", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF1F1F2F), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF09090F))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = tplName,
                        onValueChange = { tplName = it },
                        label = { Text("App Design Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFEF4444),
                            unfocusedBorderColor = Color(0xFF2A2A3B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = tplCategory,
                        onValueChange = { tplCategory = it },
                        label = { Text("Category (e.g., E-commerce, Chat, Sports)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFEF4444),
                            unfocusedBorderColor = Color(0xFF2A2A3B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = tplDesc,
                        onValueChange = { tplDesc = it },
                        label = { Text("App Template Description Block") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFEF4444),
                            unfocusedBorderColor = Color(0xFF2A2A3B)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (tplName.isNotEmpty() && tplDesc.isNotEmpty()) {
                                viewModel.adminInjectMockTemplate(tplName, tplCategory, tplDesc)
                                tplName = ""
                                tplDesc = ""
                                Toast.makeText(context, "Design Template injected dynamically!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Please enter all fields to inject template.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("PUSH LIVE METRIC TEMPLATE", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. MONOSPACE LOGS CONSOLE
            Text("Engine Logging Stream Output", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .border(1.dp, Color(0xFF2E2D44), RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF050508))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    logs.forEach { log ->
                        Text(
                            text = log,
                            color = Color(0xFF00FF66),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
