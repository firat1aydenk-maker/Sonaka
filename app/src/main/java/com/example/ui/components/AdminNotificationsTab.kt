package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminNotification
import com.example.data.EnhancedImageResult
import com.example.data.ImageAutoEnhancer
import com.example.data.UserProfile
import kotlinx.coroutines.launch

private val AUDIENCE_OPTIONS = listOf(
    "ALL" to "Tümü (Toplu)",
    "ACTIVE" to "Aktif (15 dk)",
    "GOOGLE" to "Google Üyeleri",
    "SINGLE" to "Tek Kullanıcı"
)

private val TYPE_OPTIONS = listOf(
    "STANDARD" to "Standart",
    "BIG" to "Büyük Bildirim",
    "POPUP" to "Resimli Popup"
)

private val PRIORITY_OPTIONS = listOf(
    "NORMAL" to "Normal",
    "HIGH" to "Yüksek",
    "CRITICAL" to "Kritik"
)

fun LazyListScope.adminNotificationsItems(
    users: List<UserProfile>,
    sentNotifications: List<AdminNotification>,
    preselectedUserId: String?,
    defaultAutoEnhance: Boolean,
    defaultEnhanceStrength: Int,
    isBusy: Boolean,
    onSendNotification: (AdminNotification, () -> Unit) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onClearPreselectedUser: () -> Unit
) {
    item {
        AdminNotificationComposerCard(
            users = users,
            preselectedUserId = preselectedUserId,
            defaultAutoEnhance = defaultAutoEnhance,
            defaultEnhanceStrength = defaultEnhanceStrength,
            isBusy = isBusy,
            onSendNotification = onSendNotification,
            onClearPreselectedUser = onClearPreselectedUser
        )
    }

    item {
        Text(
            text = "Gönderilen Bildirim Geçmişi (${sentNotifications.size})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (sentNotifications.isEmpty()) {
        item {
            SonoraEmptyState(
                title = "Henüz Bildirim Gönderilmedi",
                description = "Yukarıdaki panelden tek kullanıcıya veya toplu olarak büyük/resimli popup bildirim gönderebilirsiniz."
            )
        }
    } else {
        items(sentNotifications, key = { "sent_${it.id}" }) { notif ->
            SentNotificationCard(
                notification = notif,
                onDelete = { onDeleteNotification(notif.id) }
            )
        }
    }
}

@Composable
private fun AdminNotificationComposerCard(
    users: List<UserProfile>,
    preselectedUserId: String?,
    defaultAutoEnhance: Boolean,
    defaultEnhanceStrength: Int,
    isBusy: Boolean,
    onSendNotification: (AdminNotification, () -> Unit) -> Unit,
    onClearPreselectedUser: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var audience by remember(preselectedUserId) {
        mutableStateOf(if (!preselectedUserId.isNullOrBlank()) "SINGLE" else "ALL")
    }
    var selectedUserId by remember(preselectedUserId) {
        mutableStateOf(preselectedUserId ?: users.firstOrNull()?.userId.orEmpty())
    }
    var notifType by remember { mutableStateOf("POPUP") }
    var priority by remember { mutableStateOf("HIGH") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var actionLabel by remember { mutableStateOf("") }
    var actionUrl by remember { mutableStateOf("") }

    var autoEnhanceEnabled by remember(defaultAutoEnhance) { mutableStateOf(defaultAutoEnhance) }
    var enhanceStrength by remember(defaultEnhanceStrength) { mutableFloatStateOf(defaultEnhanceStrength.toFloat()) }
    var enhancedResult by remember { mutableStateOf<EnhancedImageResult?>(null) }
    var showOriginalPreview by remember { mutableStateOf(false) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var showLivePreviewDialog by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingImage = true
                localError = null
                val res = ImageAutoEnhancer.loadAndEnhance(
                    context = context,
                    uri = uri,
                    autoEnhance = autoEnhanceEnabled,
                    strengthPercent = enhanceStrength.toInt()
                )
                isProcessingImage = false
                res.onSuccess {
                    enhancedResult = it
                    showOriginalPreview = false
                }.onFailure { err ->
                    localError = err.localizedMessage ?: "Görsel işlenemedi."
                }
            }
        }
    }

    LaunchedEffect(autoEnhanceEnabled, enhanceStrength) {
        val currentOriginal: Bitmap = enhancedResult?.originalBitmap ?: return@LaunchedEffect
        val updated = ImageAutoEnhancer.reprocess(
            original = currentOriginal,
            autoEnhance = autoEnhanceEnabled,
            strengthPercent = enhanceStrength.toInt()
        )
        enhancedResult = updated
    }

    val selectedUser = users.firstOrNull { it.userId == selectedUserId }

    fun buildDraft(): AdminNotification {
        val targetId = if (audience == "SINGLE") selectedUser?.userId ?: "" else "ALL"
        val targetName = if (audience == "SINGLE") selectedUser?.displayName ?: "Kullanıcı" else {
            AUDIENCE_OPTIONS.firstOrNull { it.first == audience }?.second ?: "Tüm Kullanıcılar"
        }
        return AdminNotification(
            type = notifType,
            priority = priority,
            title = title.trim(),
            body = body.trim(),
            imageUrl = imageUrl.trim(),
            imageBase64 = enhancedResult?.enhancedBase64.orEmpty(),
            actionLabel = actionLabel.trim(),
            actionUrl = actionUrl.trim(),
            targetAudience = audience,
            targetUserId = targetId,
            targetUserName = targetName,
            autoEnhanced = enhancedResult != null && autoEnhanceEnabled
        )
    }

    if (showLivePreviewDialog) {
        val draft = buildDraft()
        NotificationPopupDialog(
            notification = draft.copy(
                title = draft.title.ifBlank { "Örnek Bildirim Başlığı" },
                body = draft.body.ifBlank { "Kullanıcıların ekranında böyle görünecektir." }
            ),
            onDismiss = { showLivePreviewDialog = false }
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Bildirim & Popup Gönderici", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Tekli veya toplu bildirim, büyük duyuru ve otomatik iyileştirilen resimli popup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Audience selector
            Text("Hedef Kitle", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(AUDIENCE_OPTIONS, key = { it.first }) { (key, label) ->
                    FilterChip(
                        selected = audience == key,
                        onClick = { audience = key },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            if (audience == "SINGLE") {
                if (users.isEmpty()) {
                    Text("Kayıtlı kullanıcı bulunamadı.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(users, key = { it.userId }) { u ->
                            FilterChip(
                                selected = selectedUserId == u.userId,
                                onClick = { selectedUserId = u.userId },
                                label = { Text(u.displayName.ifBlank { u.email.substringBefore("@") }, maxLines = 1) }
                            )
                        }
                    }
                }
            }

            // Type selector
            Text("Bildirim Türü", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TYPE_OPTIONS, key = { it.first }) { (key, label) ->
                    FilterChip(
                        selected = notifType == key,
                        onClick = { notifType = key },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        )
                    )
                }
            }

            // Priority selector
            Text("Öncelik", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PRIORITY_OPTIONS, key = { it.first }) { (key, label) ->
                    FilterChip(
                        selected = priority == key,
                        onClick = { priority = key },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Bildirim Başlığı") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_notif_title_input")
            )

            OutlinedTextField(
                value = body,
                onValueChange = { if (it.length <= 1500) body = it },
                label = { Text("Mesaj İçeriği") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_notif_body_input")
            )

            // Photo picker & Auto-Enhancement Studio
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text("Popup Görseli & Oto-İyileştirme", style = MaterialTheme.typography.titleSmall)
                        }
                        if (enhancedResult != null) {
                            IconButton(onClick = { enhancedResult = null }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Görseli kaldır", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingImage,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("admin_notif_pick_image_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isProcessingImage) "İşleniyor..." else "Galeriden Resim Seç", maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Otomatik Renk & Işık İyileştirme", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "Açılan resmi kontrast, parlaklık ve canlılık açısından optimize eder.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoEnhanceEnabled,
                            onCheckedChange = { autoEnhanceEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                                checkedTrackColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                    }

                    if (autoEnhanceEnabled) {
                        Column {
                            Text(
                                text = "İyileştirme Gücü: %${enhanceStrength.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Slider(
                                value = enhanceStrength,
                                onValueChange = { enhanceStrength = it },
                                valueRange = 10f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.secondary
                                )
                            )
                        }
                    }

                    enhancedResult?.let { result ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                bitmap = (if (showOriginalPreview) result.originalBitmap else result.enhancedBitmap).asImageBitmap(),
                                contentDescription = "Popup görsel önizleme",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                            ) {
                                Text(
                                    text = if (showOriginalPreview) "Orijinal" else "${result.autoSummary} • ~${result.sizeKb} KB",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            TextButton(
                                onClick = { showOriginalPreview = !showOriginalPreview },
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                            ) {
                                Text(if (showOriginalPreview) "Sonrası" else "Öncesi")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { if (it.length <= 1000) imageUrl = it },
                        label = { Text("Alternatif Görsel URL (https://)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Optional Action Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = actionLabel,
                    onValueChange = { if (it.length <= 40) actionLabel = it },
                    label = { Text("Buton Yazısı") },
                    singleLine = true,
                    modifier = Modifier.weight(0.42f)
                )
                OutlinedTextField(
                    value = actionUrl,
                    onValueChange = { if (it.length <= 500) actionUrl = it },
                    label = { Text("Link (https://)") },
                    singleLine = true,
                    modifier = Modifier.weight(0.58f)
                )
            }

            if (!localError.isNullOrBlank()) {
                Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showLivePreviewDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.44f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Önizle", maxLines = 1)
                }

                Button(
                    onClick = {
                        when {
                            title.trim().isEmpty() -> localError = "Başlık girilmelidir."
                            body.trim().isEmpty() -> localError = "Mesaj içeriği girilmelidir."
                            audience == "SINGLE" && selectedUser == null -> localError = "Hedef kullanıcı seçin."
                            imageUrl.isNotBlank() && !imageUrl.trim().startsWith("https://") -> localError = "Görsel URL https:// ile başlamalıdır."
                            actionUrl.isNotBlank() && !actionUrl.trim().startsWith("https://") -> localError = "Link https:// ile başlamalıdır."
                            else -> {
                                localError = null
                                onSendNotification(buildDraft()) {
                                    title = ""
                                    body = ""
                                    imageUrl = ""
                                    actionLabel = ""
                                    actionUrl = ""
                                    enhancedResult = null
                                    onClearPreselectedUser()
                                }
                            }
                        }
                    },
                    enabled = !isBusy && !isProcessingImage,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(0.56f).height(50.dp).testTag("admin_notif_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gönder", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SentNotificationCard(
    notification: AdminNotification,
    onDelete: () -> Unit
) {
    val bitmap = remember(notification.imageBase64) {
        if (notification.imageBase64.isNotBlank()) ImageAutoEnhancer.decodeDataUri(notification.imageBase64) else null
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = notification.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(notification.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(notification.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${notification.type} • ${notification.targetUserName} • ${formatTimestampShort(notification.createdAt?.toDate()?.time ?: 0L)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Bildirimi sil", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
