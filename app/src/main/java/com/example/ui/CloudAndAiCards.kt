package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiWritingAction
import com.example.ai.GeminiUiState
import com.example.cloud.SavedSnippet
import com.example.cloud.SnippetCategory
import com.example.cloud.SnippetUiState
import com.example.ui.theme.KeyBorderGrey
import com.example.ui.theme.KeyDarkGrey
import com.example.ui.theme.LankaOrange
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@Composable
fun GeminiAssistantCard(
    playgroundText: String,
    geminiState: GeminiUiState,
    onRunAction: (AiWritingAction, String) -> Unit,
    onReset: () -> Unit,
    onInsertResult: (String) -> Unit,
    onCopyResult: (String) -> Unit,
    onSaveResultAsSnippet: (String) -> Unit
) {
    var aiPrompt by remember { mutableStateOf("") }
    var selectedAction by remember { mutableStateOf(AiWritingAction.TO_SINHALA) }

    Surface(
        color = KeyDarkGrey,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, KeyBorderGrey),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gemini_assistant_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = LankaOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Gemini Writing Assistant",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }

                if (playgroundText.isNotBlank()) {
                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, KeyBorderGrey),
                        modifier = Modifier
                            .clickable { aiPrompt = playgroundText }
                            .testTag("gemini_use_pad_text")
                    ) {
                        Text(
                            text = "Use Pad Text",
                            style = MaterialTheme.typography.labelSmall,
                            color = LankaOrange,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiWritingAction.entries.forEach { action ->
                    val selected = action == selectedAction
                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) LankaOrange else KeyBorderGrey
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .clickable { selectedAction = action }
                            .testTag("gemini_action_${action.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = action.label,
                                color = if (selected) LankaOrange else PureWhite,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = aiPrompt,
                onValueChange = { aiPrompt = it },
                placeholder = {
                    Text(
                        text = "Type Singlish, English, or a prompt for Gemini...",
                        color = MutedSilver,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                trailingIcon = {
                    if (aiPrompt.isNotEmpty()) {
                        IconButton(onClick = { aiPrompt = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear AI input",
                                tint = MutedSilver
                            )
                        }
                    }
                },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianBlack,
                    unfocusedContainerColor = ObsidianBlack,
                    focusedBorderColor = LankaOrange,
                    unfocusedBorderColor = KeyBorderGrey,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    cursorColor = LankaOrange
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gemini_prompt_input")
            )

            Button(
                onClick = {
                    val effectiveText = aiPrompt.ifBlank { playgroundText }
                    if (aiPrompt.isBlank() && playgroundText.isNotBlank()) {
                        aiPrompt = playgroundText
                    }
                    onRunAction(selectedAction, effectiveText)
                },
                enabled = geminiState !is GeminiUiState.Loading && geminiState !is GeminiUiState.Streaming,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LankaOrange,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gemini_generate_button")
            ) {
                if (geminiState is GeminiUiState.Loading || geminiState is GeminiUiState.Streaming) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generating with Gemini...")
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Generate (${selectedAction.label})",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when (geminiState) {
                is GeminiUiState.Streaming -> {
                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LankaOrange.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = geminiState.text,
                            color = PureWhite,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                is GeminiUiState.Success -> {
                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, LankaOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_result_box")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Gemini Output",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LankaOrange,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss Gemini output",
                                    tint = MutedSilver,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable(onClick = onReset)
                                )
                            }
                            Text(
                                text = geminiState.text,
                                color = PureWhite,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onInsertResult(geminiState.text) },
                                    border = BorderStroke(1.dp, LankaOrange),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LankaOrange),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Text("To Pad", fontSize = 12.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onCopyResult(geminiState.text) },
                                    border = BorderStroke(1.dp, KeyBorderGrey),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", fontSize = 12.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onSaveResultAsSnippet(geminiState.text) },
                                    border = BorderStroke(1.dp, KeyBorderGrey),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save", fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                is GeminiUiState.Error -> {
                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LankaOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = geminiState.message,
                            color = LankaOrange,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
fun CloudSnippetsCard(
    playgroundText: String,
    snippetState: SnippetUiState,
    mutationError: String?,
    isSaving: Boolean,
    onDismissError: () -> Unit,
    onSaveSnippet: (String, String, SnippetCategory, () -> Unit) -> Unit,
    onTogglePin: (SavedSnippet) -> Unit,
    onDeleteSnippet: (String) -> Unit,
    onInsertSnippet: (String) -> Unit,
    onCopySnippet: (String) -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf(SnippetCategory.GENERAL) }

    Surface(
        color = KeyDarkGrey,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, KeyBorderGrey),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_snippets_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = LankaOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Cloud Saved Phrases",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }

                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LankaOrange),
                    modifier = Modifier
                        .clickable {
                            if (!showAddForm && playgroundText.isNotBlank() && newContent.isBlank()) {
                                newContent = playgroundText.take(1000)
                            }
                            showAddForm = !showAddForm
                        }
                        .testTag("toggle_add_snippet_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (showAddForm) Icons.Default.Close else Icons.Default.Add,
                            contentDescription = null,
                            tint = LankaOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (showAddForm) "Cancel" else "Add",
                            style = MaterialTheme.typography.labelSmall,
                            color = LankaOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (mutationError != null) {
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LankaOrange),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mutationError,
                            color = LankaOrange,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss error",
                                tint = MutedSilver
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showAddForm) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { if (it.length <= 80) newTitle = it },
                        label = { Text("Phrase Label (e.g. Ayubowan)", color = MutedSilver) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianBlack,
                            unfocusedContainerColor = ObsidianBlack,
                            focusedBorderColor = LankaOrange,
                            unfocusedBorderColor = KeyBorderGrey,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            cursorColor = LankaOrange
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newContent,
                        onValueChange = { if (it.length <= 1000) newContent = it },
                        label = { Text("Sinhala or English Text", color = MutedSilver) },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianBlack,
                            unfocusedContainerColor = ObsidianBlack,
                            focusedBorderColor = LankaOrange,
                            unfocusedBorderColor = KeyBorderGrey,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            cursorColor = LankaOrange
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SnippetCategory.entries.forEach { cat ->
                            val selected = cat == newCategory
                            Surface(
                                color = ObsidianBlack,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) LankaOrange else KeyBorderGrey
                                ),
                                modifier = Modifier
                                    .height(30.dp)
                                    .clickable { newCategory = cat }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = cat.label,
                                        color = if (selected) LankaOrange else PureWhite,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveSnippet(newTitle, newContent, newCategory) {
                                newTitle = ""
                                newContent = ""
                                showAddForm = false
                            }
                        },
                        enabled = !isSaving && newTitle.isNotBlank() && newContent.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LankaOrange,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_snippet_confirm_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text("Save to Cloud", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            when (snippetState) {
                is SnippetUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = LankaOrange, modifier = Modifier.size(24.dp))
                    }
                }

                is SnippetUiState.Error -> {
                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LankaOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = snippetState.message,
                            color = LankaOrange,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                is SnippetUiState.Success -> {
                    if (snippetState.snippets.isEmpty()) {
                        Text(
                            text = "No cloud phrases saved yet. Tap Add or save a Gemini draft to sync across devices.",
                            color = MutedSilver,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            snippetState.snippets.forEach { snippet ->
                                Surface(
                                    color = ObsidianBlack,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (snippet.pinned) LankaOrange else KeyBorderGrey
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = snippet.title,
                                                    color = PureWhite,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "• ${SnippetCategory.fromRaw(snippet.category).label}",
                                                    color = LankaOrange,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                IconButton(
                                                    onClick = { onTogglePin(snippet) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (snippet.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                        contentDescription = if (snippet.pinned) "Unpin snippet" else "Pin snippet",
                                                        tint = if (snippet.pinned) LankaOrange else MutedSilver,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onDeleteSnippet(snippet.id) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = "Delete snippet",
                                                        tint = MutedSilver,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = snippet.content,
                                            color = MutedSilver,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                color = KeyDarkGrey,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, KeyBorderGrey),
                                                modifier = Modifier.clickable { onInsertSnippet(snippet.content) }
                                            ) {
                                                Text(
                                                    text = "Insert",
                                                    color = PureWhite,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                            Surface(
                                                color = KeyDarkGrey,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, LankaOrange),
                                                modifier = Modifier.clickable { onCopySnippet(snippet.content) }
                                            ) {
                                                Text(
                                                    text = "Copy to Keyboard",
                                                    color = LankaOrange,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
        }
    }
}
