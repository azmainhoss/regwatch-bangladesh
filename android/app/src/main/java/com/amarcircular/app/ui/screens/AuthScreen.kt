package com.amarcircular.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WavingHand
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.ACCOUNT_FEATURES
import com.amarcircular.app.ui.components.Illustration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

/**
 * Sign in, or create an account. Sign-up step 1 is email and password only; the account exists after it and every
 * locked screen opens at once. Step 2 (name, phone, company, designation) can be skipped and finished later from
 * Profile ("Finish your details", mode "details"). [why] names the feature that sent the reader here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(model: AppModel, go: Nav, startMode: String, why: String = "") {
    var mode by rememberSaveable { mutableStateOf(startMode) } // signin | register | details
    // True once the account was made on this screen (step 2 then says the account is ready).
    var justMade by rememberSaveable { mutableStateOf(false) }
    val me by model.me.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf(me?.full_name.orEmpty()) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf(me?.phone_number.orEmpty()) }
    var company by rememberSaveable { mutableStateOf("") }
    var designation by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current

    fun leaveDetails(saved: Boolean) {
        go.back()
        // New accounts pick their institution type next, unless it is already set.
        if (justMade && saved && model.audience.value?.institution_type == null) go.institution()
    }

    fun submit() {
        if (busy) return
        error = null
        val e = cleanEmail(email)
        when (mode) {
            "signin" -> if (e.isBlank() || password.isBlank()) { error = "Enter your email and password."; return }
            "register" -> {
                if (!e.contains('@')) { error = "Enter a valid email."; return }
                if (password.length < 8) { error = "Use at least 8 characters for the password."; return }
            }
            "details" -> if (listOf(name, phone, company, designation).all { it.isBlank() }) { leaveDetails(false); return }
        }
        busy = true
        scope.launch {
            try {
                when (mode) {
                    "signin" -> { model.signedIn(signIn(model.api, e, password)); go.back() }
                    "register" -> { model.signedIn(model.api.register(e, password)); justMade = true; mode = "details" }
                    "details" -> { model.saveDetails(name, phone, company, designation); leaveDetails(true) }
                }
            } catch (x: ApiError) {
                error = when {
                    mode == "signin" && x.status == 401 -> "Email or password is wrong."
                    else -> x.message
                }
            }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopAppBar(
            title = {},
            navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Illustration(if (mode == "details") Icons.Outlined.WavingHand else Icons.Outlined.Key, size = 120.dp)
            Text(
                when (mode) {
                    "signin" -> "Welcome back"; "register" -> "Register free"
                    else -> if (justMade) "Your account is ready" else "Finish your details"
                },
                style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
            )
            val sub = when (mode) {
                "signin" -> null
                "register" -> ACCOUNT_FEATURES[why]?.let { "Register free to $it. It takes 20 seconds." }
                    ?: "Every Bangladesh Bank circular, with summaries, search and alerts. It takes 20 seconds."
                else -> if (justMade) "Everything is open now. Add a few details, or skip for now."
                    else "Your name, phone and company. It takes 20 seconds."
            }
            sub?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
            Spacer(Modifier.height(4.dp))
            if (mode != "details") {
                Field(email, { email = it.replace("\n", "") }, "Email", Icons.Outlined.Email, KeyboardType.Email, ContentType.Username + ContentType.EmailAddress)
                val digitColor = MaterialTheme.colorScheme.primary
                val symbolColor = MaterialTheme.colorScheme.error
                OutlinedTextField(
                    // Line breaks only ever come from pasting; the website's field cannot hold them either.
                    value = password, onValueChange = { password = it.replace("\n", "").replace("\r", "") }, label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Outlined.Key, null) },
                    trailingIcon = {
                        IconButton(onClick = { show = !show }) {
                            Icon(if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, if (show) "Hide password" else "Show password")
                        }
                    },
                    visualTransformation = if (show) remember(digitColor, symbolColor) { ShownPassword(digitColor, symbolColor) } else PasswordVisualTransformation(),
                    // Shown passwords use a monospace face, where zero and O, and l and I, look different.
                    textStyle = if (show) LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace) else LocalTextStyle.current,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    singleLine = true,
                    // Lets the phone's password manager fill the password saved for amarcircular.com.
                    modifier = Modifier.fillMaxWidth().semantics {
                        contentType = if (mode == "register") ContentType.NewPassword else ContentType.Password
                    },
                    supportingText = if (mode == "register") ({ Text("At least 8 characters") }) else null,
                )
            } else {
                Field(name, { name = it }, "Full name", Icons.Outlined.Person)
                Field(phone, { phone = it }, "Phone", Icons.Outlined.Phone, KeyboardType.Phone)
                Field(company, { company = it }, "Company", Icons.Outlined.Business)
                Field(designation, { designation = it }, "Designation", Icons.Outlined.Badge)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
            Button(onClick = { submit() }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text(when (mode) { "signin" -> "Sign in"; "register" -> "Create free account"; else -> "Save" })
            }
            when (mode) {
                "signin" -> {
                    TextButton(onClick = {
                        if (!email.contains('@')) { error = "Enter your email first, then tap Forgot password."; return@TextButton }
                        scope.launch {
                            runCatching { model.api.resetPassword(email.trim()) }
                            snack.showSnackbar("If that email has an account, a reset link is on its way.")
                        }
                    }) { Text("Forgot password?") }
                    TextButton(onClick = { error = null; mode = "register" }) { Text("New here? Create an account") }
                }
                "register" -> TextButton(onClick = { error = null; mode = "signin" }) { Text("Have an account? Sign in") }
                else -> TextButton(onClick = { leaveDetails(false) }) { Text("Skip for now") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Field(
    value: String, onChange: (String) -> Unit, label: String, icon: ImageVector,
    type: KeyboardType = KeyboardType.Text, autofill: ContentType? = null,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, leadingIcon = { Icon(icon, null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().then(if (autofill != null) Modifier.semantics { contentType = autofill } else Modifier),
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = ImeAction.Next),
    )
}


// Zero-width and byte-order characters ride along when text is copied through chat apps or notes.
private val invisible = Regex("[\\u200B-\\u200D\\u2060\\uFEFF]")

/** An email never holds spaces or invisible characters, so they are always dropped. */
internal fun cleanEmail(raw: String): String = raw.replace(invisible, "").replace(Regex("[\\s\\u00A0]"), "")

/** The password with invisible characters dropped, non-breaking spaces made plain and the ends trimmed. */
internal fun cleanPassword(raw: String): String = raw.replace(invisible, "").replace('\u00A0', ' ').trim()

/**
 * Signs in with the password exactly as typed, like the website. If the server says no and the password carried
 * spaces at its ends or hidden characters (picked up when copying it to the phone), it tries once more without them.
 */
private suspend fun signIn(api: com.amarcircular.app.data.Api, email: String, password: String) =
    try {
        api.login(email, password)
    } catch (x: ApiError) {
        val cleaned = cleanPassword(password)
        if (x.status == 401 && cleaned.isNotEmpty() && cleaned != password) api.login(email, cleaned) else throw x
    }


/** A shown password with digits in green and symbols in red, as password managers do, so 0 never passes for O. */
private class ShownPassword(private val digit: Color, private val symbol: Color) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = buildAnnotatedString {
            text.text.forEach { ch ->
                when {
                    ch.isDigit() -> withStyle(SpanStyle(color = digit, fontWeight = FontWeight.SemiBold)) { append(ch) }
                    !ch.isLetter() -> withStyle(SpanStyle(color = symbol)) { append(ch) }
                    else -> append(ch)
                }
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}
