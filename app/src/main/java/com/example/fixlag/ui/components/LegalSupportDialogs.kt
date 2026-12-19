package com.example.fixlag.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fixlag.data.AppLanguage
import com.example.fixlag.ui.theme.LocalFixLagColors

const val SUPPORT_EMAIL = "Simon.Dz1992@gmail.com"

@Composable
fun PrivacyPolicyDialog(
    language: AppLanguage,
    title: String,
    onDismiss: () -> Unit
) {
    val themeColors = LocalFixLagColors.current
    val isArabic = language == AppLanguage.ARABIC
    val sections = if (isArabic) {
        listOf(
            "1. البيانات التي نجمعها" to "عند تسجيل الدخول باستخدام Google، نجمع فقط المعلومات الأساسية للحساب (الاسم، البريد الإلكتروني، وصورة الملف الشخصي) لحفظ إعداداتك وحالة اشتراكك بشكل آمن عبر Firebase.",
            "2. استخدام خدمة VPN" to "يستخدم تطبيق FIX LAG خدمة Android VpnService فقط لتحسين توجيه اتصال اللعبة التي تختارها محلياً. نحن لا نسجل، ولا نخزن، ولا نبيع نشاط التصفح أو محتوى الشبكة الخاص بك.",
            "3. قائمة الألعاب والتطبيقات" to "يتم فحص التطبيقات المثبتة محلياً على جهازك فقط لإظهار الألعاب التي يمكنك تسريعها، ولا يتم رفع هذه القائمة إلى أي خادم خارجي.",
            "4. الأمان وحذف البيانات" to "يتم حماية بيانات حسابك بقواعد أمان صارمة. يمكنك تسجيل الخروج في أي وقت أو التواصل معنا لطلب حذف حسابك وبياناتك بالكامل.",
            "5. التواصل معنا" to "لأي استفسار حول سياسة الخصوصية أو بياناتك، تواصل معنا عبر البريد الإلكتروني: $SUPPORT_EMAIL"
        )
    } else {
        listOf(
            "1. Data We Collect" to "When you sign in with Google, FIX LAG collects only your basic profile information (name, email address, and profile photo URL) to securely save your preferences and plan status in Firebase.",
            "2. Use of Android VpnService" to "FIX LAG uses Android VpnService solely to route and optimize traffic for your selected game. We do not log, monitor, store, or sell your browsing activity or network payloads.",
            "3. Installed Games Discovery" to "Installed launchable apps are queried strictly on your device to let you pick which game to optimize. This list is never uploaded to external servers.",
            "4. Security & Data Deletion" to "Your account records are protected with strict access rules. You may sign out anytime or contact us to request permanent deletion of your account data.",
            "5. Contact" to "For any privacy questions or data deletion requests, reach us at: $SUPPORT_EMAIL"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = themeColors.card,
        icon = {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = Color(0xFFB57CFF),
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = title,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isArabic) "آخر تحديث: 2026" else "Last updated: 2026",
                    fontSize = 12.sp,
                    color = themeColors.textMuted
                )
                sections.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = heading,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = body,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = themeColors.textSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("privacy_dialog_close")
            ) {
                Text(
                    text = if (isArabic) "حسناً" else "Close",
                    color = Color(0xFFB57CFF),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun TermsOfServiceDialog(
    language: AppLanguage,
    title: String,
    onDismiss: () -> Unit
) {
    val themeColors = LocalFixLagColors.current
    val isArabic = language == AppLanguage.ARABIC
    val sections = if (isArabic) {
        listOf(
            "1. طبيعة الخدمة" to "يقدم FIX LAG أدوات فحص الشبكة وتوجيه الاتصال لتحسين استقرار الألعاب. تعتمد جودة الاتصال والبينج الفعلي على مزود الإنترنت، وموقعك الجغرافي، وحالة خوادم اللعبة.",
            "2. عدم ضمان بينج محدد" to "نحن نبذل قصارى جهدنا لاختيار أفضل مسار متاح، ولكن لا يمكن ضمان انخفاض البينج في جميع الشبكات أو جميع الألعاب.",
            "3. التجربة المجانية والاشتراكات" to "يحق لكل مستخدم الاستفادة من التجربة المجانية لمدة 3 أيام لمرة واحدة. بعد انتهائها قد يتطلب الوصول المستمر اختيار إحدى خطط الاشتراك المتاحة.",
            "4. الاستخدام العادل" to "يوافق المستخدم على عدم إساءة استخدام التطبيق أو محاولة تعطيل الخوادم أو استخدام الخدمة في أنشطة غير قانونية.",
            "5. التحديثات والدعم" to "قد نقوم بتحديث هذه الشروط لتحسين الخدمة والأمان. للاستفسارات، تواصل معنا عبر: $SUPPORT_EMAIL"
        )
    } else {
        listOf(
            "1. Service Scope" to "FIX LAG provides latency monitoring and game routing optimization tools. Actual ping and stability depend on your ISP, distance, and game server conditions.",
            "2. No Guaranteed Ping Reduction" to "While FIX LAG works to select the best available route, reduced ping cannot be guaranteed on every ISP route or game.",
            "3. Free Trial & Plans" to "Eligible users receive a one-time 3-day free trial. Continued access after the trial ends requires selecting an available subscription plan.",
            "4. Acceptable Use" to "You agree not to misuse the app, interfere with service availability, or use FIX LAG for unlawful activities.",
            "5. Updates & Support" to "We may update these terms as the app evolves. For questions, contact: $SUPPORT_EMAIL"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = themeColors.card,
        icon = {
            Icon(
                imageVector = Icons.Filled.Description,
                contentDescription = null,
                tint = Color(0xFFB57CFF),
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = title,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isArabic) "آخر تحديث: 2026" else "Last updated: 2026",
                    fontSize = 12.sp,
                    color = themeColors.textMuted
                )
                sections.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = heading,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = body,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = themeColors.textSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("terms_dialog_close")
            ) {
                Text(
                    text = if (isArabic) "موافق" else "Close",
                    color = Color(0xFFB57CFF),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun ContactSupportDialog(
    language: AppLanguage,
    title: String,
    onDismiss: () -> Unit,
    onInfoMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val themeColors = LocalFixLagColors.current
    val isArabic = language == AppLanguage.ARABIC

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = themeColors.card,
        icon = {
            Icon(
                imageVector = Icons.Filled.SupportAgent,
                contentDescription = null,
                tint = Color(0xFFB57CFF),
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = title,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isArabic) {
                        "إذا واجهت أي مشكلة أو لديك اقتراح، يسعدنا تواصلك معنا عبر البريد الإلكتروني وسنرد عليك في أقرب وقت."
                    } else {
                        "Need help or have feedback? Reach out to our support team by email and we will get back to you as soon as possible."
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = themeColors.textSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(themeColors.bg.copy(alpha = 0.7f))
                        .border(1.dp, Color(0xFF8B3DFF).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.MailOutline,
                        contentDescription = null,
                        tint = Color(0xFFB57CFF),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = SUPPORT_EMAIL,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Send Email button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF8B3DFF), Color(0xFFB57CFF))
                            )
                        )
                        .clickable {
                            val opened = openSupportEmail(context, isArabic)
                            if (opened) {
                                onDismiss()
                            } else {
                                copyToClipboard(context, SUPPORT_EMAIL)
                                onInfoMessage(
                                    if (isArabic) "تم نسخ البريد الإلكتروني: $SUPPORT_EMAIL"
                                    else "Email copied: $SUPPORT_EMAIL"
                                )
                            }
                        }
                        .testTag("support_send_email_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.MailOutline,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "إرسال بريد إلكتروني" else "Send Email",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Copy Email button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(themeColors.bg.copy(alpha = 0.5f))
                        .border(1.dp, themeColors.border, RoundedCornerShape(24.dp))
                        .clickable {
                            copyToClipboard(context, SUPPORT_EMAIL)
                            onInfoMessage(
                                if (isArabic) "تم نسخ البريد الإلكتروني"
                                else "Support email copied"
                            )
                        }
                        .testTag("support_copy_email_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = themeColors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "نسخ البريد الإلكتروني" else "Copy Email",
                            color = themeColors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("support_dialog_close")
            ) {
                Text(
                    text = if (isArabic) "إغلاق" else "Close",
                    color = themeColors.textSecondary
                )
            }
        }
    )
}

@Composable
fun NotificationsDialog(
    language: AppLanguage,
    title: String,
    notificationsEnabled: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val themeColors = LocalFixLagColors.current
    val isArabic = language == AppLanguage.ARABIC

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = themeColors.card,
        icon = {
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = null,
                tint = Color(0xFFB57CFF),
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = title,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isArabic) {
                        "تحكم في إشعارات حالة الاتصال، تنبيهات استقرار البينج، وإشعارات انتهاء التجربة المجانية."
                    } else {
                        "Manage connection status alerts, ping stability notifications, and free trial reminders."
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = themeColors.textSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(themeColors.bg.copy(alpha = 0.6f))
                        .border(1.dp, themeColors.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "تفعيل الإشعارات" else "Enable Notifications",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = if (notificationsEnabled) {
                                if (isArabic) "مفعّلة" else "On"
                            } else {
                                if (isArabic) "معطّلة" else "Off"
                            },
                            fontSize = 12.sp,
                            color = if (notificationsEnabled) Color(0xFF4ADE80) else themeColors.textMuted
                        )
                    }
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = themeColors.toggleOnTrack,
                            checkedBorderColor = themeColors.toggleOnTrack,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = themeColors.toggleOffTrack,
                            uncheckedBorderColor = themeColors.border
                        ),
                        modifier = Modifier.testTag("notifications_dialog_switch")
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onOpenSettings()
                }
            ) {
                Text(
                    text = if (isArabic) "كل الإعدادات" else "All Settings",
                    color = themeColors.textSecondary
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("notifications_dialog_close")
            ) {
                Text(
                    text = if (isArabic) "حسناً" else "Done",
                    color = Color(0xFFB57CFF),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun AboutFixLagDialog(
    language: AppLanguage,
    title: String,
    onDismiss: () -> Unit
) {
    val themeColors = LocalFixLagColors.current
    val isArabic = language == AppLanguage.ARABIC

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = themeColors.card,
        icon = {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = Color(0xFFB57CFF),
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = title,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FixLagWordmark(fontSize = 26.sp)
                Text(
                    text = if (isArabic) "الإصدار 1.0" else "Version 1.0",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFB57CFF)
                )
                Text(
                    text = if (isArabic) {
                        "تطبيق مخصص لتحسين تجربة الألعاب عبر فحص البينج الفعلي للخوادم، تقليل التذبذب، وتوجيه اتصال اللعبة المختارة بأمان وبدون تسجيل نشاط التصفح."
                    } else {
                        "Built to optimize your mobile gaming experience with live regional ping testing, jitter monitoring, and safe selected-game routing with zero browsing logs."
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = themeColors.textSecondary
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(themeColors.bg.copy(alpha = 0.6f))
                        .border(1.dp, themeColors.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isArabic) "الميزات الأساسية" else "Key Highlights",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = if (isArabic) "• دعم 16 لغة مع الوضع الداكن والفاتح" else "• 16 languages with Dark & Light themes",
                        fontSize = 12.sp,
                        color = themeColors.textSecondary
                    )
                    Text(
                        text = if (isArabic) "• فحص مباشر للبينج والتذبذب وفقدان الحزم" else "• Live Ping, Jitter & Packet Loss monitoring",
                        fontSize = 12.sp,
                        color = themeColors.textSecondary
                    )
                    Text(
                        text = if (isArabic) "• تسجيل دخول آمن عبر Google" else "• Secure Google Sign-In",
                        fontSize = 12.sp,
                        color = themeColors.textSecondary
                    )
                }
                Text(
                    text = SUPPORT_EMAIL,
                    fontSize = 12.sp,
                    color = themeColors.textMuted
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("about_dialog_close")
            ) {
                Text(
                    text = if (isArabic) "إغلاق" else "Close",
                    color = Color(0xFFB57CFF),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

private fun openSupportEmail(context: Context, isArabic: Boolean): Boolean {
    val subject = if (isArabic) "دعم تطبيق FIX LAG" else "FIX LAG Support"
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$SUPPORT_EMAIL?subject=${Uri.encode(subject)}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("FIX LAG Support", text))
}
