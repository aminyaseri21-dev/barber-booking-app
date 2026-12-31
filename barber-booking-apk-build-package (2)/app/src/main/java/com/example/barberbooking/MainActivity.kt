package com.example.barberbooking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Brand = Color(0xFFC5A46D)
private val BrandDark = Color(0xFF9A7540)
private val Ink = Color(0xFF101C18)
private val InkSoft = Color(0xFF263A32)
private val Canvas = Color(0xFFF3F4F0)
private val CardWhite = Color(0xFFFFFFFF)
private val Muted = Color(0xFF777D79)
private val Green = Color(0xFF174B3B)
private val GreenPale = Color(0xFFE7F0EA)
private val Line = Color(0xFFE8E4DC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BarberBookingApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarberBookingApp() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var token by remember { mutableStateOf(TokenVault.read(context)) }
    var userRole by remember { mutableStateOf(TokenVault.readRole(context)) }
    var barberAppointments by remember { mutableStateOf<List<BarberAppointmentDto>>(emptyList()) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var services by remember { mutableStateOf<List<ServiceDto>>(emptyList()) }
    var staff by remember { mutableStateOf<List<StaffDto>>(emptyList()) }
    var appointments by remember { mutableStateOf<List<AppointmentDto>>(emptyList()) }
    var selectedService by remember { mutableStateOf<ServiceDto?>(null) }
    var selectedBarber by remember { mutableStateOf<StaffDto?>(null) }
    var selectedTime by remember { mutableStateOf("17:30") }
    var selectedDate by remember { mutableStateOf(LocalDate.now().plusDays(1)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    val demoMode = token?.startsWith("DEMO_") == true
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE، d MMMM yyyy", Locale("fa", "IR")) }

    fun enterDemo(role: String) {
        val normalizedPhone = phone.filter { it.isDigit() }
        if (normalizedPhone.length !in 10..15) {
            message = "شماره موبایل را به‌درستی وارد کنید."
            return
        }
        if (pin.length !in 4..8 || !pin.all(Char::isDigit)) {
            message = "رمز ورود باید ۴ تا ۸ رقم باشد."
            return
        }
        if (!TokenVault.authenticateLocal(context, normalizedPhone, pin, role)) {
            message = "رمز ورود اشتباه است. اگر قبلاً حساب ساخته‌اید، رمز قبلی را وارد کنید."
            return
        }
        phone = normalizedPhone
        userRole = role
        val localToken = "DEMO_$role"
        TokenVault.save(context, localToken, role)
        token = localToken
        tab = 0
        message = "ورود با موفقیت انجام شد."
    }

    fun loadData(auth: String) {
        scope.launch {
            busy = true
            try {
                if (auth.startsWith("DEMO_")) {
                    services = listOf(
                        ServiceDto("demo-haircut", "demo-salon", "کوتاهی و استایل مو", "کوتاهی، فرم‌دهی و حالت‌دهی مو", 150000, 30),
                        ServiceDto("demo-beard", "demo-salon", "اصلاح و فرم ریش", "اصلاح حرفه‌ای و مرتب‌سازی ریش", 90000, 20),
                        ServiceDto("demo-complete", "demo-salon", "پکیج VIP مو و ریش", "کوتاهی مو به همراه اصلاح ریش", 220000, 50),
                        ServiceDto("demo-fade", "demo-salon", "فید تخصصی", "سایه‌زنی و فید حرفه‌ای", 180000, 40)
                    )
                    staff = listOf(StaffDto("demo-barber", "demo-salon", "آرایشگر ارشد"))
                    selectedService = selectedService ?: services.first()
                    selectedBarber = selectedBarber ?: staff.first()
                    message = "حساب محلی فعال است؛ اطلاعات این نشست روی همین دستگاه نگهداری می‌شوند."
                    return@launch
                }
                services = ApiClient.api.services().data.orEmpty()
                staff = ApiClient.api.staff().data.orEmpty()
                selectedService = selectedService ?: services.firstOrNull()
                selectedBarber = selectedBarber ?: staff.firstOrNull()
                if (userRole == "CUSTOMER") appointments = ApiClient.api.myAppointments("Bearer $auth").data.orEmpty()
                else barberAppointments = ApiClient.api.barberAppointments("Bearer $auth").data.orEmpty()
                message = "اطلاعات با موفقیت دریافت شد."
            } catch (e: Exception) {
                message = "خطا در دریافت اطلاعات: ${e.message ?: "اتصال برقرار نشد"}"
            } finally { busy = false }
        }
    }

    LaunchedEffect(token) {
        token?.let { if (services.isEmpty() && !busy) loadData(it) }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Green, onPrimary = Color.White, secondary = Brand, background = Canvas,
            surface = CardWhite, onSurface = Ink, outline = Line
        ),
        typography = Typography(
            headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            titleLarge = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            titleMedium = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        )
    ) {
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
            Scaffold(
                containerColor = Canvas,
                topBar = {
                    if (token != null) {
                        Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF0D211A), Color(0xFF1D3D30)))).padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 19.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("N O B A T I N O  /  MEN’S CLUB", color = Brand, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                                    Text(if (userRole == "CUSTOMER") "وقتشه به خودت برسی" else "مدیریت سالن", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(if (userRole == "CUSTOMER") "استایل خوب از یک نوبت شروع می‌شه" else "همه نوبت‌ها، منظم و یک‌جا", color = Color(0xFFCAD7CF), fontSize = 11.sp)
                                }
                                Box(Modifier.size(50.dp).clip(RoundedCornerShape(17.dp)).background(Color(0xFF29483A)), contentAlignment = Alignment.Center) {
                                    Text("✂", color = Brand, fontSize = 27.sp)
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (token != null) NavigationBar(containerColor = Color.White, tonalElevation = 12.dp) {
                        NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Text(if (userRole == "CUSTOMER") "✂" else "▦", fontSize = 19.sp) }, label = { Text(if (userRole == "CUSTOMER") "رزرو نوبت" else "داشبورد") })
                        NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Text("▤", fontSize = 19.sp) }, label = { Text(if (userRole == "CUSTOMER") "نوبت‌های من" else "برنامه کاری") })
                        NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Text("◉", fontSize = 19.sp) }, label = { Text("حساب من") })
                    }
                }
            ) { padding ->
                if (token == null) {
                    LoginScreen(
                        phone = phone, onPhoneChange = { phone = it.filter(Char::isDigit).take(15) },
                        pin = pin, onPinChange = { pin = it.filter(Char::isDigit).take(8) },
                        message = message,
                        onCustomer = { enterDemo("CUSTOMER") }, onBarber = { enterDemo("BARBER") }
                    )
                } else {
                    when (tab) {
                        0 -> if (userRole == "CUSTOMER") {
                            BookingScreen(
                                modifier = Modifier.padding(padding), services = services, staff = staff,
                                selectedService = selectedService, onService = { selectedService = it },
                                selectedBarber = selectedBarber, onBarber = { selectedBarber = it },
                                selectedDate = selectedDate, dateLabel = selectedDate.format(dateFormatter),
                                onChooseDate = { showDatePicker = true }, selectedTime = selectedTime,
                                onTime = { selectedTime = it }, busy = busy,
                                onBook = {
                                    val auth = token
                                    val service = selectedService
                                    val barber = selectedBarber
                                    if (auth == null) {
                                        message = "ابتدا وارد حساب شوید."
                                    } else if (service == null || barber == null) {
                                        message = "ابتدا خدمت و آرایشگر را انتخاب کنید."
                                    } else if (selectedDate.isBefore(LocalDate.now())) {
                                        message = "تاریخ رزرو نمی‌تواند در گذشته باشد."
                                    } else {
                                        scope.launch {
                                            busy = true
                                            try {
                                                val local = LocalDateTime.of(selectedDate, LocalTime.parse(selectedTime))
                                                val end = local.plusMinutes(service.durationMin.toLong())
                                                if (auth.startsWith("DEMO_")) {
                                                    val demoId = "demo-${System.currentTimeMillis()}"
                                                    appointments = appointments + AppointmentDto(demoId, local.toString(), end.toString(), "PENDING", service.priceToman, AppointmentService(service.name), AppointmentBarber(barber.displayName))
                                                    barberAppointments = barberAppointments + BarberAppointmentDto(demoId, local.toString(), end.toString(), "PENDING", service.priceToman, AppointmentService(service.name), AppointmentCustomer("مشتری", phone))
                                                    message = "نوبت شما ثبت شد."
                                                } else {
                                                    val instant = local.atZone(ZoneId.systemDefault()).toInstant().toString()
                                                    ApiClient.api.createAppointment("Bearer $auth", AppointmentCreate(service.salonId, barber.id, service.id, instant))
                                                    appointments = ApiClient.api.myAppointments("Bearer $auth").data.orEmpty()
                                                    message = "درخواست نوبت با موفقیت ثبت شد."
                                                }
                                                tab = 1
                                            } catch (e: Exception) {
                                                message = "رزرو انجام نشد: ${e.message ?: "خطای سرور"}"
                                            } finally { busy = false }
                                        }
                                    }
                                }
                            )
                        } else {
                            BarberDashboard(
                                modifier = Modifier.padding(padding), appointments = barberAppointments,
                                onRefresh = { token?.let(::loadData) }, busy = busy
                            )
                        }
                        1 -> AppointmentListScreen(
                            modifier = Modifier.padding(padding), isCustomer = userRole == "CUSTOMER",
                            appointments = appointments, barberAppointments = barberAppointments,
                            onRefresh = { token?.let(::loadData) }, onCancel = { appointment ->
                                scope.launch {
                                    try {
                                        val auth = token ?: return@launch
                                        if (auth.startsWith("DEMO_")) {
                                            appointments = appointments.filterNot { it.id == appointment.id }
                                            barberAppointments = barberAppointments.filterNot { it.id == appointment.id }
                                        } else {
                                            ApiClient.api.cancelAppointment("Bearer $auth", appointment.id)
                                            appointments = ApiClient.api.myAppointments("Bearer $auth").data.orEmpty()
                                        }
                                        message = "نوبت لغو شد."
                                    } catch (e: Exception) { message = "لغو ناموفق: ${e.message}" }
                                }
                            }
                        )
                        else -> ProfileScreen(
                            phone = phone, role = userRole ?: "CUSTOMER", demoMode = demoMode,
                            onLogout = {
                                TokenVault.clear(context); token = null; userRole = "CUSTOMER"
                                appointments = emptyList(); barberAppointments = emptyList(); services = emptyList(); staff = emptyList(); tab = 0
                            }
                        )
                    }
                }

                if (showDatePicker) {
                    val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate.toUtcMillis())
                    DatePickerDialog(
                        onDismissRequest = { showDatePicker = false },
                        confirmButton = {
                            TextButton(
                                enabled = pickerState.selectedDateMillis != null && pickerState.selectedDateMillis!! >= LocalDate.now().toUtcMillis(),
                                onClick = {
                                    pickerState.selectedDateMillis?.let { selectedDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                                    showDatePicker = false
                                }
                            ) { Text("تأیید تاریخ") }
                        },
                        dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("انصراف") } }
                    ) {
                        DatePicker(state = pickerState, title = { Text("انتخاب تاریخ مراجعه", modifier = Modifier.padding(start = 24.dp, top = 18.dp)) }, headline = { Text("تاریخ دلخواهتان را انتخاب کنید", modifier = Modifier.padding(start = 24.dp)) }, showModeToggle = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginScreen(
    phone: String,
    onPhoneChange: (String) -> Unit,
    pin: String,
    onPinChange: (String) -> Unit,
    message: String,
    onCustomer: () -> Unit,
    onBarber: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B2119), Color(0xFF174B3B), Color(0xFFF2F3EF))))
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        Box(Modifier.size(82.dp).clip(RoundedCornerShape(27.dp)).background(Brush.linearGradient(listOf(Color(0xFF315D49), Color(0xFF102D22)))), contentAlignment = Alignment.Center) {
            Text("✂", color = Brand, fontSize = 43.sp)
        }
        Spacer(Modifier.height(15.dp))
        Text("نوبتینو", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 0.3.sp)
        Text("تجربه‌ای متفاوت از وقت آرایشگاه", color = Color(0xFFE0D1B4), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(27.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(10.dp)) {
            Column(Modifier.padding(horizontal = 21.dp, vertical = 23.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("خوش اومدی", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        Text("برای ادامه، اطلاعات ورودت رو وارد کن.", color = Muted, fontSize = 12.sp)
                    }
                    Box(Modifier.size(42.dp).clip(CircleShape).background(GreenPale), contentAlignment = Alignment.Center) { Text("✦", color = BrandDark, fontSize = 22.sp) }
                }
                Spacer(Modifier.height(3.dp))
                OutlinedTextField(value = phone, onValueChange = onPhoneChange, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("شماره موبایل") }, placeholder = { Text("09123456789") }, shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, focusedLabelColor = Green, cursorColor = Green))
                OutlinedTextField(value = pin, onValueChange = onPinChange, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("رمز ورود ۴ تا ۸ رقمی") }, placeholder = { Text("رمز دلخواه خود را وارد کنید") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, focusedLabelColor = Green, cursorColor = Green))
                if (message.isNotBlank()) Text(message, color = Color(0xFFB3261E), fontSize = 12.sp)
                Spacer(Modifier.height(3.dp))
                Button(onClick = onCustomer, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                    Text("ورود به‌عنوان مشتری", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                OutlinedButton(onClick = onBarber, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFB8C9BE))) {
                    Text("ورود به پنل آرایشگر", color = Green, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text("●", color = Green, fontSize = 8.sp)
                    Spacer(Modifier.width(7.dp))
                    Text("ورود آزمایشی بدون پیامک • حساب محلی روی همین دستگاه", color = Muted, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("N O B A T I N O", color = Color(0xFFE0D1B4), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    }
}

@Composable
private fun BookingScreen(
    modifier: Modifier, services: List<ServiceDto>, staff: List<StaffDto>, selectedService: ServiceDto?, onService: (ServiceDto) -> Unit,
    selectedBarber: StaffDto?, onBarber: (StaffDto) -> Unit, selectedDate: LocalDate, dateLabel: String,
    onChooseDate: () -> Unit, selectedTime: String, onTime: (String) -> Unit, busy: Boolean, onBook: () -> Unit
) {
    val times = listOf("10:00", "11:00", "12:30", "14:00", "15:30", "17:00", "18:30", "20:00")
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Column {
                Text("رزرو نوبت", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text("تجربه بعدی‌ات رو به سلیقه خودت بساز.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(15.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF0E241B), Color(0xFF28513E), Color(0xFF1A3026)))).padding(20.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("YOUR STYLE  •  YOUR TIME", color = Brand, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                        Text("وقتشه بدرخشی", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        Text("خدمات حرفه‌ای، انتخاب آزادانه، رزرو ساده", color = Color(0xFFD5D8D4), fontSize = 12.sp)
                    }
                }
            }
        }
        item { SectionHeading("۱", "انتخاب خدمت", "کدام سرویس را می‌خواهی؟") }
        if (services.isEmpty()) item { EmptyState("فعلاً خدمتی ثبت نشده است.") }
        items(services) { service ->
            val chosen = selectedService?.id == service.id
            Card(onClick = { onService(service) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(21.dp), border = BorderStroke(if (chosen) 1.7.dp else 1.dp, if (chosen) Green else Line), colors = CardDefaults.cardColors(containerColor = if (chosen) GreenPale else CardWhite), elevation = CardDefaults.cardElevation(if (chosen) 2.dp else 0.dp)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(if (chosen) Green else Canvas), contentAlignment = Alignment.Center) { Text("✂", color = if (chosen) Color.White else BrandDark, fontSize = 23.sp) }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(service.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${service.durationMin} دقیقه • ${service.description}", color = Muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${service.priceToman.toString().chunked(3).joinToString(",")} تومان", color = Green, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        Text(if (chosen) "انتخاب شده ✓" else "انتخاب", color = if (chosen) Green else Muted, fontSize = 10.sp)
                    }
                }
            }
        }
        item { SectionHeading("۲", "انتخاب آرایشگر", "چه کسی خدماتت را انجام دهد؟") }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                staff.forEach { barber ->
                    val chosen = selectedBarber?.id == barber.id
                    Surface(onClick = { onBarber(barber) }, shape = RoundedCornerShape(14.dp), color = if (chosen) Green else CardWhite, border = BorderStroke(1.dp, if (chosen) Green else Line)) {
                        Row(Modifier.padding(horizontal = 15.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("●", color = if (chosen) Color(0xFFB9D8C9) else Brand, fontSize = 11.sp)
                            Spacer(Modifier.width(7.dp))
                            Text(barber.displayName, color = if (chosen) Color.White else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item { SectionHeading("۳", "انتخاب تاریخ", "روز مراجعه را خودت مشخص کن.") }
        item {
            Card(onClick = onChooseDate, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(21.dp), colors = CardDefaults.cardColors(containerColor = CardWhite), border = BorderStroke(1.dp, Line)) {
                Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(GreenPale), contentAlignment = Alignment.Center) { Text("▦", color = Green, fontSize = 25.sp) }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("تاریخ مراجعه", color = Muted, fontSize = 11.sp)
                        Text(dateLabel, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Text("تغییر تاریخ  ‹", color = Green, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
        item { SectionHeading("۴", "انتخاب ساعت", "یکی از زمان‌های آزاد را انتخاب کن.") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                times.chunked(4).forEach { rowTimes ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowTimes.forEach { time ->
                            val chosen = selectedTime == time
                            Surface(onClick = { onTime(time) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = if (chosen) Green else CardWhite, border = BorderStroke(1.dp, if (chosen) Green else Line)) {
                                Text(time, modifier = Modifier.padding(vertical = 12.dp), textAlign = TextAlign.Center, color = if (chosen) Color.White else Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        repeat(4 - rowTimes.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFECE8DF))) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("خلاصه رزرو", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("${selectedService?.name ?: "خدمتی انتخاب نشده"}  •  ${selectedBarber?.displayName ?: "آرایشگر انتخاب نشده"}", color = Muted, fontSize = 11.sp)
                    Text("$dateLabel  |  $selectedTime", color = InkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("مبلغ: ${selectedService?.priceToman?.toString()?.chunked(3)?.joinToString(",") ?: "—"} تومان", color = Green, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
        item {
            Button(onClick = onBook, enabled = !busy && selectedService != null && selectedBarber != null && services.isNotEmpty() && staff.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                Text(if (busy) "در حال ثبت رزرو..." else "تأیید و ثبت نوبت", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
        item { Text("* در حساب محلی، نوبت‌ها فقط روی همین اجرای برنامه نگهداری می‌شوند.", color = Muted, fontSize = 10.sp) }
    }
}

@Composable
private fun SectionHeading(number: String, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(31.dp).clip(CircleShape).background(Brand), contentAlignment = Alignment.Center) { Text(number, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun BarberDashboard(modifier: Modifier, appointments: List<BarberAppointmentDto>, onRefresh: () -> Unit, busy: Boolean) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Text("داشبورد آرایشگر", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text("نمای کلی نوبت‌های ثبت‌شده", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("کل نوبت‌ها", appointments.size.toString(), Modifier.weight(1f))
                MetricCard("نوبت‌های امروز", appointments.count { runCatching { LocalDateTime.parse(it.startAt.take(19)).toLocalDate() == LocalDate.now() }.getOrDefault(false) }.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("برنامه نوبت‌ها", modifier = Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                TextButton(onClick = onRefresh, enabled = !busy) { Text("بروزرسانی") }
            }
        }
        if (appointments.isEmpty()) item { EmptyState("هنوز نوبتی ثبت نشده است.") }
        items(appointments) { appt ->
            Card(shape = RoundedCornerShape(21.dp), colors = CardDefaults.cardColors(containerColor = CardWhite), border = BorderStroke(1.dp, Line), elevation = CardDefaults.cardElevation(1.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(appt.service?.name ?: "خدمت آرایشگاه", modifier = Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold)
                        StatusPill(appt.status)
                    }
                    Text("مشتری: ${appt.customer?.fullName ?: appt.customer?.phone ?: "نامشخص"}", color = Muted, fontSize = 12.sp)
                    Text("${appt.startAt}  •  ${appt.priceToman} تومان", color = Green, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun AppointmentListScreen(
    modifier: Modifier, isCustomer: Boolean, appointments: List<AppointmentDto>, barberAppointments: List<BarberAppointmentDto>,
    onRefresh: () -> Unit, onCancel: (AppointmentDto) -> Unit
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Text(if (isCustomer) "نوبت‌های من" else "برنامه کاری", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text(if (isCustomer) "رزروها و وضعیت مراجعه‌هایت" else "لیست نوبت‌های مشتریان", color = Muted, fontSize = 12.sp)
            TextButton(onClick = onRefresh) { Text("بروزرسانی فهرست") }
        }
        if (isCustomer) {
            if (appointments.isEmpty()) item { EmptyState("هنوز نوبتی ثبت نکرده‌ای.") }
            items(appointments) { appointment ->
                Card(shape = RoundedCornerShape(21.dp), colors = CardDefaults.cardColors(containerColor = CardWhite), border = BorderStroke(1.dp, Line), elevation = CardDefaults.cardElevation(1.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(appointment.service?.name ?: "نوبت آرایشگاه", modifier = Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold)
                            StatusPill(appointment.status)
                        }
                        Text("آرایشگر: ${appointment.barber?.displayName ?: "آرایشگاه"}", color = Muted, fontSize = 12.sp)
                        Text("${appointment.startAt}  •  ${appointment.priceToman} تومان", color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        if (appointment.status == "PENDING" || appointment.status == "CONFIRMED") TextButton(onClick = { onCancel(appointment) }) { Text("لغو نوبت", color = Color(0xFFB64A40)) }
                    }
                }
            }
        } else {
            if (barberAppointments.isEmpty()) item { EmptyState("هنوز نوبتی برای نمایش وجود ندارد.") }
            items(barberAppointments) { appt ->
                Card(shape = RoundedCornerShape(21.dp), colors = CardDefaults.cardColors(containerColor = CardWhite), border = BorderStroke(1.dp, Line), elevation = CardDefaults.cardElevation(1.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(appt.service?.name ?: "خدمت آرایشگاه", modifier = Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold)
                            StatusPill(appt.status)
                        }
                        Text("مشتری: ${appt.customer?.fullName ?: appt.customer?.phone ?: "نامشخص"}", color = Muted, fontSize = 12.sp)
                        Text("${appt.startAt}  •  ${appt.priceToman} تومان", color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(phone: String, role: String, demoMode: Boolean, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Text("حساب کاربری", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Ink)) {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFF39443E)), contentAlignment = Alignment.Center) { Text("●", color = Brand, fontSize = 24.sp) }
                Spacer(Modifier.width(13.dp))
                Column {
                    Text(if (role == "CUSTOMER") "حساب مشتری" else "حساب آرایشگر", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(phone.ifBlank { "کاربر" }, color = Color(0xFFD2D5D1), fontSize = 12.sp)
                }
            }
        }
        InfoRow("نوع حساب", if (role == "CUSTOMER") "مشتری" else "آرایشگر")
        InfoRow("وضعیت", if (demoMode) "حساب محلی" else "متصل به سرور")
        if (demoMode) Text("این حساب به‌صورت محلی روی همین دستگاه فعال است؛ رزروها هنوز به سرور مرکزی ارسال نمی‌شوند.", color = Muted, fontSize = 12.sp)
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("خروج از حساب", color = Color(0xFFB64A40), fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(21.dp), colors = CardDefaults.cardColors(containerColor = CardWhite), border = BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, color = Muted, fontSize = 11.sp)
            Text(value, color = Green, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val label = when (status) { "CONFIRMED" -> "تأیید شده"; "CANCELLED" -> "لغو شده"; else -> "در انتظار" }
    val bg = if (status == "CONFIRMED") GreenPale else Color(0xFFF4EBDD)
    val fg = if (status == "CONFIRMED") Green else BrandDark
    Surface(color = bg, shape = RoundedCornerShape(50)) { Text(label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) }
}

@Composable
private fun EmptyState(text: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(21.dp), colors = CardDefaults.cardColors(containerColor = CardWhite), border = BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxWidth().padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("▤", color = Brand, fontSize = 30.sp)
            Text(text, color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().background(CardWhite, RoundedCornerShape(14.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = Muted, fontSize = 13.sp)
        Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
