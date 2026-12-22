package ru.fortal.android.feature.channels.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.fortal.android.R
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.feature.auth.presentation.toUiText

@Composable
fun ChannelsRoute(
    communityId: String,
    communityName: String,
    ownerId: String,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    viewModel: ChannelsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(communityId, communityName, ownerId) {
        viewModel.openCommunity(
            communityId = communityId,
            communityName = communityName,
            ownerId = ownerId
        )
    }

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) {
            onLogout()
        }
    }

    ChannelsScreen(
        state = state,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onCreate = viewModel::showCreateDialog,
        onRename = viewModel::showRenameDialog,
        onDelete = viewModel::showDeleteDialog,
        onNameChanged = viewModel::onNameChanged,
        onSubmitName = viewModel::submitName,
        onConfirmDelete = viewModel::confirmDelete,
        onDismissDialog = viewModel::dismissDialog
    )
}

@Composable
fun ChannelsScreen(
    state: ChannelsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onCreate: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: (String) -> Unit,
    onNameChanged: (String) -> Unit,
    onSubmitName: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDialog: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.channels_back))
            }

            Spacer(Modifier.width(8.dp))

            Text(
                text = state.communityName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.channels_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )

            if (state.isOwner) {
                Button(
                    onClick = onCreate,
                    enabled = state.canOpenDialog
                ) {
                    Text(stringResource(R.string.channels_create))
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (state.isLoading && state.channels.isNotEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }

        state.loadError?.let { error ->
            Text(
                text = error.toUiText().asString(),
                color = MaterialTheme.colorScheme.error
            )

            TextButton(
                onClick = onRefresh,
                enabled = !state.isLoading
            ) {
                Text(stringResource(R.string.auth_retry_button))
            }

            Spacer(Modifier.height(12.dp))
        }

        when {
            state.isLoading && state.channels.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.channels.isEmpty() && state.loadError == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.channels_empty),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            state.channels.isNotEmpty() -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = state.channels,
                        key = { it.id }
                    ) { channel ->
                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = "# ${channel.name}",
                                    style = MaterialTheme.typography.titleMedium
                                )

                                if (state.isOwner) {
                                    Spacer(Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                onRename(channel.id)
                                            },
                                            enabled = state.canOpenDialog
                                        ) {
                                            Text(
                                                stringResource(
                                                    R.string.channels_rename
                                                )
                                            )
                                        }

                                        TextButton(
                                            onClick = {
                                                onDelete(channel.id)
                                            },
                                            enabled = state.canOpenDialog
                                        ) {
                                            Text(
                                                stringResource(
                                                    R.string.channels_delete
                                                )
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

    when (val dialog = state.dialog) {
        is ChannelDialogState.Create -> {
            ChannelNameDialog(
                title = stringResource(R.string.channels_create_title),
                name = dialog.name,
                error = dialog.error,
                isNameInvalid = state.isNameInvalid,
                canSubmit = state.canSubmitName,
                isBusy = state.isBusy,
                onNameChanged = onNameChanged,
                onSubmit = onSubmitName,
                onDismiss = onDismissDialog
            )
        }

        is ChannelDialogState.Rename -> {
            ChannelNameDialog(
                title = stringResource(R.string.channels_rename_title),
                name = dialog.name,
                error = dialog.error,
                isNameInvalid = state.isNameInvalid,
                canSubmit = state.canSubmitName,
                isBusy = state.isBusy,
                onNameChanged = onNameChanged,
                onSubmit = onSubmitName,
                onDismiss = onDismissDialog
            )
        }

        is ChannelDialogState.Delete -> {
            val channelName = state.channels
                .firstOrNull { it.id == dialog.channelId }
                ?.name ?: dialog.channelId

            DeleteChannelDialog(
                channelName = channelName,
                error = dialog.error,
                isBusy = state.isBusy,
                onConfirm = onConfirmDelete,
                onDismiss = onDismissDialog
            )
        }

        null -> Unit
    }
}

@Composable
private fun ChannelNameDialog(
    title: String,
    name: String,
    error: AuthError?,
    isNameInvalid: Boolean,
    canSubmit: Boolean,
    isBusy: Boolean,
    onNameChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!isBusy) onDismiss()
        },
        title = {
            Text(title)
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChanged,
                label = {
                    Text(stringResource(R.string.channels_name))
                },
                supportingText = {
                    if (error != null) {
                        Text(error.toUiText().asString())
                    } else {
                        Text(
                            stringResource(R.string.channels_name_hint)
                        )
                    }
                },
                isError = isNameInvalid || error != null,
                singleLine = true,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = onSubmit,
                enabled = canSubmit
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(stringResource(R.string.channels_save))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.channels_cancel))
            }
        }
    )
}

@Composable
private fun DeleteChannelDialog(
    channelName: String,
    error: AuthError?,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!isBusy) onDismiss()
        },
        title = {
            Text(stringResource(R.string.channels_delete_title))
        },
        text = {
            Column {
                Text(
                    stringResource(
                        R.string.channels_delete_message,
                        channelName
                    )
                )

                if (error != null) {
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = error.toUiText().asString(),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isBusy
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(stringResource(R.string.channels_delete))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.channels_cancel))
            }
        }
    )
}
