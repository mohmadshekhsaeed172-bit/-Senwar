package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        MainAppGateway()
      }
    }
  }
}

// ========================================================
// PERSISTENCE HELPER METHODS FOR SENWAR PLATFORM (LOCAL DATABASE)
// ========================================================

data class RegisteredUser(val name: String, val phone: String, val email: String)

fun getRegisteredUsers(context: Context): List<RegisteredUser> {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  val jsonStr = prefs.getString("users_list", "[]") ?: "[]"
  val list = mutableListOf<RegisteredUser>()
  try {
    val arr = JSONArray(jsonStr)
    for (i in 0 until arr.length()) {
      val obj = arr.getJSONObject(i)
      list.add(RegisteredUser(obj.getString("name"), obj.getString("phone"), obj.getString("email")))
    }
  } catch (e: Exception) {
    e.printStackTrace()
  }
  return list
}

fun saveRegisteredUser(context: Context, name: String, phone: String, email: String) {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  val list = getRegisteredUsers(context).toMutableList()
  
  if (!list.any { it.email.lowercase() == email.lowercase() }) {
    list.add(RegisteredUser(name, phone, email))
    val arr = JSONArray()
    list.forEach {
      val obj = JSONObject()
      obj.put("name", it.name)
      obj.put("phone", it.phone)
      obj.put("email", it.email)
      arr.put(obj)
    }
    prefs.edit().putString("users_list", arr.toString()).apply()
  }
  
  // Save current user's session
  prefs.edit()
    .putString("curr_name", name)
    .putString("curr_phone", phone)
    .putString("curr_email", email)
    .putBoolean("is_logged", true)
    .apply()
}

data class ThreatFeedItem(val id: String, val title: String, val desc: String, val date: String)

fun getThreatFeeds(context: Context): List<ThreatFeedItem> {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  val jsonStr = prefs.getString("threats_list", null)
  if (jsonStr == null) {
    // Default starting content matching the cybersecurity guidelines
    return listOf(
      ThreatFeedItem("1", context.getString(R.string.news_1_title), context.getString(R.string.news_1_desc), "منذ ساعة • إرشاد فني"),
      ThreatFeedItem("2", context.getString(R.string.news_2_title), context.getString(R.string.news_2_desc), "أمس • حماية برمجية")
    )
  }
  val list = mutableListOf<ThreatFeedItem>()
  try {
    val arr = JSONArray(jsonStr)
    for (i in 0 until arr.length()) {
      val obj = arr.getJSONObject(i)
      list.add(ThreatFeedItem(
        obj.getString("id"),
        obj.getString("title"),
        obj.getString("desc"),
        obj.getString("date")
      ))
    }
  } catch (e: Exception) {
    e.printStackTrace()
  }
  return list
}

fun saveThreatFeeds(context: Context, feeds: List<ThreatFeedItem>) {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  val arr = JSONArray()
  feeds.forEach {
    val obj = JSONObject()
    obj.put("id", it.id)
    obj.put("title", it.title)
    obj.put("desc", it.desc)
    obj.put("date", it.date)
    arr.put(obj)
  }
  prefs.edit().putString("threats_list", arr.toString()).apply()
}

data class UserComplaint(
  val id: String,
  val name: String,
  val email: String,
  val phone: String,
  val type: String,
  val details: String,
  val status: String, // Pending, InProgress, Solved
  val date: String
)

fun getComplaints(context: Context): List<UserComplaint> {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  val jsonStr = prefs.getString("complaints_list", "[]") ?: "[]"
  val list = mutableListOf<UserComplaint>()
  try {
    val arr = JSONArray(jsonStr)
    for (i in 0 until arr.length()) {
      val obj = arr.getJSONObject(i)
      list.add(UserComplaint(
        obj.getString("id"),
        obj.getString("name"),
        obj.getString("email"),
        obj.getString("phone"),
        obj.getString("type"),
        obj.getString("details"),
        obj.getString("status"),
        obj.getString("date")
      ))
    }
  } catch (e: Exception) {
    e.printStackTrace()
  }
  return list
}

fun saveComplaint(context: Context, comp: UserComplaint) {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  val list = getComplaints(context).toMutableList()
  list.add(0, comp) // Insert at top
  val arr = JSONArray()
  list.forEach {
    val obj = JSONObject()
    obj.put("id", it.id)
    obj.put("name", it.name)
    obj.put("email", it.email)
    obj.put("phone", it.phone)
    obj.put("type", it.type)
    obj.put("details", it.details)
    obj.put("status", it.status)
    obj.put("date", it.date)
    arr.put(obj)
  }
  prefs.edit().putString("complaints_list", arr.toString()).apply()
}

fun updateComplaintStatus(context: Context, id: String, newStatus: String) {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  val list = getComplaints(context).map {
    if (it.id == id) it.copy(status = newStatus) else it
  }
  val arr = JSONArray()
  list.forEach {
    val obj = JSONObject()
    obj.put("id", it.id)
    obj.put("name", it.name)
    obj.put("email", it.email)
    obj.put("phone", it.phone)
    obj.put("type", it.type)
    obj.put("details", it.details)
    obj.put("status", it.status)
    obj.put("date", it.date)
    arr.put(obj)
  }
  prefs.edit().putString("complaints_list", arr.toString()).apply()
}

fun getQuizCompleted(context: Context, trackId: String, levelIndex: Int): Boolean {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  return prefs.getBoolean("quiz_done_${trackId}_$levelIndex", false)
}

fun saveQuizCompleted(context: Context, trackId: String, levelIndex: Int) {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  prefs.edit().putBoolean("quiz_done_${trackId}_$levelIndex", true).apply()
  
  // Increment user points score
  val currentPoints = prefs.getInt("user_points", 0)
  prefs.edit().putInt("user_points", currentPoints + 50).apply()
}

fun getUserPoints(context: Context): Int {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  return prefs.getInt("user_points", 0)
}

// ========================================================
// CORE GATEWAY SCREEN (DETERMINES LOGIN / REGISTRATION STATUS)
// ========================================================

@Composable
fun MainAppGateway() {
  val context = LocalContext.current
  val prefs = remember { context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE) }
  var isLogged by remember { mutableStateOf(prefs.getBoolean("is_logged", false)) }

  if (!isLogged) {
    OnboardingScreen(onRegistered = { isLogged = true })
  } else {
    MainScreen()
  }
}

@Composable
fun OnboardingScreen(onRegistered: () -> Unit) {
  val context = LocalContext.current
  var fullName by remember { mutableStateOf("") }
  var phoneNumber by remember { mutableStateOf("") }
  var googleEmail by remember { mutableStateOf("") }
  val scrollState = rememberScrollState()

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(CyberDarkBg)
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // High-Contrast Premium Shield Logo
        Box(
          modifier = Modifier
            .size(70.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(CyberPrimary, Color.Transparent)
              )
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            Icons.Default.VerifiedUser,
            contentDescription = null,
            tint = CyberTextPrimary,
            modifier = Modifier.size(44.dp)
          )
        }

        Text(
          text = stringResource(R.string.reg_title),
          color = CyberTextPrimary,
          fontSize = 24.sp,
          fontWeight = FontWeight.Black,
          textAlign = TextAlign.Center
        )

        Text(
          text = stringResource(R.string.reg_subtitle),
          color = CyberTextSecondary,
          fontSize = 14.sp,
          textAlign = TextAlign.Center,
          lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
          colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
          border = BorderStroke(1.dp, CyberCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            // Full Name Input
            OutlinedTextField(
              value = fullName,
              onValueChange = { fullName = it },
              label = { Text(stringResource(R.string.reg_fullname)) },
              leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = CyberPrimary) },
              textStyle = TextStyle(textDirection = TextDirection.Rtl),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberPrimary,
                unfocusedBorderColor = CyberCardBorder,
                focusedLabelColor = CyberPrimary,
                unfocusedLabelColor = CyberTextSecondary
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_input")
            )

            // Phone Input
            OutlinedTextField(
              value = phoneNumber,
              onValueChange = { phoneNumber = it },
              label = { Text(stringResource(R.string.reg_phone)) },
              leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = CyberPrimary) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              textStyle = TextStyle(textDirection = TextDirection.Rtl),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberPrimary,
                unfocusedBorderColor = CyberCardBorder,
                focusedLabelColor = CyberPrimary,
                unfocusedLabelColor = CyberTextSecondary
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_phone_input")
            )

            // Google Email Input
            OutlinedTextField(
              value = googleEmail,
              onValueChange = { googleEmail = it },
              label = { Text(stringResource(R.string.reg_email)) },
              leadingIcon = { Icon(Icons.Default.Mail, contentDescription = null, tint = CyberPrimary) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              textStyle = TextStyle(textDirection = TextDirection.Rtl),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberPrimary,
                unfocusedBorderColor = CyberCardBorder,
                focusedLabelColor = CyberPrimary,
                unfocusedLabelColor = CyberTextSecondary
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_email_input")
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
              onClick = {
                if (fullName.isBlank() || phoneNumber.isBlank() || googleEmail.isBlank()) {
                  Toast.makeText(context, context.getString(R.string.reg_error_empty), Toast.LENGTH_SHORT).show()
                } else {
                  saveRegisteredUser(context, fullName, phoneNumber, googleEmail)
                  Toast.makeText(context, context.getString(R.string.reg_success), Toast.LENGTH_SHORT).show()
                  onRegistered()
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = CyberTertiary),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_submit_button")
            ) {
              Text(
                text = stringResource(R.string.reg_submit),
                color = CyberDarkBg,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.padding(vertical = 4.dp)
              )
            }
          }
        }
      }
    }
  }
}

// ========================================================
// CORE NAVIGATION & MAIN APPLICATION INTERFACE
// ========================================================

@Composable
fun MainScreen() {
  var selectedTab by remember { mutableIntStateOf(0) }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    bottomBar = {
      NavigationBar(
        containerColor = CyberDarkSurface,
        tonalElevation = 8.dp,
        modifier = Modifier.testTag("bottom_nav_bar")
      ) {
        val tabs = listOf(
          Triple(0, R.string.tab_home, Icons.Default.Home),
          Triple(1, R.string.tab_academy, Icons.Default.School),
          Triple(2, R.string.tab_complaints, Icons.Default.ReportProblem),
          Triple(3, R.string.tab_admin, Icons.Default.AdminPanelSettings)
        )

        tabs.forEach { (index, labelRes, icon) ->
          NavigationBarItem(
            selected = selectedTab == index,
            onClick = { selectedTab = index },
            icon = { Icon(icon, contentDescription = stringResource(labelRes)) },
            label = {
              Text(
                text = stringResource(labelRes),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = CyberDarkBg,
              selectedTextColor = CyberPrimary,
              indicatorColor = CyberPrimary,
              unselectedIconColor = CyberTextSecondary,
              unselectedTextColor = CyberTextSecondary
            ),
            modifier = Modifier.testTag("nav_tab_$index")
          )
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(CyberDarkBg)
        .padding(innerPadding)
    ) {
      CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "TabTransition"
        ) { tabIndex ->
          when (tabIndex) {
            0 -> HomeTabScreen()
            1 -> AcademyTabScreen()
            2 -> ComplaintsTabScreen()
            3 -> AdminTabScreen()
          }
        }
      }
    }
  }
}

