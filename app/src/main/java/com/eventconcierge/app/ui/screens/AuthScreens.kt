@file:Suppress("DEPRECATION")

package com.eventconcierge.app.ui.screens

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eventconcierge.app.ui.components.MockupAssetImage
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.TextPrimary
import com.eventconcierge.app.ui.theme.TextSecondary
import com.eventconcierge.app.ui.theme.WarmSurface

@Composable
fun SplashScreen(
    onGetStarted: () -> Unit,
    onLogin: () -> Unit,
) {
    val ui = LocalAppLocale.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFCFD), Color(0xFFFDF4F7))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 26.dp, vertical = 18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = RosePrimary.copy(alpha = 0.08f),
            ) {
                Text(
                    text = "EVENTO",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = RosePrimary,
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "EVENTO",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.sp,
                ),
                color = RosePrimary,
            )
            Text(
                text = ui.t("An Event Planning App", "Ứng dụng lập kế hoạch sự kiện"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(28.dp))
            Card(
                shape = RoundedCornerShape(40.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF7EDE7)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    MockupAssetImage(
                        baseName = "started_hero",
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(32.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Spacer(modifier = Modifier.height(30.dp))
            Text(
                text = ui.t("Plan your next unforgettable moment", "Lên kế hoạch cho khoảnh khắc đáng nhớ tiếp theo"),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Black,
                    lineHeight = 38.sp,
                ),
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = ui.t(
                    "easy to plan an event",
                    "Dễ dàng lên kế hoạch cho một sự kiện"
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.weight(1f))
            AuthPrimaryButton(
                text = ui.t("Get Started", "Bắt đầu"),
                onClick = onGetStarted,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFFF4F1F4),
                onClick = onLogin,
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = ui.t("Already have an account?", "Đã có tài khoản?"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                    Text(
                        text = ui.t("Log in", "Đăng nhập"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = RosePrimary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(RosePrimary)
                )
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFD9D3D8))
                    )
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    onLogin: (String, String) -> Unit,
    onGoogleLogin: (Activity) -> Unit,
    onFacebookLogin: (Activity) -> Unit,
    onAuthError: (String) -> Unit,
    onRegister: () -> Unit,
    onForgotPassword: () -> Unit,
    authError: String?,
    onClearError: () -> Unit,
) {
    val ui = LocalAppLocale.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    AuthPageScaffold {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFBB2C56), Color(0xFFFF6F86))
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "E",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                    color = Color.White,
                )
            }
            Text(
                text = ui.t("Welcome Back", "Chào mừng trở lại"),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = ui.t("Log in", "Đăng nhập"),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(34.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AuthField(
                        label = ui.t("Email Address", "Địa chỉ email"),
                        value = email,
                        onValueChange = { email = it; onClearError() },
                        placeholder = "alex@example.com",
                        leading = { Icon(Icons.Outlined.Email, contentDescription = null, tint = TextSecondary) },
                    )
                    AuthField(
                        label = ui.t("Password", "Mật khẩu"),
                        value = password,
                        onValueChange = { password = it; onClearError() },
                        placeholder = "••••••••",
                        isPassword = true,
                        leading = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextSecondary) },
                        trailingText = ui.t("Forgot?", "Quên mật khẩu?"),
                        onTrailingTextClick = onForgotPassword,
                    )

                    authError?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            color = Color(0xFFC53F59),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    AuthPrimaryButton(
                        text = ui.t("Log In", "Đăng nhập"),
                        onClick = { onLogin(email, password) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    AuthDivider(ui.t("OR CONTINUE WITH", "HOẶC TIẾP TỤC BẰNG"))
                    SocialLoginRow(
                        onGoogleResult = onGoogleLogin,
                        onFacebookResult = onFacebookLogin,
                        onError = onAuthError,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ui.t("Don't have an account?", "Chưa có tài khoản?"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                )
                Text(
                    text = " ${ui.t("Sign up", "Đăng ký")}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = RosePrimary,
                    modifier = Modifier.clickable(onClick = onRegister),
                )
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onRegister: (String, String, String) -> Unit,
    onGoogleLogin: (Activity) -> Unit,
    onFacebookLogin: (Activity) -> Unit,
    onAuthError: (String) -> Unit,
    onBackToLogin: () -> Unit,
    onSkip: () -> Unit,
    authError: String?,
    onClearError: () -> Unit,
) {
    val ui = LocalAppLocale.current
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    AuthPageScaffold {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBackToLogin) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = RosePrimary)
                    }
                    Text(
                        text = "EVENTO",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = RosePrimary,
                    )
                }
                Text(
                    text = ui.t("SKIP", "BỎ QUA"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = RosePrimary,
                    modifier = Modifier.clickable(onClick = onSkip),
                )
            }

            Text(
                text = ui.t("Create your\naccount", "Tạo tài\nkhoản"),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black, lineHeight = 36.sp),
                color = TextPrimary,
            )
            Text(
                text = ui.t(
                    "Join the premier community for curated events and experiences.",
                    "Tham gia cộng đồng để quản lý sự kiện chuyên nghiệp và liền mạch."
                ),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )

            AuthField(
                label = ui.t("FULL NAME", "HỌ VÀ TÊN"),
                value = name,
                onValueChange = { name = it; onClearError() },
                placeholder = "John Doe",
                leading = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = TextSecondary) },
            )
            AuthField(
                label = ui.t("EMAIL ADDRESS", "ĐỊA CHỈ EMAIL"),
                value = email,
                onValueChange = { email = it; onClearError() },
                placeholder = "john@example.com",
                leading = { Icon(Icons.Outlined.Email, contentDescription = null, tint = TextSecondary) },
            )
            AuthField(
                label = ui.t("PASSWORD", "MẬT KHẨU"),
                value = password,
                onValueChange = { password = it; onClearError() },
                placeholder = "••••••••",
                isPassword = true,
                leading = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextSecondary) },
            )
            AuthField(
                label = ui.t("CONFIRM PASSWORD", "XÁC NHẬN MẬT KHẨU"),
                value = confirmPassword,
                onValueChange = { confirmPassword = it; onClearError() },
                placeholder = "••••••••",
                isPassword = true,
                leading = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = TextSecondary) },
            )

            authError?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    color = Color(0xFFC53F59),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                )
            }

            AuthPrimaryButton(
                text = ui.t("Sign up", "Đăng ký"),
                onClick = {
                    if (password == confirmPassword) onRegister(name, email, password)
                },
                modifier = Modifier.fillMaxWidth(),
            )

            AuthDivider(ui.t("OR CONTINUE WITH", "HOẶC TIẾP TỤC BẰNG"))
            SocialLoginRow(
                onGoogleResult = onGoogleLogin,
                onFacebookResult = onFacebookLogin,
                onError = onAuthError,
            )

            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ui.t("Already have an account?", "Đã có tài khoản?"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                )
                Text(
                    text = " ${ui.t("Log in", "Đăng nhập")}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = RosePrimary,
                    modifier = Modifier.clickable(onClick = onBackToLogin),
                )
            }
        }
    }
}

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit) {
    val ui = LocalAppLocale.current
    var email by rememberSaveable { mutableStateOf("") }
    AuthPageScaffold {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = RosePrimary)
                }
                Text(
                    text = ui.t("Forgot password", "Quên mật khẩu"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = TextPrimary,
                )
            }
            Text(
                text = ui.t("Enter your email to reset your password.", "Nhập email để nhận liên kết đặt lại mật khẩu."),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )
            AuthField(
                label = ui.t("EMAIL ADDRESS", "ĐỊA CHỈ EMAIL"),
                value = email,
                onValueChange = { email = it },
                placeholder = "name@example.com",
                leading = { Icon(Icons.Outlined.Email, contentDescription = null, tint = TextSecondary) },
            )
            AuthPrimaryButton(
                text = ui.t("Send link", "Gửi liên kết"),
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AuthPageScaffold(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFFCFD), Color(0xFFF7F6FB))))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            content = content,
        )
    }
}

