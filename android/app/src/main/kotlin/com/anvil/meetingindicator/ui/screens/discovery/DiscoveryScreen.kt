package com.anvil.meetingindicator.ui.screens.discovery

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anvil.meetingindicator.model.DiscoveredDevice
import com.anvil.meetingindicator.ui.components.CommandButton
import com.anvil.meetingindicator.ui.theme.Anvil
import com.anvil.meetingindicator.ui.theme.AnvilTheme

/**
 * First-run discovery — mDNS scan with manual-IP fallback. Once the user
 * picks (or types) a host, [onConnected] fires and the host has been saved
 * to DataStore.
 */
@Composable
fun DiscoveryScreen(
    onConnected: () -> Unit,
    modifier: Modifier = Modifier,
    vm: DiscoveryViewModel = viewModel(factory = DiscoveryViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state) {
        if (state is DiscoveryUiState.Connected) onConnected()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Anvil.colors.ink0)
            .padding(horizontal = 24.dp, vertical = 36.dp),
    ) {
        // Top brand + step label
        Text(
            "// anvil · pairing",
            style = Anvil.type.monoComment,
            color = Anvil.colors.fg2,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when (state) {
                is DiscoveryUiState.Scanning -> "Looking for your\nfeather."
                is DiscoveryUiState.Found -> "Found it."
                is DiscoveryUiState.NotFound -> "Nothing on the wire."
                is DiscoveryUiState.ManualEntry -> "Type the IP."
                is DiscoveryUiState.Connected -> "Connecting…"
            },
            style = MaterialTheme.typography.displaySmall,
            color = Anvil.colors.fg0,
        )

        Spacer(Modifier.height(28.dp))

        when (val s = state) {
            DiscoveryUiState.Scanning -> ScanningContent()
            is DiscoveryUiState.Found -> FoundContent(s.devices, onConnect = vm::connectTo, onManual = vm::showManualEntry)
            DiscoveryUiState.NotFound -> NotFoundContent(onRetry = vm::startScan, onManual = vm::showManualEntry)
            is DiscoveryUiState.ManualEntry -> ManualEntryContent(
                input = s.input,
                error = s.error,
                onInputChange = vm::updateManualInput,
                onSubmit = vm::connectManual,
                onBackToScan = vm::startScan,
            )
            DiscoveryUiState.Connected -> {}
        }
    }
}

// ─── 02a · Scanning ───────────────────────────────────────────────────────
@Composable
private fun ScanningContent() {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(
            "browsing _anvil-meeting._tcp · local subnet",
            style = Anvil.type.monoComment,
            color = Anvil.colors.fg2,
        )
        ScanPulse()
        Text(
            "// looking for ~6 seconds",
            style = Anvil.type.monoItalic,
            color = Anvil.colors.fg3,
        )
    }
}

@Composable
private fun ScanPulse() {
    val transition = rememberInfiniteTransition(label = "scan-pulse")
    val a by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scan-alpha",
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Anvil.colors.blue.copy(alpha = 0.18f * a))
                .alpha(0.5f + 0.5f * a),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Anvil.colors.blue2),
            )
        }
        Text(
            "scanning…",
            style = Anvil.type.monoCaps,
            color = Anvil.colors.blue2,
        )
    }
}

// ─── 02b · Found ──────────────────────────────────────────────────────────
@Composable
private fun FoundContent(
    devices: List<DiscoveredDevice>,
    onConnect: (DiscoveredDevice) -> Unit,
    onManual: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        devices.forEach { device ->
            DeviceCard(device, onClick = { onConnect(device) })
        }
        Spacer(Modifier.height(8.dp))
        CommandButton(
            text = "./connect",
            primary = true,
            fullWidth = true,
            glyph = "$",
            onClick = { onConnect(devices.first()) },
        )
        Text(
            "// or",
            style = Anvil.type.monoComment,
            color = Anvil.colors.fg3,
            modifier = Modifier.padding(top = 8.dp),
        )
        CommandButton(
            text = "./manual-ip",
            fullWidth = true,
            glyph = "?",
            onClick = onManual,
        )
    }
}

@Composable
private fun DeviceCard(device: DiscoveredDevice, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Anvil.colors.ink2)
            .border(1.dp, Anvil.colors.ink4, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Anvil.colors.green))
            Text(device.name, style = MaterialTheme.typography.titleLarge, color = Anvil.colors.fg0)
        }
        Text(
            text = "${device.host}:${device.port}",
            style = Anvil.type.monoMeta,
            color = Anvil.colors.fg2,
        )
    }
}

