package com.example.barberbooking

import android.os.Bundle
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val Brand = Color(0xFF1E6B55)
private val Ink = Color(0xFF17211F)
private val Canvas = Color(0xFFF6F5F0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BarberBookingApp() }
    }
}

@Composable
private fun BarberBookingApp() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var phone by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var token by remember { mutableStateOf(TokenVault.read(context)) }
    var userRole by remember { mutableStateOf(TokenVault.readRole(context)) }
    var barberAppointments by remember { mutableStateOf<List<BarberAppointmentDto>>(emptyList()) }
    var message by remember { mutableStateOf("برای شروع، شماره موبایل خود را وارد کنید.") }
    var busy by remember { mutableStateOf(false) }
    var otpRequested by remember { mutableStateOf(false) }
    var services by remember { mutableStateOf<List<ServiceDto>>(emptyList()) }
    var staff by remember { mutableStateOf<List<StaffDto>>(emptyList()) }
    var appointments by remember { mutableStateOf<List<AppointmentDto>>(emptyList()) }
    var selectedService by remember { mutableStateOf<ServiceDto?>(null) }
    var selectedBarber by remember { mutableStateOf<StaffDto?>(null) }
    var selectedTime by remember { mutableStateOf("17:30") }
    var tab by remember { mutableStateOf(0) }
    val demoMode = token?.startsWith("DEMO_") == true

    fun enterDemo(role: String) {
        val demoPhone = phone.filter { it.isDigit() }.ifBlank { "09123456789" }
        phone = demoPhone
        userRole = role
        val demoToken = "DEMO_$role"
        TokenVault.save(context, demoToken, role)
        token = demoToken
        otpRequested = false
        otp = ""
        tab = 0
        message = "ورود آزمایشی موفق بود. اطلاعات این نسخه محلی و نمونه هستند."
    }

    fun loadData(auth: String) {
        scope.launch {
            busy = true
            try {
                if (auth.startsWith("DEMO_")) {
                    services = listOf(
                        ServiceDto("demo-haircut", "demo-salon", "اصلاح مو", "اصلاح و مرتب‌سازی مو", 150000, 30),
                        ServiceDto("demo-beard", "demo-salon", "اصلاح ریش", "اصلاح و فرم‌دهی ریش", 90000, 20),
                        ServiceDto("demo-complete", "demo-salon", "اصلاح کامل", "مو و ریش", 220000, 50),
                        ServiceDto("demo-fade", "demo-salon", "فید تخصصی", "فید و سایه‌زنی", 180000, 40)
                    )
                    staff = listOf(StaffDto("demo-barber", "demo-salon", "آرایشگر آزمایشی"))
                    selectedService = selectedService ?: services.first()
                    selectedBarber = selectedBarber ?: staff.first()
                    if (userRole == "BARBER" && barberAppointments.isEmpty()) {
                        val start = LocalDateTime.now().plusDays(1).withHour(17).withMinute(30).withSecond(0).withNano(0)
                        barberAppointments = listOf(
                            BarberAppointmentDto(
                                "demo-sample-appointment", start.toString(), start.plusMinutes(30).toString(),
                                "CONFIRMED", 150000, AppointmentService("اصلاح مو"),
                                AppointmentCustomer("مشتری آزمایشی", "09123456789")
                            )
                        )
                    }
                    message = "حالت آزمایشی فعال است؛ اطلاعات از سرور دریافت نمی‌شوند."
                    return@launch
                }
                services = ApiClient.api.services().data.orEmpty()
                staff = ApiClient.api.staff().data.orEmpty()
                selectedService = selectedService ?: services.firstOrNull()
                selectedBarber = selectedBarber ?: staff.firstOrNull()
                if (userRole == "CUSTOMER") {
                    appointments = ApiClient.api.myAppointments("Bearer $auth").data.orEmpty()
                } else {
                    barberAppointments = ApiClient.api.barberAppointments("Bearer $auth").data.orEmpty()
                }
                message = if (services.isEmpty() || staff.isEmpty())
                    "اتصال برقرار است؛ ابتدا خدمات و آرایشگر را در دیتابیس ثبت کنید."
                else "به سامانه نوبت‌دهی متصل شدید."
            } catch (e: Exception) {
                message = "خطا در دریافت اطلاعات: ${e.message ?: "اتصال برقرار نشد"}"
            } finally { busy = false }
        }
    }

    LaunchedEffect(token) {
        token?.let { auth ->
            if (services.isEmpty() && !busy) loadData(auth)
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Brand, background = Canvas, surface = Color.White)) {
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
            Scaffold(
                containerColor = Canvas,
                topBar = {
                    Surface(color = Ink) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            Text("BARBER CLUB", color = Color(0xFFD9A84E), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("نوبت‌دهی آنلاین آرایشگاه", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            if (demoMode) Text("نسخه آزمایشی • بدون پیامک و سرور", color = Color(0xFFD9A84E), fontSize = 11.sp)
                        }
                    }
                },
                bottomBar = {
                    if (token != null) NavigationBar {
                        NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Text("✂") }, label = { Text(if (userRole == "CUSTOMER") "رزرو" else "داشبورد") })
                        NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Text("▤") }, label = { Text(if (userRole == "CUSTOMER") "نوبت‌های من" else "نوبت‌ها") })
                        NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Text("◎") }, label = { Text("حساب") })
                    }
                }
            ) { padding ->
                if (token == null) {
                    Column(
                        Modifier.fillMaxSize().padding(padding).padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("ورود با شماره موبایل", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("برای آزمایش برنامه، بدون پیامک وارد شوید.", color = Color.Gray)
                        OutlinedTextField(phone, { phone = it }, label = { Text("شماره موبایل (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Button(
                            onClick = { enterDemo("CUSTOMER") },
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) { Text("ورود آزمایشی به‌عنوان مشتری") }
                        OutlinedButton(
                            onClick = { enterDemo("BARBER") },
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) { Text("ورود آزمایشی به‌عنوان آرایشگر") }
                        Text("در حالت آزمایشی نیازی به دریافت کد تأیید نیست.", color = Brand, fontSize = 12.sp)
                        HorizontalDivider()
                        Text("ورود واقعی با پیامک (فعلاً غیرفعال)", color = Color.Gray, fontSize = 12.sp)
                        Text(message, color = Brand, fontSize = 13.sp)
                        Text("ورود پیامکی در این نسخه غیرفعال است؛ برای آزمایش از یکی از دو دکمه بالا استفاده کنید.", color = Color.Gray, fontSize = 11.sp)
                    }
                } else {
                    when (tab) {
                        0 -> {
                            if (userRole == "CUSTOMER") {
                                LazyColumn(
                                    Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
                                    contentPadding = PaddingValues(vertical = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    item {
                                        Text("خدمات آرایشگاه", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        Text(if (demoMode) "قیمت‌های نمونه برای آزمایش • تومان" else "قیمت‌ها به تومان و از سرور دریافت می‌شوند.", color = Color.Gray, fontSize = 12.sp)
                                    }
                                    if (services.isEmpty()) item {
                                        Text("خدمتی در سامانه ثبت نشده است.", color = Color.Gray)
                                    }
                                    items(services) { service ->
                                        Card(
                                            onClick = { selectedService = service },
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (selectedService?.id == service.id) Color(0xFFE7F1EC) else Color.White
                                            ),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(service.name, color = Ink, fontWeight = FontWeight.Bold)
                                                    Text("${service.durationMin} دقیقه", color = Color.Gray, fontSize = 12.sp)
                                                }
                                                Text("${service.priceToman} تومان", color = Brand, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    item {
                                        Text("انتخاب آرایشگر", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    }
                                    items(staff) { barber ->
                                        FilterChip(
                                            selected = selectedBarber?.id == barber.id,
                                            onClick = { selectedBarber = barber },
                                            label = { Text(barber.displayName) }
                                        )
                                    }
                                    item { Text("ساعت مراجعه", color = Ink, fontWeight = FontWeight.Bold) }
                                    item {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("10:00", "12:00", "15:00", "17:30", "19:00").forEach { time ->
                                                FilterChip(
                                                    selected = selectedTime == time,
                                                    onClick = { selectedTime = time },
                                                    label = { Text(time) }
                                                )
                                            }
                                        }
                                    }
                                    item {
                                        Button(
                                            onClick = {
                                                val auth = token ?: return@Button
                                                val service = selectedService
                                                val barber = selectedBarber
                                                if (service == null || barber == null) {
                                                    message = "ابتدا خدمت و آرایشگر را انتخاب کنید."
                                                } else {
                                                    scope.launch {
                                                        busy = true
                                                        try {
                                                            val local = LocalDateTime.of(
                                                                LocalDate.now().plusDays(1),
                                                                LocalTime.parse(selectedTime)
                                                            )
                                                            val instant = local.atZone(ZoneId.systemDefault()).toInstant().toString()
                                                            if (auth.startsWith("DEMO_")) {
                                                                val end = local.plusMinutes(service.durationMin.toLong())
                                                                val demoId = "demo-${System.currentTimeMillis()}"
                                                                appointments = appointments + AppointmentDto(
                                                                    demoId, local.toString(), end.toString(), "PENDING",
                                                                    service.priceToman, AppointmentService(service.name),
                                                                    AppointmentBarber(barber.displayName)
                                                                )
                                                                barberAppointments = barberAppointments + BarberAppointmentDto(
                                                                    demoId, local.toString(), end.toString(), "PENDING",
                                                                    service.priceToman, AppointmentService(service.name),
                                                                    AppointmentCustomer("مشتری آزمایشی", phone)
                                                                )
                                                                message = "نوبت آزمایشی با موفقیت ثبت شد."
                                                            } else {
                                                                ApiClient.api.createAppointment(
                                                                    "Bearer $auth",
                                                                    AppointmentCreate(service.salonId, barber.id, service.id, instant)
                                                                )
                                                                appointments = ApiClient.api.myAppointments("Bearer $auth").data.orEmpty()
                                                                message = "درخواست نوبت با موفقیت در سرور ثبت شد."
                                                            }
                                                            tab = 1
                                                        } catch (e: Exception) {
                                                            message = "رزرو انجام نشد: ${e.message ?: "خطای سرور"}"
                                                        } finally {
                                                            busy = false
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = !busy && services.isNotEmpty() && staff.isNotEmpty(),
                                            modifier = Modifier.fillMaxWidth().height(52.dp)
                                        ) {
                                            Text(if (busy) "در حال ثبت..." else "ثبت نوبت برای فردا")
                                        }
                                    }
                                    item { Text(message, color = Brand, fontSize = 12.sp) }
                                }
                            } else {
                                LazyColumn(
                                    Modifier.fillMaxSize().padding(padding).padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    item {
                                        Text("داشبورد آرایشگر", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    }
                                    item {
                                        Text("نوبت‌های ثبت‌شده: ${barberAppointments.size}", color = Brand, fontWeight = FontWeight.Bold)
                                    }
                                    item {
                                        OutlinedButton(onClick = { token?.let(::loadData) }) {
                                            Text("به‌روزرسانی نوبت‌ها")
                                        }
                                    }
                                    if (barberAppointments.isEmpty()) item {
                                        Text("نوبتی برای نمایش وجود ندارد.", color = Color.Gray)
                                    }
                                    items(barberAppointments) { appt ->
                                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                            Column(
                                                Modifier.fillMaxWidth().padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(appt.service?.name ?: "خدمت", color = Ink, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "مشتری: ${appt.customer?.fullName ?: appt.customer?.phone ?: "نامشخص"}",
                                                    color = Color.Gray
                                                )
                                                Text("وضعیت: ${appt.status}", color = Brand)
                                                Text("${appt.priceToman} تومان", color = Color.Gray)
                                                Text(appt.startAt, color = Color.Gray, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (userRole == "CUSTOMER") {
                                LazyColumn(
                                    Modifier.fillMaxSize().padding(padding).padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    item { Text("نوبت‌های من", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                                    item {
                                        OutlinedButton(onClick = { token?.let(::loadData) }) {
                                            Text("به‌روزرسانی")
                                        }
                                    }
                                    if (appointments.isEmpty()) item {
                                        Text("هنوز نوبتی ثبت نشده است.", color = Color.Gray)
                                    }
                                    items(appointments) { appointment ->
                                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                            Column(
                                                Modifier.fillMaxWidth().padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    appointment.service?.name ?: "نوبت آرایشگاه",
                                                    color = Ink,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text("وضعیت: ${appointment.status}", color = Brand)
                                                Text("${appointment.priceToman} تومان", color = Color.Gray)
                                                Text(appointment.startAt, color = Color.Gray, fontSize = 11.sp)
                                                if (appointment.status == "PENDING" || appointment.status == "CONFIRMED") {
                                                    TextButton(onClick = {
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
                                                            } catch (e: Exception) {
                                                                message = "لغو ناموفق: ${e.message}"
                                                            }
                                                        }
                                                    }) {
                                                        Text("لغو نوبت")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    item { Text(message, color = Brand, fontSize = 12.sp) }
                                }
                            } else {
                                LazyColumn(
                                    Modifier.fillMaxSize().padding(padding).padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    item { Text("نوبت‌های آرایشگاه", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                                    item {
                                        OutlinedButton(onClick = { token?.let(::loadData) }) {
                                            Text("به‌روزرسانی")
                                        }
                                    }
                                    if (barberAppointments.isEmpty()) item {
                                        Text("نوبتی برای نمایش وجود ندارد.", color = Color.Gray)
                                    }
                                    items(barberAppointments) { appt ->
                                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                            Column(
                                                Modifier.fillMaxWidth().padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(appt.service?.name ?: "خدمت", color = Ink, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "مشتری: ${appt.customer?.fullName ?: appt.customer?.phone ?: "نامشخص"}",
                                                    color = Color.Gray
                                                )
                                                Text("وضعیت: ${appt.status}", color = Brand)
                                                Text("${appt.priceToman} تومان", color = Color.Gray)
                                                Text(appt.startAt, color = Color.Gray, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(
                                Modifier.fillMaxSize().padding(padding).padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("حساب کاربری", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text(phone.ifBlank { "حساب کاربری" }, color = Color.Gray)
                                Text("نقش: ${if (userRole == "CUSTOMER") "مشتری" else "آرایشگر"}", color = Color.Gray)
                                if (demoMode) Text("حالت آزمایشی: رزروها فقط در حافظه همین اجرای برنامه ثبت می‌شوند و اطلاعات واقعی نیستند.", color = Brand, fontSize = 12.sp)
                                OutlinedButton(onClick = {
                                    TokenVault.clear(context)
                                    token = null
                                    userRole = "CUSTOMER"
                                    otpRequested = false
                                    otp = ""
                                    appointments = emptyList()
                                    barberAppointments = emptyList()
                                    services = emptyList()
                                    staff = emptyList()
                                    tab = 0
                                    message = "با موفقیت از حساب خارج شدید."
                                }) {
                                    Text("خروج از حساب")
                                }
                                Text(if (demoMode) "وضعیت: اجرای آزمایشی محلی (بدون اتصال API)" else "اتصال API: ${BuildConfig.API_BASE_URL}", color = Color.Gray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