// ========================================================
// 1. HOME TAB SCREEN (الرئيسية)
// ========================================================

@Composable
fun HomeTabScreen() {
  val context = LocalContext.current
  val scrollState = rememberScrollState()
  val prefs = remember { context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE) }
  val currName = prefs.getString("curr_name", "سيد التقنية") ?: "سيد التقنية"

  // Dynamic alert loaded from admin preferences
  val dynamicAlertText = prefs.getString("admin_alert_title", "تنبيه نشط: حملة هندسة اجتماعية وتصيد تستهدف القطاع المالي والمصرفي")
  val dynamicAlertTime = prefs.getString("admin_alert_time", "تحديث عاجل قبل قليل • إشراف سنوار")

  // Dynamic news feed loaded from SharedPreferences or defaults
  val currentFeeds = remember { mutableStateListOf<ThreatFeedItem>().apply { addAll(getThreatFeeds(context)) } }

  // Re-load content whenever we return to Home tab
  LaunchedEffect(Unit) {
    currentFeeds.clear()
    currentFeeds.addAll(getThreatFeeds(context))
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Welcome Greeting Card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(
          Brush.horizontalGradient(
            colors = listOf(CyberDarkSurface, Color(0xFF1E3A8A))
          )
        )
        .padding(20.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(CyberTertiary)
          )
          Text(
            text = "أكاديمية سِنوار الرقمية • حماية ومواكبة",
            color = CyberTertiary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
        }

        Text(
          text = "مرحباً بك يا سيد $currName !",
          color = CyberTextPrimary,
          fontSize = 20.sp,
          fontWeight = FontWeight.Black
        )

        Text(
          text = "أنت الآن على مسار السيادة التكنولوجية. تعلّم لتبني وتدرب لتحمي منشآتك الرقمية من الثغرات والأخطار.",
          color = CyberTextSecondary,
          fontSize = 13.sp,
          lineHeight = 20.sp
        )
      }
    }

    // Dynamic Emergency Threat Banner
    Card(
      colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
      border = BorderStroke(1.dp, CyberError),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Icon(
          Icons.Default.Emergency,
          contentDescription = "تنبيه",
          tint = CyberError,
          modifier = Modifier.size(24.dp)
        )
        Column {
          Text(
            text = dynamicAlertText ?: "",
            color = CyberTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = dynamicAlertTime ?: "",
            color = CyberError,
            fontSize = 11.sp
          )
        }
      }
    }

    // Interactive News Feed Section
    Text(
      text = stringResource(R.string.threat_feed_title),
      color = CyberPrimary,
      fontSize = 18.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(top = 8.dp)
    )

    currentFeeds.forEach { feed ->
      FeedArticleCard(feed)
    }
  }
}

