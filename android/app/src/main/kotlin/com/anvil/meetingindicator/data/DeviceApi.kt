package com.anvil.meetingindicator.data

import com.anvil.meetingindicator.data.dto.DeviceInfoDto
import com.anvil.meetingindicator.data.dto.DeviceStateDto
import com.anvil.meetingindicator.data.dto.StatePatch
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

/**
 * Retrofit interface mirroring docs/protocol.md. Bodies are wrapped in
 * [Response] so the repository can distinguish HTTP errors (4xx/5xx) from
 * transport failures (timeout/IO exceptions) and react differently.
 */
interface DeviceApi {

    @GET("api/state")
    suspend fun getState(): Response<DeviceStateDto>

    @PUT("api/state")
    suspend fun putState(@Body patch: StatePatch): Response<DeviceStateDto>

    @GET("api/info")
    suspend fun getInfo(): Response<DeviceInfoDto>
}