// ─── 02c · Not found ──────────────────────────────────────────────────────
@Composable
private fun NotFoundContent(onRetry: () -> Unit, onManual: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "// no _anvil-meeting._tcp responses on this subnet.",
            style = Anvil.type.monoComment,
            color = Anvil.colors.fg2,
        )
        Text(
            "// some routers filter mDNS — try manual entry below.",
            style = Anvil.type.monoComment,
            color = Anvil.colors.fg2,
        )
        Spacer(Modifier.height(8.dp))
        CommandButton(
            text = "./retry-scan",
            primary = true,
            fullWidth = true,
            onClick = onRetry,
        )
        CommandButton(
            text = "./manual-ip",
            fullWidth = true,
            glyph = "?",
            onClick = onManual,
        )
    }
}

// ─── 02d · Manual IP ──────────────────────────────────────────────────────
@Composable
private fun ManualEntryContent(
    input: String,
    error: String?,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBackToScan: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "// IP (192.168.1.42) or hostname (anvil-meeting.local)",
            style = Anvil.type.monoComment,
            color = Anvil.colors.fg2,
        )
        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            placeholder = { Text("192.168.1.42", style = Anvil.type.monoMeta, color = Anvil.colors.fg3) },
            isError = error != null,
            supportingText = error?.let { { Text(it, style = Anvil.type.monoSmall, color = Anvil.colors.red) } },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Anvil.colors.blue,
                unfocusedBorderColor = Anvil.colors.ink4,
                cursorColor = Anvil.colors.blue2,
                focusedTextColor = Anvil.colors.fg0,
                unfocusedTextColor = Anvil.colors.fg0,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        CommandButton(
            text = "./connect",
            primary = true,
            fullWidth = true,
            onClick = onSubmit,
            enabled = input.isNotBlank(),
        )
        CommandButton(
            text = "./back-to-scan",
            fullWidth = true,
            glyph = "←",
            showArrow = false,
            onClick = onBackToScan,
        )
    }
}

// ─── Previews ─────────────────────────────────────────────────────────────

@Preview(name = "02a · Scanning", showBackground = true, backgroundColor = 0xFF070B16, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewScanning() = AnvilTheme {
    Column(Modifier.fillMaxSize().background(Anvil.colors.ink0).padding(24.dp)) {
        Text("// anvil · pairing", style = Anvil.type.monoComment, color = Anvil.colors.fg2)
        Spacer(Modifier.height(8.dp))
        Text("Looking for your\nfeather.", style = MaterialTheme.typography.displaySmall, color = Anvil.colors.fg0)
        Spacer(Modifier.height(28.dp))
        ScanningContent()
    }
}

@Preview(name = "02b · Found", showBackground = true, backgroundColor = 0xFF070B16, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewFound() = AnvilTheme {
    Column(Modifier.fillMaxSize().background(Anvil.colors.ink0).padding(24.dp)) {
        Text("// anvil · pairing", style = Anvil.type.monoComment, color = Anvil.colors.fg2)
        Spacer(Modifier.height(8.dp))
        Text("Found it.", style = MaterialTheme.typography.displaySmall, color = Anvil.colors.fg0)
        Spacer(Modifier.height(28.dp))
        FoundContent(
            devices = listOf(DiscoveredDevice("anvil-meeting", "192.168.1.42", 80)),
            onConnect = {}, onManual = {},
        )
    }
}

@Preview(name = "02c · Not found", showBackground = true, backgroundColor = 0xFF070B16, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewNotFound() = AnvilTheme {
    Column(Modifier.fillMaxSize().background(Anvil.colors.ink0).padding(24.dp)) {
        Text("// anvil · pairing", style = Anvil.type.monoComment, color = Anvil.colors.fg2)
        Spacer(Modifier.height(8.dp))
        Text("Nothing on the wire.", style = MaterialTheme.typography.displaySmall, color = Anvil.colors.fg0)
        Spacer(Modifier.height(28.dp))
        NotFoundContent(onRetry = {}, onManual = {})
    }
}

@Preview(name = "02d · Manual IP", showBackground = true, backgroundColor = 0xFF070B16, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewManual() = AnvilTheme {
    Column(Modifier.fillMaxSize().background(Anvil.colors.ink0).padding(24.dp)) {
        Text("// anvil · pairing", style = Anvil.type.monoComment, color = Anvil.colors.fg2)
        Spacer(Modifier.height(8.dp))
        Text("Type the IP.", style = MaterialTheme.typography.displaySmall, color = Anvil.colors.fg0)
        Spacer(Modifier.height(28.dp))
        ManualEntryContent(
            input = "192.168.1.42",
            error = null,
            onInputChange = {}, onSubmit = {}, onBackToScan = {},
        )
    }
}
