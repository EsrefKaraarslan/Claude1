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
        assertEquals(Problem.KEY_INVALID, ProblemMapper.fromClose(1007, "API key not valid. Please pass a valid API key.")?.problem)
        assertEquals(Problem.DENIED, ProblemMapper.fromClose(1008, "Permission denied on the service.")?.problem)
    }

    @Test
    fun `uzun sessizlik ve normal kapanış sorun değildir`() {
        assertNull(ProblemMapper.fromClose(1008, "Session closed due to client inactivity."))
        assertNull(ProblemMapper.fromClose(1000, ""))
    }

    @Test
    fun `kota ve sunucu hataları yeniden denenir`() {
        assertEquals(Problem.QUOTA, ProblemMapper.fromClose(1011, "You exceeded your current quota")?.problem)
        assertEquals(Problem.QUOTA, ProblemMapper.fromHttp(429, "").problem)
        assertEquals(Problem.SERVER, ProblemMapper.fromClose(1011, "Internal error encountered.")?.problem)
        assertEquals(Problem.SERVER, ProblemMapper.fromHttp(503, "").problem)
        assertEquals(false, Problem.QUOTA.fatal)
        assertEquals(false, Problem.SERVER.fatal)
    }

    @Test
    fun `anahtar, gösterilen yanıtta yer almaz`() {
        for (key in listOf("AIzaSyA-uydurma_anahtar_0123456789abcde", "AQ.Ab8uydurma-anahtar_0123456789")) {
            val body = """{"error":{"code":403,"message":"Permission denied: Consumer 'api_key:$key' has been suspended."}}"""
            val trouble = ProblemMapper.fromHttp(403, body)
            assertEquals(Problem.DENIED, trouble.problem)
            assertEquals("403 Permission denied: Consumer 'api_key:(anahtar)' has been suspended.", trouble.reply)
        }
    }

    @Test
    fun `http yanıtları`() {
        val body = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT"}}"""
        assertEquals(Problem.KEY_INVALID, ProblemMapper.fromHttp(400, body).problem)
        assertEquals(Problem.KEY_NOT_ACTIVE_YET, ProblemMapper.fromHttp(401, "").problem)
        assertEquals(
            Problem.VERIFICATION_NEEDED,
            ProblemMapper.fromHttp(403, """{"error":{"status":"PERMISSION_DENIED","details":[{"reason":"FREE_TIER_VERIFICATION_REQUIRED"}]}}""").problem,
        )
        assertEquals(Problem.REGION, ProblemMapper.fromClose(1007, "User location is not supported for the API use.")?.problem)
        assertEquals(Problem.MODEL_GONE, ProblemMapper.fromClose(1008, "models/x is not found for API version v1beta")?.problem)
        assertEquals(Problem.REJECTED, ProblemMapper.fromClose(1007, "Request contains an invalid argument.")?.problem)
    }
}
