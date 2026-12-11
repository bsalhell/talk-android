/*
 * Sanita Talk - Android Client
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.nextcloud.talk.communities.data

import com.nextcloud.talk.api.NcApiCoroutines
import com.nextcloud.talk.models.json.teams.TeamResourcesOverall
import com.nextcloud.talk.models.json.teams.TeamsOverall
import com.nextcloud.talk.utils.ApiUtils
import javax.inject.Inject

class CommunitiesRepositoryImpl @Inject constructor(private val ncApiCoroutines: NcApiCoroutines) :
    CommunitiesRepository {
    override suspend fun getTeams(credentials: String, baseUrl: String): TeamsOverall =
        ncApiCoroutines.getTeams(credentials, ApiUtils.getUrlForTeams(baseUrl))

    override suspend fun getTeamResources(credentials: String, baseUrl: String, teamId: String): TeamResourcesOverall =
        ncApiCoroutines.getTeamResources(credentials, ApiUtils.getUrlForTeamResources(baseUrl, teamId))
}
