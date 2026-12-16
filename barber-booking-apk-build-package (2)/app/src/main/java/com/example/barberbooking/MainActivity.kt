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

    fun loadData(auth: String) {
        scope.launch {
            busy = true
            try {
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
                        Text("کد یک‌بارمصرف برای ورود به حساب شما استفاده می‌شود.", color = Color.Gray)
                        OutlinedTextField(phone, { phone = it }, label = { Text("شماره موبایل") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        if (otpRequested) OutlinedTextField(otp, { otp = it }, label = { Text("کد ۶ رقمی") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Button(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    try {
                                        if (!otpRequested) {
                                            ApiClient.api.requestOtp(OtpRequest(phone.trim()))
                                            otpRequested = true
                                            message = "درخواست کد ثبت شد. در محیط توسعه، کد در لاگ سرور نمایش داده می‌شود."
                                        } else {
                                            val result = ApiClient.api.verifyOtp(OtpVerify(phone.trim(), otp.trim()))
                                            token = result.token
                                            userRole = result.user?.role ?: "CUSTOMER"
                                            if (result.token != null) {
                                                TokenVault.save(context, result.token, userRole)
                                                loadData(result.token)
                                            }
                                            message = "ورود موفق بود."
                                        }
                                    } catch (e: Exception) {
                                        message = "خطا: ${e.message ?: "درخواست ناموفق"}"
                                    } finally { busy = false }
                                }
                            },
                            enabled = !busy && phone.isNotBlank() && (!otpRequested || otp.length == 6),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) { Text(if (busy) "در حال انجام..." else if (otpRequested) "تأیید و ورود" else "دریافت کد تأیید") }
                        Text(message, color = Brand, fontSize = 13.sp)
                        Text("برای تست محلی، API باید روی کامپیوتر اجرا باشد و آدرس سرور در تنظیمات اندروید قابل تغییر است.", color = Color.Gray, fontSize = 11.sp)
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
                                        Text("قیمت‌ها به تومان و از سرور دریافت می‌شوند.", color = Color.Gray, fontSize = 12.sp)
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
                                                            ApiClient.api.createAppointment(
                                                                "Bearer $auth",
                                                                AppointmentCreate(service.salonId, barber.id, service.id, instant)
                                                            )
                                                            appointments = ApiClient.api.myAppointments("Bearer $auth").data.orEmpty()
                                                            message = "درخواست نوبت با موفقیت در سرور ثبت شد."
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
                                                                ApiClient.api.cancelAppointment("Bearer $auth", appointment.id)
                                                                appointments = ApiClient.api.myAppointments("Bearer $auth").data.orEmpty()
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
                                Text("اتصال API: ${BuildConfig.API_BASE_URL}", color = Color.Gray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
