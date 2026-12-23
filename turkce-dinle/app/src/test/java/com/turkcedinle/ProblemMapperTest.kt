package com.turkcedinle

import com.turkcedinle.core.Problem
import com.turkcedinle.core.ProblemMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProblemMapperTest {

    /** Bu iki kapanışı gerçek sunucudan, geçersiz anahtarla ve anahtarsız bağlanarak aldık. */
    @Test
    fun `gerçek sunucunun reddettiği anahtar`() {
        assertEquals(Problem.KEY_INVALID, ProblemMapper.fromClose(1007, "API key not valid. Please pass a valid API key."))
        assertEquals(Problem.KEY_INVALID, ProblemMapper.fromClose(1008, "Permission denied on the service."))
    }

    @Test
    fun `uzun sessizlik ve normal kapanış sorun değildir`() {
        assertNull(ProblemMapper.fromClose(1008, "Session closed due to client inactivity."))
        assertNull(ProblemMapper.fromClose(1000, ""))
    }

    @Test
    fun `kota ve sunucu hataları yeniden denenir`() {
        assertEquals(Problem.QUOTA, ProblemMapper.fromClose(1011, "You exceeded your current quota"))
        assertEquals(Problem.QUOTA, ProblemMapper.fromHttp(429, ""))
        assertEquals(Problem.SERVER, ProblemMapper.fromClose(1011, "Internal error encountered."))
        assertEquals(Problem.SERVER, ProblemMapper.fromHttp(503, ""))
        assertEquals(false, Problem.QUOTA.fatal)
        assertEquals(false, Problem.SERVER.fatal)
    }

    @Test
    fun `http yanıtları`() {
        val body = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT"}}"""
        assertEquals(Problem.KEY_INVALID, ProblemMapper.fromHttp(400, body))
        assertEquals(Problem.KEY_NOT_ACTIVE_YET, ProblemMapper.fromHttp(401, ""))
        assertEquals(
            Problem.VERIFICATION_NEEDED,
            ProblemMapper.fromHttp(403, """{"error":{"status":"PERMISSION_DENIED","details":[{"reason":"FREE_TIER_VERIFICATION_REQUIRED"}]}}"""),
        )
        assertEquals(Problem.REGION, ProblemMapper.fromClose(1007, "User location is not supported for the API use."))
        assertEquals(Problem.MODEL_GONE, ProblemMapper.fromClose(1008, "models/x is not found for API version v1beta"))
        assertEquals(Problem.REJECTED, ProblemMapper.fromClose(1007, "Request contains an invalid argument."))
    }
}