@Composable
private fun AuthPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        shadowElevation = 10.dp,
        color = Color.Transparent,
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFFFF6C82), Color(0xFFB92B56))),
                    RoundedCornerShape(999.dp)
                )
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = Color.White,
            )
        }
    }
}

@Composable
private fun AuthDivider(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Color(0xFFE8E1E6))
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = TextSecondary,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Color(0xFFE8E1E6))
        )
    }
}

@Composable
private fun AuthField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    leading: @Composable (() -> Unit)? = null,
    trailingText: String? = null,
    onTrailingTextClick: (() -> Unit)? = null,
) {
    var hidden by rememberSaveable(isPassword) { mutableStateOf(isPassword) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                color = TextSecondary,
            )
            if (trailingText != null && onTrailingTextClick != null) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = RosePrimary,
                    modifier = Modifier.clickable(onClick = onTrailingTextClick),
                )
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            leadingIcon = leading,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFB4AEB4),
                )
            },
            trailingIcon = if (isPassword) {
                {
                    IconButton(onClick = { hidden = !hidden }) {
                        Icon(
                            imageVector = if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = TextSecondary,
                        )
                    }
                }
            } else null,
            visualTransformation = if (isPassword && hidden) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFFF7F7F8),
                unfocusedContainerColor = Color(0xFFF7F7F8),
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
@Suppress("DEPRECATION")
private fun SocialLoginRow(
    onGoogleResult: (Activity) -> Unit,
    onFacebookResult: (Activity) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val activity = findActivity(context)

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SocialButton(
            modifier = Modifier.weight(1f),
            label = "Google",
            onClick = {
                when {
                    activity == null -> onError("Couldn't open Google sign-in.")
                    else -> onGoogleResult(activity)
                }
            }
        )
        SocialButton(
            modifier = Modifier.weight(1f),
            label = "Facebook",
            onClick = {
                when {
                    activity == null -> onError("Couldn't open Facebook sign-in.")
                    else -> onFacebookResult(activity)
                }
            }
        )
    }
}

@Composable
private fun SocialButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = TextPrimary,
            )
        }
    }
}

private fun findActivity(context: Context): Activity? {
    var current = context
    while (current is android.content.ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
