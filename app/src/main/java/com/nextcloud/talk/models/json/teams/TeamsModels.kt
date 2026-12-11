/*
 * Sanita Talk - Android Client
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.nextcloud.talk.models.json.teams

import android.os.Parcelable
import com.bluelinelabs.logansquare.annotation.JsonField
import com.bluelinelabs.logansquare.annotation.JsonObject
import com.nextcloud.talk.models.json.generic.GenericMetaDto
import kotlinx.parcelize.Parcelize

/** A Nextcloud Team (circle) as returned by the Circles app's `/apps/circles/circles` endpoint. */
@Parcelize
@JsonObject
data class TeamDto(
    @JsonField(name = ["id"])
    var id: String? = null,
    @JsonField(name = ["displayName"])
    var displayName: String? = null,
    @JsonField(name = ["description"])
    var description: String? = null,
    @JsonField(name = ["population"])
    var population: Int = 0,
    @JsonField(name = ["initiator"])
    var initiator: TeamMemberDto? = null
) : Parcelable {
    constructor() : this(null, null, null, 0, null)
}

/** The current user's membership in a team; absent when the user is not a member. */
@Parcelize
@JsonObject
data class TeamMemberDto(
    @JsonField(name = ["level"])
    var level: Int = 0
) : Parcelable {
    constructor() : this(0)
}

@Parcelize
@JsonObject
data class TeamsOCS(
    @JsonField(name = ["meta"])
    var meta: GenericMetaDto? = null,
    @JsonField(name = ["data"])
    var data: List<TeamDto>? = null
) : Parcelable {
    constructor() : this(null, null)
}

@Parcelize
@JsonObject
data class TeamsOverall(
    @JsonField(name = ["ocs"])
    var ocs: TeamsOCS? = null
) : Parcelable {
    constructor() : this(null)
}

/** A resource shared with a team, e.g. a Talk conversation (provider `talk`, id = room token). */
@Parcelize
@JsonObject
data class TeamResourceDto(
    @JsonField(name = ["id"])
    var id: String? = null,
    @JsonField(name = ["label"])
    var label: String? = null,
    @JsonField(name = ["provider"])
    var provider: TeamResourceProviderDto? = null
) : Parcelable {
    constructor() : this(null, null, null)
}

@Parcelize
@JsonObject
data class TeamResourceProviderDto(
    @JsonField(name = ["id"])
    var id: String? = null,
    @JsonField(name = ["name"])
    var name: String? = null
) : Parcelable {
    constructor() : this(null, null)
}

@Parcelize
@JsonObject
data class TeamResourcesDataDto(
    @JsonField(name = ["resources"])
    var resources: List<TeamResourceDto>? = null
) : Parcelable {
    constructor() : this(null)
}

@Parcelize
@JsonObject
data class TeamResourcesOCS(
    @JsonField(name = ["meta"])
    var meta: GenericMetaDto? = null,
    @JsonField(name = ["data"])
    var data: TeamResourcesDataDto? = null
) : Parcelable {
    constructor() : this(null, null)
}

@Parcelize
@JsonObject
data class TeamResourcesOverall(
    @JsonField(name = ["ocs"])
    var ocs: TeamResourcesOCS? = null
) : Parcelable {
    constructor() : this(null)
}
