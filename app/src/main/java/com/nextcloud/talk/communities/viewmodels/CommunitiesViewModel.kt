/*
 * Sanita Talk - Android Client
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.nextcloud.talk.communities.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nextcloud.talk.communities.data.CommunitiesRepository
import com.nextcloud.talk.data.user.model.User
import com.nextcloud.talk.utils.ApiUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/** A community is a Nextcloud Team the user belongs to, with the Talk conversations shared with it. */
data class Community(
    val id: String,
    val name: String,
    val description: String,
    val memberCount: Int,
    val isAdmin: Boolean,
    val conversationTokens: List<String>
)

class CommunitiesViewModel @AssistedInject constructor(
    private val repository: CommunitiesRepository,
    @Assisted private val currentUser: User
) : ViewModel() {

    sealed class CommunitiesUiState {
        data object Loading : CommunitiesUiState()
        data class Loaded(val communities: List<Community>) : CommunitiesUiState()

        /** The server has no Teams (Circles app missing or Nextcloud older than 29). */
        data object Unavailable : CommunitiesUiState()
        data object Error : CommunitiesUiState()
    }

    private val credentials = ApiUtils.getCredentials(currentUser.username, currentUser.token) ?: ""

    private val _uiState = MutableStateFlow<CommunitiesUiState>(CommunitiesUiState.Loading)
    val uiState: StateFlow<CommunitiesUiState> = _uiState.asStateFlow()

    private val _selectedCommunityId = MutableStateFlow<String?>(null)
    val selectedCommunityId: StateFlow<String?> = _selectedCommunityId.asStateFlow()

    private var hasLoaded = false

    fun selectCommunity(id: String?) {
        _selectedCommunityId.value = id
    }

    /** Loads once; later calls are ignored unless [force] is set, e.g. on pull-to-refresh. */
    @Suppress("Detekt.TooGenericExceptionCaught")
    fun loadCommunities(force: Boolean = false) {
        if (hasLoaded && !force) return
        hasLoaded = true
        val baseUrl = currentUser.baseUrl ?: return
        if (_uiState.value !is CommunitiesUiState.Loaded) {
            _uiState.value = CommunitiesUiState.Loading
        }
        viewModelScope.launch {
            _uiState.value = try {
                val communities = withContext(Dispatchers.IO) { fetchCommunities(baseUrl) }
                CommunitiesUiState.Loaded(communities)
            } catch (e: HttpException) {
                Log.e(TAG, "Failed to load teams", e)
                if (e.code() == HTTP_NOT_FOUND) CommunitiesUiState.Unavailable else CommunitiesUiState.Error
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load teams", e)
                CommunitiesUiState.Error
            }
        }
    }

    private suspend fun fetchCommunities(baseUrl: String): List<Community> {
        val teams = repository.getTeams(credentials, baseUrl).ocs?.data.orEmpty()
            .filter { it.id != null && it.initiator != null }

        return withContext(Dispatchers.IO) {
            teams.map { team ->
                async {
                    val tokens = try {
                        repository.getTeamResources(credentials, baseUrl, team.id!!)
                            .ocs?.data?.resources.orEmpty()
                            .filter { it.provider?.id == TALK_PROVIDER_ID }
                            .mapNotNull { it.id }
                    } catch (e: HttpException) {
                        Log.w(TAG, "Failed to load resources of team ${team.id}", e)
                        emptyList()
                    }
                    Community(
                        id = team.id!!,
                        name = team.displayName.orEmpty(),
                        description = team.description.orEmpty(),
                        memberCount = team.population,
                        isAdmin = (team.initiator?.level ?: 0) >= MEMBER_LEVEL_ADMIN,
                        conversationTokens = tokens
                    )
                }
            }.awaitAll()
        }.sortedBy { it.name.lowercase() }
    }

    @AssistedFactory
    interface Factory {
        fun build(user: User): CommunitiesViewModel
    }

    companion object {
        private val TAG = CommunitiesViewModel::class.java.simpleName
        private const val TALK_PROVIDER_ID = "talk"
        private const val HTTP_NOT_FOUND = 404

        // Circles member levels: 1 member, 4 moderator, 8 admin, 9 owner
        private const val MEMBER_LEVEL_ADMIN = 8
    }
}