@Composable
fun FeedArticleCard(feed: ThreatFeedItem) {
  var isExpanded by remember { mutableStateOf(false) }

  Card(
    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
    border = BorderStroke(1.dp, CyberCardBorder),
    modifier = Modifier
      .fillMaxWidth()
      .clickable { isExpanded = !isExpanded }
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = feed.date,
          color = CyberTextSecondary,
          fontSize = 11.sp
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(CyberPrimary.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = "إشراف سِنوار",
            color = CyberSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Text(
        text = feed.title,
        color = CyberTextPrimary,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
      )

      Text(
        text = feed.desc,
        color = CyberTextSecondary,
        fontSize = 13.sp,
        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
        lineHeight = 18.sp
      )

      if (isExpanded) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .background(CyberDarkBg, RoundedCornerShape(8.dp))
            .padding(12.dp)
        ) {
          Text(
            text = "💡 معلومات سيادية إضافية:\nينصح خبراء سِنوار بتفعيل التشفير المتماثل وفحص سلامة المخرجات بصورة دورية، ومراجعة لوحة تحكم التطبيق لتعديل المحتوى باستمرار.",
            color = CyberSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (isExpanded) "عرض تفاصيل أقل" else "توسيع الدليل الإرشادي...",
          color = CyberPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold
        )
        Icon(
          imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
          contentDescription = null,
          tint = CyberPrimary,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

// ========================================================
// 2. ACADEMY TAB SCREEN (أكاديمية سنوار لتعليم البرمجة والأمن)
// ========================================================

data class LessonData(
  val title: String,
  val body: String,
  val cardFront: String,
  val cardBack: String,
  val question: String,
  val options: List<String>,
  val correctIndex: Int
)

data class AcademyTrack(
  val id: String,
  val title: String,
  val description: String,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val lessons: List<LessonData>
)

fun getDefaultTracks(context: Context): List<AcademyTrack> {
  return listOf(
    AcademyTrack(
      id = "cybersecurity",
      title = "مسار هندسة الأمن السيبراني",
      description = "تعلّم كسر وتأمين الثغرات، حماية البيانات الحساسة، وإدارة الأزمات الأمنية.",
      icon = Icons.Default.Security,
      lessons = listOf(
        LessonData(
          title = "المستوى الأول: ركائز الأمن السيبراني ومفهوم CIA",
          body = "مرحباً بك في طريق السيادة السيبرانية. يرتكز الأمن الرقمي بالكامل على ثلاثة ركائز أساسية تسمى CIA Triad:\n\n" +
                 "١. السرية (Confidentiality): ضمان ألا تقع البيانات في أيدي أشخاص غير مخولين. يتم استخدام التشفير المتماثل (AES) وغير المتماثل (RSA) لتحقيق ذلك.\n" +
                 "٢. السلامة (Integrity): ضمان عدم تعديل البيانات أثناء إرسالها أو تخزينها. يتم استخدام خوارزميات التجزئة (Hashing) مثل SHA-256 لتأكيد السلامة.\n" +
                 "٣. التوافر (Availability): تأمين استمرارية وصول المخولين للبيانات والخدمات، وصد هجمات حجب الخدمة (DDoS).\n\n" +
                 "تذكر دائماً كمهندس سيبراني: الدفاع الحقيقي يبدأ بفهم هذه الركائز الثلاث وتصميم أنظمة تغطيها بالكامل.",
          cardFront = "ما هو الـ CIA في الأمن السيبراني؟",
          cardBack = "هو مثلث الحماية الأساسي: السرية (Confidentiality)، السلامة (Integrity)، والتوافر (Availability).",
          question = "ما هي الخوارزمية المستخدمة لضمان سلامة الملفات (Integrity) وعدم تعديلها؟",
          options = listOf("تشفير الـ AES", "خوارزميات التجزئة SHA-256", "بروتوكول الـ FTP"),
          correctIndex = 1
        ),
        LessonData(
          title = "المستوى الثاني: فحص الثغرات والهجمات الأكثر شيوعاً",
          body = "في هذا المستوى ننتقل لتفصيل الثغرات الأمنية الأساسية وكيف يتم استغلالها وحظرها:\n\n" +
                 "• ثغرة حقن قواعد البيانات (SQL Injection): تحدث عندما يدمج المطور مدخلات المستخدم مباشرة مع لغة الاستعلام SQL دون فحص. يتيح هذا للمخترق استخراج الـ Database بالكامل أو تعديلها.\n" +
                 "• هجمات الفدية (Ransomware): برمجيات خبيثة تشفر ملفات النظام وتطالب بمبالغ مالية مقابل فك التشفير. التصدي لها يتطلب عزل الأنظمة المصابة فوراً والاعتماد التام على نسخ احتياطية معزولة تماماً (Offline Backups).\n" +
                 "• الهندسة الاجتماعية (Phishing): خداع الضحية للإدلاء ببيانات الدخول الشخصية عن طريق روابط بريدية مزيفة تشبه المواقع الرسمية تماماً.",
          cardFront = "كيف تتفادى ثغرات الـ SQL Injection كلياً؟",
          cardBack = "باستخدام الاستعلامات المُجهزة مسبقاً (Prepared Statements / Parameterized Queries) وتجنب دمج نصوص المدخلات مباشرة.",
          question = "ما هو الإجراء الفوري الأهم عند رصد هجوم نشط لبرمجيات الفدية (Ransomware) في الشبكة؟",
          options = listOf("دفع الفدية فوراً للمهاجمين", "إعادة تشغيل الخوادم بدون إيقاف الاتصال", "عزل وفصل الأنظمة المصابة فوراً عن الشبكة لمنع تفشي التشفير"),
          correctIndex = 2
        ),
        LessonData(
          title = "المستوى الثالث: قيادة الاستجابة للأزمات وبناء الدفاع المتكامل",
          body = "أنت الآن على حافة السيادة السيبرانية. إدارة الحماية للمؤسسات الضخمة تعتمد على مبدأ \"الدفاع متعدد الطبقات\" (Defense in Depth) ومعمارية \"الثقة الصفرية\" (Zero Trust):\n\n" +
                 "١. مبدأ الثقة الصفرية (Zero Trust): لا تثق بأي مستخدم أو جهاز افتراضياً، سواء كان داخل الشبكة أو خارجها. تحقق من الهوية والصلاحية باستمرار في كل طلب.\n" +
                 "٢. الدفاع متعدد الطبقات (Defense in Depth): استخدام جدران الحماية، مع أنظمة كشف التسلل (IDS/IPS)، مع تشفير قواعد البيانات والـ Endpoints.\n" +
                 "٣. فريق الاستجابة للحوادث (Incident Response Team): وجود خطة اتصالية إعلامية واضحة (عبر أدوات مثل سِنوار) تمنع الهلع الإعلامي، وتقدم بيانات صحفية متزنة دون الإضرار بسمعة الشركة.",
          cardFront = "ما هي القاعدة الذهبية لـ Zero Trust؟",
          cardBack = "\"لا تثق بأحد أبداً، وتحقق دائماً\" (Never Trust, Always Verify).",
          question = "ما هي الفلسفة الأساسية خلف نظرية \"الدفاع متعدد الطبقات\" (Defense in Depth)؟",
          options = listOf("الاعتماد على جدار حماية واحد قوي جداً وفقط", "تصميم عدة حواجز أمنية متتالية بحيث إذا انهارت طبقة أمنية تصدت الطبقة التالية للمهاجم", "تشفير كلمات المرور دون فحص بقية الشبكة"),
          correctIndex = 1
        )
      )
    ),
    AcademyTrack(
      id = "programming",
      title = "مسار هندسة وتطوير البرمجيات",
      description = "إتقان كتابة الأكواد، بنية البيانات المتطورة، تصميم المعماريات وقواعد البرمجة النظيفة.",
      icon = Icons.Default.Code,
      lessons = listOf(
        LessonData(
          title = "المستوى الأول: التفكير الخوارزمي وهياكل البيانات الأساسية",
          body = "البرمجة ليست مجرد كتابة كود، بل هي فن حل المشكلات بأسلوب خوارزمي منظم:\n\n" +
                 "• الخوارزمية (Algorithm): سلسلة خطوات منطقية محددة لحل مشكلة معينة.\n" +
                 "• المتغيرات (Variables): صناديق في ذاكرة العشوائية (RAM) لتخزين البيانات أثناء التشغيل.\n" +
                 "• هياكل البيانات الأساسية:\n" +
                 "  ١. المصفوفة (Array): قائمة مرتبة ثابتة الحجم في الذاكرة تتيح الوصول للعناصر بسرعة هائلة.\n" +
                 "  ٢. القائمة الديناميكية (List): مرنة وقابلة للنمو وتقلص الحجم ديناميكياً.\n" +
                 "  ٣. القاموس (Map/Dictionary): تخزين البيانات بصيغة مفتاح وقيمة (Key-Value Key).",
          cardFront = "ما الفرق الأساسي بين الـ Array والـ List؟",
          cardBack = "الـ Array ثابت الحجم والتعامل معه أسرع في الذاكرة، بينما الـ List مرن ويتمدد ديناميكياً لتلقي مدخلات غير محدودة.",
          question = "أي من هياكل البيانات التالية يُفضل استخدامه للبحث عن قيمة مباشرة باستخدام مفتاح فريد؟",
          options = listOf("القائمة المرتبطة Linked List", "القاموس Map (Key-Value)", "المصفوفة الثابتة Array"),
          correctIndex = 1
        ),
        LessonData(
          title = "المستوى الثاني: البرمجة كائنية التوجه (OOP) وأركانها الأربعة",
          body = "البرمجة كائنية التوجه (Object-Oriented Programming) هي المعيار العالمي لبناء تطبيقات قابلة للصيانة والتمدد. ترتكز على أربعة أركان أساسية:\n\n" +
                 "١. التغليف (Encapsulation): تغليف البيانات والدوال داخل كائن واحد (Class) وجعل الخصائص الحساسة خاصة (private) ولا تُمَس إلا من خلال دوال مخصصة.\n" +
                 "٢. الوراثة (Inheritance): توريث خصائص كائن رئيسي (Superclass) لكائنات فرعية لتجنب تكرار الأكواد.\n" +
                 "٣. تعدد الأشكال (Polymorphism): إمكانية تنفيذ دالة واحدة بطرق مختلفة بناءً على نوع الكائن المستدعي لها.\n" +
                 "٤. التجريد (Abstraction): إخفاء التفاصيل المعقدة للنظام وإظهار الدوال والواجهات البسيطة للمستخدم النهائي.",
          cardFront = "ما الفائدة الأساسية من التغليف (Encapsulation)؟",
          cardBack = "حماية حالة الكائنات من العبث الخارجي المباشر والمحافظة على سلامة البيانات.",
          question = "ما هو الركن البرمجي الذي يتيح لفئة (Class) جديدة استخدام أكواد ودوال فئة سابقة والتعديل عليها؟",
          options = listOf("الوراثة (Inheritance)", "التغليف (Encapsulation)", "التجريد (Abstraction)"),
          correctIndex = 0
        ),
        LessonData(
          title = "المستوى الثالث: الكود النظيف ومبادئ SOLID ومعماريات البرمجيات",
          body = "لكي تصبح سيداً حقيقياً في البرمجة، يجب أن تكتب كوداً يسهل على الآخرين قراءته، تعديله وصيانته. هنا نطبق مبادئ SOLID للكود النظيف:\n\n" +
                 "• S - المسؤولية الواحدة (Single Responsibility): كل فئة يجب أن تؤدي مهمة واحدة فقط.\n" +
                 "• O - المفتوح/المغلق (Open/Closed): الكود يجب أن يكون مفتوحاً للتوسيع ومغلقاً للتعديل المباشر.\n" +
                 "• L - استبدال ليسكوف (Liskov Substitution): يجب أن تكون قادراً على استبدال الكلاس الأساسي بالفرعي دون إفساد عمل التطبيق.\n" +
                 "• I - فصل الواجهات (Interface Segregation): تفضيل إنشاء واجهات برمجية صغيرة ومخصصة بدلاً من واجهة واحدة ضخمة مجبرة.\n" +
                 "• D - عكس الاعتمادية (Dependency Inversion): الاعتماد على التجريد والواجهات بدلاً من الكلاسات المحددة مباشرة.\n\n" +
                 "استخدام معمارية الطبقات النظيفة (Clean Architecture) يفصل واجهة المستخدم (Compose/UI) كلياً عن منطق الأعمال وقواعد البيانات لضمان كود مثالي.",
          cardFront = "ما هو مبدأ المسؤولية الواحدة (SRP)؟",
          cardBack = "أن يكون للفئة سبب واحد فقط للتغيير، أي تقوم بمسؤولية واحدة ومحددة جداً.",
          question = "ما الفائدة من فصل واجهة المستخدم (UI) تماماً عن منطق البيانات والـ Database؟",
          options = listOf("تقليص مساحة التخزين في الذاكرة", "تسهيل صيانة الكود، إمكانية استبدال الواجهة وتجربتها بكفاءة ودون المساس بقواعد البيانات", "الحصول على كود يعمل بدون مفسر برمجيات"),
          correctIndex = 1
        )
      )
    )
  )
}

fun getDynamicTracks(context: Context): List<AcademyTrack> {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  val jsonStr = prefs.getString("dynamic_tracks_list", null)
  if (jsonStr == null) {
    val defaults = getDefaultTracks(context)
    saveDynamicTracks(context, defaults)
    return defaults
  }
  val list = mutableListOf<AcademyTrack>()
  try {
    val arr = JSONArray(jsonStr)
    for (i in 0 until arr.length()) {
      val trackObj = arr.getJSONObject(i)
      val lessonsArr = trackObj.getJSONArray("lessons")
      val lessonsList = mutableListOf<LessonData>()
      for (j in 0 until lessonsArr.length()) {
        val lessonObj = lessonsArr.getJSONObject(j)
        val optionsArr = lessonObj.getJSONArray("options")
        val optionsList = mutableListOf<String>()
        for (k in 0 until optionsArr.length()) {
          optionsList.add(optionsArr.getString(k))
        }
        lessonsList.add(
          LessonData(
            title = lessonObj.getString("title"),
            body = lessonObj.getString("body"),
            cardFront = lessonObj.getString("cardFront"),
            cardBack = lessonObj.getString("cardBack"),
            question = lessonObj.getString("question"),
            options = optionsList,
            correctIndex = lessonObj.getInt("correctIndex")
          )
        )
      }
      val iconStr = trackObj.optString("icon_name", "code")
      val icon = if (iconStr == "security") Icons.Default.Security else Icons.Default.Code
      
      list.add(
        AcademyTrack(
          id = trackObj.getString("id"),
          title = trackObj.getString("title"),
          description = trackObj.getString("description"),
          icon = icon,
          lessons = lessonsList
        )
      )
    }
  } catch (e: Exception) {
    e.printStackTrace()
    return getDefaultTracks(context)
  }
  return list
}

fun saveDynamicTracks(context: Context, tracks: List<AcademyTrack>) {
  val prefs = context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE)
  val arr = JSONArray()
  tracks.forEach { track ->
    val trackObj = JSONObject()
    trackObj.put("id", track.id)
    trackObj.put("title", track.title)
    trackObj.put("description", track.description)
    trackObj.put("icon_name", if (track.icon == Icons.Default.Security) "security" else "code")
    
    val lessonsArr = JSONArray()
    track.lessons.forEach { lesson ->
      val lessonObj = JSONObject()
      lessonObj.put("title", lesson.title)
      lessonObj.put("body", lesson.body)
      lessonObj.put("cardFront", lesson.cardFront)
      lessonObj.put("cardBack", lesson.cardBack)
      lessonObj.put("question", lesson.question)
      
      val optionsArr = JSONArray()
      lesson.options.forEach { opt -> optionsArr.put(opt) }
      lessonObj.put("options", optionsArr)
      lessonObj.put("correctIndex", lesson.correctIndex)
      
      lessonsArr.put(lessonObj)
    }
    trackObj.put("lessons", lessonsArr)
    arr.put(trackObj)
  }
  prefs.edit().putString("dynamic_tracks_list", arr.toString()).apply()
}

@Composable
fun AcademyTabScreen() {
  val context = LocalContext.current
  val scrollState = rememberScrollState()
  
  // Track state for score points
  var totalPoints by remember { mutableIntStateOf(getUserPoints(context)) }

  val tracks = remember { mutableStateListOf<AcademyTrack>() }
  LaunchedEffect(Unit) {
    tracks.clear()
    tracks.addAll(getDynamicTracks(context))
  }

  // Detailed education materials to become the master (سيد المجال) of programming and cybersecurity
  val oldTracks = remember {
    listOf(
      AcademyTrack(
        id = "cybersecurity",
        title = "مسار هندسة الأمن السيبراني",
        description = "تعلّم كسر وتأمين الثغرات، حماية البيانات الحساسة، وإدارة الأزمات الأمنية.",
        icon = Icons.Default.Security,
        lessons = listOf(
          LessonData(
            title = "المستوى الأول: ركائز الأمن السيبراني ومفهوم CIA",
            body = "مرحباً بك في طريق السيادة السيبرانية. يرتكز الأمن الرقمي بالكامل على ثلاثة ركائز أساسية تسمى CIA Triad:\n\n" +
                   "١. السرية (Confidentiality): ضمان ألا تقع البيانات في أيدي أشخاص غير مخولين. يتم استخدام التشفير المتماثل (AES) وغير المتماثل (RSA) لتحقيق ذلك.\n" +
                   "٢. السلامة (Integrity): ضمان عدم تعديل البيانات أثناء إرسالها أو تخزينها. يتم استخدام خوارزميات التجزئة (Hashing) مثل SHA-256 لتأكيد السلامة.\n" +
                   "٣. التوافر (Availability): تأمين استمرارية وصول المخولين للبيانات والخدمات، وصد هجمات حجب الخدمة (DDoS).\n\n" +
                   "تذكر دائماً كمهندس سيبراني: الدفاع الحقيقي يبدأ بفهم هذه الركائز الثلاث وتصميم أنظمة تغطيها بالكامل.",
            cardFront = "ما هو الـ CIA في الأمن السيبراني؟",
            cardBack = "هو مثلث الحماية الأساسي: السرية (Confidentiality)، السلامة (Integrity)، والتوافر (Availability).",
            question = "ما هي الخوارزمية المستخدمة لضمان سلامة الملفات (Integrity) وعدم تعديلها؟",
            options = listOf("تشفير الـ AES", "خوارزميات التجزئة SHA-256", "بروتوكول الـ FTP"),
            correctIndex = 1
          ),
          LessonData(
            title = "المستوى الثاني: فحص الثغرات والهجمات الأكثر شيوعاً",
            body = "في هذا المستوى ننتقل لتفصيل الثغرات الأمنية الأساسية وكيف يتم استغلالها وحظرها:\n\n" +
                   "• ثغرة حقن قواعد البيانات (SQL Injection): تحدث عندما يدمج المطور مدخلات المستخدم مباشرة مع لغة الاستعلام SQL دون فحص. يتيح هذا للمخترق استخراج الـ Database بالكامل أو تعديلها.\n" +
                   "• هجمات الفدية (Ransomware): برمجيات خبيثة تشفر ملفات النظام وتطالب بمبالغ مالية مقابل فك التشفير. التصدي لها يتطلب عزل الأنظمة المصابة فوراً والاعتماد التام على نسخ احتياطية معزولة تماماً (Offline Backups).\n" +
                   "• الهندسة الاجتماعية (Phishing): خداع الضحية للإدلاء ببيانات الدخول الشخصية عن طريق روابط بريدية مزيفة تشبه المواقع الرسمية تماماً.",
            cardFront = "كيف تتفادى ثغرات الـ SQL Injection كلياً؟",
            cardBack = "باستخدام الاستعلامات المُجهزة مسبقاً (Prepared Statements / Parameterized Queries) وتجنب دمج نصوص المدخلات مباشرة.",
            question = "ما هو الإجراء الفوري الأهم عند رصد هجوم نشط لبرمجيات الفدية (Ransomware) في الشبكة؟",
            options = listOf("دفع الفدية فوراً للمهاجمين", "إعادة تشغيل الخوادم بدون إيقاف الاتصال", "عزل وفصل الأنظمة المصابة فوراً عن الشبكة لمنع تفشي التشفير"),
            correctIndex = 2
          ),
          LessonData(
            title = "المستوى الثالث: قيادة الاستجابة للأزمات وبناء الدفاع المتكامل",
            body = "أنت الآن على حافة السيادة السيبرانية. إدارة الحماية للمؤسسات الضخمة تعتمد على مبدأ \"الدفاع متعدد الطبقات\" (Defense in Depth) ومعمارية \"الثقة الصفرية\" (Zero Trust):\n\n" +
                   "١. مبدأ الثقة الصفرية (Zero Trust): لا تثق بأي مستخدم أو جهاز افتراضياً، سواء كان داخل الشبكة أو خارجها. تحقق من الهوية والصلاحية باستمرار في كل طلب.\n" +
                   "٢. الدفاع متعدد الطبقات (Defense in Depth): استخدام جدران الحماية، مع أنظمة كشف التسلل (IDS/IPS)، مع تشفير قواعد البيانات والـ Endpoints.\n" +
                   "٣. فريق الاستجابة للحوادث (Incident Response Team): وجود خطة اتصالية إعلامية واضحة (عبر أدوات مثل سِنوار) تمنع الهلع الإعلامي، وتقدم بيانات صحفية متزنة دون الإضرار بسمعة الشركة.",
            cardFront = "ما هي القاعدة الذهبية لـ Zero Trust؟",
            cardBack = "\"لا تثق بأحد أبداً، وتحقق دائماً\" (Never Trust, Always Verify).",
            question = "ما هي الفلسفة الأساسية خلف نظرية \"الدفاع متعدد الطبقات\" (Defense in Depth)؟",
            options = listOf("الاعتماد على جدار حماية واحد قوي جداً وفقط", "تصميم عدة حواجز أمنية متتالية بحيث إذا انهارت طبقة أمنية تصدت الطبقة التالية للمهاجم", "تشفير كلمات المرور دون فحص بقية الشبكة"),
            correctIndex = 1
          )
        )
      ),
      AcademyTrack(
        id = "programming",
        title = "مسار هندسة وتطوير البرمجيات",
        description = "إتقان كتابة الأكواد، بنية البيانات المتطورة، تصميم المعماريات وقواعد البرمجة النظيفة.",
        icon = Icons.Default.Code,
        lessons = listOf(
          LessonData(
            title = "المستوى الأول: التفكير الخوارزمي وهياكل البيانات الأساسية",
            body = "البرمجة ليست مجرد كتابة كود، بل هي فن حل المشكلات بأسلوب خوارزمي منظم:\n\n" +
                   "• الخوارزمية (Algorithm): سلسلة خطوات منطقية محددة لحل مشكلة معينة.\n" +
                   "• المتغيرات (Variables): صناديق في ذاكرة العشوائية (RAM) لتخزين البيانات أثناء التشغيل.\n" +
                   "• هياكل البيانات الأساسية:\n" +
                   "  ١. المصفوفة (Array): قائمة مرتبة ثابتة الحجم في الذاكرة تتيح الوصول للعناصر بسرعة هائلة.\n" +
                   "  ٢. القائمة الديناميكية (List): مرنة وقابلة للنمو وتقلص الحجم ديناميكياً.\n" +
                   "  ٣. القاموس (Map/Dictionary): تخزين البيانات بصيغة مفتاح وقيمة (Key-Value Key).",
            cardFront = "ما الفرق الأساسي بين الـ Array والـ List؟",
            cardBack = "الـ Array ثابت الحجم والتعامل معه أسرع في الذاكرة، بينما الـ List مرن ويتمدد ديناميكياً لتلقي مدخلات غير محدودة.",
            question = "أي من هياكل البيانات التالية يُفضل استخدامه للبحث عن قيمة مباشرة باستخدام مفتاح فريد؟",
            options = listOf("القائمة المرتبطة Linked List", "القاموس Map (Key-Value)", "المصفوفة الثابتة Array"),
            correctIndex = 1
          ),
          LessonData(
            title = "المستوى الثاني: البرمجة كائنية التوجه (OOP) وأركانها الأربعة",
            body = "البرمجة كائنية التوجه (Object-Oriented Programming) هي المعيار العالمي لبناء تطبيقات قابلة للصيانة والتمدد. ترتكز على أربعة أركان أساسية:\n\n" +
                   "١. التغليف (Encapsulation): تغليف البيانات والدوال داخل كائن واحد (Class) وجعل الخصائص الحساسة خاصة (private) ولا تُمَس إلا من خلال دوال مخصصة.\n" +
                   "٢. الوراثة (Inheritance): توريث خصائص كائن رئيسي (Superclass) لكائنات فرعية لتجنب تكرار الأكواد.\n" +
                   "٣. تعدد الأشكال (Polymorphism): إمكانية تنفيذ دالة واحدة بطرق مختلفة بناءً على نوع الكائن المستدعي لها.\n" +
                   "٤. التجريد (Abstraction): إخفاء التفاصيل المعقدة للنظام وإظهار الدوال والواجهات البسيطة للمستخدم النهائي.",
            cardFront = "ما الفائدة الأساسية من التغليف (Encapsulation)؟",
            cardBack = "حماية حالة الكائنات من العبث الخارجي المباشر والمحافظة على سلامة البيانات.",
            question = "ما هو الركن البرمجي الذي يتيح لفئة (Class) جديدة استخدام أكواد ودوال فئة سابقة والتعديل عليها؟",
            options = listOf("الوراثة (Inheritance)", "التغليف (Encapsulation)", "التجريد (Abstraction)"),
            correctIndex = 0
          ),
          LessonData(
            title = "المستوى الثالث: الكود النظيف ومبادئ SOLID ومعماريات البرمجيات",
            body = "لكي تصبح سيداً حقيقياً في البرمجة، يجب أن تكتب كوداً يسهل على الآخرين قراءته، تعديله وصيانته. هنا نطبق مبادئ SOLID للكود النظيف:\n\n" +
                   "• S - المسؤولية الواحدة (Single Responsibility): كل فئة يجب أن تؤدي مهمة واحدة فقط.\n" +
                   "• O - المفتوح/المغلق (Open/Closed): الكود يجب أن يكون مفتوحاً للتوسيع ومغلقاً للتعديل المباشر.\n" +
                   "• L - استبدال ليسكوف (Liskov Substitution): يجب أن تكون قادراً على استبدال الكلاس الأساسي بالفرعي دون إفساد عمل التطبيق.\n" +
                   "• I - فصل الواجهات (Interface Segregation): تفضيل إنشاء واجهات برمجية صغيرة ومخصصة بدلاً من واجهة واحدة ضخمة مجبرة.\n" +
                   "• D - عكس الاعتمادية (Dependency Inversion): الاعتماد على التجريد والواجهات بدلاً من الكلاسات المحددة مباشرة.\n\n" +
                   "استخدام معمارية الطبقات النظيفة (Clean Architecture) يفصل واجهة المستخدم (Compose/UI) كلياً عن منطق الأعمال وقواعد البيانات لضمان كود مثالي.",
            cardFront = "ما هو مبدأ المسؤولية الواحدة (SRP)؟",
            cardBack = "أن يكون للفئة سبب واحد فقط للتغيير، أي تقوم بمسؤولية واحدة ومحددة جداً.",
            question = "ما الفائدة من فصل واجهة المستخدم (UI) تماماً عن منطق البيانات والـ Database؟",
            options = listOf("تقليص مساحة التخزين في الذاكرة", "تسهيل صيانة الكود، إمكانية استبدال الواجهة وتجربتها بكفاءة ودون المساس بقواعد البيانات", "الحصول على كود يعمل بدون مفسر برمجيات"),
            correctIndex = 1
          )
        )
      )
    )
  }

  var activeTrackId by remember { mutableStateOf<String?>(null) }
  var activeLevelIndex by remember { mutableStateOf<Int?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Academy Header
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(R.string.academy_title),
          color = CyberTextPrimary,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold
        )

        // User XP Points Tracker
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CyberTertiary.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = CyberTertiary, modifier = Modifier.size(16.dp))
            Text(
              text = "$totalPoints XP",
              color = CyberTertiary,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
      Text(
        text = stringResource(R.string.academy_subtitle),
        color = CyberTextSecondary,
        fontSize = 13.sp,
        lineHeight = 18.sp
      )
    }

    if (activeTrackId == null) {
      // Tracks Selector Menu
      tracks.forEach { track ->
        Card(
          colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
          border = BorderStroke(1.dp, CyberCardBorder),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { activeTrackId = track.id }
            .testTag("track_card_${track.id}")
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(CyberPrimary.copy(alpha = 0.15f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(track.icon, contentDescription = null, tint = CyberPrimary, modifier = Modifier.size(24.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = track.title,
                color = CyberTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = track.description,
                color = CyberTextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
              )
            }

            Icon(Icons.Default.ArrowBack, contentDescription = null, tint = CyberPrimary, modifier = Modifier.size(20.dp)) // Mirrored for Arabic RTL
          }
        }
      }

      // Check if both tracks are fully completed to show the Certificate
      val totalLevels = tracks.sumOf { it.lessons.size }
      var completedCount = 0
      tracks.forEach { t ->
        t.lessons.forEachIndexed { i, _ ->
          if (getQuizCompleted(context, t.id, i)) completedCount++
        }
      }

      if (totalLevels > 0 && completedCount == totalLevels) {
        // Beautiful Interactive Certificate
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.verticalGradient(
                colors = listOf(Color(0xFFD4AF37), Color(0xFF8B6508)) // Golden Gradient
              )
            )
            .padding(2.dp)
        ) {
          Card(
            colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = Color(0xFFD4AF37), modifier = Modifier.size(48.dp))
              
              Text(
                text = stringResource(R.string.cert_title),
                color = Color(0xFFD4AF37),
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
              )

              val prefs = remember { context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE) }
              val username = prefs.getString("curr_name", "سيد التقنية") ?: "سيد التقنية"

              Text(
                text = username,
                color = CyberTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                modifier = Modifier
                  .background(CyberDarkBg, RoundedCornerShape(4.dp))
                  .padding(horizontal = 16.dp, vertical = 6.dp)
              )

              Text(
                text = stringResource(R.string.cert_body),
                color = CyberTextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
              )

              Divider(color = CyberCardBorder, thickness = 1.dp)

              Text(
                text = stringResource(R.string.cert_footer),
                color = Color(0xFFD4AF37),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      } else {
        // Show progress toward certificate
        Card(
          colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
          border = BorderStroke(1.dp, CyberCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "🏆 تقدمك نحو نيل شهادة السيادة التكنولوجية المعتمدة:",
              color = CyberTextPrimary,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold
            )
            LinearProgressIndicator(
              progress = if (totalLevels > 0) completedCount.toFloat() / totalLevels.toFloat() else 0f,
              color = CyberTertiary,
              trackColor = CyberCardBorder,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
            )
            Text(
              text = "أكملت $completedCount من أصل $totalLevels مستويات للحصول على الشهادة الموقعة باسم سِنوار.",
              color = CyberTextSecondary,
              fontSize = 12.sp
            )
          }
        }
      }
    } else {
      // Levels Sub-menu for the selected track
      val currentTrack = tracks.first { it.id == activeTrackId }
      
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        IconButton(onClick = { 
          activeTrackId = null
          activeLevelIndex = null
        }) {
          Icon(Icons.Default.ArrowForward, contentDescription = "رجوع", tint = CyberPrimary) // Back for RTL
        }
        Text(
          text = currentTrack.title,
          color = CyberTextPrimary,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )
      }

      if (activeLevelIndex == null) {
        // List Levels
        currentTrack.lessons.forEachIndexed { index, lesson ->
          val isDone = getQuizCompleted(context, currentTrack.id, index)
          val isUnlocked = index == 0 || getQuizCompleted(context, currentTrack.id, index - 1)

          Card(
            colors = CardDefaults.cardColors(
              containerColor = if (isUnlocked) CyberDarkSurface else CyberDarkSurface.copy(alpha = 0.5f)
            ),
            border = BorderStroke(1.dp, if (isDone) CyberTertiary else if (isUnlocked) CyberCardBorder else Color.Transparent),
            modifier = Modifier
              .fillMaxWidth()
              .clickable(enabled = isUnlocked) { activeLevelIndex = index }
              .testTag("level_card_${currentTrack.id}_$index")
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(
                    if (isDone) CyberTertiary.copy(alpha = 0.15f)
                    else if (isUnlocked) CyberPrimary.copy(alpha = 0.15f)
                    else CyberCardBorder
                  ),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = if (isDone) Icons.Default.CheckCircle
                                else if (isUnlocked) Icons.Default.PlayArrow
                                else Icons.Default.Lock,
                  contentDescription = null,
                  tint = if (isDone) CyberTertiary else if (isUnlocked) CyberPrimary else CyberTextSecondary,
                  modifier = Modifier.size(20.dp)
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                val levelLabel = when (index) {
                  0 -> stringResource(R.string.level_beginner)
                  1 -> stringResource(R.string.level_intermediate)
                  else -> stringResource(R.string.level_advanced)
                }
                Text(
                  text = levelLabel,
                  color = if (isUnlocked) CyberTextPrimary else CyberTextSecondary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = lesson.title,
                  color = CyberTextSecondary,
                  fontSize = 12.sp
                )
              }

              if (isUnlocked) {
                Text(
                  text = if (isDone) "مكتمل" else "ابدأ",
                  color = if (isDone) CyberTertiary else CyberPrimary,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }
      } else {
        // Study Workspace for Selected Level
        val currentLesson = currentTrack.lessons[activeLevelIndex!!]
        var selectedStudyTab by remember { mutableIntStateOf(0) }

        Card(
          colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
          border = BorderStroke(1.dp, CyberCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Study Workspace Tabs
            TabRow(
              selectedTabIndex = selectedStudyTab,
              containerColor = CyberDarkSurface,
              contentColor = CyberPrimary,
              indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                  modifier = Modifier.tabIndicatorOffset(tabPositions[selectedStudyTab]),
                  color = CyberPrimary
                )
              }
            ) {
              Tab(
                selected = selectedStudyTab == 0,
                onClick = { selectedStudyTab = 0 },
                text = { Text("الدرس والشيفرات", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
              )
              Tab(
                selected = selectedStudyTab == 1,
                onClick = { selectedStudyTab = 1 },
                text = { Text("بطاقات الحفظ", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
              )
              Tab(
                selected = selectedStudyTab == 2,
                onClick = { selectedStudyTab = 2 },
                text = { Text("التقييم الفوري", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
              )
            }

            when (selectedStudyTab) {
              0 -> {
                // Lesson Text Body
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(
                    text = currentLesson.title,
                    color = CyberPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = currentLesson.body,
                    color = CyberTextPrimary,
                    fontSize = 13.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Justify
                  )
                }
              }
              1 -> {
                // Flip Flashcard Section
                var isFlipped by remember { mutableStateOf(false) }

                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Text(
                    text = "اضغط على البطاقة لقلبها واختبار معلوماتك وحفظ المصطلحات الهامة:",
                    color = CyberTextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                  )

                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(150.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(if (isFlipped) CyberPrimary.copy(alpha = 0.1f) else CyberDarkBg)
                      .clickable { isFlipped = !isFlipped }
                      .border(BorderStroke(2.dp, CyberPrimary), RoundedCornerShape(12.dp))
                      .padding(20.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = if (isFlipped) currentLesson.cardBack else currentLesson.cardFront,
                      color = if (isFlipped) CyberSecondary else CyberTextPrimary,
                      fontSize = 14.sp,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                      lineHeight = 20.sp
                    )
                  }

                  Text(
                    text = if (isFlipped) "🔄 اضغط لإظهار السؤال" else "🔄 اضغط لإظهار الشرح والجواب",
                    color = CyberPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
              2 -> {
                // Interactive Quiz Section
                var quizSelectedOption by remember { mutableStateOf<Int?>(null) }
                var quizStatusMessage by remember { mutableStateOf("") }
                var quizSuccess by remember { mutableStateOf<Boolean?>(null) }

                val isQuizCompletedAlready = getQuizCompleted(context, currentTrack.id, activeLevelIndex!!)

                if (isQuizCompletedAlready) {
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    Box(
                      modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(CyberTertiary.copy(alpha = 0.15f)),
                      contentAlignment = Alignment.Center
                    ) {
                      Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyberTertiary, modifier = Modifier.size(32.dp))
                    }

                    Text(
                      text = stringResource(R.string.quiz_pass),
                      color = CyberTertiary,
                      fontSize = 14.sp,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center
                    )

                    Text(
                      text = "لقد حصلت بالفعل على +50 نقطة خبرة لهذا المستوى الحرج.",
                      color = CyberTextSecondary,
                      fontSize = 12.sp
                    )
                  }
                } else {
                  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                      text = currentLesson.question,
                      color = CyberTextPrimary,
                      fontSize = 14.sp,
                      fontWeight = FontWeight.Bold,
                      lineHeight = 20.sp
                    )

                    currentLesson.options.forEachIndexed { optIndex, optionText ->
                      val isCurrentSelection = quizSelectedOption == optIndex
                      Button(
                        onClick = { quizSelectedOption = optIndex },
                        colors = ButtonDefaults.buttonColors(
                          containerColor = if (isCurrentSelection) CyberPrimary.copy(alpha = 0.2f) else CyberDarkBg
                        ),
                        border = BorderStroke(1.dp, if (isCurrentSelection) CyberPrimary else CyberCardBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.Start,
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Box(
                            modifier = Modifier
                              .size(8.dp)
                              .clip(CircleShape)
                              .background(if (isCurrentSelection) CyberPrimary else CyberTextSecondary)
                          )
                          Spacer(modifier = Modifier.width(10.dp))
                          Text(
                            text = optionText,
                            color = CyberTextPrimary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Start
                          )
                        }
                      }
                    }

                    Button(
                      onClick = {
                        if (quizSelectedOption == null) {
                          Toast.makeText(context, "الرجاء تحديد خيار للإجابة أولاً!", Toast.LENGTH_SHORT).show()
                        } else {
                          if (quizSelectedOption == currentLesson.correctIndex) {
                            quizSuccess = true
                            quizStatusMessage = context.getString(R.string.quiz_pass)
                            saveQuizCompleted(context, currentTrack.id, activeLevelIndex!!)
                            totalPoints = getUserPoints(context) // refresh scoreboard
                          } else {
                            quizSuccess = false
                            quizStatusMessage = context.getString(R.string.quiz_fail)
                          }
                        }
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = CyberTertiary),
                      shape = RoundedCornerShape(8.dp),
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Text("تأكيد وإرسال الإجابة", color = CyberDarkBg, fontWeight = FontWeight.Bold)
                    }

                    if (quizSuccess != null) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth()
                          .clip(RoundedCornerShape(8.dp))
                          .background(if (quizSuccess == true) CyberTertiary.copy(alpha = 0.15f) else CyberError.copy(alpha = 0.15f))
                          .border(1.dp, if (quizSuccess == true) CyberTertiary else CyberError, RoundedCornerShape(8.dp))
                          .padding(12.dp)
                      ) {
                        Text(
                          text = quizStatusMessage,
                          color = if (quizSuccess == true) CyberTertiary else CyberError,
                          fontSize = 13.sp,
                          fontWeight = FontWeight.Bold,
                          textAlign = TextAlign.Center,
                          modifier = Modifier.fillMaxWidth()
                        )
                      }
                    }
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              TextButton(onClick = { activeLevelIndex = null }) {
                Text("العودة للمستويات", color = CyberPrimary, fontWeight = FontWeight.Bold)
              }

              if (activeLevelIndex!! < currentTrack.lessons.size - 1) {
                // Next Level button
                val isNextUnlocked = getQuizCompleted(context, currentTrack.id, activeLevelIndex!!)
                TextButton(
                  onClick = { 
                    activeLevelIndex = activeLevelIndex!! + 1
                    selectedStudyTab = 0
                  },
                  enabled = isNextUnlocked
                ) {
                  Text(
                    text = "المستوى التالي",
                    color = if (isNextUnlocked) CyberPrimary else CyberTextSecondary,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

// ========================================================
// 3. COMPLAINTS TAB SCREEN (مركز الشكاوى والبلاغات الأمنية)
// ========================================================

@Composable
fun ComplaintsTabScreen() {
  val context = LocalContext.current
  val scrollState = rememberScrollState()

  val prefs = remember { context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE) }
  val currName = prefs.getString("curr_name", "مجهول") ?: "مجهول"
  val currEmail = prefs.getString("curr_email", "guest@google.com") ?: "guest@google.com"
  val currPhone = prefs.getString("curr_phone", "0000") ?: "0000"

  var compType by remember { mutableStateOf("ثغرة برمجية / تقنية") }
  var compDetails by remember { mutableStateOf("") }
  var isSubmitting by remember { mutableStateOf(false) }
  var submittedCode by remember { mutableStateOf("") }

  val complaintsList = remember { mutableStateListOf<UserComplaint>().apply { addAll(getComplaints(context)) } }

  // Refresh list when screen renders
  LaunchedEffect(Unit) {
    complaintsList.clear()
    complaintsList.addAll(getComplaints(context))
  }

  val categories = listOf(
    "ثغرة برمجية / تقنية",
    "بلاغ عن هجوم سيبراني نشط",
    "شكوى عامة لخدمات المنصة",
    "اقتراح تطوير تكنولوجي",
    "أخرى"
  )
  var expandedDropdown by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Text(
      text = stringResource(R.string.comp_title),
      color = CyberTextPrimary,
      fontSize = 20.sp,
      fontWeight = FontWeight.Bold
    )
    Text(
      text = stringResource(R.string.comp_subtitle),
      color = CyberTextSecondary,
      fontSize = 13.sp,
      lineHeight = 18.sp
    )

    if (submittedCode.isNotEmpty()) {
      // Success Alert
      Card(
        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
        border = BorderStroke(2.dp, CyberTertiary),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Box(
            modifier = Modifier
              .size(50.dp)
              .clip(CircleShape)
              .background(CyberTertiary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyberTertiary, modifier = Modifier.size(28.dp))
          }

          Text(
            text = stringResource(R.string.comp_success),
            color = CyberTertiary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
          )

          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(stringResource(R.string.comp_track_id), color = CyberTextSecondary, fontSize = 13.sp)
            Text(submittedCode, color = CyberPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
          }

          Button(
            onClick = {
              compDetails = ""
              submittedCode = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("تقديم شكوى/بلاغ آخر", fontWeight = FontWeight.Bold)
          }
        }
      }
    } else {
      // Complaint Form Card
      Card(
        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
        border = BorderStroke(1.dp, CyberCardBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Dropdown for categories
          Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = compType,
              onValueChange = {},
              readOnly = true,
              label = { Text(stringResource(R.string.comp_type_label)) },
              textStyle = TextStyle(textDirection = TextDirection.Rtl),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberPrimary,
                unfocusedBorderColor = CyberCardBorder,
                focusedLabelColor = CyberPrimary,
                unfocusedLabelColor = CyberTextSecondary
              ),
              trailingIcon = {
                IconButton(onClick = { expandedDropdown = !expandedDropdown }) {
                  Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = CyberPrimary)
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .clickable { expandedDropdown = true }
            )

            DropdownMenu(
              expanded = expandedDropdown,
              onDismissRequest = { expandedDropdown = false },
              modifier = Modifier
                .fillMaxWidth()
                .background(CyberDarkSurface)
            ) {
              categories.forEach { cat ->
                DropdownMenuItem(
                  text = { Text(cat, color = CyberTextPrimary, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
                  onClick = {
                    compType = cat
                    expandedDropdown = false
                  }
                )
              }
            }
          }

          // Details Field
          OutlinedTextField(
            value = compDetails,
            onValueChange = { compDetails = it },
            label = { Text(stringResource(R.string.comp_desc_label)) },
            textStyle = TextStyle(textDirection = TextDirection.Rtl),
            minLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberPrimary,
              unfocusedBorderColor = CyberCardBorder,
              focusedLabelColor = CyberPrimary,
              unfocusedLabelColor = CyberTextSecondary
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("complaint_details_input")
          )

          Button(
            onClick = {
              if (compDetails.isBlank()) {
                Toast.makeText(context, context.getString(R.string.comp_empty_error), Toast.LENGTH_SHORT).show()
              } else {
                isSubmitting = true
                val generatedId = "SNW-${(1000..9999).random()}"
                val newComplaint = UserComplaint(
                  id = generatedId,
                  name = currName,
                  email = currEmail,
                  phone = currPhone,
                  type = compType,
                  details = compDetails,
                  status = "تحت التحقيق والفرز",
                  date = "اليوم"
                )
                saveComplaint(context, newComplaint)
                
                // update local states
                complaintsList.add(0, newComplaint)
                submittedCode = generatedId
                isSubmitting = false
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = CyberTertiary),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("submit_complaint_button")
          ) {
            if (isSubmitting) {
              CircularProgressIndicator(color = CyberDarkBg, modifier = Modifier.size(20.dp))
            } else {
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(Icons.Default.Send, contentDescription = null, tint = CyberDarkBg, modifier = Modifier.size(18.dp))
                Text(
                  text = stringResource(R.string.comp_submit_btn),
                  color = CyberDarkBg,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }
      }
    }

    // List past complaints submitted by this user
    if (complaintsList.isNotEmpty()) {
      Text(
        text = "📋 بلاغاتك السابقة وقيد المتابعة:",
        color = CyberPrimary,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp)
      )

      complaintsList.forEach { comp ->
        Card(
          colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
          border = BorderStroke(1.dp, CyberCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "البلاغ: ${comp.id}",
                color = CyberTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )

              val statusColor = when (comp.status) {
                "تحت التحقيق والفرز" -> CyberWarning
                "يجري التواصل والحل" -> CyberPrimary
                else -> CyberTertiary
              }
              Text(
                text = comp.status,
                color = statusColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                  .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }

            Text(
              text = "النوع: ${comp.type}",
              color = CyberSecondary,
              fontSize = 12.sp
            )

            Text(
              text = comp.details,
              color = CyberTextSecondary,
              fontSize = 12.sp,
              lineHeight = 16.sp
            )
          }
        }
      }
    }
  }
}

// ========================================================
// 4. ADMIN TAB SCREEN (لوحة تحكم المشرف - سنوار)
// ========================================================

@Composable
fun AdminTabScreen() {
  val context = LocalContext.current
  val scrollState = rememberScrollState()
  val prefs = remember { context.getSharedPreferences("senwar_prefs", Context.MODE_PRIVATE) }

  // Access check state
  var hasAccess by remember { mutableStateOf(false) }
  var adminPasscode by remember { mutableStateOf("") }

  // Admin dynamic states
  var adminAlertText by remember { mutableStateOf(prefs.getString("admin_alert_title", "تنبيه نشط: حملة هندسة اجتماعية وتصيد تستهدف القطاع المالي والمصرفي") ?: "") }
  var adminAlertTime by remember { mutableStateOf(prefs.getString("admin_alert_time", "تحديث عاجل قبل قليل • إشراف سنوار") ?: "") }

  // Load registered users, complaints, and tracks for admin panels
  val registeredUsers = remember { mutableStateListOf<RegisteredUser>().apply { addAll(getRegisteredUsers(context)) } }
  val allComplaints = remember { mutableStateListOf<UserComplaint>().apply { addAll(getComplaints(context)) } }
  var selectedEditingTrackId by remember { mutableStateOf<String?>(null) }
  val dynamicTracksList = remember { mutableStateListOf<AcademyTrack>() }

  // Refresh lists
  LaunchedEffect(hasAccess) {
    if (hasAccess) {
      registeredUsers.clear()
      registeredUsers.addAll(getRegisteredUsers(context))
      allComplaints.clear()
      allComplaints.addAll(getComplaints(context))
      dynamicTracksList.clear()
      dynamicTracksList.addAll(getDynamicTracks(context))
    }
  }

  if (!hasAccess) {
    // Secret verification login screen for the admin
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      contentAlignment = Alignment.Center
    ) {
      Card(
        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
        border = BorderStroke(1.dp, CyberCardBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = CyberPrimary, modifier = Modifier.size(54.dp))
          
          Text(
            text = "الولوج الآمن للوحة التحكم السيادية",
            color = CyberTextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
          )

          Text(
            text = "خاص بمالك التطبيق (سِنوار). أدخل الرمز السري للتحكم بالشكاوى، رؤية بيانات المستخدمين، وتعديل المحتوى.",
            color = CyberTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
          )

          OutlinedTextField(
            value = adminPasscode,
            onValueChange = { adminPasscode = it },
            label = { Text("الرمز السري للإدارة (رمز التبسيط: 1990)") },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = CyberPrimary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberPrimary,
              unfocusedBorderColor = CyberCardBorder,
              focusedLabelColor = CyberPrimary,
              unfocusedLabelColor = CyberTextSecondary
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_pass_input")
          )

          Button(
            onClick = {
              if (adminPasscode == "1990") {
                hasAccess = true
              } else {
                Toast.makeText(context, "الرمز السري غير صحيح!", Toast.LENGTH_SHORT).show()
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_login_submit")
          ) {
            Text("فك تشفير والولوج اللوحة", color = CyberDarkBg, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  } else {
    // Verified Admin Dashboard UI
    var activeAdminSubTab by remember { mutableIntStateOf(0) }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = stringResource(R.string.admin_title),
            color = CyberTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = stringResource(R.string.admin_subtitle),
            color = CyberTextSecondary,
            fontSize = 12.sp
          )
        }

        // Logout Admin Panel button
        IconButton(onClick = { hasAccess = false; adminPasscode = "" }) {
          Icon(Icons.Default.Logout, contentDescription = "تسجيل خروج المشرف", tint = CyberError)
        }
      }

      // Stats Quick Overview Cards
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Registered Users Counter Card
        Card(
          colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
          border = BorderStroke(1.dp, CyberCardBorder),
          modifier = Modifier.weight(1f)
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text("المشتركون الموثقون", color = CyberTextSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
            Text("${registeredUsers.size}", color = CyberPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black)
          }
        }

        // Active Complaints Counter Card
        Card(
          colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
          border = BorderStroke(1.dp, CyberCardBorder),
          modifier = Modifier.weight(1f)
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text("بلاغات وشكاوى النشطة", color = CyberTextSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
            Text("${allComplaints.size}", color = CyberWarning, fontSize = 24.sp, fontWeight = FontWeight.Black)
          }
        }
      }

      // Tab switcher inside Admin dashboard
      TabRow(
        selectedTabIndex = activeAdminSubTab,
        containerColor = CyberDarkSurface,
        contentColor = CyberPrimary,
        indicator = { tabPositions ->
          TabRowDefaults.SecondaryIndicator(
            modifier = Modifier.tabIndicatorOffset(tabPositions[activeAdminSubTab]),
            color = CyberPrimary
          )
        }
      ) {
        Tab(
          selected = activeAdminSubTab == 0,
          onClick = { activeAdminSubTab = 0 },
          text = { Text(stringResource(R.string.admin_tab_users), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        )
        Tab(
          selected = activeAdminSubTab == 1,
          onClick = { activeAdminSubTab = 1 },
          text = { Text(stringResource(R.string.admin_tab_complaints), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        )
        Tab(
          selected = activeAdminSubTab == 2,
          onClick = { activeAdminSubTab = 2 },
          text = { Text(stringResource(R.string.admin_tab_content), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        )
      }

      when (activeAdminSubTab) {
        0 -> {
          // SUB-TAB: Registered Users List
          if (registeredUsers.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = stringResource(R.string.admin_empty_users),
                color = CyberTextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
              )
            }
          } else {
            registeredUsers.forEach { user ->
              Card(
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(text = user.name, color = CyberTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(CyberTertiary.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                      Text("موثق بالكامل", color = CyberTertiary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                  
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = CyberPrimary, modifier = Modifier.size(14.dp))
                    Text(text = user.phone, color = CyberTextSecondary, fontSize = 12.sp)
                  }

                  Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(Icons.Default.Mail, contentDescription = null, tint = CyberPrimary, modifier = Modifier.size(14.dp))
                    Text(text = user.email, color = CyberTextSecondary, fontSize = 12.sp)
                  }
                }
              }
            }
          }
        }
        1 -> {
          // SUB-TAB: Dispatch Complaints & Manage ticket status
          if (allComplaints.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = stringResource(R.string.admin_empty_complaints),
                color = CyberTextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
              )
            }
          } else {
            allComplaints.forEach { comp ->
              Card(
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(text = "البلاغ: ${comp.id}", color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                      text = comp.status,
                      color = CyberPrimary,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier
                        .background(CyberPrimary.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                  }

                  Text(text = "صاحب الشكوى: ${comp.name} (${comp.phone})", color = CyberTextSecondary, fontSize = 12.sp)
                  Text(text = "النوع: ${comp.type}", color = CyberSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  Text(text = "التفاصيل: ${comp.details}", color = CyberTextPrimary, fontSize = 12.sp, lineHeight = 16.sp)

                  Divider(color = CyberCardBorder, thickness = 1.dp)

                  Text(text = "تحويل وتعديل حالة معالجة البلاغ:", color = CyberTextSecondary, fontSize = 11.sp)

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    // Convert to Pending
                    Button(
                      onClick = {
                        updateComplaintStatus(context, comp.id, "تحت التحقيق والفرز")
                        allComplaints.clear()
                        allComplaints.addAll(getComplaints(context))
                        Toast.makeText(context, "تم تحويل الحالة إلى الفرز", Toast.LENGTH_SHORT).show()
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = CyberWarning),
                      shape = RoundedCornerShape(4.dp),
                      modifier = Modifier.weight(1f),
                      contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                      Text("فرز قيد التحقق", fontSize = 10.sp, color = CyberDarkBg, fontWeight = FontWeight.Bold)
                    }

                    // Convert to In Progress
                    Button(
                      onClick = {
                        updateComplaintStatus(context, comp.id, "يجري التواصل والحل")
                        allComplaints.clear()
                        allComplaints.addAll(getComplaints(context))
                        Toast.makeText(context, "تم تحويل الحالة إلى قيد الحل والتواصل", Toast.LENGTH_SHORT).show()
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
                      shape = RoundedCornerShape(4.dp),
                      modifier = Modifier.weight(1f),
                      contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                      Text("تواصل قيد المعالجة", fontSize = 10.sp, color = CyberDarkBg, fontWeight = FontWeight.Bold)
                    }

                    // Convert to Solved
                    Button(
                      onClick = {
                        updateComplaintStatus(context, comp.id, "تم الحل بنجاح")
                        allComplaints.clear()
                        allComplaints.addAll(getComplaints(context))
                        Toast.makeText(context, "تم وضع علامة محلول بنجاح", Toast.LENGTH_SHORT).show()
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = CyberTertiary),
                      shape = RoundedCornerShape(4.dp),
                      modifier = Modifier.weight(1f),
                      contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                      Text("تم الحل بنجاح", fontSize = 10.sp, color = CyberDarkBg, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }
          }
        }
        2 -> {
          // SUB-TAB: Dynamic Content Manager (Modifies alert banner & Academy Courses/Lessons)
          var showTrackForm by remember { mutableStateOf(false) }
          var editingTrackId by remember { mutableStateOf<String?>(null) }
          var trackTitle by remember { mutableStateOf("") }
          var trackDescription by remember { mutableStateOf("") }
          var trackIconSelection by remember { mutableStateOf("code") }

          var showLessonForm by remember { mutableStateOf(false) }
          var editingLessonIndex by remember { mutableStateOf<Int?>(null) }
          var lessonTitle by remember { mutableStateOf("") }
          var lessonBody by remember { mutableStateOf("") }
          var lessonCardFront by remember { mutableStateOf("") }
          var lessonCardBack by remember { mutableStateOf("") }
          var lessonQuestion by remember { mutableStateOf("") }
          var lessonOpt1 by remember { mutableStateOf("") }
          var lessonOpt2 by remember { mutableStateOf("") }
          var lessonOpt3 by remember { mutableStateOf("") }
          var lessonCorrectIdx by remember { mutableIntStateOf(0) }

          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            // Card 1: Alert Banner Editor
            Card(
              colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
              border = BorderStroke(1.dp, CyberCardBorder),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Text(
                  text = "تعديل تنبيه الطوارئ النشط بالصفحة الرئيسية:",
                  color = CyberPrimary,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                  value = adminAlertText,
                  onValueChange = { adminAlertText = it },
                  label = { Text("عنوان التنبيه الطارئ") },
                  textStyle = TextStyle(textDirection = TextDirection.Rtl),
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberPrimary,
                    unfocusedBorderColor = CyberCardBorder
                  ),
                  modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                  value = adminAlertTime,
                  onValueChange = { adminAlertTime = it },
                  label = { Text("زمن وتذييل التنبيه") },
                  textStyle = TextStyle(textDirection = TextDirection.Rtl),
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberPrimary,
                    unfocusedBorderColor = CyberCardBorder
                  ),
                  modifier = Modifier.fillMaxWidth()
                )

                Button(
                  onClick = {
                    prefs.edit()
                      .putString("admin_alert_title", adminAlertText)
                      .putString("admin_alert_time", adminAlertTime)
                      .apply()
                    Toast.makeText(context, context.getString(R.string.admin_news_updated), Toast.LENGTH_SHORT).show()
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = CyberTertiary),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_admin_alert")
                ) {
                  Text(
                    text = stringResource(R.string.admin_update_news),
                    color = CyberDarkBg,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }

            // Card 2: Dynamic Course and Lesson Editor
            if (selectedEditingTrackId != null) {
              val trackToEdit = dynamicTracksList.firstOrNull { it.id == selectedEditingTrackId }
              if (trackToEdit == null) {
                selectedEditingTrackId = null
              } else {
                Card(
                  colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                  border = BorderStroke(1.dp, CyberCardBorder),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Text(
                        text = "إدارة دروس: ${trackToEdit.title}",
                        color = CyberPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                      )
                      IconButton(onClick = { selectedEditingTrackId = null }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = CyberPrimary)
                      }
                    }

                    Divider(color = CyberCardBorder, thickness = 1.dp)

                    if (showLessonForm) {
                      Text(
                        text = if (editingLessonIndex == null) "➕ إضافة درس جديد" else "✏️ تعديل الدرس",
                        color = CyberSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                      )

                      OutlinedTextField(
                        value = lessonTitle,
                        onValueChange = { lessonTitle = it },
                        label = { Text("عنوان الدرس") },
                        textStyle = TextStyle(textDirection = TextDirection.Rtl),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                      )

                      OutlinedTextField(
                        value = lessonBody,
                        onValueChange = { lessonBody = it },
                        label = { Text("المحتوى العلمي والشيفرات") },
                        minLines = 3,
                        textStyle = TextStyle(textDirection = TextDirection.Rtl),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                      )

                      OutlinedTextField(
                        value = lessonCardFront,
                        onValueChange = { lessonCardFront = it },
                        label = { Text("وجه بطاقة الحفظ (السؤال/المصطلح)") },
                        textStyle = TextStyle(textDirection = TextDirection.Rtl),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                      )

                      OutlinedTextField(
                        value = lessonCardBack,
                        onValueChange = { lessonCardBack = it },
                        label = { Text("ظهر بطاقة الحفظ (الجواب/الشرح)") },
                        textStyle = TextStyle(textDirection = TextDirection.Rtl),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                      )

                      OutlinedTextField(
                        value = lessonQuestion,
                        onValueChange = { lessonQuestion = it },
                        label = { Text("سؤال التقييم الفوري") },
                        textStyle = TextStyle(textDirection = TextDirection.Rtl),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                      )

                      OutlinedTextField(
                        value = lessonOpt1,
                        onValueChange = { lessonOpt1 = it },
                        label = { Text("الخيار الأول") },
                        textStyle = TextStyle(textDirection = TextDirection.Rtl),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                      )

                      OutlinedTextField(
                        value = lessonOpt2,
                        onValueChange = { lessonOpt2 = it },
                        label = { Text("الخيار الثاني") },
                        textStyle = TextStyle(textDirection = TextDirection.Rtl),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                      )

                      OutlinedTextField(
                        value = lessonOpt3,
                        onValueChange = { lessonOpt3 = it },
                        label = { Text("الخيار الثالث") },
                        textStyle = TextStyle(textDirection = TextDirection.Rtl),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                      )

                      Text("الخيار الصحيح:", color = CyberTextSecondary, fontSize = 12.sp)
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        listOf("خيار ١", "خيار ٢", "خيار ٣").forEachIndexed { index, name ->
                          val isSelected = lessonCorrectIdx == index
                          Button(
                            onClick = { lessonCorrectIdx = index },
                            colors = ButtonDefaults.buttonColors(
                              containerColor = if (isSelected) CyberPrimary else CyberDarkBg
                            ),
                            border = BorderStroke(1.dp, CyberCardBorder),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f)
                          ) {
                            Text(name, color = if (isSelected) CyberDarkBg else CyberTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                          }
                        }
                      }

                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        Button(
                          onClick = {
                            if (lessonTitle.isBlank() || lessonBody.isBlank() || lessonCardFront.isBlank() ||
                              lessonCardBack.isBlank() || lessonQuestion.isBlank() ||
                              lessonOpt1.isBlank() || lessonOpt2.isBlank() || lessonOpt3.isBlank()
                            ) {
                              Toast.makeText(context, "الرجاء ملء جميع حقول الدرس!", Toast.LENGTH_SHORT).show()
                            } else {
                              val newLesson = LessonData(
                                title = lessonTitle,
                                body = lessonBody,
                                cardFront = lessonCardFront,
                                cardBack = lessonCardBack,
                                question = lessonQuestion,
                                options = listOf(lessonOpt1, lessonOpt2, lessonOpt3),
                                correctIndex = lessonCorrectIdx
                              )
                              val currentLessons = trackToEdit.lessons.toMutableList()
                              if (editingLessonIndex == null) {
                                currentLessons.add(newLesson)
                                Toast.makeText(context, "تم إضافة الدرس بنجاح", Toast.LENGTH_SHORT).show()
                              } else {
                                currentLessons[editingLessonIndex!!] = newLesson
                                Toast.makeText(context, "تم تعديل الدرس بنجاح", Toast.LENGTH_SHORT).show()
                              }
                              
                              val updatedTrack = trackToEdit.copy(lessons = currentLessons)
                              val updatedTracksList = dynamicTracksList.map { if (it.id == trackToEdit.id) updatedTrack else it }
                              saveDynamicTracks(context, updatedTracksList)
                              
                              dynamicTracksList.clear()
                              dynamicTracksList.addAll(updatedTracksList)
                              
                              // Reset fields and form
                              showLessonForm = false
                              editingLessonIndex = null
                              lessonTitle = ""
                              lessonBody = ""
                              lessonCardFront = ""
                              lessonCardBack = ""
                              lessonQuestion = ""
                              lessonOpt1 = ""
                              lessonOpt2 = ""
                              lessonOpt3 = ""
                              lessonCorrectIdx = 0
                            }
                          },
                          colors = ButtonDefaults.buttonColors(containerColor = CyberTertiary),
                          shape = RoundedCornerShape(4.dp),
                          modifier = Modifier.weight(1f)
                        ) {
                          Text("حفظ الدرس", color = CyberDarkBg, fontWeight = FontWeight.Bold)
                        }

                        Button(
                          onClick = {
                            showLessonForm = false
                            editingLessonIndex = null
                            lessonTitle = ""
                            lessonBody = ""
                            lessonCardFront = ""
                            lessonCardBack = ""
                            lessonQuestion = ""
                            lessonOpt1 = ""
                            lessonOpt2 = ""
                            lessonOpt3 = ""
                            lessonCorrectIdx = 0
                          },
                          colors = ButtonDefaults.buttonColors(containerColor = CyberError),
                          shape = RoundedCornerShape(4.dp),
                          modifier = Modifier.weight(1f)
                        ) {
                          Text("إلغاء", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                      }
                    } else {
                      Button(
                        onClick = { showLessonForm = true; editingLessonIndex = null },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                      ) {
                        Row(
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Icon(Icons.Default.Add, contentDescription = null, tint = CyberDarkBg, modifier = Modifier.size(16.dp))
                          Text("إضافة درس جديد لهذا الكورس", color = CyberDarkBg, fontWeight = FontWeight.Bold)
                        }
                      }
                    }

                    Divider(color = CyberCardBorder, thickness = 1.dp)

                    Text("الدروس الحالية:", color = CyberTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    if (trackToEdit.lessons.isEmpty()) {
                      Text("لا توجد دروس مضافة لهذا الكورس حتى الآن.", color = CyberTextSecondary, fontSize = 11.sp, fontStyle = FontStyle.Italic)
                    } else {
                      trackToEdit.lessons.forEachIndexed { lIdx, lesson ->
                        Card(
                          colors = CardDefaults.cardColors(containerColor = CyberDarkBg),
                          border = BorderStroke(1.dp, CyberCardBorder),
                          modifier = Modifier.fillMaxWidth()
                        ) {
                          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = lesson.title, color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(text = lesson.body, color = CyberTextSecondary, fontSize = 11.sp, maxLines = 2)
                            
                            Row(
                              modifier = Modifier.fillMaxWidth(),
                              horizontalArrangement = Arrangement.End,
                              verticalAlignment = Alignment.CenterVertically
                            ) {
                              TextButton(
                                onClick = {
                                  editingLessonIndex = lIdx
                                  lessonTitle = lesson.title
                                  lessonBody = lesson.body
                                  lessonCardFront = lesson.cardFront
                                  lessonCardBack = lesson.cardBack
                                  lessonQuestion = lesson.question
                                  lessonOpt1 = lesson.options.getOrNull(0) ?: ""
                                  lessonOpt2 = lesson.options.getOrNull(1) ?: ""
                                  lessonOpt3 = lesson.options.getOrNull(2) ?: ""
                                  lessonCorrectIdx = lesson.correctIndex
                                  showLessonForm = true
                                }
                              ) {
                                Text("تعديل", color = CyberPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                              }

                              Spacer(modifier = Modifier.width(8.dp))

                              TextButton(
                                onClick = {
                                  val currentLessons = trackToEdit.lessons.toMutableList()
                                  currentLessons.removeAt(lIdx)
                                  val updatedTrack = trackToEdit.copy(lessons = currentLessons)
                                  val updatedTracksList = dynamicTracksList.map { if (it.id == trackToEdit.id) updatedTrack else it }
                                  saveDynamicTracks(context, updatedTracksList)
                                  
                                  dynamicTracksList.clear()
                                  dynamicTracksList.addAll(updatedTracksList)
                                  
                                  Toast.makeText(context, "تم حذف الدرس بنجاح", Toast.LENGTH_SHORT).show()
                                }
                              ) {
                                Text("حذف", color = CyberError, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                              }
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            } else {
              // Otherwise, show list of Tracks
              Card(
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Text(
                    text = "إدارة الكورسات والمسارات الأكاديمية:",
                    color = CyberPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                  )

                  if (showTrackForm) {
                    Text(
                      text = if (editingTrackId == null) "➕ إضافة مسار أكاديمي جديد" else "✏️ تعديل بيانات المسار",
                      color = CyberSecondary,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                      value = trackTitle,
                      onValueChange = { trackTitle = it },
                      label = { Text("اسم المسار (مثال: مسار الذكاء الاصطناعي)") },
                      textStyle = TextStyle(textDirection = TextDirection.Rtl),
                      colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                      modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                      value = trackDescription,
                      onValueChange = { trackDescription = it },
                      label = { Text("وصف الكورس واهدافه") },
                      textStyle = TextStyle(textDirection = TextDirection.Rtl),
                      colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberPrimary, unfocusedBorderColor = CyberCardBorder),
                      modifier = Modifier.fillMaxWidth()
                    )

                    Text("أيقونة المسار:", color = CyberTextSecondary, fontSize = 12.sp)
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      val isCode = trackIconSelection == "code"
                      val isSec = trackIconSelection == "security"

                      Button(
                        onClick = { trackIconSelection = "code" },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isCode) CyberPrimary else CyberDarkBg),
                        border = BorderStroke(1.dp, CyberCardBorder),
                        modifier = Modifier.weight(1f)
                      ) {
                        Row(
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Icon(Icons.Default.Code, contentDescription = null, tint = if (isCode) CyberDarkBg else CyberPrimary)
                          Text("برمجة", color = if (isCode) CyberDarkBg else CyberTextPrimary, fontSize = 11.sp)
                        }
                      }

                      Button(
                        onClick = { trackIconSelection = "security" },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isSec) CyberPrimary else CyberDarkBg),
                        border = BorderStroke(1.dp, CyberCardBorder),
                        modifier = Modifier.weight(1f)
                      ) {
                        Row(
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Icon(Icons.Default.Security, contentDescription = null, tint = if (isSec) CyberDarkBg else CyberPrimary)
                          Text("أمن سيبراني", color = if (isSec) CyberDarkBg else CyberTextPrimary, fontSize = 11.sp)
                        }
                      }
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Button(
                        onClick = {
                          if (trackTitle.isBlank() || trackDescription.isBlank()) {
                            Toast.makeText(context, "الرجاء تعبئة اسم ووصف الكورس!", Toast.LENGTH_SHORT).show()
                          } else {
                            val finalId = editingTrackId ?: "track_${UUID.randomUUID().toString().take(6)}"
                            val matchedIcon = if (trackIconSelection == "security") Icons.Default.Security else Icons.Default.Code
                            
                            if (editingTrackId == null) {
                              // Add new track
                              val newTrack = AcademyTrack(
                                id = finalId,
                                title = trackTitle,
                                description = trackDescription,
                                icon = matchedIcon,
                                lessons = emptyList()
                              )
                              val newList = dynamicTracksList + newTrack
                              saveDynamicTracks(context, newList)
                              dynamicTracksList.clear()
                              dynamicTracksList.addAll(newList)
                              Toast.makeText(context, "تم إضافة الكورس بنجاح", Toast.LENGTH_SHORT).show()
                            } else {
                              // Edit existing track
                              val updatedList = dynamicTracksList.map {
                                if (it.id == finalId) {
                                  it.copy(title = trackTitle, description = trackDescription, icon = matchedIcon)
                                } else {
                                  it
                                }
                              }
                              saveDynamicTracks(context, updatedList)
                              dynamicTracksList.clear()
                              dynamicTracksList.addAll(updatedList)
                              Toast.makeText(context, "تم تعديل الكورس بنجاح", Toast.LENGTH_SHORT).show()
                            }

                            // Reset states
                            showTrackForm = false
                            editingTrackId = null
                            trackTitle = ""
                            trackDescription = ""
                            trackIconSelection = "code"
                          }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberTertiary),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f)
                      ) {
                        Text("حفظ التغييرات", color = CyberDarkBg, fontWeight = FontWeight.Bold)
                      }

                      Button(
                        onClick = {
                          showTrackForm = false
                          editingTrackId = null
                          trackTitle = ""
                          trackDescription = ""
                          trackIconSelection = "code"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberError),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f)
                      ) {
                        Text("إلغاء", color = Color.White, fontWeight = FontWeight.Bold)
                      }
                    }
                  } else {
                    Button(
                      onClick = { showTrackForm = true; editingTrackId = null },
                      colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
                      shape = RoundedCornerShape(8.dp),
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = CyberDarkBg, modifier = Modifier.size(16.dp))
                        Text("إضافة كورس (مسار تعليمي) جديد", color = CyberDarkBg, fontWeight = FontWeight.Bold)
                      }
                    }
                  }

                  Divider(color = CyberCardBorder, thickness = 1.dp)

                  Text("قائمة الكورسات الحالية:", color = CyberTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                  if (dynamicTracksList.isEmpty()) {
                    Text("لا توجد كورسات مضافة حالياً في الأكاديمية.", color = CyberTextSecondary, fontSize = 11.sp, fontStyle = FontStyle.Italic)
                  } else {
                    dynamicTracksList.forEach { track ->
                      Card(
                        colors = CardDefaults.cardColors(containerColor = CyberDarkBg),
                        border = BorderStroke(1.dp, CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                      ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                          ) {
                            Row(
                              horizontalArrangement = Arrangement.spacedBy(8.dp),
                              verticalAlignment = Alignment.CenterVertically
                            ) {
                              Icon(track.icon, contentDescription = null, tint = CyberPrimary, modifier = Modifier.size(20.dp))
                              Text(text = track.title, color = CyberTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            
                            Box(
                              modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyberSecondary.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                              Text("${track.lessons.size} دروس", color = CyberSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                          }

                          Text(text = track.description, color = CyberTextSecondary, fontSize = 11.sp, maxLines = 2)

                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                          ) {
                            Button(
                              onClick = { selectedEditingTrackId = track.id },
                              colors = ButtonDefaults.buttonColors(containerColor = CyberSecondary.copy(alpha = 0.2f)),
                              border = BorderStroke(1.dp, CyberSecondary),
                              shape = RoundedCornerShape(4.dp),
                              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                              Text("إدارة الدروس (${track.lessons.size})", color = CyberSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Row(
                              horizontalArrangement = Arrangement.spacedBy(4.dp),
                              verticalAlignment = Alignment.CenterVertically
                            ) {
                              TextButton(
                                onClick = {
                                  editingTrackId = track.id
                                  trackTitle = track.title
                                  trackDescription = track.description
                                  trackIconSelection = if (track.icon == Icons.Default.Security) "security" else "code"
                                  showTrackForm = true
                                }
                              ) {
                                Text("تعديل الاسم", color = CyberPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                              }

                              TextButton(
                                onClick = {
                                  val updated = dynamicTracksList.filter { it.id != track.id }
                                  saveDynamicTracks(context, updated)
                                  dynamicTracksList.clear()
                                  dynamicTracksList.addAll(updated)
                                  Toast.makeText(context, "تم حذف الكورس بنجاح", Toast.LENGTH_SHORT).show()
                                }
                              ) {
                                Text("حذف", color = CyberError, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                              }
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
